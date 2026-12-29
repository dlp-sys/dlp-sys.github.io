package com.movie.ticket.ui.favorite

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movie.ticket.data.model.FavoriteItem
import com.movie.ticket.data.remote.queryMap
import com.movie.ticket.data.repository.CatalogRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FavoritesState(
    val tab: Int = 0,
    val list: List<FavoriteItem> = emptyList(),
    val total: Long = 0,
    val pageNum: Long = 1,
    val pageSize: Int = 12,
    val loading: Boolean = true,
    val removingId: Long? = null,
    val message: String? = null
)

class FavoritesViewModel(private val repository: CatalogRepository) : ViewModel() {

    private val _state = MutableStateFlow(FavoritesState())
    val state: StateFlow<FavoritesState> = _state.asStateFlow()

    init {
        load(reset = true)
    }

    fun load(reset: Boolean) {
        val page = if (reset) 1 else _state.value.pageNum + 1
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            val params = queryMap(
                "pageNum" to page,
                "pageSize" to _state.value.pageSize
            )
            runCatching {
                if (_state.value.tab == 0) {
                    repository.favorites(params)
                } else {
                    repository.wishes(params)
                }
            }.onSuccess { result ->
                _state.update {
                    it.copy(
                        loading = false,
                        pageNum = page,
                        total = result.total,
                        list = if (reset) result.items() else it.list + result.items()
                    )
                }
            }.onFailure { throwable ->
                _state.update {
                    it.copy(
                        loading = false,
                        list = if (reset) emptyList() else it.list,
                        message = throwable.message ?: "加载失败"
                    )
                }
            }
        }
    }

    fun setTab(tab: Int) {
        if (_state.value.tab == tab) return
        _state.update { it.copy(tab = tab, list = emptyList(), pageNum = 1) }
        load(reset = true)
    }

    fun remove(item: FavoriteItem) {
        if (_state.value.removingId != null) return
        viewModelScope.launch {
            _state.update { it.copy(removingId = item.movieId) }
            runCatching {
                if (_state.value.tab == 0) {
                    repository.removeFavorite(item.movieId)
                } else {
                    repository.removeWish(item.movieId)
                }
            }.onSuccess {
                _state.update {
                    it.copy(
                        removingId = null,
                        list = it.list.filterNot { row -> row.movieId == item.movieId },
                        total = (it.total - 1).coerceAtLeast(0),
                        message = if (it.tab == 0) "已取消收藏" else "已取消想看"
                    )
                }
            }.onFailure { throwable ->
                _state.update {
                    it.copy(removingId = null, message = throwable.message ?: "操作失败")
                }
            }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }
}
