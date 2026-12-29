package com.movie.ticket.ui.order

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movie.ticket.data.model.ChangeOption
import com.movie.ticket.data.model.ChangeRecord
import com.movie.ticket.data.remote.queryMap
import com.movie.ticket.data.repository.OrderRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChangeState(
    val loading: Boolean = true,
    val error: String? = null,
    val options: List<ChangeOption> = emptyList(),
    val selectedId: Long? = null,
    val applying: Boolean = false,
    val applied: Boolean = false,
    val message: String? = null
)

class ChangeViewModel(
    private val repository: OrderRepository,
    private val orderNo: String
) : ViewModel() {

    private val _state = MutableStateFlow(ChangeState())
    val state: StateFlow<ChangeState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching { repository.changeOptions(orderNo) }
                .onSuccess { options ->
                    _state.update { it.copy(loading = false, options = options) }
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(loading = false, error = throwable.message ?: "可改签场次加载失败")
                    }
                }
        }
    }

    fun select(id: Long) {
        _state.update { it.copy(selectedId = id) }
    }

    fun apply() {
        val scheduleId = _state.value.selectedId
        if (scheduleId == null) {
            _state.update { it.copy(message = "请选择改签后的场次") }
            return
        }
        if (_state.value.applying) return
        viewModelScope.launch {
            _state.update { it.copy(applying = true) }
            runCatching { repository.applyChange(orderNo, scheduleId) }
                .onSuccess {
                    _state.update { it.copy(applying = false, applied = true) }
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(applying = false, message = throwable.message ?: "改签失败")
                    }
                }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    fun consumeApplied() {
        _state.update { it.copy(applied = false) }
    }
}

data class MyChangesState(
    val loading: Boolean = true,
    val error: String? = null,
    val records: List<ChangeRecord> = emptyList(),
    val total: Long = 0,
    val pageNum: Long = 1,
    val message: String? = null
)

class MyChangesViewModel(private val repository: OrderRepository) : ViewModel() {

    private val _state = MutableStateFlow(MyChangesState())
    val state: StateFlow<MyChangesState> = _state.asStateFlow()

    init {
        load(true)
    }

    fun load(reset: Boolean) {
        val page = if (reset) 1 else _state.value.pageNum + 1
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching {
                repository.myChanges(queryMap("pageNum" to page, "pageSize" to 10))
            }.onSuccess { result ->
                _state.update {
                    it.copy(
                        loading = false,
                        pageNum = page,
                        total = result.total,
                        records = if (reset) result.items() else it.records + result.items()
                    )
                }
            }.onFailure { throwable ->
                _state.update {
                    it.copy(loading = false, error = throwable.message ?: "改签记录加载失败")
                }
            }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }
}
