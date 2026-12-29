package com.movie.ticket.ui.order

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movie.ticket.data.model.AlipayPay
import com.movie.ticket.data.model.Order
import com.movie.ticket.data.remote.asBool
import com.movie.ticket.data.repository.OrderRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OrderDetailState(
    val loading: Boolean = true,
    val error: String? = null,
    val order: Order? = null,
    val paying: Boolean = false,
    val cancelling: Boolean = false,
    val refunding: Boolean = false,
    val deleting: Boolean = false,
    val alipayLoading: Boolean = false,
    val querying: Boolean = false,
    val payInfo: AlipayPay? = null,
    val payDialogVisible: Boolean = false,
    val payStatusText: String? = null,
    val externalUrl: String? = null,
    val deleted: Boolean = false,
    val message: String? = null
)

class OrderDetailViewModel(
    private val repository: OrderRepository,
    private val orderNo: String
) : ViewModel() {

    private val _state = MutableStateFlow(OrderDetailState())
    val state: StateFlow<OrderDetailState> = _state.asStateFlow()

    private var pollJob: Job? = null

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching { repository.orderDetail(orderNo) }
                .onSuccess { order ->
                    _state.update { it.copy(loading = false, order = order) }
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(loading = false, error = throwable.message ?: "订单加载失败")
                    }
                }
        }
    }

    fun mockPay() {
        if (_state.value.paying) return
        viewModelScope.launch {
            _state.update { it.copy(paying = true) }
            runCatching { repository.mockPay(orderNo) }
                .onSuccess {
                    _state.update { it.copy(paying = false, message = "支付成功，电子票已生成") }
                    load()
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(paying = false, message = throwable.message ?: "支付失败")
                    }
                    load()
                }
        }
    }

    fun createAlipayPay() {
        if (_state.value.alipayLoading) return
        viewModelScope.launch {
            _state.update { it.copy(alipayLoading = true) }
            runCatching { repository.createAlipayPay(orderNo) }
                .onSuccess { info ->
                    _state.update { it.copy(alipayLoading = false) }
                    when {
                        info.mode == "ALREADY_PAID" -> {
                            _state.update {
                                it.copy(message = info.tips ?: "订单已完成支付")
                            }
                            load()
                        }
                        !info.qrCode.isNullOrBlank() -> {
                            _state.update {
                                it.copy(
                                    payInfo = info,
                                    payDialogVisible = true,
                                    payStatusText = "等待扫码支付"
                                )
                            }
                            startPolling()
                        }
                        !info.payUrl.isNullOrBlank() -> {
                            _state.update { it.copy(externalUrl = info.payUrl) }
                        }
                        else -> {
                            _state.update {
                                it.copy(message = info.tips ?: "未能生成支付二维码，请稍后重试")
                            }
                        }
                    }
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(alipayLoading = false, message = throwable.message ?: "发起支付失败")
                    }
                }
        }
    }

    private fun startPolling() {
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            repeat(60) {
                delay(5000)
                if (!_state.value.payDialogVisible) return@launch
                val paid = queryOnce(showMessage = false)
                if (paid) return@launch
            }
        }
    }

    private suspend fun queryOnce(showMessage: Boolean): Boolean {
        val map = runCatching { repository.queryAlipayPay(orderNo) }.getOrElse { throwable ->
            if (showMessage) {
                _state.update { it.copy(message = throwable.message ?: "支付状态查询失败") }
            }
            return false
        }
        val statusText = map["statusText"]?.toString()
        val tradeStatus = map["tradeStatus"]?.toString().orEmpty()
        val paid = map.asBool("compensated") ||
            tradeStatus == "TRADE_SUCCESS" ||
            tradeStatus == "TRADE_FINISHED"
        _state.update { it.copy(payStatusText = statusText ?: "暂无交易状态") }
        if (paid) {
            pollJob?.cancel()
            _state.update {
                it.copy(
                    payDialogVisible = false,
                    payInfo = null,
                    message = "支付结果已同步，电子票已生成"
                )
            }
            load()
            return true
        }
        if (showMessage) {
            _state.update { it.copy(message = "支付状态：${statusText ?: "暂无交易状态"}") }
        }
        return false
    }

    fun queryPay() {
        if (_state.value.querying) return
        viewModelScope.launch {
            _state.update { it.copy(querying = true) }
            queryOnce(showMessage = true)
            _state.update { it.copy(querying = false) }
        }
    }

    fun mockCashierPay() {
        if (_state.value.paying) return
        viewModelScope.launch {
            _state.update { it.copy(paying = true) }
            runCatching { repository.mockCashierPay(orderNo) }
                .onSuccess {
                    pollJob?.cancel()
                    _state.update {
                        it.copy(
                            paying = false,
                            payDialogVisible = false,
                            payInfo = null,
                            message = "支付成功，电子票已生成"
                        )
                    }
                    load()
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(paying = false, message = throwable.message ?: "模拟付款失败")
                    }
                }
        }
    }

    fun closePayDialog() {
        pollJob?.cancel()
        _state.update { it.copy(payDialogVisible = false) }
    }

    fun cancelOrder() {
        if (_state.value.cancelling) return
        viewModelScope.launch {
            _state.update { it.copy(cancelling = true) }
            runCatching { repository.cancelOrder(orderNo) }
                .onSuccess {
                    _state.update { it.copy(cancelling = false, message = "订单已取消") }
                    load()
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(cancelling = false, message = throwable.message ?: "取消失败")
                    }
                }
        }
    }

    fun applyRefund(reason: String) {
        if (_state.value.refunding) return
        viewModelScope.launch {
            _state.update { it.copy(refunding = true) }
            runCatching { repository.applyRefund(orderNo, reason) }
                .onSuccess {
                    _state.update {
                        it.copy(refunding = false, message = "退票申请已提交，等待管理员审核")
                    }
                    load()
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(refunding = false, message = throwable.message ?: "退票申请失败")
                    }
                }
        }
    }

    fun deleteOrder() {
        if (_state.value.deleting) return
        viewModelScope.launch {
            _state.update { it.copy(deleting = true) }
            runCatching { repository.deleteOrder(orderNo) }
                .onSuccess {
                    _state.update { it.copy(deleting = false, deleted = true) }
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(deleting = false, message = throwable.message ?: "删除失败")
                    }
                }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    fun consumeExternalUrl() {
        _state.update { it.copy(externalUrl = null) }
    }

    fun consumeDeleted() {
        _state.update { it.copy(deleted = false) }
    }

    override fun onCleared() {
        super.onCleared()
        pollJob?.cancel()
    }
}
