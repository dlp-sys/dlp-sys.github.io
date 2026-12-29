package com.movie.ticket.ui.favorite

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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import com.movie.ticket.ui.components.EmptyView
import com.movie.ticket.ui.components.LoadingView
import com.movie.ticket.ui.components.LoginRequired
import com.movie.ticket.ui.components.PosterImage
import com.movie.ticket.ui.components.RatingStars
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.theme.CinemaColors
import com.movie.ticket.util.dateText
import com.movie.ticket.util.dateTimeText
import com.movie.ticket.util.movieStatusText

@Composable
fun FavoritesScreen(
    onBack: () -> Unit,
    onMovieClick: (Long) -> Unit,
    onBuy: (Long) -> Unit,
    onShowtimes: () -> Unit,
    onLogin: () -> Unit
) {
    if (!AppGraph.session.isLoggedIn) {
        ScreenScaffold(title = "我的收藏", onBack = onBack) { padding ->
            Column(Modifier.padding(padding)) {
                LoginRequired(onLogin = onLogin, message = "登录后查看收藏与想看")
            }
        }
        return
    }

    val viewModel: FavoritesViewModel = viewModel(
        factory = viewModelFactory { initializer { FavoritesViewModel(AppGraph.catalogRepository) } }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    ScreenScaffold(
        title = "我的收藏",
        subtitle = "收藏与想看的影片，随时回来购票",
        onBack = onBack,
        actions = {
            TextButton(onClick = onShowtimes) {
                Text("去购票", fontSize = 12.sp, color = CinemaColors.Info)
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
            TabRow(
                selectedTabIndex = state.tab,
                containerColor = CinemaColors.Page,
                contentColor = CinemaColors.TextPrimary
            ) {
                Tab(
                    selected = state.tab == 0,
                    onClick = { viewModel.setTab(0) },
                    text = { Text("我的收藏", fontSize = 13.sp) }
                )
                Tab(
                    selected = state.tab == 1,
                    onClick = { viewModel.setTab(1) },
                    text = { Text("想看", fontSize = 13.sp) }
                )
            }

            when {
                state.loading && state.list.isEmpty() -> LoadingView()
                state.list.isEmpty() -> EmptyView(
                    if (state.tab == 0) "还没有收藏任何影片" else "还没有想看的影片",
                    if (state.tab == 0) "在电影详情页点击「收藏」，喜欢的影片会出现在这里" else "在电影详情页点击「想看」，上映时更容易找到",
                    actionText = "去发现好片",
                    onAction = onShowtimes
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.list.size) { index ->
                        val item = state.list[index]
                        SurfaceCard(onClick = { onMovieClick(item.movieId) }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PosterImage(
                                    posterUrl = item.posterUrl,
                                    name = item.movieName,
                                    modifier = Modifier
                                        .width(66.dp)
                                        .height(94.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        text = item.movieName ?: "影片",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CinemaColors.TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        RatingStars(item.score, 10.dp)
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = String.format(java.util.Locale.CHINA, "%.1f", item.score ?: 0.0),
                                            fontSize = 10.sp,
                                            color = CinemaColors.PriceLight
                                        )
                                    }
                                    Text(
                                        text = "${movieStatusText(item.status)} · 上映 ${item.releaseDate.dateText()}",
                                        fontSize = 10.sp,
                                        color = CinemaColors.TextMuted
                                    )
                                    Text(
                                        text = "${if (state.tab == 0) "收藏于" else "想看标记于"} ${(item.markTime ?: item.createTime).dateTimeText()}",
                                        fontSize = 9.sp,
                                        color = CinemaColors.TextDim
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Button(
                                        onClick = { onBuy(item.movieId) },
                                        enabled = item.status != 2,
                                        colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.Primary),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 3.dp)
                                    ) {
                                        Text("购票", fontSize = 10.sp)
                                    }
                                    TextButton(
                                        onClick = { viewModel.remove(item) },
                                        enabled = state.removingId == null
                                    ) {
                                        Text(
                                            if (state.tab == 0) "取消收藏" else "取消想看",
                                            fontSize = 9.sp,
                                            color = CinemaColors.Danger,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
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
