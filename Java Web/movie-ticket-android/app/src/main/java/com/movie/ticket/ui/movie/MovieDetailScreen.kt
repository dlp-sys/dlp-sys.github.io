package com.movie.ticket.ui.movie

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.movie.ticket.AppGraph
import com.movie.ticket.data.model.Review
import com.movie.ticket.data.model.Schedule
import com.movie.ticket.ui.components.DividerLine
import com.movie.ticket.ui.components.EmptyView
import com.movie.ticket.ui.components.ErrorView
import com.movie.ticket.ui.components.LoadingView
import com.movie.ticket.ui.components.PosterImage
import com.movie.ticket.ui.components.RatingStars
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.SectionTitle
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.theme.CinemaColors
import com.movie.ticket.util.dateText
import com.movie.ticket.util.dateTimeText
import com.movie.ticket.util.durationText
import com.movie.ticket.util.money
import com.movie.ticket.util.movieStatusText
import com.movie.ticket.util.timeText
import java.util.Locale

@Composable
fun MovieDetailScreen(
    movieId: Long,
    onBack: () -> Unit,
    onBuy: (Long) -> Unit,
    onSeat: (Long) -> Unit,
    onShowtimes: () -> Unit,
    onLogin: () -> Unit
) {
    val viewModel: MovieDetailViewModel = viewModel(
        key = "movie-$movieId",
        factory = viewModelFactory {
            initializer {
                MovieDetailViewModel(
                    repository = AppGraph.catalogRepository,
                    session = AppGraph.session,
                    movieId = movieId
                )
            }
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val loggedIn = AppGraph.session.isLoggedIn

    var rating by remember { mutableIntStateOf(5) }
    var content by remember { mutableStateOf("") }

    LaunchedEffect(state.publishVersion) {
        if (state.publishVersion > 0) {
            content = ""
            rating = 5
        }
    }

    ScreenScaffold(
        title = state.movie?.name ?: "影片详情",
        subtitle = state.movie?.originalName,
        onBack = onBack,
        message = state.message,
        onMessageShown = viewModel::consumeMessage
    ) { padding ->
        val movie = state.movie
        when {
            state.loading -> LoadingView(Modifier.padding(padding))
            state.error != null -> ErrorView(state.error.orEmpty(), onRetry = viewModel::load)
            movie == null -> EmptyView("影片不存在或已下架")
            else -> LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    SurfaceCard {
                        Row {
                            PosterImage(
                                posterUrl = movie.posterUrl,
                                name = movie.name,
                                modifier = Modifier
                                    .width(112.dp)
                                    .height(158.dp)
                            )
                            Spacer(Modifier.width(14.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    movie.name ?: "未命名影片",
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = CinemaColors.TextPrimary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    movie.originalName ?: movieStatusText(movie.status),
                                    fontSize = 11.sp,
                                    color = CinemaColors.TextMuted
                                )
                                Spacer(Modifier.height(8.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    RatingStars(movie.score, 14.dp)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        String.format(Locale.CHINA, "%.1f", movie.score ?: 0.0),
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CinemaColors.PriceLight
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                Text("导演：${movie.director ?: "待定"}", fontSize = 11.sp, color = CinemaColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("主演：${movie.actors ?: "待定"}", fontSize = 11.sp, color = CinemaColors.TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "${movie.duration.durationText()} · ${movie.language ?: "普通话"} · ${movie.region ?: "中国"}",
                                    fontSize = 11.sp,
                                    color = CinemaColors.TextMuted
                                )
                                Text("上映：${movie.releaseDate.dateText()}", fontSize = 11.sp, color = CinemaColors.TextMuted)
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onBuy(movie.id) },
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.Price),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("选座购票", color = Color(0xFF1E293B), fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = viewModel::toggleFavorite,
                                enabled = !state.favoriteLoading
                            ) {
                                Text(
                                    if (state.favorited) "♥ 已收藏" else "♡ 收藏",
                                    fontSize = 12.sp,
                                    color = if (state.favorited) CinemaColors.Danger else CinemaColors.TextSecondary
                                )
                            }
                            OutlinedButton(
                                onClick = viewModel::toggleWish,
                                enabled = !state.favoriteLoading
                            ) {
                                Text(
                                    if (state.wished) "★ 已想看" else "☆ 想看",
                                    fontSize = 12.sp,
                                    color = if (state.wished) CinemaColors.PriceLight else CinemaColors.TextSecondary
                                )
                            }
                        }
                    }
                }

                item {
                    SurfaceCard {
                        SectionTitle("剧情简介")
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = movie.description ?: "暂无剧情简介",
                            fontSize = 12.sp,
                            color = CinemaColors.TextSecondary,
                            lineHeight = 19.sp
                        )
                    }
                }

                item {
                    SectionTitle("近期场次", "点击直接选座", "查看全部", onShowtimes)
                }
                if (state.schedules.isEmpty()) {
                    item { EmptyView("暂无可售场次", "该影片近期暂无排片") }
                } else {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(state.schedules) { schedule ->
                                ScheduleMiniCard(schedule, onClick = { onSeat(schedule.id) })
                            }
                        }
                    }
                }

                item {
                    DividerLine()
                    SectionTitle(
                        "观众评价",
                        "共 ${state.reviewTotal} 条已通过评价"
                    )
                }

                if (loggedIn) {
                    item {
                        SurfaceCard {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("发表评价", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = CinemaColors.TextPrimary)
                                Spacer(Modifier.weight(1f))
                                Row {
                                    repeat(5) { index ->
                                        Icon(
                                            imageVector = Icons.Filled.Star,
                                            contentDescription = "评分 ${index + 1}",
                                            tint = if (index < rating) CinemaColors.Price else CinemaColors.TextDim,
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clickable { rating = index + 1 }
                                                .padding(3.dp)
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = content,
                                onValueChange = { if (it.length <= 500) content = it },
                                placeholder = { Text("分享你的观影感受（5~500 字）", fontSize = 12.sp) },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("每位用户每部电影仅可评价一次", fontSize = 10.sp, color = CinemaColors.TextDim)
                                Spacer(Modifier.weight(1f))
                                Button(
                                    onClick = { viewModel.publishReview(rating, content) },
                                    enabled = !state.publishing,
                                    colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.Primary)
                                ) {
                                    Text(if (state.publishing) "提交中…" else "提交评价", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                } else {
                    item {
                        SurfaceCard(onClick = onLogin) {
                            Text("登录后即可发表评价并点赞", fontSize = 12.sp, color = CinemaColors.Info)
                        }
                    }
                }

                if (state.reviews.isEmpty() && !state.reviewsLoading) {
                    item { EmptyView("暂无评价", "成为第一个评价这部电影的观众吧") }
                } else {
                    items(state.reviews) { review ->
                        ReviewRow(
                            review = review,
                            onLike = { viewModel.likeReview(review.id) }
                        )
                    }
                }

                if (state.reviews.size < state.reviewTotal) {
                    item {
                        TextButton(
                            onClick = { viewModel.loadReviews(reset = false) },
                            enabled = !state.reviewsLoading,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                if (state.reviewsLoading) "加载中…" else "加载更多评价",
                                fontSize = 12.sp,
                                color = CinemaColors.Info
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleMiniCard(schedule: Schedule, onClick: () -> Unit) {
    SurfaceCard(modifier = Modifier.width(168.dp), onClick = onClick) {
        Text(
            text = schedule.startTime.timeText(),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = CinemaColors.PriceLight
        )
        Text(
            text = "${schedule.cinemaName ?: "影院"} · ${schedule.hallName ?: "影厅"}",
            fontSize = 10.sp,
            color = CinemaColors.TextMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "余 ${schedule.availableSeats ?: 0} 座",
                fontSize = 10.sp,
                color = CinemaColors.TextSecondary
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = schedule.price.money(),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = CinemaColors.PriceLight
            )
        }
    }
}

@Composable
private fun ReviewRow(review: Review, onLike: () -> Unit) {
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(CinemaColors.Primary.copy(alpha = 0.25f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = (review.nickname ?: review.username ?: "影").take(1).uppercase(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = CinemaColors.TextPrimary
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = review.nickname ?: review.username ?: "匿名用户",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CinemaColors.TextPrimary
                )
                Text(
                    text = review.createTime.dateTimeText(),
                    fontSize = 10.sp,
                    color = CinemaColors.TextDim
                )
            }
            RatingStars((review.rating ?: 0).toDouble(), 10.dp)
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = review.content.orEmpty(),
            fontSize = 12.sp,
            color = CinemaColors.TextSecondary,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(6.dp))
        TextButton(
            onClick = onLike,
            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
        ) {
            Text(
                text = "赞 ${review.likeCount ?: 0}",
                fontSize = 11.sp,
                color = if (review.likedByMe == true) CinemaColors.Primary else CinemaColors.TextMuted
            )
        }
    }
}
