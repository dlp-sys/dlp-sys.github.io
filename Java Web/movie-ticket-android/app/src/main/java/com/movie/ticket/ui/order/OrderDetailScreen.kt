package com.movie.ticket.ui.order

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.movie.ticket.AppGraph
import com.movie.ticket.data.model.Ticket
import com.movie.ticket.ui.components.DividerLine
import com.movie.ticket.ui.components.EmptyView
import com.movie.ticket.ui.components.ErrorView
import com.movie.ticket.ui.components.InfoRow
import com.movie.ticket.ui.components.LoadingView
import com.movie.ticket.ui.components.LoginRequired
import com.movie.ticket.ui.components.OrderStatusChip
import com.movie.ticket.ui.components.QrCodeImage
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.SectionTitle
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.components.TicketStatusChip
import com.movie.ticket.ui.theme.CinemaColors
import com.movie.ticket.util.dateTimeText
import com.movie.ticket.util.isScheduleEnded
import com.movie.ticket.util.money
import com.movie.ticket.util.parseDateTime
import com.movie.ticket.util.payMethodText
import com.movie.ticket.util.payStatusText
import java.time.Duration
import java.time.LocalDateTime
import java.util.Locale

@Composable
fun OrderDetailScreen(
    orderNo: String,
    onBack: () -> Unit,
    onChange: (String) -> Unit,
    onDeleted: () -> Unit,
    onLogin: () -> Unit
) {
    val loggedIn = AppGraph.session.isLoggedIn
    if (!loggedIn) {
        ScreenScaffold(title = "订单详情", onBack = onBack) { padding ->
            Column(Modifier.padding(padding)) {
                LoginRequired(onLogin = onLogin, message = "登录后查看订单详情")
            }
        }
        return
    }

    val viewModel: OrderDetailViewModel = viewModel(
        key = "order-$orderNo",
        factory = viewModelFactory {
            initializer { OrderDetailViewModel(AppGraph.orderRepository, orderNo) }
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        viewModel.load()
    }

    var showRefund by remember { mutableStateOf(false) }
    var refundReason by remember { mutableStateOf("") }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(1000)
            now = System.currentTimeMillis()
        }
    }

    LaunchedEffect(state.deleted) {
        if (state.deleted) {
            viewModel.consumeDeleted()
            onDeleted()
        }
    }

    LaunchedEffect(state.externalUrl) {
        val url = state.externalUrl
        if (!url.isNullOrBlank()) {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            viewModel.consumeExternalUrl()
        }
    }

    val order = state.order
    val countdown = remember(order?.expireTime, now) {
        val expire = parseDateTime(order?.expireTime)
        if (expire == null) {
            ""
        } else {
            val seconds = Duration.between(LocalDateTime.now(), expire).seconds
            if (seconds <= 0) {
                ""
            } else {
                "${seconds / 60} 分 ${String.format(Locale.CHINA, "%02d", seconds % 60)} 秒"
            }
        }
    }

    ScreenScaffold(
        title = "订单详情",
        subtitle = orderNo,
        onBack = onBack,
        actions = {
            TextButton(onClick = { viewModel.load() }) {
                Text("刷新", fontSize = 12.sp, color = CinemaColors.Info)
            }
        },
        message = state.message,
        onMessageShown = viewModel::consumeMessage
    ) { padding ->
        when {
            state.loading && order == null -> LoadingView(Modifier.padding(padding))
            state.error != null && order == null ->
                ErrorView(state.error.orEmpty(), onRetry = viewModel::load)
            order == null -> EmptyView("订单不存在")
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (order.orderStatus == 1 && countdown.isNotEmpty()) {
                    item {
                        SurfaceCard {
                            Text(
                                text = "请在 $countdown 内完成支付，超时订单将自动取消并释放座位",
                                fontSize = 12.sp,
                                color = CinemaColors.Warning
                            )
                        }
                    }
                }

                if (order.orderStatus == 2 || order.orderStatus == 5) {
                    item {
                        SurfaceCard {
                            Text(
                                text = if (order.orderStatus == 5) "观影已完成" else "支付成功，电子票已生成",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = CinemaColors.Success
                            )
                            Text(
                                text = "订单号 ${order.orderNo} · 请在开场前出示电子票二维码检票",
                                fontSize = 11.sp,
                                color = CinemaColors.TextMuted
                            )
                        }
                    }
                }

                item {
                    SurfaceCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "订单信息",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = CinemaColors.TextPrimary
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                "下单 ${order.createTime.dateTimeText()}",
                                fontSize = 9.sp,
                                color = CinemaColors.TextDim
                            )
                            Spacer(Modifier.width(8.dp))
                            OrderStatusChip(order.orderStatus)
                        }
                        Spacer(Modifier.height(6.dp))
                        InfoRow("电影", order.movieName ?: "-")
                        InfoRow("影院影厅", "${order.cinemaName ?: "-"} · ${order.hallName ?: "-"}")
                        InfoRow("开场时间", order.startTime.dateTimeText())
                        InfoRow("座位", order.seatCodes().ifBlank { "-" })
                        InfoRow("订单原价", (order.originalAmount ?: order.totalAmount).money())
                        InfoRow("优惠券", order.couponName ?: "未使用")
                        InfoRow(
                            "优惠金额",
                            "- ${(order.discountAmount ?: 0.0).money()}",
                            CinemaColors.PriceLight
                        )
                        InfoRow(
                            "实付金额",
                            order.payAmount.money(),
                            CinemaColors.PriceLight,
                            FontWeight.Bold
                        )
                        InfoRow("退款金额", order.refundAmount.money())
                        InfoRow("支付截止", order.expireTime.dateTimeText())
                        InfoRow("支付时间", order.payTime.dateTimeText())

                        DividerLine(Modifier.padding(vertical = 8.dp))

                        if (order.orderStatus == 1) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = viewModel::createAlipayPay,
                                    enabled = !state.alipayLoading,
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.Primary),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        if (state.alipayLoading) "发起中…" else "支付宝扫码支付",
                                        fontSize = 11.sp
                                    )
                                }
                                Button(
                                    onClick = viewModel::mockPay,
                                    enabled = !state.paying,
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.Price),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(
                                        if (state.paying) "支付中…" else "快捷模拟支付",
                                        fontSize = 11.sp,
                                        color = androidx.compose.ui.graphics.Color(0xFF1E293B)
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = viewModel::cancelOrder,
                                    enabled = !state.cancelling,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("取消订单", fontSize = 11.sp)
                                }
                                OutlinedButton(
                                    onClick = viewModel::queryPay,
                                    enabled = !state.querying,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(if (state.querying) "查询中…" else "立即刷新状态", fontSize = 11.sp)
                                }
                            }
                        } else if (order.orderStatus == 2) {
                            val ended = isScheduleEnded(order.endTime, order.startTime)
                            if (ended) {
                                OutlinedButton(
                                    onClick = viewModel::deleteOrder,
                                    enabled = !state.deleting,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("场次已结束，删除订单", fontSize = 11.sp, color = CinemaColors.Danger)
                                }
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { order.orderNo?.let(onChange) },
                                        colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.Primary),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("申请改签", fontSize = 11.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { showRefund = true },
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text("申请退票", fontSize = 11.sp, color = CinemaColors.Warning)
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            TextButton(onClick = viewModel::queryPay, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    if (state.querying) "查询中…" else "刷新支付状态",
                                    fontSize = 11.sp,
                                    color = CinemaColors.Info
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = viewModel::deleteOrder,
                                enabled = !state.deleting,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("删除订单", fontSize = 11.sp, color = CinemaColors.Danger)
                            }
                        }
                    }
                }

                val tickets = order.tickets.orEmpty()
                if (tickets.isNotEmpty()) {
                    item { SectionTitle("电子票", "出示二维码检票") }
                    items(tickets.size) { index ->
                        TicketCard(tickets[index])
                    }
                }

                order.payment?.let { payment ->
                    item {
                        SurfaceCard {
                            SectionTitle("支付记录")
                            Spacer(Modifier.height(6.dp))
                            InfoRow("支付单号", payment.paymentNo ?: "-")
                            InfoRow("交易流水", payment.transactionNo ?: "-")
                            InfoRow("支付渠道", payMethodText(payment.payMethod))
                            InfoRow("支付状态", payStatusText(payment.payStatus))
                            InfoRow("支付时间", payment.payTime.dateTimeText())
                            InfoRow("金额", payment.amount.money())
                        }
                    }
                }

                item {
                    Text(
                        text = if (isScheduleEnded(order.endTime, order.startTime)) {
                            "场次已结束，无法退票或改签；可直接删除订单记录，支付、电子票与退款记录保留用于对账。"
                        } else {
                            "退票规则：距开场 30 分钟以上可申请，开场前 10 分钟内不可退；审核通过后自动释放座位并原路退款。改签需距原场次开场 2 小时以上。"
                        },
                        fontSize = 10.sp,
                        color = CinemaColors.TextDim,
                        lineHeight = 15.sp,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    if (showRefund) {
        AlertDialog(
            onDismissRequest = { showRefund = false },
            containerColor = CinemaColors.Surface,
            title = { Text("申请退票", color = CinemaColors.TextPrimary) },
            text = {
                Column {
                    OutlinedTextField(
                        value = refundReason,
                        onValueChange = { if (it.length <= 500) refundReason = it },
                        label = { Text("退票原因（选填）") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "提交后由管理员审核，审核通过后自动释放座位并原路退款。",
                        fontSize = 10.sp,
                        color = CinemaColors.TextMuted
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.applyRefund(refundReason)
                    showRefund = false
                }) {
                    Text("提交申请")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRefund = false }) {
                    Text("取消")
                }
            }
        )
    }

    if (state.payDialogVisible) {
        val info = state.payInfo
        Dialog(onDismissRequest = viewModel::closePayDialog) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CinemaColors.Surface
            ) {
                Column(
                    modifier = Modifier
                        .padding(18.dp)
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "支付宝扫码支付",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = CinemaColors.TextPrimary
                    )
                    Text(
                        text = "应付 ${info?.amount.money()}",
                        fontSize = 14.sp,
                        color = CinemaColors.PriceLight,
                        fontWeight = FontWeight.Bold
                    )
                    QrCodeImage(content = info?.qrCode.orEmpty(), size = 210.dp)
                    Text(
                        text = info?.tips ?: "请使用支付宝扫描二维码完成支付",
                        fontSize = 10.sp,
                        color = CinemaColors.TextMuted,
                        textAlign = TextAlign.Center
                    )
                    if (!info?.buyerAccount.isNullOrBlank()) {
                        Text(
                            text = "沙箱买家：${info?.buyerAccount}",
                            fontSize = 10.sp,
                            color = CinemaColors.TextSecondary
                        )
                    }
                    Text(
                        text = "支付状态：${state.payStatusText ?: "等待支付"}",
                        fontSize = 11.sp,
                        color = CinemaColors.Info
                    )
                    val localMock = info?.mode == "LOCAL_MOCK" ||
                        info?.qrMode?.startsWith("LOCAL") == true
                    if (localMock) {
                        Button(
                            onClick = viewModel::mockCashierPay,
                            enabled = !state.paying,
                            colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.Price),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (state.paying) "处理中…" else "模拟付款成功",
                                color = androidx.compose.ui.graphics.Color(0xFF1E293B),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = viewModel::queryPay,
                            enabled = !state.querying,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(if (state.querying) "查询中…" else "刷新状态", fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = viewModel::closePayDialog,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("关闭", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TicketCard(ticket: Ticket) {
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            QrCodeImage(content = ticket.qrCode ?: ticket.ticketNo.orEmpty(), size = 118.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "电子票",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = CinemaColors.TextPrimary
                    )
                    Spacer(Modifier.width(6.dp))
                    TicketStatusChip(ticket.ticketStatus)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "票号 ${ticket.ticketNo ?: "-"}",
                    fontSize = 10.sp,
                    color = CinemaColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "座位 ${ticket.seatCode ?: "-"}",
                    fontSize = 10.sp,
                    color = CinemaColors.TextSecondary
                )
                if (!ticket.checkTime.isNullOrBlank()) {
                    Text(
                        text = "检票时间 ${ticket.checkTime.dateTimeText()}",
                        fontSize = 10.sp,
                        color = CinemaColors.TextMuted
                    )
                }
                Text(
                    text = "开场前请出示二维码，过期不可核验",
                    fontSize = 9.sp,
                    color = CinemaColors.TextDim
                )
            }
        }
    }
}
