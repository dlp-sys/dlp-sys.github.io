package com.movie.ticket.ui.admin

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
import com.movie.ticket.data.model.AdminMovie
import com.movie.ticket.ui.components.EmptyView
import com.movie.ticket.ui.components.LoadingView
import com.movie.ticket.ui.components.PosterImage
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.SelectChip
import com.movie.ticket.ui.components.StatusChip
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.order.ConfirmDialog
import com.movie.ticket.ui.theme.CinemaColors
import com.movie.ticket.util.dateText
import com.movie.ticket.util.durationText
import com.movie.ticket.util.movieStatusText
import java.time.LocalDate

/**
 * 管理员影片管理：影片查询、上下架与热门标记。
 */
@Composable
fun AdminMovieScreen(
    onBack: () -> Unit,
    onLogin: () -> Unit
) {
    if (!adminAccess()) {
        AdminDenied(title = "影片管理", onBack = onBack, onLogin = onLogin)
        return
    }

    val viewModel: AdminMoviesViewModel = viewModel(
        factory = viewModelFactory { initializer { AdminMoviesViewModel(AppGraph.adminRepository) } }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.load(reset = true) }

    // 下映属破坏性操作，需二次确认
    var offlineTarget by remember { mutableStateOf<AdminMovie?>(null) }

    val tabs = listOf(
        null to "全部",
        1 to "热映中",
        0 to "待上映",
        2 to "已下映"
    )

    ScreenScaffold(
        title = "影片管理",
        subtitle = "共 ${state.total} 部影片",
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
                    placeholder = "搜索影片名称",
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
                state.loading && state.movies.isEmpty() -> LoadingView()
                !state.error.isNullOrBlank() && state.movies.isEmpty() ->
                    EmptyView(state.error.orEmpty(), actionText = "重新加载", onAction = { viewModel.load(true) })
                state.movies.isEmpty() -> EmptyView("暂无影片", "可在管理端新增影片后在此维护")
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.movies) { movie ->
                        MovieCard(
                            movie = movie,
                            busy = state.busyId == movie.id,
                            onStatus = { status -> viewModel.updateStatus(movie, status) },
                            onHot = { hot -> viewModel.updateHot(movie, hot) },
                            onRequestOffline = { offlineTarget = movie }
                        )
                    }
                    item {
                        AdminLoadMore(
                            visible = state.movies.size < state.total,
                            onClick = { viewModel.load(reset = false) }
                        )
                    }
                }
            }
        }
    }

    offlineTarget?.let { movie ->
        ConfirmDialog(
            title = "下映影片",
            text = "确认将《${movie.name}》设为「已下映」吗？已排片场次不会自动停售，需在管理端单独处理。",
            confirmText = "确认下映",
            onConfirm = {
                viewModel.updateStatus(movie, 2)
                offlineTarget = null
            },
            onDismiss = { offlineTarget = null }
        )
    }
}

@Composable
private fun MovieCard(
    movie: AdminMovie,
    busy: Boolean,
    onStatus: (Int) -> Unit,
    onHot: (Int) -> Unit,
    onRequestOffline: () -> Unit
) {
    SurfaceCard {
        Row {
            PosterImage(
                posterUrl = movie.posterUrl,
                name = movie.name,
                modifier = Modifier
                    .width(54.dp)
                    .height(76.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = movie.name ?: "未命名影片",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = CinemaColors.TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (movie.hot == 1) {
                        Spacer(Modifier.width(6.dp))
                        StatusChip("热门", CinemaColors.Price)
                    }
                }
                Text(
                    text = "${movie.categoryName ?: "未分类"} · ${movieStatusText(movie.status)}",
                    fontSize = 11.sp,
                    color = CinemaColors.TextMuted
                )
                Text(
                    text = "评分 ${String.format(java.util.Locale.CHINA, "%.1f", movie.score ?: 0.0)} · " +
                        "${movie.duration.durationText()} · 上映 ${movie.releaseDate.dateText()}",
                    fontSize = 10.sp,
                    color = CinemaColors.TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "排片 ${movie.scheduleCount} · 收藏 ${movie.favoriteCount} · " +
                        "想看 ${movie.wishCount} · 评价 ${movie.reviewCount}",
                    fontSize = 9.sp,
                    color = CinemaColors.TextDim,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (movie.expired == true) movie.expireReason ?: "已过期" else "正常在售",
                fontSize = 9.sp,
                color = if (movie.expired == true) CinemaColors.Warning else CinemaColors.TextDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = { onHot(if (movie.hot == 1) 0 else 1) }, enabled = !busy) {
                Text(
                    text = if (movie.hot == 1) "取消热门" else "设为热门",
                    fontSize = 11.sp,
                    color = CinemaColors.Price
                )
            }
            when {
                // 热映中：只能下映
                movie.status == 1 -> TextButton(onClick = onRequestOffline, enabled = !busy) {
                    Text("下映", fontSize = 11.sp, color = CinemaColors.Danger)
                }

                // 上映日期已过：后端拒绝上架，避免无效按钮
                releaseDateExpired(movie.releaseDate) -> Text(
                    text = "上映日期已过，无法上架",
                    fontSize = 9.sp,
                    color = CinemaColors.TextDim
                )

                else -> {
                    if (movie.status == 2) {
                        TextButton(onClick = { onStatus(0) }, enabled = !busy) {
                            Text("设为待上映", fontSize = 10.sp, color = CinemaColors.Info)
                        }
                        TextButton(onClick = { onStatus(1) }, enabled = !busy) {
                            Text("重新上架", fontSize = 10.sp, color = CinemaColors.Success)
                        }
                    } else {
                        // 待上映：可上架为热映，也可提前撤档
                        TextButton(onClick = { onStatus(1) }, enabled = !busy) {
                            Text("上架热映", fontSize = 10.sp, color = CinemaColors.Success)
                        }
                        TextButton(onClick = onRequestOffline, enabled = !busy) {
                            Text("下映", fontSize = 10.sp, color = CinemaColors.Danger)
                        }
                    }
                }
            }
        }
    }
}

/** 上映日期是否已过（后端对已过上映日期的影片拒绝上架） */
private fun releaseDateExpired(releaseDate: String?): Boolean {
    val value = releaseDate?.take(10) ?: return false
    val date = runCatching { LocalDate.parse(value) }.getOrNull() ?: return false
    return date.isBefore(LocalDate.now())
}
