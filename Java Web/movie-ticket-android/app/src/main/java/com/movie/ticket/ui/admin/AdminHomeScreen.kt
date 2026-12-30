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
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Undo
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
    onUsers: () -> Unit,
    onRefunds: () -> Unit,
    onSchedules: () -> Unit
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

    val ticketStats = state.ticketStats
    val overview = state.statistics?.overview

    // 统计失败时用「—」展示，避免 0 被误读为真实经营数据
    fun statValue(value: Any?): String = if (state.statisticsFailed) "—" else value?.toString() ?: "—"
    fun statMoney(value: Double?): String = if (state.statisticsFailed) "—" else value.money()

    ScreenScaffold(
        title = "管理后台",
        subtitle = if (state.cinemaId != null) {
            "影院管理员 · ${state.cinemaName ?: "本影院"} · 仅本影院数据"
        } else {
            "验票核销与运营数据管理"
        },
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
                            label = "已过期",
                            value = (ticketStats?.expired ?: 0).toString(),
                            hint = "超时未核验",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminStatCard(
                            label = "已退票",
                            value = (ticketStats?.refunded ?: 0).toString(),
                            hint = "已退款电子票",
                            modifier = Modifier.weight(1f)
                        )
                        AdminStatCard(
                            label = "待出票",
                            value = (ticketStats?.pendingIssue ?: 0).toString(),
                            hint = "出票异常需排查",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 影院管理员：只展示本影院统计，并说明权限差异
                if (state.cinemaId != null) {
                    item {
                        SurfaceCard {
                            Text(
                                text = "当前为影院管理员，仅展示本影院场次的电子票、订单、排片与退票；全局统计与批量运维仅全域管理员可用。",
                                fontSize = 10.sp,
                                color = CinemaColors.TextMuted,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }

                // 经营概览与票房榜为全局数据，仅全域管理员可见
                if (state.cinemaId == null) {
                    item { SectionTitle("经营概览", "已支付订单与票房收入") }
                    if (state.statisticsFailed) {
                        item {
                            SurfaceCard {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "经营概览加载失败，当前显示「—」",
                                        fontSize = 11.sp,
                                        color = CinemaColors.Warning,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = viewModel::load) {
                                        Text("重新加载", fontSize = 11.sp, color = CinemaColors.Info)
                                    }
                                }
                            }
                        }
                    }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminStatCard(
                            label = "已支付订单",
                            value = statValue(overview?.paidOrders),
                            hint = "含已完成订单",
                            modifier = Modifier.weight(1f)
                        )
                        AdminStatCard(
                            label = "票房收入",
                            value = statMoney(overview?.boxOffice),
                            hint = "扣除退票金额",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        AdminStatCard(
                            label = "注册用户",
                            value = statValue(overview?.newUsers),
                            hint = "累计注册账号",
                            modifier = Modifier.weight(1f)
                        )
                        AdminStatCard(
                            label = "退票笔数",
                            value = statValue(overview?.refundCount),
                            hint = if (state.statisticsFailed) "退款金额 —" else "退款 ${(overview?.refundAmount ?: 0.0).money()}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                val topMovies = state.statistics?.topMovies.orEmpty()
                if (state.cinemaId == null && topMovies.isNotEmpty()) {
                    item { SectionTitle("票房榜", "按实收金额排序") }
                    item {
                        SurfaceCard {
                            topMovies.take(5).forEachIndexed { index, movie ->
                                TopMovieRow(rank = index + 1, movie = movie)
                            }
                        }
                    }
                }
                }

                item {
                    SectionTitle(
                        "管理模块",
                        if (state.cinemaId != null) "票务、订单与排片" else "票务、订单、影片与用户"
                    )
                }
                item {
                    SurfaceCard {
                        AdminEntry(
                            icon = Icons.Filled.QrCodeScanner,
                            title = "电子票管理",
                            subtitle = if (state.cinemaId != null) {
                                "本影院电子票查询与核销"
                            } else {
                                "查询电子票、按票核销与超时过期"
                            },
                            onClick = onTickets
                        )
                        AdminEntry(
                            icon = Icons.Filled.ReceiptLong,
                            title = "订单管理",
                            subtitle = if (state.cinemaId != null) {
                                "本影院订单查询"
                            } else {
                                "全部订单与过期订单清理"
                            },
                            onClick = onOrders
                        )
                        AdminEntry(
                            icon = Icons.Filled.Undo,
                            title = "退款审核",
                            subtitle = "退票申请通过、驳回与退款处理",
                            onClick = onRefunds
                        )
                        AdminEntry(
                            icon = Icons.Filled.EventNote,
                            title = "排片查询",
                            subtitle = "按日期查看场次、上座与订单",
                            onClick = onSchedules
                        )
                        // 影片上下架与用户启禁用属总部职能，影院管理员不展示
                        if (state.cinemaId == null) {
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
                }

                // 批量运维会影响全影院数据，仅全域管理员可见
                if (state.cinemaId == null) {
                    item { SectionTitle("运维操作", "仅全域管理员可用") }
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
                                TextButton(onClick = viewModel::previewCleanup, enabled = !state.busy) {
                                    Text("清理", fontSize = 11.sp, color = CinemaColors.Warning)
                                }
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
                            text = if (state.cinemaId != null) {
                                "管理员账号：${AppGraph.session.user?.displayName.orEmpty()} · " +
                                    (state.cinemaName ?: "影院 #${state.cinemaId}")
                            } else {
                                "管理员账号：${AppGraph.session.user?.displayName.orEmpty()} · 全域管理员"
                            },
                            fontSize = 10.sp,
                            color = CinemaColors.TextDim
                        )
                    }
                }
            }
        }
    }

    if (state.preview != null) {
        ConfirmDialog(
            title = "清理过期订单",
            text = (state.previewTip ?: "确认清理过期订单吗？") +
                "\n\n将删除无支付/出票记录的未支付过期订单，并把已结束的已支付订单归档为「已完成」，操作不可撤销。",
            confirmText = "确认清理",
            onConfirm = viewModel::confirmCleanup,
            onDismiss = viewModel::dismissPreview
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
