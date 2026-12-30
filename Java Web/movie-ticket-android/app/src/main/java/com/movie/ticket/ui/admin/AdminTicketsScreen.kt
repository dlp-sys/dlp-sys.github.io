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
import com.movie.ticket.data.model.AdminTicket
import com.movie.ticket.ui.components.EmptyView
import com.movie.ticket.ui.components.LoadingView
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.SelectChip
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.components.TicketStatusChip
import com.movie.ticket.ui.theme.CinemaColors
import com.movie.ticket.util.dateTimeText

/**
 * 管理员电子票管理：按状态/关键字查询电子票，并可直接对可核验票执行核销。
 */
@Composable
fun AdminTicketsScreen(
    onBack: () -> Unit,
    onLogin: () -> Unit,
    initialKeyword: String = ""
) {
    if (!adminAccess()) {
        AdminDenied(title = "电子票管理", onBack = onBack, onLogin = onLogin)
        return
    }

    val viewModel: AdminTicketsViewModel = viewModel(
        factory = viewModelFactory {
            initializer { AdminTicketsViewModel(AppGraph.adminRepository, initialKeyword) }
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load(reset = true) }

    val tabs = listOf(
        null to "全部",
        1 to "有效",
        2 to "已检票",
        4 to "已过期",
        3 to "已退票"
    )

    ScreenScaffold(
        title = "电子票管理",
        subtitle = "共 ${state.total} 张电子票",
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
            Column(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                AdminSearchBar(
                    value = state.keyword,
                    placeholder = "搜索票号 / 订单号 / 二维码",
                    onValueChange = viewModel::onKeywordChange,
                    onSearch = viewModel::search
                )
            }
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
                item {
                    SelectChip(
                        text = "仅可核验",
                        selected = state.verifiableOnly,
                        onClick = { viewModel.setVerifiableOnly(!state.verifiableOnly) }
                    )
                }
                item {
                    SelectChip(
                        text = "今天",
                        selected = state.todayOnly,
                        onClick = { viewModel.setTodayOnly(!state.todayOnly) }
                    )
                }
            }

            when {
                state.loading && state.tickets.isEmpty() -> LoadingView()
                !state.error.isNullOrBlank() && state.tickets.isEmpty() ->
                    EmptyView(state.error.orEmpty(), actionText = "重新加载", onAction = { viewModel.load(true) })
                state.tickets.isEmpty() -> EmptyView("暂无电子票", "支付成功出票后即可在此核销")
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.tickets) { ticket ->
                        TicketCard(
                            ticket = ticket,
                            busy = state.busyId == ticket.id,
                            onVerify = { viewModel.verify(ticket) }
                        )
                    }
                    item {
                        AdminLoadMore(
                            visible = state.tickets.size < state.total,
                            onClick = { viewModel.load(reset = false) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TicketCard(ticket: AdminTicket, busy: Boolean, onVerify: () -> Unit) {
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = ticket.ticketNo ?: "电子票",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = CinemaColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            TicketStatusChip(ticket.ticketStatus)
        }
        Text(
            text = ticket.movieName ?: "影片",
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = CinemaColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp)
        )
        Text(
            text = "${ticket.cinemaName ?: "影院"} · ${ticket.hallName ?: "影厅"}",
            fontSize = 11.sp,
            color = CinemaColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "开场 ${ticket.startTime.dateTimeText()}",
            fontSize = 11.sp,
            color = CinemaColors.TextSecondary
        )
        Text(
            text = "座位 ${ticket.seatCode ?: "-"} · 观众 ${ticket.username ?: "-"}",
            fontSize = 11.sp,
            color = CinemaColors.TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (ticket.ticketStatus == 2) {
            Text(
                text = "核销时间 ${ticket.checkTime.dateTimeText()}",
                fontSize = 10.sp,
                color = CinemaColors.Success
            )
        }
        if (ticket.verifiable != true && !ticket.verifyLockReason.isNullOrBlank()) {
            Text(
                text = ticket.verifyLockReason.orEmpty(),
                fontSize = 10.sp,
                color = CinemaColors.Warning
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "核验截止 ${ticket.verifyDeadline.dateTimeText()}",
                fontSize = 9.sp,
                color = CinemaColors.TextDim,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(6.dp))
            if (ticket.verifiable == true) {
                TextButton(onClick = onVerify, enabled = !busy) {
                    Text(
                        text = if (busy) "核销中…" else "核销此票",
                        fontSize = 11.sp,
                        color = CinemaColors.Success
                    )
                }
            } else {
                Text("不可核验", fontSize = 10.sp, color = CinemaColors.TextDim)
            }
        }
    }
}
