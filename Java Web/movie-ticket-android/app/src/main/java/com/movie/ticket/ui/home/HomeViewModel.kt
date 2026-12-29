package com.movie.ticket.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movie.ticket.data.model.Cinema
import com.movie.ticket.data.model.Movie
import com.movie.ticket.data.repository.CatalogRepository
import com.movie.ticket.data.remote.queryMap
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeState(
    val loading: Boolean = true,
    val error: String? = null,
    val hot: List<Movie> = emptyList(),
    val upcoming: List<Movie> = emptyList(),
    val top: List<Movie> = emptyList(),
    val cinemas: List<Cinema> = emptyList(),
    val keyword: String = "",
    val categoryId: Long? = null,
    val results: List<Movie>? = null,
    val searching: Boolean = false,
    val message: String? = null
)

class HomeViewModel(private val repository: CatalogRepository) : ViewModel() {

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state.asStateFlow()

    private var searchJob: Job? = null

    val categories: List<Pair<Long, String>> = listOf(
        1L to "动作",
        2L to "喜剧",
        3L to "科幻",
        4L to "爱情",
        5L to "悬疑",
        6L to "动画",
        7L to "剧情"
    )

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val hot = runCatching {
                repository.movies(
                    queryMap("pageNum" to 1, "pageSize" to 8, "status" to 1, "sortBy" to "hot")
                ).items()
            }.getOrDefault(emptyList())
            val upcoming = runCatching {
                repository.movies(
                    queryMap(
                        "pageNum" to 1,
                        "pageSize" to 8,
                        "status" to 0,
                        "sortBy" to "releaseDate",
                        "ascending" to true
                    )
                ).items()
            }.getOrDefault(emptyList())
            val top = runCatching {
                repository.movies(
                    queryMap("pageNum" to 1, "pageSize" to 6, "minScore" to 8.5, "sortBy" to "score")
                ).items()
            }.getOrDefault(emptyList())
            val cinemas = runCatching { repository.cinemas() }.getOrDefault(emptyList())
            _state.update {
                it.copy(
                    loading = false,
                    hot = hot,
                    upcoming = upcoming,
                    top = top,
                    cinemas = cinemas,
                    error = if (hot.isEmpty() && cinemas.isEmpty()) "首页数据加载失败，请检查服务器地址" else null
                )
            }
        }
    }

    fun setKeyword(value: String) {
        _state.update {
            it.copy(
                keyword = value,
                results = if (value.isBlank() && it.categoryId == null) null else it.results
            )
        }
    }

    fun selectCategory(id: Long?) {
        _state.update { it.copy(categoryId = id) }
        searchNow()
    }

    fun searchNow() {
        val keyword = _state.value.keyword.trim()
        val categoryId = _state.value.categoryId
        searchJob?.cancel()
        if (keyword.isEmpty() && categoryId == null) {
            _state.update { it.copy(results = null, searching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            _state.update { it.copy(searching = true, error = null) }
            runCatching {
                repository.movies(
                    queryMap(
                        "pageNum" to 1,
                        "pageSize" to 50,
                        "name" to keyword.takeIf { it.isNotEmpty() },
                        "categoryId" to categoryId,
                        "sortBy" to "score"
                    )
                ).items()
            }.onSuccess { list ->
                _state.update { it.copy(searching = false, results = list) }
            }.onFailure { throwable ->
                _state.update {
                    it.copy(
                        searching = false,
                        message = throwable.message ?: "搜索失败",
                        results = emptyList()
                    )
                }
            }
        }
    }

    fun resetSearch() {
        _state.update { it.copy(keyword = "", categoryId = null, results = null) }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }
}
