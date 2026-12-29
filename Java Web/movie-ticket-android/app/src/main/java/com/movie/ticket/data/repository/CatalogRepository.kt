package com.movie.ticket.data.repository

import com.movie.ticket.data.model.Cinema
import com.movie.ticket.data.model.FavoriteItem
import com.movie.ticket.data.model.Movie
import com.movie.ticket.data.model.PageResult
import com.movie.ticket.data.model.Review
import com.movie.ticket.data.model.ReviewPublishRequest
import com.movie.ticket.data.model.Schedule
import com.movie.ticket.data.model.Seat
import com.movie.ticket.data.model.SeatMap
import com.movie.ticket.data.remote.ApiClient
import com.movie.ticket.data.remote.asBool
import com.movie.ticket.data.remote.asInt

class CatalogRepository(private val client: ApiClient) {

    suspend fun movies(params: Map<String, String>): PageResult<Movie> =
        client.execute { client.api.movies(params) }

    suspend fun movieDetail(id: Long): Movie = client.execute { client.api.movieDetail(id) }

    suspend fun cinemas(): List<Cinema> = client.execute { client.api.cinemas() }

    suspend fun schedules(params: Map<String, String>): List<Schedule> =
        client.execute { client.api.schedules(params) }

    suspend fun seatMap(scheduleId: Long): SeatMap =
        client.execute { client.api.seatMap(scheduleId) }

    suspend fun lockSeats(scheduleId: Long, seatIds: List<Long>) {
        client.execute {
            client.api.lockSeats(scheduleId, com.movie.ticket.data.model.SeatLockRequest(seatIds))
        }
    }

    suspend fun unlockMySeats(scheduleId: Long): Int {
        val map = client.execute { client.api.unlockMySeats(scheduleId) }
        return map.asInt("released") ?: 0
    }

    suspend fun seatsOf(scheduleId: Long): List<Seat> = seatMap(scheduleId).seats.orEmpty()

    // ---------- 评价 ----------
    suspend fun reviews(params: Map<String, String>): PageResult<Review> =
        client.execute { client.api.reviews(params) }

    suspend fun publishReview(movieId: Long, rating: Int, content: String): Review =
        client.execute { client.api.publishReview(ReviewPublishRequest(movieId, rating, content)) }

    suspend fun likeReview(reviewId: Long): Pair<Boolean, Long> {
        val map = client.execute { client.api.likeReview(reviewId, 1) }
        val active = map.asBool("active")
        val count = (map["likeCount"] as? Number)?.toLong() ?: 0L
        return active to count
    }

    // ---------- 收藏 / 想看 ----------
    suspend fun favorites(params: Map<String, String>): PageResult<FavoriteItem> =
        client.execute { client.api.favorites(params) }

    suspend fun wishes(params: Map<String, String>): PageResult<FavoriteItem> =
        client.execute { client.api.wishes(params) }

    suspend fun favoriteStatus(movieId: Long): Pair<Boolean, Boolean> {
        val map = client.execute { client.api.favoriteStatus(movieId) }
        return (map["favorited"] == true) to (map["wished"] == true)
    }

    suspend fun addFavorite(movieId: Long) {
        client.execute { client.api.addFavorite(movieId) }
    }

    suspend fun removeFavorite(movieId: Long) {
        client.execute { client.api.removeFavorite(movieId) }
    }

    suspend fun addWish(movieId: Long) {
        client.execute { client.api.addWish(movieId) }
    }

    suspend fun removeWish(movieId: Long) {
        client.execute { client.api.removeWish(movieId) }
    }
}
