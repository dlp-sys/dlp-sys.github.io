package com.movie.ticket.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.movie.ticket.AppGraph
import com.movie.ticket.data.model.Order
import com.movie.ticket.ui.components.EmptyView
import com.movie.ticket.ui.components.LoadingView
import com.movie.ticket.ui.components.OrderStatusChip
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.SelectChip
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.theme.CinemaColors
import com.movie.ticket.util.dateTimeText
import com.movie.ticket.util.money

/**
 * 管理员订单管理：全量订单查询、过期订单预览与清理。
 */
@Composable
fun AdminOrderScreen(
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onOpenTickets: (String) -> Unit
) {
    if (!adminAccess()) {
        AdminDenied(title = "订单管理", onBack = onBack, onLogin = onLogin)
        return
    }

    val viewModel: AdminOrdersViewModel = viewModel(
        factory = viewModelFactory { initializer { AdminOrdersViewModel(AppGraph.adminRepository) } }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load(reset = true) }

    val tabs = listOf(
        null to "全部",
        1 to "待支付",
        2 to "已支付",
        3 to "已取消",
        4 to "已退票",
        5 to "已完成"
    )

    ScreenScaffold(
        title = "订单管理",
        subtitle = "共 ${state.total} 笔订单",
        onBack = onBack,
        actions = {
            // 过期订单清理为全局运维操作，仅全域管理员可见
            if (AppGraph.session.user?.cinemaId == null) {
                TextButton(onClick = viewModel::previewCleanup, enabled = !state.busy) {
                    Text("清理过期", fontSize = 12.sp, color = CinemaColors.Warning)
                }
            }
            TextButton(onClick = { viewModel.load(reset = true) }) {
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
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tabs) { tab ->
                    SelectChip(
                        text = tab.second,
                        selected = state.status == tab.first,
                        onClick = { viewModel.setStatus(tab.first) }
                    )
                }
            }

            when {
                state.loading && state.orders.isEmpty() -> LoadingView()
                !state.error.isNullOrBlank() && state.orders.isEmpty() ->
                    EmptyView(state.error.orEmpty(), actionText = "重新加载", onAction = { viewModel.load(true) })
                state.orders.isEmpty() -> EmptyView("暂无订单", "用户下单后会显示在此列表")
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.orders) { order ->
                        AdminOrderCard(
                            order = order,
                            onOpenTickets = { order.orderNo?.let(onOpenTickets) }
                        )
                    }
                    item {
                        AdminLoadMore(
                            visible = state.orders.size < state.total,
                            onClick = { viewModel.load(reset = false) }
                        )
                    }
                }
            }
        }
    }

    if (state.preview != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissPreview,
            containerColor = CinemaColors.Surface,
            title = { Text("清理过期订单", color = CinemaColors.TextPrimary) },
            text = {
                Text(
                    text = state.previewTip ?: "确认清理过期订单吗？",
                    fontSize = 12.sp,
                    color = CinemaColors.TextSecondary,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmCleanup,
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.Warning)
                ) {
                    Text("确认清理", fontSize = 12.sp)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::dismissPreview) {
                    Text("取消", fontSize = 12.sp, color = CinemaColors.TextMuted)
                }
            }
        )
    }
}

@Composable
private fun AdminOrderCard(order: Order, onOpenTickets: () -> Unit) {
    SurfaceCard(onClick = onOpenTickets) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = order.orderNo ?: "订单",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            OrderStatusChip(order.orderStatus)
        }
        Text(
            text = order.movieName ?: "影片",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = CinemaColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp)
        )
        Text(
            text = "${order.cinemaName ?: "影院"} · ${order.hallName ?: "影厅"}",
            fontSize = 11.sp,
            color = CinemaColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "开场 ${order.startTime.dateTimeText()}",
            fontSize = 11.sp,
            color = CinemaColors.TextSecondary
        )
        Text(
            text = "座位 ${order.seatCodes().ifBlank { "-" }}",
            fontSize = 11.sp,
            color = CinemaColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "用户 ${order.userId ?: "-"} · 点击查看电子票 ›",
                fontSize = 9.sp,
                color = CinemaColors.TextDim
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = order.payAmount.money(),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = CinemaColors.PriceLight
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = order.createTime.dateTimeText(),
                fontSize = 9.sp,
                color = CinemaColors.TextDim
            )
        }
    }
}
