package com.movie.ticket.ui.order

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
import androidx.compose.runtime.mutableStateOf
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
import com.movie.ticket.data.model.Order
import com.movie.ticket.ui.components.EmptyView
import com.movie.ticket.ui.components.LoadingView
import com.movie.ticket.ui.components.LoginRequired
import com.movie.ticket.ui.components.OrderStatusChip
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.SelectChip
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.theme.CinemaColors
import com.movie.ticket.util.dateTimeText
import com.movie.ticket.util.isScheduleEnded
import com.movie.ticket.util.money

@Composable
fun OrdersScreen(
    onOpenOrder: (String) -> Unit,
    onChange: (String) -> Unit,
    onLogin: () -> Unit
) {
    val loggedIn = AppGraph.session.isLoggedIn
    if (!loggedIn) {
        ScreenScaffold(title = "我的订单", subtitle = "查看订单状态、完成支付与电子票") { padding ->
            Column(Modifier.padding(padding)) {
                LoginRequired(onLogin = onLogin, message = "登录后查看我的订单")
            }
        }
        return
    }

    val viewModel: OrdersViewModel = viewModel(
        factory = viewModelFactory { initializer { OrdersViewModel(AppGraph.orderRepository) } }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        viewModel.load(reset = true)
    }

    var cancelTarget by remember { mutableStateOf<Order?>(null) }
    var deleteTarget by remember { mutableStateOf<Order?>(null) }

    val tabs = listOf(
        null to "全部",
        1 to "待支付",
        2 to "已支付",
        3 to "已取消",
        4 to "已退票",
        5 to "已完成"
    )

    ScreenScaffold(
        title = "我的订单",
        subtitle = "共 ${state.total} 笔订单",
        actions = {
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
                state.orders.isEmpty() -> EmptyView(
                    "暂无订单",
                    "去首页挑一部电影，开启观影之旅"
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.orders) { order ->
                        OrderCard(
                            order = order,
                            busy = state.busyOrderNo == order.orderNo,
                            onOpen = { order.orderNo?.let(onOpenOrder) },
                            onChange = { order.orderNo?.let(onChange) },
                            onCancel = { cancelTarget = order },
                            onDelete = { deleteTarget = order }
                        )
                    }
                    if (state.orders.size < state.total) {
                        item {
                            TextButton(
                                onClick = { viewModel.load(reset = false) },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("加载更多订单", fontSize = 12.sp, color = CinemaColors.Info)
                            }
                        }
                    }
                }
            }
        }
    }

    cancelTarget?.let { order ->
        ConfirmDialog(
            title = "取消订单",
            text = "确认取消订单 ${order.orderNo} 并释放座位吗？",
            confirmText = "确认取消",
            onConfirm = {
                order.orderNo?.let(viewModel::cancelOrder)
                cancelTarget = null
            },
            onDismiss = { cancelTarget = null }
        )
    }

    deleteTarget?.let { order ->
        val message = if (order.orderStatus == 1) {
            "确认删除订单 ${order.orderNo} 吗？将释放锁定座位并退回优惠券，删除后不可恢复。"
        } else {
            "确认删除订单 ${order.orderNo} 吗？仅从订单列表移除，支付、电子票与退款记录保留用于对账，删除后不可恢复。"
        }
        ConfirmDialog(
            title = "删除订单",
            text = message,
            confirmText = "确定删除",
            onConfirm = {
                order.orderNo?.let(viewModel::deleteOrder)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null }
        )
    }
}

@Composable
private fun OrderCard(
    order: Order,
    busy: Boolean,
    onOpen: () -> Unit,
    onChange: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit
) {
    val ended = isScheduleEnded(order.endTime, order.startTime)
    SurfaceCard(onClick = onOpen) {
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
        Spacer(Modifier.width(4.dp))
        Text(
            text = order.movieName ?: "影片",
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = CinemaColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp)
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
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 8.dp)) {
            Text(
                text = "实付",
                fontSize = 10.sp,
                color = CinemaColors.TextDim
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = order.payAmount.money(),
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = CinemaColors.PriceLight
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = order.createTime.dateTimeText(),
                fontSize = 9.sp,
                color = CinemaColors.TextDim
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 5.dp),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(onClick = onOpen) {
                Text("查看详情", fontSize = 11.sp, color = CinemaColors.Info)
            }
            if (order.orderStatus == 1) {
                TextButton(onClick = onCancel, enabled = !busy) {
                    Text("取消订单", fontSize = 11.sp, color = CinemaColors.TextSecondary)
                }
            }
            if (order.orderStatus == 2 && !ended) {
                TextButton(onClick = onChange) {
                    Text("改签", fontSize = 11.sp, color = CinemaColors.Primary)
                }
            }
            if (order.orderStatus != 2 || ended) {
                TextButton(onClick = onDelete, enabled = !busy) {
                    Text("删除", fontSize = 11.sp, color = CinemaColors.Danger)
                }
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CinemaColors.Surface,
        title = { Text(title, color = CinemaColors.TextPrimary) },
        text = { Text(text, fontSize = 12.sp, color = CinemaColors.TextSecondary) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.Danger)
            ) {
                Text(confirmText, fontSize = 12.sp)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消", fontSize = 12.sp, color = CinemaColors.TextMuted)
            }
        }
    )
}
