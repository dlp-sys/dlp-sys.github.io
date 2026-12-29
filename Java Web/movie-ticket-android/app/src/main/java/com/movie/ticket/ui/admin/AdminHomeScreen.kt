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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.movie.ticket.AppGraph
import com.movie.ticket.data.model.TopMovie
import com.movie.ticket.ui.components.ErrorView
import com.movie.ticket.ui.components.LoadingView
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.SectionTitle
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.order.ConfirmDialog
import com.movie.ticket.ui.theme.CinemaColors
import com.movie.ticket.util.dateTimeText
import com.movie.ticket.util.money

/**
 * 管理后台首页：扫码验票入口、验票统计、经营概览与各管理模块入口。
 */
@Composable
fun AdminHomeScreen(
    onBack: () -> Unit,
    onLogin: () -> Unit,
    onVerify: () -> Unit,
    onTickets: () -> Unit,
    onOrders: () -> Unit,
    onMovies: () -> Unit,
    onUsers: () -> Unit
) {
    if (!adminAccess()) {
        AdminDenied(title = "管理后台", onBack = onBack, onLogin = onLogin)
        return
    }

    val viewModel: AdminHomeViewModel = viewModel(
        factory = viewModelFactory { initializer { AdminHomeViewModel(AppGraph.adminRepository) } }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load() }
    var showCleanup by remember { mutableStateOf(false) }

    val ticketStats = state.ticketStats
    val overview = state.statistics?.overview

    ScreenScaffold(
        title = "管理后台",
        subtitle = "验票核销与运营数据管理",
        onBack = onBack,
        actions = {
            TextButton(onClick = viewModel::load) {
                Text("刷新", fontSize = 12.sp, color = CinemaColors.Info)
            }
        },
        message = state.message,
        onMessageShown = viewModel::consumeMessage
    ) { padding ->
        when {
            state.loading && ticketStats == null -> Column(Modifier.padding(padding).fillMaxSize()) {
                LoadingView()
            }

            ticketStats == null && !state.error.isNullOrBlank() -> Column(Modifier.padding(padding)) {
                ErrorView(state.error.orEmpty(), onRetry = viewModel::load)
            }

            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    SurfaceCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "扫码验票",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = CinemaColors.TextPrimary
                            )
                            Spacer(Modifier.weight(1f))
                            Text(
                                text = "宽限 ${ticketStats?.graceMinutes ?: 0} 分钟",
                                fontSize = 10.sp,
                                color = CinemaColors.TextMuted
                            )
                        }
                        Text(
                            text = "对准观众电子票二维码自动核销，也可手动输入票号；支持「已检票 / 已退票 / 已过期」防重提示。",
                            fontSize = 10.sp,
                            color = CinemaColors.TextMuted,
                            lineHeight = 15.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onVerify,
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.Primary)
                            ) {
                                Text("打开扫码核销", fontSize = 13.sp)
                            }
                            Button(
                                onClick = onTickets,
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.SurfaceAlt)
                            ) {
                                Text("票务列表", fontSize = 13.sp)
                            }
                        }
                        Text(
                            text = "服务器时间 ${ticketStats?.serverTime.dateTimeText()}",
                            fontSize = 9.sp,
                            color = CinemaColors.TextDim,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }

                item { SectionTitle("验票统计", "实时统计有效与已检电子票") }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminStatCard(
                            label = "电子票总数",
                            value = (ticketStats?.total ?: 0).toString(),
                            hint = "全部已出票记录",
                            modifier = Modifier.weight(1f)
                        )
                        AdminStatCard(
                            label = "有效待核销",
                            value = (ticketStats?.valid ?: 0).toString(),
                            hint = "可扫码检票",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminStatCard(
                            label = "已检票",
                            value = (ticketStats?.checked ?: 0).toString(),
                            hint = "已完成核销",
                            modifier = Modifier.weight(1f)
                        )
                        AdminStatCard(
                            label = "已过期/已退",
                            value = "${ticketStats?.expired ?: 0} / ${ticketStats?.refunded ?: 0}",
                            hint = "超时未核验与退票",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                item { SectionTitle("经营概览", "已支付订单与票房收入") }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminStatCard(
                            label = "已支付订单",
                            value = (overview?.paidOrders ?: 0).toString(),
                            hint = "含已完成订单",
                            modifier = Modifier.weight(1f)
                        )
                        AdminStatCard(
                            label = "票房收入",
                            value = (overview?.boxOffice ?: 0.0).money(),
                            hint = "扣除退票金额",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminStatCard(
                            label = "新增用户",
                            value = (overview?.newUsers ?: 0).toString(),
                            hint = "累计注册账号",
                            modifier = Modifier.weight(1f)
                        )
                        AdminStatCard(
                            label = "退票笔数",
                            value = (overview?.refundCount ?: 0).toString(),
                            hint = "退款 ${(overview?.refundAmount ?: 0.0).money()}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val topMovies = state.statistics?.topMovies.orEmpty()
                if (topMovies.isNotEmpty()) {
                    item { SectionTitle("票房榜", "按实收金额排序") }
                    item {
                        SurfaceCard {
                            topMovies.take(5).forEachIndexed { index, movie ->
                                TopMovieRow(rank = index + 1, movie = movie)
                            }
                        }
                    }
                }

                item { SectionTitle("管理模块", "票务、订单、影片与用户") }
                item {
                    SurfaceCard {
                        AdminEntry(
                            icon = Icons.Filled.QrCodeScanner,
                            title = "电子票管理",
                            subtitle = "查询电子票、按票核销与超时过期",
                            onClick = onTickets
                        )
                        AdminEntry(
                            icon = Icons.Filled.ReceiptLong,
                            title = "订单管理",
                            subtitle = "全部订单与过期订单清理",
                            onClick = onOrders
                        )
                        AdminEntry(
                            icon = Icons.Filled.Movie,
                            title = "影片管理",
                            subtitle = "上下架、热门标记与排片统计",
                            onClick = onMovies
                        )
                        AdminEntry(
                            icon = Icons.Filled.People,
                            title = "用户管理",
                            subtitle = "账号查询、启用与禁用",
                            onClick = onUsers
                        )
                    }
                }

                item { SectionTitle("运维操作", "需要管理员权限") }
                item {
                    SurfaceCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "超时未核验电子票自动过期",
                                fontSize = 12.sp,
                                color = CinemaColors.TextSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = viewModel::expireTickets, enabled = !state.busy) {
                                Text("立即处理", fontSize = 11.sp, color = CinemaColors.Info)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "清理过期订单（删除未支付、归档已结束）",
                                fontSize = 12.sp,
                                color = CinemaColors.TextSecondary,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { showCleanup = true }, enabled = !state.busy) {
                                Text("清理", fontSize = 11.sp, color = CinemaColors.Warning)
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "管理员账号：${AppGraph.session.user?.displayName.orEmpty()}",
                            fontSize = 10.sp,
                            color = CinemaColors.TextDim
                        )
                    }
                }
            }
        }
    }

    if (showCleanup) {
        ConfirmDialog(
            title = "清理过期订单",
            text = "将删除无支付/出票记录的未支付过期订单，并把已结束的已支付订单归档为「已完成」。支付、电子票与退款记录完整保留，操作不可撤销。",
            confirmText = "确认清理",
            onConfirm = {
                showCleanup = false
                viewModel.cleanupExpiredOrders()
            },
            onDismiss = { showCleanup = false }
        )
    }
}

@Composable
private fun TopMovieRow(rank: Int, movie: TopMovie) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = rank.toString(),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = if (rank <= 3) CinemaColors.Price else CinemaColors.TextDim,
            modifier = Modifier.width(20.dp)
        )
        Text(
            text = movie.movieTitle ?: "未知影片",
            fontSize = 12.sp,
            color = CinemaColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = "${movie.orders} 单",
            fontSize = 10.sp,
            color = CinemaColors.TextMuted
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = movie.amount.money(),
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = CinemaColors.PriceLight
        )
    }
}
