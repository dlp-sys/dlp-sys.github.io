package com.movie.ticket.ui.showtime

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.movie.ticket.data.model.Schedule
import com.movie.ticket.ui.components.EmptyView
import com.movie.ticket.ui.components.LoadingView
import com.movie.ticket.ui.components.PosterImage
import com.movie.ticket.ui.components.ScreenScaffold
import com.movie.ticket.ui.components.SelectChip
import com.movie.ticket.ui.components.SurfaceCard
import com.movie.ticket.ui.theme.CinemaColors
import com.movie.ticket.util.apiValue
import com.movie.ticket.util.dateChipLabel
import com.movie.ticket.util.durationText
import com.movie.ticket.util.money
import com.movie.ticket.util.scheduleStatusText
import com.movie.ticket.util.timeText
import com.movie.ticket.util.upcomingDates

@Composable
fun ShowtimesScreen(
    initialMovieId: Long?,
    initialCinemaId: Long?,
    onBack: () -> Unit,
    onSeat: (Long) -> Unit
) {
    val viewModel: ShowtimesViewModel = viewModel(
        key = "showtimes-${initialMovieId ?: 0}-${initialCinemaId ?: 0}",
        factory = viewModelFactory {
            initializer {
                ShowtimesViewModel(
                    repository = AppGraph.catalogRepository,
                    initialMovieId = initialMovieId,
                    initialCinemaId = initialCinemaId
                )
            }
        }
    )
    val state by viewModel.state.collectAsStateWithLifecycle()
    val dates = remember { upcomingDates(7) }

    val visibleSchedules = remember(state.schedules, state.timeRange, state.priceSort) {
        var list = state.schedules.filter { schedule ->
            if (state.timeRange == "all") return@filter true
            val hour = schedule.startTime?.replace('T', ' ')?.takeIf { it.length >= 13 }
                ?.substring(11, 13)?.toIntOrNull() ?: return@filter true
            when (state.timeRange) {
                "morning" -> hour < 12
                "afternoon" -> hour in 12..17
                else -> hour >= 18
            }
        }
        list = when (state.priceSort) {
            "asc" -> list.sortedBy { it.price ?: 0.0 }
            "desc" -> list.sortedByDescending { it.price ?: 0.0 }
            else -> list
        }
        list
    }

    ScreenScaffold(
        title = "排片场次",
        subtitle = "按日期、影院、影片与时段筛选",
        onBack = onBack,
        actions = {
            TextButton(onClick = viewModel::load) {
                Text("刷新", fontSize = 12.sp, color = CinemaColors.Info)
            }
        },
        message = state.message,
        onMessageShown = viewModel::consumeMessage
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SurfaceCard {
                    Text("日期", fontSize = 12.sp, color = CinemaColors.TextMuted)
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            SelectChip(
                                text = "全部",
                                selected = state.date == null,
                                onClick = { viewModel.selectDate(null) }
                            )
                        }
                        itemsIndexed(dates) { index, date ->
                            val (label, week) = dateChipLabel(index, date)
                            val value = date.apiValue()
                            SelectChip(
                                text = "$label $week",
                                selected = state.date == value,
                                onClick = {
                                    viewModel.selectDate(if (state.date == value) null else value)
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val cinemaOptions = listOf<Pair<Long?, String>>(null to "全部影院") +
                            state.cinemas.map { it.id to (it.name ?: "影院") }
                        val currentCinema = cinemaOptions.firstOrNull { it.first == state.cinemaId }?.second
                            ?: "全部影院"
                        DropdownSelector(
                            text = currentCinema,
                            options = cinemaOptions,
                            onSelect = viewModel::selectCinema,
                            modifier = Modifier.weight(1f)
                        )
                        val movieOptions = listOf<Pair<Long?, String>>(null to "全部影片") +
                            state.movies.map { it.id to (it.name ?: "影片") }
                        val currentMovie = movieOptions.firstOrNull { it.first == state.movieId }?.second
                            ?: "全部影片"
                        DropdownSelector(
                            text = currentMovie,
                            options = movieOptions,
                            onSelect = viewModel::selectMovie,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SelectChip("全部时段", state.timeRange == "all") { viewModel.setTimeRange("all") }
                        SelectChip("上午", state.timeRange == "morning") { viewModel.setTimeRange("morning") }
                        SelectChip("下午", state.timeRange == "afternoon") { viewModel.setTimeRange("afternoon") }
                        SelectChip("晚间", state.timeRange == "night") { viewModel.setTimeRange("night") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SelectChip("默认排序", state.priceSort == "default") { viewModel.setPriceSort("default") }
                        SelectChip("价格↑", state.priceSort == "asc") { viewModel.setPriceSort("asc") }
                        SelectChip("价格↓", state.priceSort == "desc") { viewModel.setPriceSort("desc") }
                        Spacer(Modifier.weight(1f))
                        TextButton(onClick = viewModel::reset) {
                            Text("重置", fontSize = 12.sp, color = CinemaColors.TextMuted)
                        }
                    }
                }
            }

            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "共 ${visibleSchedules.size} 场可售场次",
                        fontSize = 12.sp,
                        color = CinemaColors.TextSecondary
                    )
                    Spacer(Modifier.weight(1f))
                    Text("时段/价格在结果内筛选", fontSize = 10.sp, color = CinemaColors.TextDim)
                }
            }

            if (state.loading) {
                item { LoadingView() }
            } else if (state.error != null) {
                item { EmptyView(state.error.orEmpty(), actionText = "重新加载", onAction = viewModel::load) }
            } else if (visibleSchedules.isEmpty()) {
                item { EmptyView("暂无符合条件的场次", "试试切换日期或清空筛选条件") }
            } else {
                items(visibleSchedules) { schedule ->
                    ScheduleCard(
                        schedule = schedule,
                        onSeat = { onSeat(schedule.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ScheduleCard(schedule: Schedule, onSeat: () -> Unit) {
    SurfaceCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PosterImage(
                posterUrl = schedule.posterUrl,
                name = schedule.movieName,
                modifier = Modifier
                    .width(62.dp)
                    .height(88.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = schedule.movieName ?: "影片",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = CinemaColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "${schedule.cinemaName ?: "影院"} · ${schedule.hallName ?: "影厅"} · ${schedule.seatType ?: "普通厅"}",
                    fontSize = 11.sp,
                    color = CinemaColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = schedule.startTime.timeText(),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = CinemaColors.PriceLight
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = schedule.startTime?.take(10) ?: "",
                        fontSize = 10.sp,
                        color = CinemaColors.TextDim
                    )
                }
                Text(
                    text = "${schedule.duration.durationText()} · 余票 ${schedule.availableSeats ?: 0}/${schedule.totalSeats ?: 0} · ${scheduleStatusText(schedule.status)}",
                    fontSize = 10.sp,
                    color = CinemaColors.TextMuted
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = schedule.price.money(),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = CinemaColors.PriceLight
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onSeat,
                    enabled = schedule.status == 1 && (schedule.availableSeats ?: 0) > 0,
                    colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.Primary),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = if (schedule.status == 1 && (schedule.availableSeats ?: 0) > 0) "选座" else "不可购",
                        fontSize = 11.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun DropdownSelector(
    text: String,
    options: List<Pair<Long?, String>>,
    onSelect: (Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(
            onClick = { expanded = true },
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Text(
                text = text,
                fontSize = 11.sp,
                color = CinemaColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = {
                        Text(
                            option.second,
                            fontSize = 12.sp,
                            color = if (option.first == null) CinemaColors.TextMuted else CinemaColors.TextPrimary
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(option.first)
                    }
                )
            }
        }
    }
}
