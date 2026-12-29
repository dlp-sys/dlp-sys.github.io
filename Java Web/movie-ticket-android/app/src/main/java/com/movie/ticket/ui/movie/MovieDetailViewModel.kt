package com.movie.ticket.ui.movie

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movie.ticket.data.local.SessionStore
import com.movie.ticket.data.model.Movie
import com.movie.ticket.data.model.Review
import com.movie.ticket.data.model.Schedule
import com.movie.ticket.data.remote.queryMap
import com.movie.ticket.data.repository.CatalogRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class MovieDetailState(
    val loading: Boolean = true,
    val error: String? = null,
    val movie: Movie? = null,
    val schedules: List<Schedule> = emptyList(),
    val reviews: List<Review> = emptyList(),
    val reviewTotal: Long = 0,
    val reviewPage: Long = 1,
    val reviewsLoading: Boolean = false,
    val favorited: Boolean = false,
    val wished: Boolean = false,
    val favoriteLoading: Boolean = false,
    val publishing: Boolean = false,
    val publishVersion: Int = 0,
    val message: String? = null
)

class MovieDetailViewModel(
    private val repository: CatalogRepository,
    private val session: SessionStore,
    private val movieId: Long
) : ViewModel() {

    private val _state = MutableStateFlow(MovieDetailState())
    val state: StateFlow<MovieDetailState> = _state.asStateFlow()

    init {
        load()
        if (session.isLoggedIn) loadFavoriteStatus()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            runCatching { repository.movieDetail(movieId) }
                .onSuccess { movie ->
                    _state.update { it.copy(loading = false, movie = movie) }
                    loadSchedules()
                    loadReviews(reset = true)
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(loading = false, error = throwable.message ?: "影片加载失败")
                    }
                }
        }
    }

    private fun loadSchedules() {
        viewModelScope.launch {
            runCatching {
                repository.schedules(
                    queryMap(
                        "movieId" to movieId,
                        "status" to 1
                    )
                )
            }.onSuccess { list ->
                _state.update { it.copy(schedules = list) }
            }
        }
    }

    fun loadReviews(reset: Boolean) {
        if (_state.value.reviewsLoading) return
        val nextPage = if (reset) 1 else _state.value.reviewPage + 1
        viewModelScope.launch {
            _state.update { it.copy(reviewsLoading = true) }
            runCatching {
                repository.reviews(
                    queryMap(
                        "movieId" to movieId,
                        "pageNum" to nextPage,
                        "pageSize" to 5
                    )
                )
            }.onSuccess { page ->
                _state.update { current ->
                    current.copy(
                        reviewsLoading = false,
                        reviewPage = nextPage,
                        reviewTotal = page.total,
                        reviews = if (reset) page.items() else current.reviews + page.items()
                    )
                }
            }.onFailure { throwable ->
                _state.update {
                    it.copy(reviewsLoading = false, message = throwable.message ?: "评价加载失败")
                }
            }
        }
    }

    private fun loadFavoriteStatus() {
        viewModelScope.launch {
            runCatching { repository.favoriteStatus(movieId) }
                .onSuccess { (favorited, wished) ->
                    _state.update { it.copy(favorited = favorited, wished = wished) }
                }
        }
    }

    fun toggleFavorite() {
        if (!session.isLoggedIn) {
            _state.update { it.copy(message = "请先登录后再收藏") }
            return
        }
        if (_state.value.favoriteLoading) return
        viewModelScope.launch {
            _state.update { it.copy(favoriteLoading = true) }
            val next = !_state.value.favorited
            runCatching {
                if (next) repository.addFavorite(movieId) else repository.removeFavorite(movieId)
            }.onSuccess {
                _state.update {
                    it.copy(
                        favoriteLoading = false,
                        favorited = next,
                        message = if (next) "已加入收藏" else "已取消收藏"
                    )
                }
            }.onFailure { throwable ->
                _state.update {
                    it.copy(favoriteLoading = false, message = throwable.message ?: "操作失败")
                }
            }
        }
    }

    fun toggleWish() {
        if (!session.isLoggedIn) {
            _state.update { it.copy(message = "请先登录后再标记想看") }
            return
        }
        if (_state.value.favoriteLoading) return
        viewModelScope.launch {
            _state.update { it.copy(favoriteLoading = true) }
            val next = !_state.value.wished
            runCatching {
                if (next) repository.addWish(movieId) else repository.removeWish(movieId)
            }.onSuccess {
                _state.update {
                    it.copy(
                        favoriteLoading = false,
                        wished = next,
                        message = if (next) "已标记想看" else "已取消想看"
                    )
                }
            }.onFailure { throwable ->
                _state.update {
                    it.copy(favoriteLoading = false, message = throwable.message ?: "操作失败")
                }
            }
        }
    }

    fun publishReview(rating: Int, content: String) {
        if (!session.isLoggedIn) {
            _state.update { it.copy(message = "请先登录后再发表评价") }
            return
        }
        if (content.trim().length < 5) {
            _state.update { it.copy(message = "评价内容至少需要 5 个字符") }
            return
        }
        if (_state.value.publishing) return
        viewModelScope.launch {
            _state.update { it.copy(publishing = true) }
            runCatching { repository.publishReview(movieId, rating, content.trim()) }
                .onSuccess {
                    _state.update {
                        it.copy(
                            publishing = false,
                            publishVersion = it.publishVersion + 1,
                            message = "评价已提交，审核通过后展示"
                        )
                    }
                }
                .onFailure { throwable ->
                    _state.update {
                        it.copy(publishing = false, message = throwable.message ?: "评价提交失败")
                    }
                }
        }
    }

    fun likeReview(reviewId: Long) {
        if (!session.isLoggedIn) {
            _state.update { it.copy(message = "请先登录后再点赞") }
            return
        }
        viewModelScope.launch {
            runCatching { repository.likeReview(reviewId) }
                .onSuccess { (active, count) ->
                    _state.update { current ->
                        current.copy(
                            reviews = current.reviews.map { review ->
                                if (review.id == reviewId) {
                                    review.copy(likedByMe = active, likeCount = count)
                                } else {
                                    review
                                }
                            }
                        )
                    }
                }
                .onFailure { throwable ->
                    _state.update { it.copy(message = throwable.message ?: "点赞失败") }
                }
        }
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }
}
