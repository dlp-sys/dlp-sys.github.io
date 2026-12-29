package com.movie.ticket.ui.order

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import com.movie.ticket.data.model.ChangeOption
import com.movie.ticket.ui.components.EmptyView
import com.movie.ticket.ui.components.LoadingView
import com.movie.ticket.ui.components.LoginRequired
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.StatusChip
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.theme.CinemaColors
import com.movie.ticket.util.changeStatusText
import com.movie.ticket.util.changeTypeText
import com.movie.ticket.util.dateTimeText
import com.movie.ticket.util.money

@Composable
fun ChangeScreen(
    orderNo: String,
    onBack: () -> Unit,
    onChanged: () -> Unit,
    onLogin: () -> Unit
) {
    val loggedIn = AppGraph.session.isLoggedIn
    if (!loggedIn) {
        ScreenScaffold(title = "订单改签", onBack = onBack) { padding ->
            Column(Modifier.padding(padding)) {
                LoginRequired(onLogin = onLogin, message = "登录后申请改签")
            }
        }
        return
    }

    val viewModel: ChangeViewModel = viewModel(
        key = "change-$orderNo",
        factory = viewModelFactory {
            initializer { ChangeViewModel(AppGraph.orderRepository, orderNo) }
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.applied) {
        if (state.applied) {
            viewModel.consumeApplied()
            onChanged()
        }
    }

    ScreenScaffold(
        title = "订单改签",
        subtitle = "订单号 $orderNo",
        onBack = onBack,
        message = state.message,
        onMessageShown = viewModel::consumeMessage
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Text(
                text = "仅支持改签同一部电影的其他场次，且需距原场次开场 2 小时以上；系统将自动分配同数量可用座位。",
                fontSize = 11.sp,
                color = CinemaColors.TextMuted,
                lineHeight = 16.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            when {
                state.loading -> LoadingView()
                state.error != null -> EmptyView(
                    state.error.orEmpty(),
                    actionText = "重新加载",
                    onAction = viewModel::load
                )
                state.options.isEmpty() -> EmptyView(
                    "暂无可改签场次",
                    "该影片近期没有满足条件的其他场次"
                )
                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.options.size) { index ->
                            val option = state.options[index]
                            ChangeOptionCard(
                                option = option,
                                selected = option.id == state.selectedId,
                                onClick = { viewModel.select(option.id) }
                            )
                        }
                    }
                    SurfaceCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = if (state.selectedId == null) "请选择改签后的场次" else "已选择新场次",
                                    fontSize = 11.sp,
                                    color = CinemaColors.TextSecondary
                                )
                                Text(
                                    text = "差价将在审核后补退",
                                    fontSize = 9.sp,
                                    color = CinemaColors.TextDim
                                )
                            }
                            Button(
                                onClick = viewModel::apply,
                                enabled = state.selectedId != null && !state.applying,
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.Primary)
                            ) {
                                Text(if (state.applying) "提交中…" else "确认改签", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangeOptionCard(option: ChangeOption, selected: Boolean, onClick: () -> Unit) {
    SurfaceCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = option.startTime.dateTimeText(),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) CinemaColors.PriceLight else CinemaColors.TextPrimary
                )
                Text(
                    text = "${option.cinemaName ?: "影院"} · ${option.hallName ?: "影厅"}",
                    fontSize = 11.sp,
                    color = CinemaColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "余座 ${option.availableSeats ?: 0}",
                    fontSize = 10.sp,
                    color = CinemaColors.TextSecondary
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = option.price.money(),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = CinemaColors.PriceLight
                )
                if (selected) {
                    Spacer(Modifier.height(4.dp))
                    StatusChip("已选择", CinemaColors.Success)
                }
            }
        }
    }
}

@Composable
fun MyChangesScreen(onBack: () -> Unit) {
    val viewModel: MyChangesViewModel = viewModel(
        factory = viewModelFactory { initializer { MyChangesViewModel(AppGraph.orderRepository) } }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    ScreenScaffold(
        title = "我的改签记录",
        subtitle = "共 ${state.total} 条",
        onBack = onBack,
        actions = {
            TextButton(onClick = { viewModel.load(true) }) {
                Text("刷新", fontSize = 12.sp, color = CinemaColors.Info)
            }
        },
        message = state.message,
        onMessageShown = viewModel::consumeMessage
    ) { padding ->
        when {
            state.loading && state.records.isEmpty() -> LoadingView(Modifier.padding(padding))
            state.records.isEmpty() -> EmptyView(
                "暂无改签记录",
                "完成改签后可在这里查看记录"
            )
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(state.records.size) { index ->
                    val record = state.records[index]
                    SurfaceCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = record.movieTitle ?: "影片",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = CinemaColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            StatusChip(
                                text = changeStatusText(record.status),
                                color = if (record.status == 1) CinemaColors.Success else CinemaColors.TextMuted
                            )
                        }
                        Text(
                            text = "订单 ${record.orderNo ?: "-"} · ${changeTypeText(record.changeType)}",
                            fontSize = 10.sp,
                            color = CinemaColors.TextMuted
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "原场次 ${record.oldStartTime.dateTimeText()}",
                            fontSize = 11.sp,
                            color = CinemaColors.TextSecondary
                        )
                        Text(
                            text = "新场次 ${record.newStartTime.dateTimeText()} · ${record.cinemaName ?: ""}",
                            fontSize = 11.sp,
                            color = CinemaColors.TextSecondary
                        )
                        Text(
                            text = "差价 ${(record.diffAmount ?: 0.0).money()} · 提交 ${record.createTime.dateTimeText()}",
                            fontSize = 10.sp,
                            color = if ((record.diffAmount ?: 0.0) > 0) CinemaColors.Warning else CinemaColors.TextMuted
                        )
                    }
                }
                if (state.records.size < state.total) {
                    item {
                        TextButton(
                            onClick = { viewModel.load(false) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("加载更多", fontSize = 12.sp, color = CinemaColors.Info)
                        }
                    }
                }
            }
        }
    }
}
