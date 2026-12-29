package com.movie.ticket.ui.profile

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.movie.ticket.AppGraph
import com.movie.ticket.ui.components.EmptyView
import com.movie.ticket.ui.components.ErrorView
import com.movie.ticket.ui.components.InfoRow
import com.movie.ticket.ui.components.LoadingView
import com.movie.ticket.ui.components.LoginRequired
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.SectionTitle
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.theme.CinemaColors
import com.movie.ticket.util.dateTimeText

@Composable
fun MemberScreen(onBack: () -> Unit, onLogin: () -> Unit) {
    if (!AppGraph.session.isLoggedIn) {
        ScreenScaffold(title = "会员与积分", onBack = onBack) { padding ->
            Column(Modifier.padding(padding)) {
                LoginRequired(onLogin = onLogin)
            }
        }
        return
    }
    val viewModel: MemberViewModel = viewModel(
        factory = viewModelFactory { initializer { MemberViewModel(AppGraph.authRepository) } }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val member = state.member

    ScreenScaffold(
        title = "会员与积分",
        subtitle = "等级权益与积分流水",
        onBack = onBack,
        actions = {
            TextButton(onClick = viewModel::load) {
                Text("刷新", fontSize = 12.sp, color = CinemaColors.Info)
            }
        }
    ) { padding ->
        when {
            state.loading -> LoadingView(Modifier.padding(padding))
            state.error != null -> ErrorView(state.error.orEmpty(), onRetry = viewModel::load)
            member == null -> EmptyView("暂无会员信息")
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    SurfaceCard {
                        Text(
                            text = member.levelName ?: "普通会员",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = CinemaColors.PriceLight
                        )
                        Text(
                            text = member.levelCode ?: "",
                            fontSize = 10.sp,
                            color = CinemaColors.TextMuted
                        )
                        Spacer(Modifier.height(10.dp))
                        Row {
                            Column(Modifier.weight(1f)) {
                                Text("购票折扣", fontSize = 10.sp, color = CinemaColors.TextMuted)
                                Text(
                                    text = member.discountRate?.let { "$it 折" } ?: "-",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CinemaColors.TextPrimary
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text("成长值", fontSize = 10.sp, color = CinemaColors.TextMuted)
                                Text(
                                    text = "${member.growthValue ?: 0}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CinemaColors.TextPrimary
                                )
                            }
                            Column(Modifier.weight(1f)) {
                                Text("可用积分", fontSize = 10.sp, color = CinemaColors.TextMuted)
                                Text(
                                    text = "${member.balance ?: 0}",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CinemaColors.PriceLight
                                )
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = member.benefits ?: "持续购票累计成长值可解锁更高等级与专属权益",
                            fontSize = 11.sp,
                            color = CinemaColors.TextSecondary,
                            lineHeight = 16.sp
                        )
                    }
                }

                item { SectionTitle("积分统计") }
                item {
                    SurfaceCard {
                        InfoRow("累计获取", "${member.totalEarned ?: 0}")
                        InfoRow("累计消耗", "${member.totalUsed ?: 0}")
                        InfoRow("当前余额", "${member.balance ?: 0}", CinemaColors.PriceLight)
                    }
                }

                item { SectionTitle("最近积分流水") }
                val records = member.recentRecords.orEmpty()
                if (records.isEmpty()) {
                    item { EmptyView("暂无积分流水") }
                } else {
                    items(records.size) { index ->
                        val record = records[index]
                        SurfaceCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = when (record.changeType) {
                                        1 -> "获取"
                                        2 -> "消耗"
                                        3 -> "过期"
                                        4 -> "退款扣回"
                                        else -> "变动"
                                    },
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CinemaColors.TextPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = record.remark ?: record.bizType ?: "",
                                    fontSize = 10.sp,
                                    color = CinemaColors.TextMuted,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if ((record.changeValue ?: 0) >= 0) {
                                        "+${record.changeValue ?: 0}"
                                    } else {
                                        "${record.changeValue ?: 0}"
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if ((record.changeValue ?: 0) >= 0) CinemaColors.Success else CinemaColors.Danger
                                )
                            }
                            Row {
                                Text(
                                    text = record.createTime.dateTimeText(),
                                    fontSize = 9.sp,
                                    color = CinemaColors.TextDim,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "余额 ${record.balanceAfter ?: 0}",
                                    fontSize = 9.sp,
                                    color = CinemaColors.TextDim
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
