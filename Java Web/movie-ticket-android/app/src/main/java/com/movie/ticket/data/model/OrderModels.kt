package com.movie.ticket.data.model

data class Order(
    val id: Long = 0,
    val orderNo: String? = null,
    val userId: Long? = null,
    val scheduleId: Long? = null,
    val movieId: Long? = null,
    val movieName: String? = null,
    val posterUrl: String? = null,
    val cinemaName: String? = null,
    val hallName: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val totalAmount: Double? = null,
    val originalAmount: Double? = null,
    val payAmount: Double? = null,
    val refundAmount: Double? = null,
    val discountAmount: Double? = null,
    val couponId: Long? = null,
    val userCouponId: Long? = null,
    val couponName: String? = null,
    val orderStatus: Int? = null,
    val expired: Boolean? = null,
    val expireReason: String? = null,
    val deletable: Boolean? = null,
    val deleteLockReason: String? = null,
    val payStatus: Int? = null,
    val payTime: String? = null,
    val cancelTime: String? = null,
    val expireTime: String? = null,
    val refundTime: String? = null,
    val remark: String? = null,
    val createTime: String? = null,
    val items: List<OrderItem>? = null,
    val tickets: List<Ticket>? = null,
    val payment: PaymentRecord? = null
) {
    fun seatCodes(): String = items.orEmpty().mapNotNull { it.seatCode }.joinToString("、")
}

data class OrderItem(
    val id: Long = 0,
    val orderId: Long? = null,
    val scheduleId: Long? = null,
    val seatId: Long? = null,
    val seatCode: String? = null,
    val ticketPrice: Double? = null,
    val status: Int? = null
)

data class Ticket(
    val id: Long = 0,
    val ticketNo: String? = null,
    val orderId: Long? = null,
    val orderItemId: Long? = null,
    val userId: Long? = null,
    val scheduleId: Long? = null,
    val seatId: Long? = null,
    val seatCode: String? = null,
    val qrCode: String? = null,
    val ticketStatus: Int? = null,
    val checkTime: String? = null,
    val createTime: String? = null
)

data class PaymentRecord(
    val id: Long = 0,
    val paymentNo: String? = null,
    val orderNo: String? = null,
    val userId: Long? = null,
    val amount: Double? = null,
    val payMethod: String? = null,
    val payStatus: Int? = null,
    val transactionNo: String? = null,
    val payTime: String? = null,
    val callbackTime: String? = null
)

data class RefundRecord(
    val id: Long = 0,
    val refundNo: String? = null,
    val orderNo: String? = null,
    val userId: Long? = null,
    val amount: Double? = null,
    val fee: Double? = null,
    val expectedAmount: Double? = null,
    val refundReason: String? = null,
    val refundStatus: Int? = null,
    val auditUserId: Long? = null,
    val auditTime: String? = null,
    val createTime: String? = null
)

data class ChangeOption(
    val id: Long = 0,
    val movieId: Long? = null,
    val cinemaId: Long? = null,
    val cinemaName: String? = null,
    val hallName: String? = null,
    val startTime: String? = null,
    val endTime: String? = null,
    val price: Double? = null,
    val scheduleType: Int? = null,
    val languageVersion: String? = null,
    val availableSeats: Int? = null
)

data class ChangeRecord(
    val id: Long = 0,
    val changeNo: String? = null,
    val orderNo: String? = null,
    val oldScheduleId: Long? = null,
    val newScheduleId: Long? = null,
    val oldSeatIds: String? = null,
    val newSeatIds: String? = null,
    val oldAmount: Double? = null,
    val newAmount: Double? = null,
    val diffAmount: Double? = null,
    val changeType: Int? = null,
    val payStatus: Int? = null,
    val changeCount: Int? = null,
    val status: Int? = null,
    val remark: String? = null,
    val createTime: String? = null,
    val movieTitle: String? = null,
    val cinemaName: String? = null,
    val oldStartTime: String? = null,
    val newStartTime: String? = null
)

data class SysMessage(
    val id: Long = 0,
    val userId: Long? = null,
    val title: String? = null,
    val content: String? = null,
    val msgType: Int? = null,
    val isRead: Int? = null,
    val bizNo: String? = null,
    val createTime: String? = null
)

data class AlipayPay(
    val mode: String? = null,
    val orderNo: String? = null,
    val amount: Double? = null,
    val subject: String? = null,
    val payUrl: String? = null,
    val payForm: String? = null,
    val cashierUrl: String? = null,
    val qrCode: String? = null,
    val qrMode: String? = null,
    val buyerAccount: String? = null,
    val buyerPasswordTip: String? = null,
    val tips: String? = null
)
