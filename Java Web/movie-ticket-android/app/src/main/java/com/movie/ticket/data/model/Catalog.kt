package com.movie.ticket.data.model

data class Movie(
    val id: Long = 0,
    val name: String? = null,
    val originalName: String? = null,
    val categoryId: Long? = null,
    val director: String? = null,
    val actors: String? = null,
    val duration: Int? = null,
    val language: String? = null,
    val region: String? = null,
    val releaseDate: String? = null,
    val posterUrl: String? = null,
    val description: String? = null,
    val score: Double? = null,
    val status: Int? = null,
    val hot: Int? = null,
    val createTime: String? = null,
    val updateTime: String? = null
)

data class Cinema(
    val id: Long = 0,
    val name: String? = null,
    val address: String? = null,
    val phone: String? = null,
    val longitude: Double? = null,
    val latitude: Double? = null,
    val status: Int? = null
)

data class Schedule(
    val id: Long = 0,
    val movieId: Long? = null,
    val movieName: String? = null,
    val posterUrl: String? = null,
    val duration: Int? = null,
    val cinemaId: Long? = null,
    val cinemaName: String? = null,
    val hallId: Long? = null,
    val hallName: String? = null,
    val seatType: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val price: Double? = null,
    val status: Int? = null,
    val scheduleType: Int? = null,
    val languageVersion: String? = null,
    val refundable: Int? = null,
    val changeable: Int? = null,
    val saleStatus: Int? = null,
    val availableSeats: Int? = null,
    val totalSeats: Int? = null
)

data class SeatMap(
    val scheduleId: Long = 0,
    val hallId: Long? = null,
    val hallName: String? = null,
    val cinemaName: String? = null,
    val movieName: String? = null,
    val rowCount: Int? = null,
    val columnCount: Int? = null,
    val price: Double? = null,
    val seats: List<Seat>? = null,
    val sellable: Boolean? = null,
    val sellableLockReason: String? = null
)

data class Seat(
    val seatId: Long = 0,
    val seatCode: String? = null,
    val rowNo: Int? = null,
    val columnNo: Int? = null,
    val seatType: Int? = null,
    val status: Int? = null,
    val lockExpireTime: String? = null,
    val mine: Boolean? = null,
    val lockReason: String? = null
)

data class Review(
    val id: Long = 0,
    val movieId: Long? = null,
    val userId: Long? = null,
    val orderId: Long? = null,
    val rating: Int? = null,
    val content: String? = null,
    val status: Int? = null,
    val createTime: String? = null,
    val movieTitle: String? = null,
    val username: String? = null,
    val nickname: String? = null,
    val likeCount: Long? = null,
    val likedByMe: Boolean? = null
)

data class FavoriteItem(
    val movieId: Long = 0,
    val movieName: String? = null,
    val posterUrl: String? = null,
    val score: Double? = null,
    val status: Int? = null,
    val releaseDate: String? = null,
    val duration: Int? = null,
    val categoryId: Long? = null,
    val hot: Int? = null,
    val createTime: String? = null,
    val markTime: String? = null
) {
    fun toMovie(): Movie = Movie(
        id = movieId,
        name = movieName,
        posterUrl = posterUrl,
        score = score,
        status = status,
        releaseDate = releaseDate,
        duration = duration,
        categoryId = categoryId,
        hot = hot
    )
}

data class Coupon(
    val id: Long = 0,
    val name: String? = null,
    val couponType: Int? = null,
    val faceValue: Double? = null,
    val discountRate: Double? = null,
    val minAmount: Double? = null,
    val maxDiscount: Double? = null,
    val scopeType: Int? = null,
    val scopeIds: String? = null,
    val totalCount: Int? = null,
    val receivedCount: Int? = null,
    val perUserLimit: Int? = null,
    val validType: Int? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val validDays: Int? = null,
    val status: Int? = null,
    val description: String? = null,
    val claimedCount: Int? = null,
    val remainingCount: Int? = null,
    val canClaim: Boolean? = null,
    val claimHint: String? = null
)

data class UserCoupon(
    val id: Long = 0,
    val couponId: Long? = null,
    val couponNo: String? = null,
    val status: Int? = null,
    val orderNo: String? = null,
    val receiveTime: String? = null,
    val useTime: String? = null,
    val expireTime: String? = null,
    val name: String? = null,
    val couponType: Int? = null,
    val faceValue: Double? = null,
    val discountRate: Double? = null,
    val minAmount: Double? = null,
    val maxDiscount: Double? = null,
    val scopeType: Int? = null,
    val scopeIds: String? = null,
    val description: String? = null,
    val validType: Int? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val validDays: Int? = null,
    val available: Boolean? = null,
    val unavailableReason: String? = null,
    val discount: Double? = null,
    val payAmount: Double? = null
)

data class AvailableCoupons(
    val scheduleId: Long? = null,
    val seatCount: Int? = null,
    val originalAmount: Double? = null,
    val usable: List<UserCoupon>? = null,
    val unusable: List<UserCoupon>? = null
)
