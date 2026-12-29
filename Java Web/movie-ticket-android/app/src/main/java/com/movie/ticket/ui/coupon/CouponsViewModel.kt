package com.movie.ticket.ui.coupon

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movie.ticket.data.model.Coupon
import com.movie.ticket.data.model.UserCoupon
import com.movie.ticket.data.remote.queryMap
import com.movie.ticket.data.repository.PromoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CouponsState(
    val center: List<Coupon> = emptyList(),
    val centerTotal: Long = 0,
    val centerPage: Long = 1,
    val centerLoading: Boolean = false,
    val wallet: List<UserCoupon> = emptyList(),
    val walletStatus: Int? = null,
    val walletLoading: Boolean = false,
    val claimingId: Long? = null,
    val message: String? = null
)

class CouponsViewModel(private val repository: PromoRepository) : ViewModel() {

    private val _state = MutableStateFlow(CouponsState())
    val state: StateFlow<CouponsState> = _state.asStateFlow()

    init {
        loadCenter(reset = true)
        loadWallet(status = null)
    }

    fun loadCenter(reset: Boolean) {
        val page = if (reset) 1 else _state.value.centerPage + 1
        viewModelScope.launch {
            _state.update { it.copy(centerLoading = true) }
            runCatching { repository.couponCenter(queryMap("pageNum" to page, "pageSize" to 10)) }
                .onSuccess { result ->
                    _state.update {
                        it.copy(
                            centerLoading = false,
                            centerPage = page,
                            centerTotal = result.total,
                            center = if (reset) result.items() else it.center + result.items()
                        )
                    }
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(centerLoading = false, message = throwable.message ?: "优惠券加载失败")
                    }
                }
        }
    }

    fun loadWallet(status: Int?) {
        viewModelScope.launch {
            _state.update { it.copy(walletLoading = true, walletStatus = status) }
            runCatching { repository.myCoupons(status) }
                .onSuccess { list ->
                    _state.update { it.copy(walletLoading = false, wallet = list) }
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(
                            walletLoading = false,
                            wallet = emptyList(),
                            message = throwable.message ?: "券包加载失败"
                        )
                    }
                }
        }
    }

    fun claim(coupon: Coupon) {
        if (_state.value.claimingId != null) return
        viewModelScope.launch {
            _state.update { it.copy(claimingId = coupon.id) }
            runCatching { repository.claimCoupon(coupon.id) }
                .onSuccess {
                    _state.update {
                        it.copy(claimingId = null, message = "领取成功：${coupon.name ?: "优惠券"}")
                    }
                    loadCenter(reset = true)
                    loadWallet(_state.value.walletStatus)
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(claimingId = null, message = throwable.message ?: "领取失败")
                    }
                    loadCenter(reset = true)
                }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }
}
