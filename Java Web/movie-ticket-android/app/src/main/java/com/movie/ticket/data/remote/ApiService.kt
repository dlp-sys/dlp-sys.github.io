package com.movie.ticket.data.remote

import com.movie.ticket.data.model.AlipayPay
import com.movie.ticket.data.model.AlipayPayRequest
import com.movie.ticket.data.model.ApiResponse
import com.movie.ticket.data.model.AvailableCoupons
import com.movie.ticket.data.model.ChangeApplyRequest
import com.movie.ticket.data.model.ChangeOption
import com.movie.ticket.data.model.ChangeRecord
import com.movie.ticket.data.model.Cinema
import com.movie.ticket.data.model.Coupon
import com.movie.ticket.data.model.CreateOrderRequest
import com.movie.ticket.data.model.FavoriteItem
import com.movie.ticket.data.model.LoginRequest
import com.movie.ticket.data.model.LoginResult
import com.movie.ticket.data.model.MockPayRequest
import com.movie.ticket.data.model.Movie
import com.movie.ticket.data.model.MyMember
import com.movie.ticket.data.model.Order
import com.movie.ticket.data.model.PageResult
import com.movie.ticket.data.model.PaymentRecord
import com.movie.ticket.data.model.RefundApplyRequest
import com.movie.ticket.data.model.RefundRecord
import com.movie.ticket.data.model.RegisterRequest
import com.movie.ticket.data.model.Review
import com.movie.ticket.data.model.ReviewPublishRequest
import com.movie.ticket.data.model.Schedule
import com.movie.ticket.data.model.SeatLockRequest
import com.movie.ticket.data.model.SeatMap
import com.movie.ticket.data.model.SysMessage
import com.movie.ticket.data.model.UpdateProfileRequest
import com.movie.ticket.data.model.UserCoupon
import com.movie.ticket.data.model.UserInfo
import com.movie.ticket.data.model.ChangePasswordRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap

/**
 * 用户端接口，与 movie-ticket-backend 的 Controller 一一对应。
 */
interface ApiService {

    // ---------- 认证 / 个人中心 ----------
    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): ApiResponse<LoginResult>

    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequest): ApiResponse<LoginResult>

    @POST("api/auth/logout")
    suspend fun logout(): ApiResponse<Any>

    @GET("api/user/profile")
    suspend fun getProfile(): ApiResponse<UserInfo>

    @PUT("api/user/profile")
    suspend fun updateProfile(@Body body: UpdateProfileRequest): ApiResponse<UserInfo>

    @PUT("api/user/password")
    suspend fun changePassword(@Body body: ChangePasswordRequest): ApiResponse<Any>

    @GET("api/member/me")
    suspend fun myMember(): ApiResponse<MyMember>

    // ---------- 电影 / 影院 / 场次 / 座位 ----------
    @GET("api/movies")
    suspend fun movies(@QueryMap params: Map<String, String>): ApiResponse<PageResult<Movie>>

    @GET("api/movies/{id}")
    suspend fun movieDetail(@Path("id") id: Long): ApiResponse<Movie>

    @GET("api/cinemas")
    suspend fun cinemas(): ApiResponse<List<Cinema>>

    @GET("api/schedules")
    suspend fun schedules(@QueryMap params: Map<String, String>): ApiResponse<List<Schedule>>

    @GET("api/schedules/{id}/seats")
    suspend fun seatMap(@Path("id") scheduleId: Long): ApiResponse<SeatMap>

    @POST("api/schedules/{id}/seats/lock")
    suspend fun lockSeats(
        @Path("id") scheduleId: Long,
        @Body body: SeatLockRequest
    ): ApiResponse<Any>

    @POST("api/schedules/{id}/seats/unlock")
    suspend fun unlockMySeats(@Path("id") scheduleId: Long): ApiResponse<Map<String, Any>>

    // ---------- 订单 / 支付 / 退票 ----------
    @POST("api/orders")
    suspend fun createOrder(@Body body: CreateOrderRequest): ApiResponse<Order>

    @GET("api/orders")
    suspend fun orders(@QueryMap params: Map<String, String>): ApiResponse<PageResult<Order>>

    @GET("api/orders/{orderNo}")
    suspend fun orderDetail(@Path("orderNo") orderNo: String): ApiResponse<Order>

    @POST("api/orders/{orderNo}/cancel")
    suspend fun cancelOrder(@Path("orderNo") orderNo: String): ApiResponse<Any>

    @DELETE("api/orders/{orderNo}")
    suspend fun deleteOrder(@Path("orderNo") orderNo: String): ApiResponse<Any>

    @POST("api/payments/mock")
    suspend fun mockPay(@Body body: MockPayRequest): ApiResponse<PaymentRecord>

    @POST("api/payments/alipay/create")
    suspend fun createAlipayPay(@Body body: AlipayPayRequest): ApiResponse<AlipayPay>

    @GET("api/payments/alipay/query/{orderNo}")
    suspend fun queryAlipayPay(@Path("orderNo") orderNo: String): ApiResponse<Map<String, Any>>

    @POST("api/payments/alipay/mock-cashier/pay")
    suspend fun mockCashierPay(@Body body: AlipayPayRequest): ApiResponse<PaymentRecord>

    @POST("api/refunds/apply")
    suspend fun applyRefund(@Body body: RefundApplyRequest): ApiResponse<RefundRecord>

    @GET("api/refunds")
    suspend fun refunds(@QueryMap params: Map<String, String>): ApiResponse<PageResult<RefundRecord>>

    // ---------- 改签 ----------
    @GET("api/changes/options")
    suspend fun changeOptions(@Query("orderNo") orderNo: String): ApiResponse<List<ChangeOption>>

    @GET("api/changes")
    suspend fun myChanges(@QueryMap params: Map<String, String>): ApiResponse<PageResult<ChangeRecord>>

    @POST("api/changes")
    suspend fun applyChange(@Body body: ChangeApplyRequest): ApiResponse<ChangeRecord>

    // ---------- 收藏 / 想看 ----------
    @GET("api/favorites")
    suspend fun favorites(@QueryMap params: Map<String, String>): ApiResponse<PageResult<FavoriteItem>>

    @GET("api/favorites/{movieId}/status")
    suspend fun favoriteStatus(@Path("movieId") movieId: Long): ApiResponse<Map<String, Boolean>>

    @POST("api/favorites/{movieId}")
    suspend fun addFavorite(@Path("movieId") movieId: Long): ApiResponse<Any>

    @DELETE("api/favorites/{movieId}")
    suspend fun removeFavorite(@Path("movieId") movieId: Long): ApiResponse<Any>

    @GET("api/wishes")
    suspend fun wishes(@QueryMap params: Map<String, String>): ApiResponse<PageResult<FavoriteItem>>

    @POST("api/wishes/{movieId}")
    suspend fun addWish(@Path("movieId") movieId: Long): ApiResponse<Any>

    @DELETE("api/wishes/{movieId}")
    suspend fun removeWish(@Path("movieId") movieId: Long): ApiResponse<Any>

    // ---------- 优惠券 ----------
    @GET("api/coupons")
    suspend fun couponCenter(@QueryMap params: Map<String, String>): ApiResponse<PageResult<Coupon>>

    @POST("api/coupons/{id}/claim")
    suspend fun claimCoupon(@Path("id") id: Long): ApiResponse<UserCoupon>

    @GET("api/coupons/my")
    suspend fun myCoupons(@Query("status") status: Int? = null): ApiResponse<List<UserCoupon>>

    @GET("api/coupons/available")
    suspend fun availableCoupons(
        @Query("scheduleId") scheduleId: Long,
        @Query("seatCount") seatCount: Int
    ): ApiResponse<AvailableCoupons>

    // ---------- 评价 ----------
    @GET("api/reviews")
    suspend fun reviews(@QueryMap params: Map<String, String>): ApiResponse<PageResult<Review>>

    @GET("api/reviews/mine")
    suspend fun myReviews(@QueryMap params: Map<String, String>): ApiResponse<PageResult<Review>>

    @POST("api/reviews")
    suspend fun publishReview(@Body body: ReviewPublishRequest): ApiResponse<Review>

    @POST("api/reviews/{id}/like")
    suspend fun likeReview(
        @Path("id") reviewId: Long,
        @Query("likeType") likeType: Int = 1
    ): ApiResponse<Map<String, Any>>

    // ---------- 消息 ----------
    @GET("api/messages")
    suspend fun messages(@QueryMap params: Map<String, String>): ApiResponse<PageResult<SysMessage>>

    @GET("api/messages/unread-count")
    suspend fun unreadCount(): ApiResponse<Map<String, Any>>

    @PATCH("api/messages/{id}/read")
    suspend fun markMessageRead(@Path("id") id: Long): ApiResponse<Any>

    @PATCH("api/messages/read-all")
    suspend fun markAllMessagesRead(): ApiResponse<Map<String, Any>>
}
