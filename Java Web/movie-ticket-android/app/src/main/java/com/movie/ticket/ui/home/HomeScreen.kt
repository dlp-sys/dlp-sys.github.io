package com.movie.ticket.ui.home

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.movie.ticket.AppGraph
import com.movie.ticket.data.model.Cinema
import com.movie.ticket.data.model.Movie
import com.movie.ticket.ui.components.EmptyView
import com.movie.ticket.ui.components.LoadingView
import com.movie.ticket.ui.components.MoviePosterCard
import com.movie.ticket.ui.components.PosterImage
import com.movie.ticket.ui.components.RatingStars
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.SectionTitle
import com.movie.ticket.ui.components.SelectChip
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.theme.CinemaColors
import com.movie.ticket.util.durationText
import com.movie.ticket.util.money
import com.movie.ticket.util.movieStatusText
import java.util.Locale

@Composable
fun HomeScreen(
    onMovieClick: (Long) -> Unit,
    onBuy: (Long) -> Unit,
    onCinemaClick: (Long) -> Unit,
    onShowtimes: () -> Unit
) {
    val viewModel: HomeViewModel = viewModel(
        factory = viewModelFactory {
            initializer { HomeViewModel(AppGraph.catalogRepository) }
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    ScreenScaffold(
        title = "星幕观影",
        subtitle = "好电影，不错过每一场",
        actions = {
            IconButton(onClick = viewModel::load) {
                Icon(Icons.Filled.Refresh, contentDescription = "刷新", tint = CinemaColors.TextSecondary)
            }
        },
        message = state.message,
        onMessageShown = viewModel::consumeMessage
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                OutlinedTextField(
                    value = state.keyword,
                    onValueChange = viewModel::setKeyword,
                    placeholder = { Text("搜索片名", fontSize = 13.sp) },
                    singleLine = true,
                    trailingIcon = {
                        IconButton(onClick = viewModel::searchNow) {
                            Icon(Icons.Filled.Search, contentDescription = "搜索", tint = CinemaColors.TextSecondary)
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { viewModel.searchNow() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        SelectChip(
                            text = "全部",
                            selected = state.categoryId == null,
                            onClick = { viewModel.selectCategory(null) }
                        )
                    }
                    items(viewModel.categories) { category ->
                        SelectChip(
                            text = category.second,
                            selected = state.categoryId == category.first,
                            onClick = {
                                viewModel.selectCategory(
                                    if (state.categoryId == category.first) null else category.first
                                )
                            }
                        )
                    }
                }
            }

            val results = state.results
            if (results != null) {
                item {
                    SectionTitle(
                        title = "搜索结果",
                        subtitle = "共 ${results.size} 部",
                        actionText = "清空筛选",
                        onAction = viewModel::resetSearch
                    )
                }
                if (state.searching) {
                    item { LoadingView() }
                } else if (results.isEmpty()) {
                    item { EmptyView("没有符合条件的电影", "试试更换关键词或分类") }
                } else {
                    items(results) { movie ->
                        MovieListRow(
                            movie = movie,
                            onClick = { onMovieClick(movie.id) },
                            onBuy = { onBuy(movie.id) }
                        )
                    }
                }
                return@LazyColumn
            }

            if (state.loading) {
                item { LoadingView(text = "正在加载影片…") }
            } else if (!state.error.isNullOrBlank()) {
                item {
                    EmptyView(
                        title = state.error.orEmpty(),
                        actionText = "重新加载",
                        onAction = viewModel::load
                    )
                }
            } else {
                state.hot.firstOrNull()?.let { featured ->
                    item {
                        FeaturedMovie(featured, onClick = { onMovieClick(featured.id) }, onBuy = { onBuy(featured.id) })
                    }
                }

                item {
                    SectionTitle("正在热映", "实时热映", "全部场次", onShowtimes)
                }
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(state.hot) { movie ->
                            MoviePosterCard(
                                movie = movie,
                                modifier = Modifier.width(136.dp),
                                onClick = { onMovieClick(movie.id) },
                                onBuy = { onBuy(movie.id) }
                            )
                        }
                    }
                }

                if (state.upcoming.isNotEmpty()) {
                    item { SectionTitle("即将上映", "提前锁定想看的那一部") }
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(state.upcoming) { movie ->
                                MoviePosterCard(
                                    movie = movie,
                                    modifier = Modifier.width(136.dp),
                                    onClick = { onMovieClick(movie.id) }
                                )
                            }
                        }
                    }
                }

                if (state.top.isNotEmpty()) {
                    item { SectionTitle("高分电影榜", "8.5 分以上") }
                    items(state.top.size) { index ->
                        RankRow(index, state.top[index], onClick = { onMovieClick(state.top[index].id) })
                    }
                }

                if (state.cinemas.isNotEmpty()) {
                    item { SectionTitle("影院推荐", "营业中影院") }
                    items(state.cinemas) { cinema ->
                        CinemaRow(cinema, onClick = { onCinemaClick(cinema.id) })
                    }
                }
            }
        }
    }
}

@Composable
private fun FeaturedMovie(movie: Movie, onClick: () -> Unit, onBuy: () -> Unit) {
    SurfaceCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PosterImage(
                posterUrl = movie.posterUrl,
                name = movie.name,
                modifier = Modifier
                    .width(104.dp)
                    .height(146.dp)
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = movie.name ?: "未命名影片",
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CinemaColors.TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RatingStars(movie.score, 13.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = String.format(Locale.CHINA, "%.1f", movie.score ?: 0.0),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = CinemaColors.PriceLight
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${movie.duration.durationText()} · ${movieStatusText(movie.status)}",
                    fontSize = 11.sp,
                    color = CinemaColors.TextMuted
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = movie.description ?: "好电影，不错过每一场",
                    fontSize = 11.sp,
                    color = CinemaColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 16.sp
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = onBuy,
                        colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.Price),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                    ) {
                        Text("立即购票", fontSize = 12.sp, color = Color(0xFF1E293B), fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = onClick) {
                        Text("影片详情", fontSize = 12.sp, color = CinemaColors.Info)
                    }
                }
            }
        }
    }
}

@Composable
private fun MovieListRow(movie: Movie, onClick: () -> Unit, onBuy: () -> Unit) {
    SurfaceCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PosterImage(
                posterUrl = movie.posterUrl,
                name = movie.name,
                modifier = Modifier
                    .width(72.dp)
                    .height(100.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = movie.name ?: "未命名影片",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = CinemaColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${movie.duration.durationText()} · ${movie.region ?: "中国"} · ${movieStatusText(movie.status)}",
                    fontSize = 11.sp,
                    color = CinemaColors.TextMuted
                )
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RatingStars(movie.score, 11.dp)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        String.format(Locale.CHINA, "%.1f", movie.score ?: 0.0),
                        fontSize = 11.sp,
                        color = CinemaColors.PriceLight
                    )
                }
            }
            TextButton(onClick = onBuy) {
                Text("购票", color = CinemaColors.PriceLight, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun RankRow(index: Int, movie: Movie, onClick: () -> Unit) {
    SurfaceCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${index + 1}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (index < 3) CinemaColors.PriceLight else CinemaColors.TextMuted
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = movie.name ?: "未命名影片",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CinemaColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${movie.releaseDate?.take(10) ?: "待定"} · ${movie.duration.durationText()}",
                    fontSize = 10.sp,
                    color = CinemaColors.TextMuted
                )
            }
            RatingStars(movie.score, 11.dp)
            Spacer(Modifier.width(6.dp))
            Text(
                String.format(Locale.CHINA, "%.1f", movie.score ?: 0.0),
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = CinemaColors.PriceLight
            )
        }
    }
}

@Composable
private fun CinemaRow(cinema: Cinema, onClick: () -> Unit) {
    SurfaceCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Filled.LocationOn,
                contentDescription = null,
                tint = CinemaColors.Primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    cinema.name ?: "影院",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = CinemaColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    cinema.address ?: "地址待补充",
                    fontSize = 11.sp,
                    color = CinemaColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!cinema.phone.isNullOrBlank()) {
                    Text(cinema.phone.orEmpty(), fontSize = 10.sp, color = CinemaColors.TextDim)
                }
            }
            Text("场次", fontSize = 11.sp, color = CinemaColors.Info)
        }
    }
}
