package com.movie.ticket.ui.coupon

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.movie.ticket.AppGraph
import com.movie.ticket.ui.components.EmptyView
import com.movie.ticket.ui.components.LoadingView
import com.movie.ticket.ui.components.LoginRequired
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.SelectChip
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.theme.CinemaColors
import com.movie.ticket.util.dateText
import java.util.Locale

@Composable
fun CouponsScreen(
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onBrowseShowtimes: () -> Unit
) {
    if (!AppGraph.session.isLoggedIn) {
        ScreenScaffold(title = "优惠券中心", onBack = onBack) { padding ->
            Column(Modifier.padding(padding)) {
                LoginRequired(onLogin = onLogin, message = "登录后领取与查看优惠券")
            }
        }
        return
    }

    val viewModel: CouponsViewModel = viewModel(
        factory = viewModelFactory { initializer { CouponsViewModel(AppGraph.promoRepository) } }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    var tab by remember { mutableIntStateOf(0) }

    ScreenScaffold(
        title = "优惠券中心",
        subtitle = "领取优惠券，下单结算时自动抵扣",
        onBack = onBack,
        actions = {
            TextButton(onClick = {
                if (tab == 0) viewModel.loadCenter(true) else viewModel.loadWallet(state.walletStatus)
            }) {
                Text("刷新", fontSize = 12.sp, color = CinemaColors.Info)
            }
        },
        message = state.message,
        onMessageShown = viewModel::consumeMessage
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            TabRow(
                selectedTabIndex = tab,
                containerColor = CinemaColors.Page,
                contentColor = CinemaColors.TextPrimary
            ) {
                Tab(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    text = { Text("领券中心", fontSize = 13.sp) }
                )
                Tab(
                    selected = tab == 1,
                    onClick = {
                        tab = 1
                        viewModel.loadWallet(state.walletStatus)
                    },
                    text = {
                        Text(
                            if (state.wallet.isNotEmpty()) "我的券包（${state.wallet.size}）" else "我的券包",
                            fontSize = 13.sp
                        )
                    }
                )
            }

            if (tab == 0) {
                if (state.centerLoading && state.center.isEmpty()) {
                    LoadingView()
                } else if (state.center.isEmpty()) {
                    EmptyView("暂无可领取的优惠券", "活动上新后会第一时间展示")
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.center) { coupon ->
                            CouponCenterCard(
                                coupon = coupon,
                                claiming = state.claimingId == coupon.id,
                                onClaim = { viewModel.claim(coupon) }
                            )
                        }
                        if (state.center.size < state.centerTotal) {
                            item {
                                TextButton(
                                    onClick = { viewModel.loadCenter(false) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("加载更多", fontSize = 12.sp, color = CinemaColors.Info)
                                }
                            }
                        }
                    }
                }
            } else {
                Column {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            SelectChip("全部", state.walletStatus == null) { viewModel.loadWallet(null) }
                        }
                        item {
                            SelectChip("未使用", state.walletStatus == 0) { viewModel.loadWallet(0) }
                        }
                        item {
                            SelectChip("已使用", state.walletStatus == 1) { viewModel.loadWallet(1) }
                        }
                        item {
                            SelectChip("已过期", state.walletStatus == 2) { viewModel.loadWallet(2) }
                        }
                    }
                    if (state.walletLoading) {
                        LoadingView()
                    } else if (state.wallet.isEmpty()) {
                        EmptyView("券包空空如也", "去领券中心领取优惠券")
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(state.wallet) { coupon ->
                                WalletCouponCard(
                                    coupon = coupon,
                                    onUse = onBrowseShowtimes
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CouponCenterCard(
    coupon: com.movie.ticket.data.model.Coupon,
    claiming: Boolean,
    onClaim: () -> Unit
) {
    val canClaim = coupon.canClaim == true
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(84.dp)) {
                Text(
                    text = couponValue(coupon.couponType, coupon.faceValue, coupon.discountRate),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (canClaim) CinemaColors.PriceLight else CinemaColors.TextDim
                )
                Text(
                    text = conditionText(coupon.couponType, coupon.minAmount),
                    fontSize = 9.sp,
                    color = CinemaColors.TextMuted
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = coupon.name ?: "优惠券",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CinemaColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${scopeText(coupon.scopeType)} · ${coupon.startTime.dateText()} 至 ${coupon.endTime.dateText()}",
                    fontSize = 10.sp,
                    color = CinemaColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!coupon.description.isNullOrBlank()) {
                    Text(
                        text = coupon.description.orEmpty(),
                        fontSize = 9.sp,
                        color = CinemaColors.TextDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!canClaim && !coupon.claimHint.isNullOrBlank()) {
                    Text(
                        text = coupon.claimHint.orEmpty(),
                        fontSize = 9.sp,
                        color = CinemaColors.Warning
                    )
                }
            }
            Button(
                onClick = onClaim,
                enabled = canClaim && !claiming,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (canClaim) CinemaColors.Price else CinemaColors.SurfaceAlt
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(
                    text = when {
                        claiming -> "领取中"
                        canClaim -> "领取"
                        !coupon.claimHint.isNullOrBlank() -> coupon.claimHint.orEmpty()
                        else -> "不可领取"
                    },
                    fontSize = 10.sp,
                    color = if (canClaim) androidx.compose.ui.graphics.Color(0xFF1E293B) else CinemaColors.TextMuted,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun WalletCouponCard(
    coupon: com.movie.ticket.data.model.UserCoupon,
    onUse: () -> Unit
) {
    val usable = coupon.status == 0
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.width(84.dp)) {
                Text(
                    text = couponValue(coupon.couponType, coupon.faceValue, coupon.discountRate),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (usable) CinemaColors.PriceLight else CinemaColors.TextDim
                )
                Text(
                    text = conditionText(coupon.couponType, coupon.minAmount),
                    fontSize = 9.sp,
                    color = CinemaColors.TextMuted
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = coupon.name ?: "优惠券",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (usable) CinemaColors.TextPrimary else CinemaColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${scopeText(coupon.scopeType)} · 有效期至 ${coupon.expireTime.dateText()}",
                    fontSize = 10.sp,
                    color = CinemaColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when (coupon.status) {
                        0 -> "未使用"
                        1 -> "已使用"
                        2 -> "已过期"
                        3 -> "已作废"
                        else -> "未知"
                    },
                    fontSize = 9.sp,
                    color = if (usable) CinemaColors.Success else CinemaColors.TextDim
                )
            }
            Button(
                onClick = onUse,
                enabled = usable,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (usable) CinemaColors.Primary else CinemaColors.SurfaceAlt
                ),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(if (usable) "去使用" else "不可用", fontSize = 10.sp)
            }
        }
    }
}

private fun couponValue(couponType: Int?, faceValue: Double?, discountRate: Double?): String {
    return if (couponType == 2) {
        val rate = discountRate ?: 0.0
        val text = if (rate % 1.0 == 0.0) rate.toInt().toString() else String.format(Locale.CHINA, "%.1f", rate)
        "${text}折"
    } else {
        val value = faceValue ?: 0.0
        val text = if (value % 1.0 == 0.0) value.toInt().toString() else String.format(Locale.CHINA, "%.2f", value)
        "¥$text"
    }
}

private fun conditionText(couponType: Int?, minAmount: Double?): String {
    if (couponType == 3) return "无门槛"
    return if ((minAmount ?: 0.0) > 0) {
        "满 ${String.format(Locale.CHINA, "%.0f", minAmount)} 元可用"
    } else {
        "无门槛"
    }
}

private fun scopeText(scopeType: Int?): String = when (scopeType) {
    2 -> "指定影片"
    3 -> "指定影院"
    4 -> "指定场次"
    else -> "全场通用"
}
