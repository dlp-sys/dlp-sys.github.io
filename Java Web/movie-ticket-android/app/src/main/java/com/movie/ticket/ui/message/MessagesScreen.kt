package com.movie.ticket.ui.message

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.movie.ticket.AppGraph
import com.movie.ticket.data.model.SysMessage
import com.movie.ticket.ui.components.EmptyView
import com.movie.ticket.ui.components.LoadingView
import com.movie.ticket.ui.components.LoginRequired
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.StatusChip
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.theme.CinemaColors
import com.movie.ticket.util.dateTimeText
import com.movie.ticket.util.msgTypeText

@Composable
fun MessagesScreen(onBack: () -> Unit, onLogin: () -> Unit) {
    if (!AppGraph.session.isLoggedIn) {
        ScreenScaffold(title = "消息中心", onBack = onBack) { padding ->
            Column(Modifier.padding(padding)) {
                LoginRequired(onLogin = onLogin, message = "登录后查看消息通知")
            }
        }
        return
    }

    val viewModel: MessagesViewModel = viewModel(
        factory = viewModelFactory { initializer { MessagesViewModel(AppGraph.messageRepository) } }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    val tabs = listOf(
        0 to "全部",
        -1 to if (state.unreadCount > 0) "未读（${state.unreadCount}）" else "未读",
        1 to "订单",
        2 to "支付",
        3 to "退票",
        4 to "系统"
    )

    ScreenScaffold(
        title = "消息中心",
        subtitle = "订单、支付、退票与系统通知",
        onBack = onBack,
        actions = {
            TextButton(onClick = viewModel::markAllRead) {
                Text("全部已读", fontSize = 12.sp, color = CinemaColors.Info)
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
            ScrollableTabRow(
                selectedTabIndex = tabs.indexOfFirst { it.first == state.tab }.coerceAtLeast(0),
                containerColor = CinemaColors.Page,
                contentColor = CinemaColors.TextPrimary,
                edgePadding = 4.dp
            ) {
                tabs.forEach { tab ->
                    Tab(
                        selected = state.tab == tab.first,
                        onClick = { viewModel.setTab(tab.first) },
                        text = { Text(tab.second, fontSize = 12.sp) }
                    )
                }
            }

            when {
                state.loading && state.list.isEmpty() -> LoadingView()
                state.list.isEmpty() -> EmptyView("暂无消息", "新的订单与系统通知会显示在这里")
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.list.size) { index ->
                        MessageCard(
                            message = state.list[index],
                            onRead = { viewModel.markRead(state.list[index]) }
                        )
                    }
                    if (state.list.size < state.total) {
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
}

@Composable
private fun MessageCard(message: SysMessage, onRead: () -> Unit) {
    val unread = message.isRead == 0
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (unread) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .background(CinemaColors.Danger, CircleShape)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = message.title ?: "通知",
                fontSize = 13.sp,
                fontWeight = if (unread) FontWeight.Bold else FontWeight.Normal,
                color = CinemaColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            StatusChip(
                text = msgTypeText(message.msgType),
                color = when (message.msgType) {
                    2 -> CinemaColors.Success
                    3 -> CinemaColors.Warning
                    1 -> CinemaColors.Info
                    else -> CinemaColors.TextMuted
                }
            )
        }
        Text(
            text = message.content ?: "",
            fontSize = 11.sp,
            color = CinemaColors.TextSecondary,
            lineHeight = 17.sp
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = message.createTime.dateTimeText(),
                fontSize = 9.sp,
                color = CinemaColors.TextDim,
                modifier = Modifier.weight(1f)
            )
            if (!message.bizNo.isNullOrBlank()) {
                Text(
                    text = "关联：${message.bizNo}",
                    fontSize = 9.sp,
                    color = CinemaColors.TextDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (unread) {
            TextButton(onClick = onRead) {
                Text("标为已读", fontSize = 10.sp, color = CinemaColors.Info)
            }
        }
    }
}
