package com.movie.ticket.data.model

/**
 * 管理端数据模型：与后端 /api/admin 接口返回的 VO 一一对应。
 */

/** 电子票（TicketVO）：核验管理视图 */
data class AdminTicket(
    val id: Long = 0,
    val ticketNo: String? = null,
    val orderId: Long? = null,
    val orderNo: String? = null,
    val orderItemId: Long? = null,
    val userId: Long? = null,
    val username: String? = null,
    val scheduleId: Long? = null,
    val seatId: Long? = null,
    val seatCode: String? = null,
    val qrCode: String? = null,
    /** 0-待出票 1-有效 2-已检票 3-已退票 4-已过期 */
    val ticketStatus: Int? = null,
    val checkTime: String? = null,
    val createTime: String? = null,
    val movieId: Long? = null,
    val movieName: String? = null,
    val cinemaId: Long? = null,
    val cinemaName: String? = null,
    val hallId: Long? = null,
    val hallName: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val scheduleStatus: Int? = null,
    val verifyDeadline: String? = null,
    val datePassed: Boolean? = null,
    val overdue: Boolean? = null,
    val verifiable: Boolean? = null,
    val verifyLockReason: String? = null
)

/** 核销结果（TicketVerifyVO） */
data class TicketVerifyResult(
    val ticketId: Long? = null,
    val ticketNo: String? = null,
    val orderNo: String? = null,
    val movieName: String? = null,
    val cinemaName: String? = null,
    val hallName: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val seatCode: String? = null,
    val username: String? = null,
    val checkTime: String? = null,
    val verifiedAt: String? = null,
    val verifyDeadline: String? = null
)

/** 核销请求（TicketVerifyDTO） */
data class TicketVerifyRequest(val code: String)

/** 退票审核请求（RefundAuditDTO） */
data class RefundAuditRequest(val approve: Boolean)

/** 管理端排片场次（AdminScheduleVO：场次字段 + 订单/座位统计） */
data class AdminSchedule(
    val id: Long = 0,
    val movieId: Long? = null,
    val movieName: String? = null,
    val posterUrl: String? = null,
    val duration: Int? = null,
    val cinemaId: Long? = null,
    val cinemaName: String? = null,
    val hallId: Long? = null,
    val hallName: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val price: Double? = null,
    /** 1-售票中 2-已开场 3-已结束 4-已取消 */
    val status: Int? = null,
    /** 1-售票中 2-停售 */
    val saleStatus: Int? = null,
    val scheduleType: Int? = null,
    val languageVersion: String? = null,
    val availableSeats: Int? = null,
    val totalSeats: Int? = null,
    val orderCount: Long = 0,
    val occupiedSeats: Int = 0,
    val soldSeats: Int = 0,
    val coreEditable: Boolean? = null,
    val coreLockReason: String? = null
)

/** 验票统计 */
data class TicketStats(
    val total: Int = 0,
    val pendingIssue: Int = 0,
    val valid: Int = 0,
    val checked: Int = 0,
    val refunded: Int = 0,
    val expired: Int = 0,
    val graceMinutes: Int = 0,
    val serverTime: String? = null,
    val today: String? = null
)

/** 多维统计 */
data class AdminStatistics(
    val overview: AdminOverview? = null,
    val dailyTrend: List<DailyTrendPoint>? = null,
    val topMovies: List<TopMovie>? = null
)

data class AdminOverview(
    val paidOrders: Long = 0,
    val boxOffice: Double = 0.0,
    val refundCount: Long = 0,
    val refundAmount: Double = 0.0,
    val newUsers: Long = 0,
    val validTickets: Long = 0,
    val scheduleCount: Long = 0,
    val soldSeats: Long = 0,
    val totalCapacity: Long = 0,
    val movieCount: Long = 0
)

data class DailyTrendPoint(
    val day: String? = null,
    val orders: Long = 0,
    val amount: Double = 0.0
)

data class TopMovie(
    val movieId: Long? = null,
    val movieTitle: String? = null,
    val score: Double? = null,
    val orders: Long = 0,
    val amount: Double = 0.0,
    val tickets: Long = 0
)

/** 管理端电影列表（AdminMovieVO：电影字段 + 关联统计） */
data class AdminMovie(
    val id: Long = 0,
    val name: String? = null,
    val posterUrl: String? = null,
    val categoryId: Long? = null,
    val categoryName: String? = null,
    val duration: Int? = null,
    val releaseDate: String? = null,
    val score: Double? = null,
    /** 0-待上映 1-热映中 2-已下映 */
    val status: Int? = null,
    val hot: Int? = null,
    val scheduleCount: Long = 0,
    val favoriteCount: Long = 0,
    val wishCount: Long = 0,
    val reviewCount: Long = 0,
    val deletable: Boolean? = null,
    val deleteLockReason: String? = null,
    val futureScheduleCount: Long = 0,
    val expired: Boolean? = null,
    val expireReason: String? = null
)
