package com.movie.ticket.ui.seat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movie.ticket.data.local.SessionStore
import com.movie.ticket.data.model.AvailableCoupons
import com.movie.ticket.data.model.Seat
import com.movie.ticket.data.model.SeatMap
import com.movie.ticket.data.repository.CatalogRepository
import com.movie.ticket.data.repository.OrderRepository
import com.movie.ticket.data.repository.PromoRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class SeatSelectState(
    val loading: Boolean = true,
    val error: String? = null,
    val seatMap: SeatMap? = null,
    val selectedSeatIds: List<Long> = emptyList(),
    val availableCoupons: AvailableCoupons? = null,
    val couponLoading: Boolean = false,
    val selectedCouponId: Long? = null,
    val locking: Boolean = false,
    val unlocking: Boolean = false,
    val submitting: Boolean = false,
    val lockRemainingSeconds: Long = 0,
    val createdOrderNo: String? = null,
    val message: String? = null
)

class SeatSelectViewModel(
    private val catalogRepository: CatalogRepository,
    private val promoRepository: PromoRepository,
    private val orderRepository: OrderRepository,
    private val session: SessionStore,
    private val scheduleId: Long
) : ViewModel() {

    private val _state = MutableStateFlow(SeatSelectState())
    val state: StateFlow<SeatSelectState> = _state.asStateFlow()

    private var couponJob: Job? = null
    private var lockJob: Job? = null
    private var lockExpireAt: Long = 0L

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching { catalogRepository.seatMap(scheduleId) }
                .onSuccess { map ->
                    val selected = _state.value.selectedSeatIds.filter { id ->
                        map.seats.orEmpty().any { it.seatId == id }
                    }
                    _state.update {
                        it.copy(loading = false, seatMap = map, selectedSeatIds = selected)
                    }
                    syncLockCountdown(map)
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(loading = false, error = throwable.message ?: "座位图加载失败")
                    }
                }
        }
    }

    private fun syncLockCountdown(map: SeatMap) {
        val mine = map.seats.orEmpty().filter { it.mine == true && it.status == 1 }
        if (mine.isEmpty()) return
        val expires = mine.mapNotNull { com.movie.ticket.util.parseDateTime(it.lockExpireTime) }
            .minOrNull() ?: return
        val seconds = java.time.Duration.between(java.time.LocalDateTime.now(), expires).seconds
        if (seconds <= 0) return
        lockExpireAt = System.currentTimeMillis() + seconds * 1000
        startLockTicker()
    }

    fun toggleSeat(seat: Seat) {
        val current = _state.value
        val selectable = seat.status == 0 || seat.status == 3 || (seat.mine == true && seat.status == 1)
        if (!selectable) {
            _state.update {
                it.copy(message = "${seat.seatCode ?: "该座位"} · ${seat.lockReason ?: "不可选"}")
            }
            return
        }
        val selected = current.selectedSeatIds
        val next = if (seat.seatId in selected) {
            selected - seat.seatId
        } else {
            if (selected.size >= 6) {
                _state.update { it.copy(message = "单笔订单最多选择 6 个座位") }
                return
            }
            selected + seat.seatId
        }
        _state.update { it.copy(selectedSeatIds = next) }
        scheduleCouponRefresh()
    }

    fun clearSelection() {
        _state.update { it.copy(selectedSeatIds = emptyList(), selectedCouponId = null, availableCoupons = null) }
        couponJob?.cancel()
    }

    private fun scheduleCouponRefresh() {
        couponJob?.cancel()
        if (!session.isLoggedIn) return
        val count = _state.value.selectedSeatIds.size
        if (count == 0) {
            _state.update {
                it.copy(availableCoupons = null, selectedCouponId = null, couponLoading = false)
            }
            return
        }
        couponJob = viewModelScope.launch {
            delay(300)
            _state.update { it.copy(couponLoading = true) }
            runCatching { promoRepository.availableCoupons(scheduleId, count) }
                .onSuccess { coupons ->
                    _state.update { current ->
                        val stillValid = coupons.usable.orEmpty().any { it.id == current.selectedCouponId }
                        current.copy(
                            couponLoading = false,
                            availableCoupons = coupons,
                            selectedCouponId = current.selectedCouponId.takeIf { stillValid }
                        )
                    }
                }
                .onFailure {
                    _state.update {
                        it.copy(availableCoupons = null, selectedCouponId = null, couponLoading = false)
                    }
                }
        }
    }

    fun selectCoupon(id: Long?) {
        _state.update { it.copy(selectedCouponId = id) }
    }

    fun lockSeats() {
        if (_state.value.selectedSeatIds.isEmpty()) {
            _state.update { it.copy(message = "请先选择座位") }
            return
        }
        if (_state.value.locking) return
        viewModelScope.launch {
            _state.update { it.copy(locking = true) }
            runCatching { catalogRepository.lockSeats(scheduleId, _state.value.selectedSeatIds) }
                .onSuccess {
                    lockExpireAt = System.currentTimeMillis() + 10 * 60 * 1000
                    _state.update {
                        it.copy(locking = false, message = "座位已临时锁定，请在 10 分钟内提交订单")
                    }
                    startLockTicker()
                    load()
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(locking = false, message = throwable.message ?: "锁座失败")
                    }
                    load()
                }
        }
    }

    private fun startLockTicker() {
        lockJob?.cancel()
        lockJob = viewModelScope.launch {
            while (isActive) {
                val remain = (lockExpireAt - System.currentTimeMillis()) / 1000
                _state.update { it.copy(lockRemainingSeconds = remain.coerceAtLeast(0)) }
                if (remain <= 0) break
                delay(1000)
            }
        }
    }

    fun unlockMySeats() {
        if (_state.value.unlocking) return
        viewModelScope.launch {
            _state.update { it.copy(unlocking = true) }
            runCatching { catalogRepository.unlockMySeats(scheduleId) }
                .onSuccess { released ->
                    lockJob?.cancel()
                    _state.update {
                        it.copy(
                            unlocking = false,
                            selectedSeatIds = emptyList(),
                            selectedCouponId = null,
                            availableCoupons = null,
                            lockRemainingSeconds = 0,
                            message = if (released > 0) "已解绑 $released 个临时锁座" else "没有可解绑的临时锁座"
                        )
                    }
                    load()
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(unlocking = false, message = throwable.message ?: "解绑失败")
                    }
                }
        }
    }

    fun createOrder() {
        if (_state.value.selectedSeatIds.isEmpty()) {
            _state.update { it.copy(message = "请先选择座位") }
            return
        }
        if (_state.value.submitting) return
        viewModelScope.launch {
            _state.update { it.copy(submitting = true) }
            runCatching {
                orderRepository.createOrder(
                    scheduleId = scheduleId,
                    seatIds = _state.value.selectedSeatIds,
                    userCouponId = _state.value.selectedCouponId
                )
            }.onSuccess { order ->
                val orderNo = order.orderNo
                if (orderNo.isNullOrBlank()) {
                    _state.update { it.copy(submitting = false, message = "下单成功但未获取订单号") }
                } else {
                    _state.update { it.copy(submitting = false, createdOrderNo = orderNo) }
                }
            }.onFailure { throwable ->
                _state.update {
                    it.copy(submitting = false, message = throwable.message ?: "下单失败")
                }
                load()
            }
        }
    }

    fun consumeCreatedOrder() {
        _state.update { it.copy(createdOrderNo = null) }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    fun notify(text: String) {
        _state.update { it.copy(message = text) }
    }

    override fun onCleared() {
        super.onCleared()
        couponJob?.cancel()
        lockJob?.cancel()
    }
}
