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
import com.movie.ticket.data.model.AdminSchedule
import com.movie.ticket.ui.components.EmptyView
import com.movie.ticket.ui.components.LoadingView
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.SelectChip
import com.movie.ticket.ui.components.StatusChip
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.theme.CinemaColors
import com.movie.ticket.util.dateTimeText
import com.movie.ticket.util.money
import com.movie.ticket.util.saleStatusText
import com.movie.ticket.util.scheduleStatusText
import com.movie.ticket.util.timeText

/**
 * 管理员排片查询：按日期与售票状态查看场次、上座与订单情况（只读）。
 */
@Composable
fun AdminScheduleScreen(
    onBack: () -> Unit,
    onLogin: () -> Unit
) {
    if (!adminAccess()) {
        AdminDenied(title = "排片查询", onBack = onBack, onLogin = onLogin)
        return
    }

    val viewModel: AdminSchedulesViewModel = viewModel(
        factory = viewModelFactory { initializer { AdminSchedulesViewModel(AppGraph.adminRepository) } }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load(reset = true) }

    val dateTabs = listOf(0 to "全部", 1 to "今天", 2 to "明天")
    val saleTabs = listOf(null to "全部", 1 to "售票中", 2 to "已停售")

    ScreenScaffold(
        title = "排片查询",
        subtitle = "共 ${state.total} 个场次",
        onBack = onBack,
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
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(dateTabs) { tab ->
                    SelectChip(
                        text = tab.second,
                        selected = state.dateFilter == tab.first,
                        onClick = { viewModel.setDateFilter(tab.first) }
                    )
                }
            }
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(saleTabs) { tab ->
                    SelectChip(
                        text = tab.second,
                        selected = state.saleStatus == tab.first,
                        onClick = { viewModel.setSaleStatus(tab.first) }
                    )
                }
            }

            when {
                state.loading && state.schedules.isEmpty() -> LoadingView()
                !state.error.isNullOrBlank() && state.schedules.isEmpty() ->
                    EmptyView(state.error.orEmpty(), actionText = "重新加载", onAction = { viewModel.load(true) })
                state.schedules.isEmpty() -> EmptyView("暂无排片", "该日期范围内没有场次")
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.schedules) { schedule -> ScheduleCard(schedule) }
                    item {
                        AdminLoadMore(
                            visible = state.schedules.size < state.total,
                            onClick = { viewModel.load(reset = false) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleCard(schedule: AdminSchedule) {
    val statusColor = when (schedule.status) {
        1 -> CinemaColors.Success
        2 -> CinemaColors.Info
        3 -> CinemaColors.TextMuted
        4 -> CinemaColors.Danger
        else -> CinemaColors.TextMuted
    }
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${schedule.startTime.dateTimeText().take(10)} ${schedule.startTime.timeText()}",
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaColors.PriceLight
            )
            Spacer(Modifier.weight(1f))
            StatusChip(scheduleStatusText(schedule.status), statusColor)
            if (schedule.saleStatus == 2) {
                Spacer(Modifier.width(6.dp))
                StatusChip(saleStatusText(schedule.saleStatus), CinemaColors.Warning)
            }
        }
        Text(
            text = schedule.movieName ?: "影片",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = CinemaColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp)
        )
        Text(
            text = "${schedule.cinemaName ?: "影院"} · ${schedule.hallName ?: "影厅"}",
            fontSize = 11.sp,
            color = CinemaColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "结束 ${schedule.endTime.timeText()} · 票价 ${schedule.price.money()}",
            fontSize = 11.sp,
            color = CinemaColors.TextSecondary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "订单 ${schedule.orderCount} · 已售 ${schedule.soldSeats} · 可用 ${schedule.availableSeats ?: 0}/${schedule.totalSeats ?: 0}",
                fontSize = 10.sp,
                color = CinemaColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (schedule.coreEditable == false && !schedule.coreLockReason.isNullOrBlank()) {
                Text(
                    text = "核心字段已锁定",
                    fontSize = 9.sp,
                    color = CinemaColors.Warning
                )
            }
        }
    }
}
