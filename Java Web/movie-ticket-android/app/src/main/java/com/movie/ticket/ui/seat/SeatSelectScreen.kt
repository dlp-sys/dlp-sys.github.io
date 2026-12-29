package com.movie.ticket.ui.seat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.movie.ticket.AppGraph
import com.movie.ticket.data.model.Seat
import com.movie.ticket.data.model.UserCoupon
import com.movie.ticket.ui.components.EmptyView
import com.movie.ticket.ui.components.ErrorView
import com.movie.ticket.ui.components.LoadingView
import com.movie.ticket.ui.components.LoginRequired
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.theme.CinemaColors
import com.movie.ticket.util.money
import java.util.Locale

@Composable
fun SeatSelectScreen(
    scheduleId: Long,
    onBack: () -> Unit,
    onOrderCreated: (String) -> Unit,
    onLogin: () -> Unit
) {
    val viewModel: SeatSelectViewModel = viewModel(
        key = "seat-$scheduleId",
        factory = viewModelFactory {
            initializer {
                SeatSelectViewModel(
                    catalogRepository = AppGraph.catalogRepository,
                    promoRepository = AppGraph.promoRepository,
                    orderRepository = AppGraph.orderRepository,
                    session = AppGraph.session,
                    scheduleId = scheduleId
                )
            }
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val loggedIn = AppGraph.session.isLoggedIn

    var showCoupons by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }

    val seats = state.seatMap?.seats.orEmpty()
    val selectedSeats = seats.filter { it.seatId in state.selectedSeatIds }
    val unitPrice = state.seatMap?.price ?: 0.0
    val totalAmount = unitPrice * selectedSeats.size
    val selectedCoupon = state.availableCoupons?.usable.orEmpty()
        .firstOrNull { it.id == state.selectedCouponId }
    val payable = (totalAmount - (selectedCoupon?.discount ?: 0.0)).coerceAtLeast(0.01)
    val rows = remember(seats) { seats.groupBy { it.rowNo ?: 0 }.toSortedMap() }

    LaunchedEffect(state.createdOrderNo) {
        val orderNo = state.createdOrderNo
        if (!orderNo.isNullOrBlank()) {
            viewModel.consumeCreatedOrder()
            onOrderCreated(orderNo)
        }
    }

    ScreenScaffold(
        title = state.seatMap?.movieName ?: "在线选座",
        subtitle = listOfNotNull(state.seatMap?.cinemaName, state.seatMap?.hallName)
            .joinToString(" · ")
            .ifBlank { "选择座位后提交订单" },
        onBack = onBack,
        message = state.message,
        onMessageShown = viewModel::consumeMessage
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (!loggedIn) {
                LoginRequired(onLogin = onLogin, message = "选座需要登录账号")
                return@Column
            }
            when {
                state.loading -> LoadingView(Modifier.weight(1f))
                state.error != null -> ErrorView(state.error.orEmpty(), onRetry = viewModel::load)
                state.seatMap == null -> EmptyView("座位图加载失败", actionText = "重新加载", onAction = viewModel::load)
                else -> {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        if (state.seatMap?.sellable == false) {
                            SurfaceCard {
                                Text(
                                    text = state.seatMap?.sellableLockReason ?: "当前场次不可售票",
                                    fontSize = 12.sp,
                                    color = CinemaColors.Warning
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "票价 ${unitPrice.money()}",
                                fontSize = 12.sp,
                                color = CinemaColors.TextSecondary
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = "最多可选 6 座",
                                fontSize = 10.sp,
                                color = CinemaColors.TextMuted
                            )
                        }
                        Spacer(Modifier.height(8.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color.Transparent,
                                            CinemaColors.Primary,
                                            Color.Transparent
                                        )
                                    )
                                )
                        )
                        Text(
                            text = "银 幕 方 向 · SCREEN",
                            fontSize = 9.sp,
                            color = CinemaColors.TextDim,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 12.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                rows.forEach { (rowNo, rowSeats) ->
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = "${rowNo}排",
                                            fontSize = 9.sp,
                                            color = CinemaColors.TextDim,
                                            modifier = Modifier.width(28.dp)
                                        )
                                        rowSeats.sortedBy { it.columnNo ?: 0 }.forEach { seat ->
                                            SeatCell(
                                                seat = seat,
                                                selected = seat.seatId in state.selectedSeatIds,
                                                onClick = { viewModel.toggleSeat(seat) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            LegendItem(CinemaColors.SeatAvailable, "可选")
                            LegendItem(CinemaColors.SeatSelected, "已选")
                            LegendItem(CinemaColors.SeatVip, "VIP")
                            LegendItem(CinemaColors.SeatCouple, "情侣座")
                            LegendItem(CinemaColors.SeatSold, "已售/锁定")
                            LegendItem(CinemaColors.SeatDisabled, "维修")
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "提示：点击不可选座位可查看锁定原因；已付款座位不可重复购买。",
                            fontSize = 10.sp,
                            color = CinemaColors.TextDim
                        )
                        Spacer(Modifier.height(10.dp))
                    }

                    CheckoutBar(
                        selectedCount = selectedSeats.size,
                        seatCodes = selectedSeats.mapNotNull { it.seatCode },
                        unitPrice = unitPrice,
                        totalAmount = totalAmount,
                        payable = payable,
                        coupon = selectedCoupon,
                        couponLoading = state.couponLoading,
                        usableCount = state.availableCoupons?.usable?.size ?: 0,
                        lockRemainingSeconds = state.lockRemainingSeconds,
                        locking = state.locking,
                        unlocking = state.unlocking,
                        submitting = state.submitting,
                        onCouponClick = {
                            if (selectedSeats.isEmpty()) {
                                viewModel.notify("请先选择座位，再挑选优惠券")
                            } else {
                                showCoupons = true
                            }
                        },
                        onClear = viewModel::clearSelection,
                        onLock = viewModel::lockSeats,
                        onUnlock = viewModel::unlockMySeats,
                        onConfirm = { if (selectedSeats.isNotEmpty()) showConfirm = true }
                    )
                }
            }
        }
    }

    if (showCoupons) {
        CouponPickerDialog(
            coupons = state.availableCoupons?.usable.orEmpty(),
            unusable = state.availableCoupons?.unusable.orEmpty(),
            selectedId = state.selectedCouponId,
            loading = state.couponLoading,
            onSelect = {
                viewModel.selectCoupon(it)
                showCoupons = false
            },
            onClear = {
                viewModel.selectCoupon(null)
                showCoupons = false
            },
            onDismiss = { showCoupons = false }
        )
    }

    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            containerColor = CinemaColors.Surface,
            title = { Text("确认订单", color = CinemaColors.TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = state.seatMap?.movieName ?: "电影场次",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = CinemaColors.TextPrimary
                    )
                    Text(
                        text = "${state.seatMap?.cinemaName ?: ""} · ${state.seatMap?.hallName ?: ""}",
                        fontSize = 12.sp,
                        color = CinemaColors.TextMuted
                    )
                    Text(
                        text = "座位：${selectedSeats.mapNotNull { it.seatCode }.joinToString("、")}（共 ${selectedSeats.size} 张）",
                        fontSize = 12.sp,
                        color = CinemaColors.TextSecondary
                    )
                    Text(
                        text = "票价：${unitPrice.money()} × ${selectedSeats.size}",
                        fontSize = 12.sp,
                        color = CinemaColors.TextSecondary
                    )
                    if (selectedCoupon != null) {
                        Text(
                            text = "优惠券：-${(selectedCoupon.discount ?: 0.0).money()} · ${selectedCoupon.name ?: ""}",
                            fontSize = 12.sp,
                            color = CinemaColors.PriceLight
                        )
                    }
                    Text(
                        text = "应付：${payable.money()}",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = CinemaColors.PriceLight
                    )
                    Text(
                        text = "提交后请在 15 分钟内完成支付，超时将自动取消并释放座位。",
                        fontSize = 10.sp,
                        color = CinemaColors.TextMuted
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showConfirm = false
                    viewModel.createOrder()
                }) {
                    Text("提交订单")
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) {
                    Text("再选选")
                }
            }
        )
    }
}

@Composable
private fun SeatCell(seat: Seat, selected: Boolean, onClick: () -> Unit) {
    val background = when {
        selected -> CinemaColors.SeatSelected
        seat.status == 1 || seat.status == 2 -> CinemaColors.SeatSold
        seat.status == 4 -> CinemaColors.SeatDisabled
        seat.seatType == 2 -> CinemaColors.SeatVip
        seat.seatType == 1 -> CinemaColors.SeatCouple
        seat.seatType == 3 -> CinemaColors.SeatAccessible
        else -> CinemaColors.SeatAvailable
    }
    val textColor = when {
        selected -> Color.White
        seat.status == 1 || seat.status == 2 -> CinemaColors.SeatSoldText
        seat.status == 4 -> CinemaColors.SeatDisabledText
        seat.seatType == 2 -> CinemaColors.SeatVipText
        seat.seatType == 1 -> CinemaColors.SeatCoupleText
        seat.seatType == 3 -> CinemaColors.SeatAccessibleText
        else -> CinemaColors.SeatAvailableText
    }
    Box(
        modifier = Modifier
            .size(28.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(background)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = seat.columnNo?.toString() ?: "",
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Text(text = label, fontSize = 9.sp, color = CinemaColors.TextMuted)
    }
}

@Composable
private fun CheckoutBar(
    selectedCount: Int,
    seatCodes: List<String>,
    unitPrice: Double,
    totalAmount: Double,
    payable: Double,
    coupon: UserCoupon?,
    couponLoading: Boolean,
    usableCount: Int,
    lockRemainingSeconds: Long,
    locking: Boolean,
    unlocking: Boolean,
    submitting: Boolean,
    onCouponClick: () -> Unit,
    onClear: () -> Unit,
    onLock: () -> Unit,
    onUnlock: () -> Unit,
    onConfirm: () -> Unit
) {
    Surface(color = CinemaColors.Surface, shadowElevation = 12.dp) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "已选座位 $selectedCount/6",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = CinemaColors.TextPrimary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = seatCodes.joinToString("、").ifBlank { "请点击座位图选择" },
                    fontSize = 10.sp,
                    color = CinemaColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (selectedCount > 0) {
                    TextButton(onClick = onClear) {
                        Text("清空", fontSize = 10.sp, color = CinemaColors.TextDim)
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = when {
                        coupon != null -> "优惠券 -${(coupon.discount ?: 0.0).money()} · ${coupon.name ?: ""}"
                        couponLoading -> "正在计算可用优惠券…"
                        usableCount > 0 -> "$usableCount 张优惠券可用"
                        else -> "选择优惠券"
                    },
                    fontSize = 10.sp,
                    color = if (coupon != null) CinemaColors.PriceLight else CinemaColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onCouponClick) {
                    Text("选券", fontSize = 10.sp, color = CinemaColors.Info)
                }
            }

            if (lockRemainingSeconds > 0) {
                Text(
                    text = "锁座剩余：${lockRemainingSeconds / 60} 分 ${String.format(Locale.CHINA, "%02d", lockRemainingSeconds % 60)} 秒",
                    fontSize = 10.sp,
                    color = CinemaColors.Warning
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = "${unitPrice.money()} × $selectedCount",
                        fontSize = 9.sp,
                        color = CinemaColors.TextDim
                    )
                    Text(
                        text = payable.money(),
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CinemaColors.PriceLight
                    )
                }
                TextButton(onClick = onUnlock, enabled = !unlocking) {
                    Text("解绑锁座", fontSize = 10.sp, color = CinemaColors.Warning)
                }
                OutlinedButton(
                    onClick = onLock,
                    enabled = selectedCount > 0 && !locking,
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(if (locking) "锁定中…" else "临时锁座", fontSize = 10.sp)
                }
                Spacer(Modifier.width(6.dp))
                Button(
                    onClick = onConfirm,
                    enabled = selectedCount > 0 && !submitting,
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.Price),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        if (submitting) "提交中…" else "确认下单",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E293B)
                    )
                }
            }
            if (selectedCount > 0 && totalAmount > payable) {
                Text(
                    text = "已优惠 ${(totalAmount - payable).money()}",
                    fontSize = 9.sp,
                    color = CinemaColors.Success
                )
            }
        }
    }
}

@Composable
private fun CouponPickerDialog(
    coupons: List<UserCoupon>,
    unusable: List<UserCoupon>,
    selectedId: Long?,
    loading: Boolean,
    onSelect: (Long) -> Unit,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CinemaColors.Surface,
        title = { Text("选择优惠券", color = CinemaColors.TextPrimary) },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when {
                    loading -> Text("正在计算可用优惠券…", fontSize = 12.sp, color = CinemaColors.TextMuted)
                    coupons.isEmpty() -> Text("当前订单暂无可用优惠券", fontSize = 12.sp, color = CinemaColors.TextMuted)
                    else -> {
                        Text("可用（${coupons.size}）", fontSize = 12.sp, color = CinemaColors.TextSecondary)
                        coupons.forEach { coupon ->
                            CouponOptionRow(
                                coupon = coupon,
                                selected = coupon.id == selectedId,
                                enabled = true,
                                onClick = { onSelect(coupon.id) }
                            )
                        }
                        if (unusable.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Text("不可用（${unusable.size}）", fontSize = 12.sp, color = CinemaColors.TextSecondary)
                            unusable.forEach { coupon ->
                                CouponOptionRow(
                                    coupon = coupon,
                                    selected = false,
                                    enabled = false,
                                    onClick = {}
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onClear) {
                Text("不使用优惠券")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭")
            }
        }
    )
}

@Composable
private fun CouponOptionRow(
    coupon: UserCoupon,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    SurfaceCard(
        onClick = if (enabled) onClick else null
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(72.dp)) {
                Text(
                    text = couponValueText(coupon),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (enabled) CinemaColors.PriceLight else CinemaColors.TextDim
                )
                Text(
                    text = if ((coupon.minAmount ?: 0.0) > 0) {
                        "满 ${(coupon.minAmount ?: 0.0).money()} 可用"
                    } else {
                        "无门槛"
                    },
                    fontSize = 9.sp,
                    color = CinemaColors.TextMuted
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    text = coupon.name ?: "优惠券",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (enabled) CinemaColors.TextPrimary else CinemaColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (enabled) {
                        "预计优惠 ${(coupon.discount ?: 0.0).money()}，应付 ${(coupon.payAmount ?: 0.0).money()}"
                    } else {
                        coupon.unavailableReason ?: "当前订单不可用"
                    },
                    fontSize = 10.sp,
                    color = if (enabled) CinemaColors.Success else CinemaColors.TextDim
                )
            }
            if (selected) {
                Text("已选", fontSize = 10.sp, color = CinemaColors.Info)
            }
        }
    }
}

private fun couponValueText(coupon: UserCoupon): String {
    return if (coupon.couponType == 2) {
        val rate = coupon.discountRate ?: 0.0
        val text = if (rate % 1.0 == 0.0) rate.toInt().toString() else String.format(Locale.CHINA, "%.1f", rate)
        "${text}折"
    } else {
        val value = coupon.faceValue ?: 0.0
        val text = if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.CHINA, "%.2f", value)
        "¥$text"
    }
}
