package com.movie.ticket.data.model

/**
 * 后端统一返回：{ code, message, data }
 */
data class ApiResponse<T>(
    val code: Int = 0,
    val message: String? = null,
    val data: T? = null
)

/**
 * 后端统一分页：{ records, total, pageNum, pageSize }
 */
data class PageResult<T>(
    val records: List<T>? = null,
    val total: Long = 0,
    val pageNum: Long = 1,
    val pageSize: Long = 10
) {
    fun items(): List<T> = records.orEmpty()
}

data class UserInfo(
    val id: Long = 0,
    val username: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val nickname: String? = null,
    val avatar: String? = null,
    val gender: Int? = null,
    val status: Int? = null,
    val roles: List<String>? = null,
    /** 管理员所属影院 ID；null 表示全域管理员 */
    val cinemaId: Long? = null,
    val createTime: String? = null
) {
    val displayName: String get() = nickname?.takeIf { it.isNotBlank() } ?: username.orEmpty()
    val isAdmin: Boolean get() = roles?.contains("ADMIN") == true

    /** 影院管理员：只能查看本影院数据 */
    val isCinemaAdmin: Boolean get() = isAdmin && cinemaId != null
}

data class LoginResult(
    val token: String? = null,
    val tokenType: String? = null,
    val expiresIn: Long = 0,
    val user: UserInfo? = null
)

data class MyMember(
    val levelId: Long? = null,
    val levelCode: String? = null,
    val levelName: String? = null,
    val discountRate: Double? = null,
    val benefits: String? = null,
    val growthValue: Long? = null,
    val balance: Int? = null,
    val totalEarned: Int? = null,
    val totalUsed: Int? = null,
    val recentRecords: List<PointRecord>? = null
)

data class PointRecord(
    val id: Long = 0,
    val userId: Long? = null,
    val changeType: Int? = null,
    val changeValue: Int? = null,
    val balanceAfter: Int? = null,
    val bizType: String? = null,
    val bizNo: String? = null,
    val expireTime: String? = null,
    val remark: String? = null,
    val createTime: String? = null
)

// ---------------- 请求体 ----------------

data class LoginRequest(
    val username: String,
    val password: String
)

data class RegisterRequest(
    val username: String,
    val password: String,
    val phone: String,
    val email: String? = null,
    val nickname: String? = null
)

data class UpdateProfileRequest(
    val nickname: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val avatar: String? = null,
    val gender: Int? = null
)

data class ChangePasswordRequest(
    val oldPassword: String,
    val newPassword: String
)

data class SeatLockRequest(
    val seatIds: List<Long>
)

data class CreateOrderRequest(
    val scheduleId: Long,
    val seatIds: List<Long>,
    val remark: String? = null,
    val userCouponId: Long? = null
)

data class MockPayRequest(
    val orderNo: String,
    val simulateFail: Boolean = false
)

data class AlipayPayRequest(
    val orderNo: String
)

data class RefundApplyRequest(
    val orderNo: String,
    val reason: String? = null
)

data class ChangeApplyRequest(
    val orderNo: String,
    val newScheduleId: Long,
    val newSeatIds: List<Long>? = null
)

data class ReviewPublishRequest(
    val movieId: Long,
    val rating: Int,
    val content: String,
    val orderId: Long? = null
)
