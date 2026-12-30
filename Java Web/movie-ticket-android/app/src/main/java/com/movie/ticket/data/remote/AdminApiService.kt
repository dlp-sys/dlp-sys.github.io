package com.movie.ticket.data.remote

import com.movie.ticket.data.model.AdminMovie
import com.movie.ticket.data.model.AdminSchedule
import com.movie.ticket.data.model.AdminStatistics
import com.movie.ticket.data.model.AdminTicket
import com.movie.ticket.data.model.ApiResponse
import com.movie.ticket.data.model.Order
import com.movie.ticket.data.model.PageResult
import com.movie.ticket.data.model.RefundAuditRequest
import com.movie.ticket.data.model.RefundRecord
import com.movie.ticket.data.model.TicketStats
import com.movie.ticket.data.model.TicketVerifyRequest
import com.movie.ticket.data.model.TicketVerifyResult
import com.movie.ticket.data.model.UserInfo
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
 * 管理端接口：与 movie-ticket-backend 的 /api/admin Controller 一一对应。
 * 后端 JwtInterceptor 会校验 ADMIN 角色，非管理员返回 403。
 */
interface AdminApiService {

    // ---------- 电子票核验 ----------
    @GET("api/admin/tickets/stats")
    suspend fun ticketStats(): ApiResponse<TicketStats>

    @GET("api/admin/tickets")
    suspend fun tickets(@QueryMap params: Map<String, String>): ApiResponse<PageResult<AdminTicket>>

    @POST("api/admin/tickets/verify")
    suspend fun verifyTicket(@Body body: TicketVerifyRequest): ApiResponse<TicketVerifyResult>

    @PATCH("api/admin/tickets/{id}/verify")
    suspend fun verifyTicketById(@Path("id") id: Long): ApiResponse<TicketVerifyResult>

    @POST("api/admin/tickets/expire")
    suspend fun expireTickets(): ApiResponse<Map<String, Any>>

    // ---------- 统计 ----------
    @GET("api/admin/statistics")
    suspend fun statistics(@QueryMap params: Map<String, String>): ApiResponse<AdminStatistics>

    // ---------- 订单管理 ----------
    @GET("api/admin/orders")
    suspend fun orders(@QueryMap params: Map<String, String>): ApiResponse<PageResult<Order>>

    @GET("api/admin/orders/expired/preview")
    suspend fun previewExpiredOrders(): ApiResponse<Map<String, Any>>

    @DELETE("api/admin/orders/expired")
    suspend fun cleanupExpiredOrders(): ApiResponse<Map<String, Any>>

    // ---------- 影片管理 ----------
    @GET("api/admin/movies")
    suspend fun movies(@QueryMap params: Map<String, String>): ApiResponse<PageResult<AdminMovie>>

    @PATCH("api/admin/movies/{id}/status")
    suspend fun updateMovieStatus(
        @Path("id") id: Long,
        @Query("status") status: Int
    ): ApiResponse<AdminMovie>

    @PATCH("api/admin/movies/{id}/hot")
    suspend fun updateMovieHot(
        @Path("id") id: Long,
        @Query("hot") hot: Int
    ): ApiResponse<AdminMovie>

    // ---------- 退票审核 ----------
    @GET("api/admin/refunds")
    suspend fun refunds(@QueryMap params: Map<String, String>): ApiResponse<PageResult<RefundRecord>>

    @PUT("api/admin/refunds/{id}/audit")
    suspend fun auditRefund(
        @Path("id") id: Long,
        @Body body: RefundAuditRequest
    ): ApiResponse<RefundRecord>

    // ---------- 排片查询 ----------
    @GET("api/admin/schedules")
    suspend fun schedules(@QueryMap params: Map<String, String>): ApiResponse<PageResult<AdminSchedule>>

    // ---------- 用户管理 ----------
    @GET("api/admin/users")
    suspend fun users(@QueryMap params: Map<String, String>): ApiResponse<PageResult<UserInfo>>

    @PUT("api/admin/users/{id}/status")
    suspend fun updateUserStatus(
        @Path("id") id: Long,
        @Query("status") status: Int
    ): ApiResponse<Any>
}
