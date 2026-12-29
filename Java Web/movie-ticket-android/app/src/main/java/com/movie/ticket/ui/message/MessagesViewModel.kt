package com.movie.ticket.ui.message

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movie.ticket.data.model.SysMessage
import com.movie.ticket.data.remote.queryMap
import com.movie.ticket.data.repository.MessageRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MessagesState(
    val tab: Int = 0,
    val list: List<SysMessage> = emptyList(),
    val total: Long = 0,
    val pageNum: Long = 1,
    val loading: Boolean = true,
    val unreadCount: Int = 0,
    val message: String? = null
)

class MessagesViewModel(private val repository: MessageRepository) : ViewModel() {

    private val _state = MutableStateFlow(MessagesState())
    val state: StateFlow<MessagesState> = _state.asStateFlow()

    init {
        load(reset = true)
        refreshUnread()
    }

    fun load(reset: Boolean) {
        val page = if (reset) 1 else _state.value.pageNum + 1
        val tab = _state.value.tab
        val params = queryMap(
            "pageNum" to page,
            "pageSize" to 10,
            "isRead" to if (tab == -1) 0 else null,
            "msgType" to if (tab > 0) tab else null
        )
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            runCatching { repository.messages(params) }
                .onSuccess { result ->
                    _state.update {
                        it.copy(
                            loading = false,
                            pageNum = page,
                            total = result.total,
                            list = if (reset) result.items() else it.list + result.items()
                        )
                    }
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(
                            loading = false,
                            list = if (reset) emptyList() else it.list,
                            message = throwable.message ?: "消息加载失败"
                        )
                    }
                }
        }
    }

    fun setTab(tab: Int) {
        if (_state.value.tab == tab) return
        _state.update { it.copy(tab = tab, list = emptyList(), pageNum = 1) }
        load(reset = true)
        refreshUnread()
    }

    fun refreshUnread() {
        viewModelScope.launch {
            runCatching { repository.unreadCount() }.onSuccess { count ->
                _state.update { it.copy(unreadCount = count) }
            }
        }
    }

    fun markRead(message: SysMessage) {
        if (message.isRead == 1) return
        viewModelScope.launch {
            runCatching { repository.markRead(message.id) }
                .onSuccess {
                    _state.update { current ->
                        current.copy(
                            list = current.list.map { row ->
                                if (row.id == message.id) row.copy(isRead = 1) else row
                            },
                            unreadCount = (current.unreadCount - 1).coerceAtLeast(0)
                        )
                    }
                }
                .onFailure { throwable ->
                    _state.update { it.copy(message = throwable.message ?: "标记失败") }
                }
        }
    }

    fun markAllRead() {
        viewModelScope.launch {
            runCatching { repository.markAllRead() }
                .onSuccess {
                    _state.update {
                        it.copy(
                            unreadCount = 0,
                            message = "全部消息已标记为已读",
                            list = it.list.map { row -> row.copy(isRead = 1) }
                        )
                    }
                    load(reset = true)
                }
                .onFailure { throwable ->
                    _state.update { it.copy(message = throwable.message ?: "操作失败") }
                }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }
}
