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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import com.movie.ticket.data.model.UserInfo
import com.movie.ticket.ui.components.EmptyView
import com.movie.ticket.ui.components.LoadingView
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.SelectChip
import com.movie.ticket.ui.components.StatusChip
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.order.ConfirmDialog
import com.movie.ticket.ui.theme.CinemaColors
import com.movie.ticket.util.dateTimeText
import com.movie.ticket.util.maskPhone

/**
 * 管理员用户管理：按关键字/状态查询账号，并启用或禁用。
 */
@Composable
fun AdminUserScreen(
    onBack: () -> Unit,
    onLogin: () -> Unit
) {
    if (!adminAccess()) {
        AdminDenied(title = "用户管理", onBack = onBack, onLogin = onLogin)
        return
    }

    val viewModel: AdminUsersViewModel = viewModel(
        factory = viewModelFactory { initializer { AdminUsersViewModel(AppGraph.adminRepository) } }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load(reset = true) }

    // 禁用账号需二次确认，避免误触
    var disableTarget by remember { mutableStateOf<UserInfo?>(null) }
    val selfId = AppGraph.session.user?.id

    val tabs = listOf(
        null to "全部",
        1 to "正常",
        0 to "已禁用"
    )

    ScreenScaffold(
        title = "用户管理",
        subtitle = "共 ${state.total} 个账号",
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
                    placeholder = "搜索用户名 / 手机号 / 昵称",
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
            }

            when {
                state.loading && state.users.isEmpty() -> LoadingView()
                !state.error.isNullOrBlank() && state.users.isEmpty() ->
                    EmptyView(state.error.orEmpty(), actionText = "重新加载", onAction = { viewModel.load(true) })
                state.users.isEmpty() -> EmptyView("暂无用户", "注册用户会显示在此列表")
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.users) { user ->
                        UserCard(
                            user = user,
                            busy = state.busyId == user.id,
                            isSelf = user.id == selfId,
                            onStatus = { status ->
                                if (status == 0) {
                                    disableTarget = user
                                } else {
                                    viewModel.updateStatus(user, 1)
                                }
                            }
                        )
                    }
                    item {
                        AdminLoadMore(
                            visible = state.users.size < state.total,
                            onClick = { viewModel.load(reset = false) }
                        )
                    }
                }
            }
        }
    }

    disableTarget?.let { user ->
        ConfirmDialog(
            title = "禁用账号",
            text = "禁用后「${user.displayName}」将立即无法登录，可随时重新启用。确认禁用吗？",
            confirmText = "确认禁用",
            onConfirm = {
                viewModel.updateStatus(user, 0)
                disableTarget = null
            },
            onDismiss = { disableTarget = null }
        )
    }
}

@Composable
private fun UserCard(user: UserInfo, busy: Boolean, isSelf: Boolean, onStatus: (Int) -> Unit) {
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = user.displayName.ifBlank { "用户" },
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = CinemaColors.TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (user.isAdmin) {
                StatusChip("管理员", CinemaColors.Primary)
                Spacer(Modifier.width(6.dp))
                StatusChip(
                    text = if (user.cinemaId == null) "全域" else "影院 #${user.cinemaId}",
                    color = if (user.cinemaId == null) CinemaColors.Info else CinemaColors.TextMuted
                )
                Spacer(Modifier.width(6.dp))
            }
            StatusChip(
                text = if (user.status == 0) "已禁用" else "正常",
                color = if (user.status == 0) CinemaColors.Danger else CinemaColors.Success
            )
        }
        Text(
            text = "@${user.username ?: "-"} · ${user.phone.maskPhone()}",
            fontSize = 11.sp,
            color = CinemaColors.TextMuted
        )
        Text(
            text = "邮箱 ${user.email ?: "-"} · 注册 ${user.createTime.dateTimeText()}",
            fontSize = 10.sp,
            color = CinemaColors.TextDim,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "角色 ${user.roles?.joinToString("、")?.ifBlank { "-" } ?: "-"}",
                fontSize = 9.sp,
                color = CinemaColors.TextDim,
                modifier = Modifier.weight(1f)
            )
            when {
                isSelf -> Text("当前登录账号", fontSize = 9.sp, color = CinemaColors.TextDim)
                user.status == 1 -> TextButton(onClick = { onStatus(0) }, enabled = !busy) {
                    Text("禁用", fontSize = 11.sp, color = CinemaColors.Danger)
                }

                else -> TextButton(onClick = { onStatus(1) }, enabled = !busy) {
                    Text("启用", fontSize = 11.sp, color = CinemaColors.Success)
                }
            }
        }
    }
}
