package com.movie.ticket.data.repository

import com.movie.ticket.data.model.AdminMovie
import com.movie.ticket.data.model.AdminSchedule
import com.movie.ticket.data.model.AdminStatistics
import com.movie.ticket.data.model.AdminTicket
import com.movie.ticket.data.model.Order
import com.movie.ticket.data.model.PageResult
import com.movie.ticket.data.model.RefundAuditRequest
import com.movie.ticket.data.model.RefundRecord
import com.movie.ticket.data.model.TicketStats
import com.movie.ticket.data.model.TicketVerifyRequest
import com.movie.ticket.data.model.TicketVerifyResult
import com.movie.ticket.data.model.UserInfo
import com.movie.ticket.data.remote.ApiClient

/**
 * 管理端仓库：验票核销、统计概览与各模块管理操作。
 */
class AdminRepository(private val client: ApiClient) {

    // ---------- 电子票核验 ----------
    suspend fun ticketStats(): TicketStats = client.execute { client.adminApi.ticketStats() }

    suspend fun tickets(params: Map<String, String>): PageResult<AdminTicket> =
        client.execute { client.adminApi.tickets(params) }

    suspend fun verifyTicket(code: String): TicketVerifyResult =
        client.execute { client.adminApi.verifyTicket(TicketVerifyRequest(code.trim())) }

    suspend fun verifyTicketById(id: Long): TicketVerifyResult =
        client.execute { client.adminApi.verifyTicketById(id) }

    suspend fun expireTickets(): Map<String, Any> =
        client.execute { client.adminApi.expireTickets() }

    // ---------- 统计 ----------
    suspend fun statistics(startDate: String? = null, endDate: String? = null): AdminStatistics =
        client.execute {
            client.adminApi.statistics(
                mapOfNotNull(
                    "startDate" to startDate,
                    "endDate" to endDate
                )
            )
        }

    // ---------- 订单管理 ----------
    suspend fun orders(params: Map<String, String>): PageResult<Order> =
        client.execute { client.adminApi.orders(params) }

    suspend fun previewExpiredOrders(): Map<String, Any> =
        client.execute { client.adminApi.previewExpiredOrders() }

    suspend fun cleanupExpiredOrders(): Map<String, Any> =
        client.execute { client.adminApi.cleanupExpiredOrders() }

    // ---------- 影片管理 ----------
    suspend fun movies(params: Map<String, String>): PageResult<AdminMovie> =
        client.execute { client.adminApi.movies(params) }

    suspend fun updateMovieStatus(id: Long, status: Int): AdminMovie =
        client.execute { client.adminApi.updateMovieStatus(id, status) }

    suspend fun updateMovieHot(id: Long, hot: Int): AdminMovie =
        client.execute { client.adminApi.updateMovieHot(id, hot) }

    // ---------- 退票审核 ----------
    suspend fun refunds(params: Map<String, String>): PageResult<RefundRecord> =
        client.execute { client.adminApi.refunds(params) }

    suspend fun auditRefund(id: Long, approve: Boolean): RefundRecord =
        client.execute { client.adminApi.auditRefund(id, RefundAuditRequest(approve)) }

    // ---------- 排片查询 ----------
    suspend fun schedules(params: Map<String, String>): PageResult<AdminSchedule> =
        client.execute { client.adminApi.schedules(params) }

    // ---------- 用户管理 ----------
    suspend fun users(params: Map<String, String>): PageResult<UserInfo> =
        client.execute { client.adminApi.users(params) }

    suspend fun updateUserStatus(id: Long, status: Int) {
        client.execute { client.adminApi.updateUserStatus(id, status) }
    }

    private fun mapOfNotNull(vararg pairs: Pair<String, String?>): Map<String, String> {
        val map = LinkedHashMap<String, String>()
        pairs.forEach { (key, value) -> if (!value.isNullOrBlank()) map[key] = value }
        return map
    }
}
