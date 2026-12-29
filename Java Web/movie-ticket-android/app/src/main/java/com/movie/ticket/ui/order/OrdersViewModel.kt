package com.movie.ticket.ui.order

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movie.ticket.data.model.Order
import com.movie.ticket.data.remote.queryMap
import com.movie.ticket.data.repository.OrderRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OrdersState(
    val loading: Boolean = true,
    val error: String? = null,
    val orders: List<Order> = emptyList(),
    val total: Long = 0,
    val pageNum: Long = 1,
    val pageSize: Long = 10,
    val status: Int? = null,
    val busyOrderNo: String? = null,
    val message: String? = null
)

class OrdersViewModel(private val repository: OrderRepository) : ViewModel() {

    private val _state = MutableStateFlow(OrdersState())
    val state: StateFlow<OrdersState> = _state.asStateFlow()

    init {
        load()
    }

    fun load(reset: Boolean = true) {
        val page = if (reset) 1 else _state.value.pageNum + 1
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching {
                repository.orders(
                    queryMap(
                        "pageNum" to page,
                        "pageSize" to _state.value.pageSize,
                        "orderStatus" to _state.value.status
                    )
                )
            }.onSuccess { result ->
                _state.update {
                    it.copy(
                        loading = false,
                        pageNum = page,
                        total = result.total,
                        orders = if (reset) result.items() else it.orders + result.items()
                    )
                }
            }.onFailure { throwable ->
                _state.update {
                    it.copy(loading = false, error = throwable.message ?: "订单加载失败")
                }
            }
        }
    }

    fun setStatus(status: Int?) {
        if (_state.value.status == status) return
        _state.update { it.copy(status = status, orders = emptyList(), pageNum = 1) }
        load(reset = true)
    }

    fun cancelOrder(orderNo: String) {
        if (_state.value.busyOrderNo != null) return
        viewModelScope.launch {
            _state.update { it.copy(busyOrderNo = orderNo) }
            runCatching { repository.cancelOrder(orderNo) }
                .onSuccess {
                    _state.update { it.copy(busyOrderNo = null, message = "订单已取消，座位已释放") }
                    load(reset = true)
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(busyOrderNo = null, message = throwable.message ?: "取消失败")
                    }
                }
        }
    }

    fun deleteOrder(orderNo: String) {
        if (_state.value.busyOrderNo != null) return
        viewModelScope.launch {
            _state.update { it.copy(busyOrderNo = orderNo) }
            runCatching { repository.deleteOrder(orderNo) }
                .onSuccess {
                    _state.update { it.copy(busyOrderNo = null, message = "订单已删除") }
                    load(reset = true)
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(busyOrderNo = null, message = throwable.message ?: "删除失败")
                    }
                }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }
}
