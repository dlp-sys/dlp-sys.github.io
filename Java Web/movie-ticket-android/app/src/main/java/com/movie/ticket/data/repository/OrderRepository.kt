package com.movie.ticket.data.repository

import com.movie.ticket.data.model.AlipayPay
import com.movie.ticket.data.model.AlipayPayRequest
import com.movie.ticket.data.model.ChangeApplyRequest
import com.movie.ticket.data.model.ChangeOption
import com.movie.ticket.data.model.ChangeRecord
import com.movie.ticket.data.model.CreateOrderRequest
import com.movie.ticket.data.model.MockPayRequest
import com.movie.ticket.data.model.Order
import com.movie.ticket.data.model.PageResult
import com.movie.ticket.data.model.PaymentRecord
import com.movie.ticket.data.model.RefundApplyRequest
import com.movie.ticket.data.model.RefundRecord
import com.movie.ticket.data.remote.ApiClient

class OrderRepository(private val client: ApiClient) {

    suspend fun createOrder(
        scheduleId: Long,
        seatIds: List<Long>,
        userCouponId: Long? = null
    ): Order = client.execute {
        client.api.createOrder(
            CreateOrderRequest(
                scheduleId = scheduleId,
                seatIds = seatIds,
                userCouponId = userCouponId
            )
        )
    }

    suspend fun orders(params: Map<String, String>): PageResult<Order> =
        client.execute { client.api.orders(params) }

    suspend fun orderDetail(orderNo: String): Order =
        client.execute { client.api.orderDetail(orderNo) }

    suspend fun cancelOrder(orderNo: String) {
        client.execute { client.api.cancelOrder(orderNo) }
    }

    suspend fun deleteOrder(orderNo: String) {
        client.execute { client.api.deleteOrder(orderNo) }
    }

    suspend fun mockPay(orderNo: String): PaymentRecord =
        client.execute { client.api.mockPay(MockPayRequest(orderNo)) }

    suspend fun createAlipayPay(orderNo: String): AlipayPay =
        client.execute { client.api.createAlipayPay(AlipayPayRequest(orderNo)) }

    suspend fun queryAlipayPay(orderNo: String): Map<String, Any> =
        client.execute { client.api.queryAlipayPay(orderNo) }

    suspend fun mockCashierPay(orderNo: String): PaymentRecord =
        client.execute { client.api.mockCashierPay(AlipayPayRequest(orderNo)) }

    suspend fun applyRefund(orderNo: String, reason: String?): RefundRecord =
        client.execute {
            client.api.applyRefund(RefundApplyRequest(orderNo, reason?.trim()?.takeIf { it.isNotEmpty() }))
        }

    suspend fun refunds(params: Map<String, String>): PageResult<RefundRecord> =
        client.execute { client.api.refunds(params) }

    suspend fun changeOptions(orderNo: String): List<ChangeOption> =
        client.execute { client.api.changeOptions(orderNo) }

    suspend fun myChanges(params: Map<String, String>): PageResult<ChangeRecord> =
        client.execute { client.api.myChanges(params) }

    suspend fun applyChange(orderNo: String, newScheduleId: Long): ChangeRecord =
        client.execute { client.api.applyChange(ChangeApplyRequest(orderNo, newScheduleId)) }
}
