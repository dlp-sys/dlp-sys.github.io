package com.movie.ticket.ui.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.movie.ticket.AppGraph
import com.movie.ticket.ui.components.LoginRequired
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.SectionTitle
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.theme.CinemaColors
import com.movie.ticket.util.maskPhone
import com.movie.ticket.util.money

@Composable
fun ProfileScreen(
    onLogin: () -> Unit,
    onOrders: () -> Unit,
    onCoupons: () -> Unit,
    onFavorites: () -> Unit,
    onMessages: () -> Unit,
    onMember: () -> Unit,
    onChanges: () -> Unit,
    onEditProfile: () -> Unit,
    onAdmin: () -> Unit,
    onAdminVerify: () -> Unit
) {
    val loggedIn = AppGraph.session.isLoggedIn
    val user = AppGraph.session.user

    if (!loggedIn || user == null) {
        ScreenScaffold(title = "个人中心", subtitle = "登录后管理个人信息与账户权益") { padding ->
            Column(Modifier.padding(padding)) {
                LoginRequired(onLogin = onLogin, message = "登录后查看订单、优惠券与会员积分")
            }
        }
        return
    }

    val viewModel: ProfileViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                ProfileViewModel(
                    authRepository = AppGraph.authRepository,
                    orderRepository = AppGraph.orderRepository,
                    promoRepository = AppGraph.promoRepository,
                    catalogRepository = AppGraph.catalogRepository,
                    messageRepository = AppGraph.messageRepository,
                    session = AppGraph.session
                )
            }
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showLogout by remember { mutableStateOf(false) }

    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        viewModel.loadAll()
    }

    ScreenScaffold(
        title = "个人中心",
        subtitle = "管理个人信息、查看订单统计与账户权益",
        message = state.message,
        onMessageShown = viewModel::consumeMessage
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SurfaceCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .background(CinemaColors.Primary.copy(alpha = 0.25f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = user.displayName.take(1).uppercase().ifBlank { "U" },
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = CinemaColors.TextPrimary
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = user.displayName.ifBlank { "用户" },
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = CinemaColors.TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "@${user.username ?: "-"} · ${user.phone.maskPhone()}",
                                fontSize = 11.sp,
                                color = CinemaColors.TextMuted
                            )
                            Text(
                                text = "${state.member?.levelName ?: "普通会员"} · 成长值 ${state.member?.growthValue ?: 0} · 积分 ${state.member?.balance ?: 0}",
                                fontSize = 10.sp,
                                color = CinemaColors.TextDim
                            )
                        }
                        TextButton(onClick = onEditProfile) {
                            Text("编辑资料", fontSize = 11.sp, color = CinemaColors.Info)
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("累计订单", state.orderTotal.toString(), "全部历史订单", Modifier.weight(1f))
                    StatCard("已支付/完成", state.orderPaid.toString(), "有效支付订单", Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatCard("待支付", state.orderPending.toString(), "需尽快完成付款", Modifier.weight(1f))
                    StatCard("累计消费", state.spent.money(), "有效支付金额", Modifier.weight(1f))
                }
            }

            item {
                SectionTitle("账户权益", "优惠券、收藏、会员与消息")
            }
            if (user.isAdmin) {
                item {
                    SectionTitle(
                        "管理员",
                        if (user.isCinemaAdmin) "影院管理员 · 仅本影院数据" else "管理员账号专属功能"
                    )
                }
                item {
                    SurfaceCard {
                        ProfileEntry(
                            icon = Icons.Filled.QrCodeScanner,
                            title = "扫码验票",
                            subtitle = "直接打开相机，核销观众电子票",
                            onClick = onAdminVerify
                        )
                        ProfileEntry(
                            icon = Icons.Filled.AdminPanelSettings,
                            title = "管理后台",
                            subtitle = "扫码验票、订单/影片/用户管理",
                            onClick = onAdmin
                        )
                    }
                }
            }
            item {
                SurfaceCard {
                    ProfileEntry(
                        icon = Icons.Filled.ConfirmationNumber,
                        title = "我的订单",
                        subtitle = "查看订单状态与电子票",
                        onClick = onOrders
                    )
                    ProfileEntry(
                        icon = Icons.Filled.ConfirmationNumber,
                        title = "优惠券",
                        subtitle = if (state.couponCount > 0) "可用 ${state.couponCount} 张" else "领券中心与我的券包",
                        onClick = onCoupons
                    )
                    ProfileEntry(
                        icon = Icons.Filled.Star,
                        title = "收藏与想看",
                        subtitle = "收藏 ${state.favoriteCount} · 想看 ${state.wishCount}",
                        onClick = onFavorites
                    )
                    ProfileEntry(
                        icon = Icons.Filled.Notifications,
                        title = "消息中心",
                        subtitle = if (state.unreadCount > 0) "未读 ${state.unreadCount} 条" else "订单与系统通知",
                        onClick = onMessages
                    )
                    ProfileEntry(
                        icon = Icons.Filled.CardGiftcard,
                        title = "会员等级与积分",
                        subtitle = "${state.member?.levelName ?: "普通会员"} · 积分 ${state.member?.balance ?: 0}",
                        onClick = onMember
                    )
                    ProfileEntry(
                        icon = Icons.Filled.SwapHoriz,
                        title = "我的改签记录",
                        subtitle = "查看历史改签与差价",
                        onClick = onChanges
                    )
                    ProfileEntry(
                        icon = Icons.Filled.Edit,
                        title = "编辑资料与密码",
                        subtitle = "修改昵称、手机号与登录密码",
                        onClick = onEditProfile
                    )
                }
            }

            item {
                SurfaceCard {
                    Text(
                        text = "电子票与检票",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CinemaColors.TextPrimary
                    )
                    Text(
                        text = "支付成功后系统自动出票，可在「我的订单 → 订单详情」查看二维码；开场前出示二维码即可检票。",
                        fontSize = 10.sp,
                        color = CinemaColors.TextMuted,
                        lineHeight = 15.sp
                    )
                }
            }

            item {
                Button(
                    onClick = { showLogout = true },
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.SurfaceAlt),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text("退出登录", fontSize = 13.sp, color = CinemaColors.Danger)
                }
            }
        }
    }

    if (showLogout) {
        AlertDialog(
            onDismissRequest = { showLogout = false },
            containerColor = CinemaColors.Surface,
            title = { Text("退出登录", color = CinemaColors.TextPrimary) },
            text = { Text("确认退出当前账号吗？", fontSize = 12.sp, color = CinemaColors.TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    showLogout = false
                    viewModel.logout()
                }) {
                    Text("退出", color = CinemaColors.Danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogout = false }) {
                    Text("取消")
                }
            }
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, hint: String, modifier: Modifier = Modifier) {
    SurfaceCard(modifier = modifier) {
        Text(label, fontSize = 11.sp, color = CinemaColors.TextMuted)
        Text(
            value,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = CinemaColors.PriceLight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(hint, fontSize = 9.sp, color = CinemaColors.TextDim)
    }
}

@Composable
private fun ProfileEntry(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = CinemaColors.Primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CinemaColors.TextPrimary)
            Text(
                subtitle,
                fontSize = 10.sp,
                color = CinemaColors.TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        TextButton(onClick = onClick) {
            Icon(
                Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = CinemaColors.TextDim,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
