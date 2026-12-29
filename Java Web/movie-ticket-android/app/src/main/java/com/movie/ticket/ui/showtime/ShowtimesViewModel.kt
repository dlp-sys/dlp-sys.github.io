package com.movie.ticket.ui.showtime

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movie.ticket.data.model.Cinema
import com.movie.ticket.data.model.Movie
import com.movie.ticket.data.model.Schedule
import com.movie.ticket.data.remote.queryMap
import com.movie.ticket.data.repository.CatalogRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ShowtimesState(
    val loading: Boolean = true,
    val error: String? = null,
    val cinemas: List<Cinema> = emptyList(),
    val movies: List<Movie> = emptyList(),
    val schedules: List<Schedule> = emptyList(),
    val movieId: Long? = null,
    val cinemaId: Long? = null,
    val date: String? = null,
    val timeRange: String = "all",
    val priceSort: String = "default",
    val message: String? = null
)

class ShowtimesViewModel(
    private val repository: CatalogRepository,
    initialMovieId: Long?,
    initialCinemaId: Long?
) : ViewModel() {

    private val _state = MutableStateFlow(
        ShowtimesState(
            movieId = initialMovieId?.takeIf { it > 0 },
            cinemaId = initialCinemaId?.takeIf { it > 0 }
        )
    )
    val state: StateFlow<ShowtimesState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            val cinemas = runCatching { repository.cinemas() }.getOrDefault(_state.value.cinemas)
            val movies = runCatching {
                repository.movies(queryMap("pageNum" to 1, "pageSize" to 100)).items()
            }.getOrDefault(_state.value.movies)
            _state.update { it.copy(cinemas = cinemas, movies = movies) }
            loadSchedules()
        }
    }

    fun loadSchedules() {
        viewModelScope.launch {
            val current = _state.value
            runCatching {
                repository.schedules(
                    queryMap(
                        "movieId" to current.movieId,
                        "cinemaId" to current.cinemaId,
                        "date" to current.date,
                        "status" to 1
                    )
                )
            }.onSuccess { list ->
                _state.update { it.copy(loading = false, schedules = list, error = null) }
            }.onFailure { throwable ->
                _state.update {
                    it.copy(
                        loading = false,
                        schedules = emptyList(),
                        error = throwable.message ?: "场次加载失败"
                    )
                }
            }
        }
    }

    fun selectDate(date: String?) {
        _state.update { it.copy(date = date) }
        loadSchedules()
    }

    fun selectMovie(id: Long?) {
        _state.update { it.copy(movieId = id) }
        loadSchedules()
    }

    fun selectCinema(id: Long?) {
        _state.update { it.copy(cinemaId = id) }
        loadSchedules()
    }

    fun setTimeRange(range: String) {
        _state.update { it.copy(timeRange = range) }
    }

    fun setPriceSort(sort: String) {
        _state.update { it.copy(priceSort = sort) }
    }

    fun reset() {
        _state.update {
            it.copy(
                movieId = null,
                cinemaId = null,
                date = null,
                timeRange = "all",
                priceSort = "default"
            )
        }
        loadSchedules()
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }
}
