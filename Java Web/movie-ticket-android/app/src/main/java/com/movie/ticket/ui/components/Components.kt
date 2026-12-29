package com.movie.ticket.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.movie.ticket.data.model.Movie
import com.movie.ticket.ui.theme.CinemaColors
import com.movie.ticket.util.generateQrBitmap
import com.movie.ticket.util.money
import com.movie.ticket.util.movieStatusText
import com.movie.ticket.util.orderStatusText
import com.movie.ticket.util.resolveImageUrl
import com.movie.ticket.util.ticketStatusText

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenScaffold(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    message: String? = null,
    onMessageShown: () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(message) {
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            onMessageShown()
        }
    }
    Scaffold(
        containerColor = CinemaColors.Page,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = title,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = CinemaColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                fontSize = 11.sp,
                                color = CinemaColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.Filled.ArrowBack,
                                contentDescription = "返回",
                                tint = CinemaColors.TextPrimary
                            )
                        }
                    }
                },
                actions = actions,
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(containerColor = CinemaColors.Page)
            )
        }
    ) { padding ->
        content(padding)
    }
}

@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val base = modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(14.dp))
        .background(CinemaColors.Surface)
    Surface(
        modifier = if (onClick != null) base.clickable { onClick() } else base,
        color = CinemaColors.Surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, CinemaColors.Border)
    ) {
        Column(Modifier.padding(14.dp), content = content)
    }
}

@Composable
fun SectionTitle(
    title: String,
    subtitle: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            fontSize = 17.sp,
            fontWeight = FontWeight.Bold,
            color = CinemaColors.TextPrimary
        )
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(text = subtitle, fontSize = 11.sp, color = CinemaColors.TextMuted)
        }
        Spacer(Modifier.weight(1f))
        if (actionText != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(text = actionText, fontSize = 12.sp, color = CinemaColors.Info)
            }
        }
    }
}

@Composable
fun LoadingView(modifier: Modifier = Modifier, text: String = "加载中…") {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CircularProgressIndicator(color = CinemaColors.Primary, strokeWidth = 3.dp)
        Text(text = text, fontSize = 12.sp, color = CinemaColors.TextMuted)
    }
}

@Composable
fun ErrorView(message: String, onRetry: (() -> Unit)? = null) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = message, color = CinemaColors.TextSecondary, fontSize = 13.sp)
        if (onRetry != null) {
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.Primary)
            ) {
                Text("重新加载")
            }
        }
    }
}

@Composable
fun EmptyView(
    title: String,
    description: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(text = title, color = CinemaColors.TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        if (!description.isNullOrBlank()) {
            Text(text = description, color = CinemaColors.TextMuted, fontSize = 12.sp)
        }
        if (actionText != null && onAction != null) {
            TextButton(onClick = onAction) {
                Text(actionText, color = CinemaColors.Info)
            }
        }
    }
}

@Composable
fun LoginRequired(onLogin: () -> Unit, message: String = "登录后即可使用该功能") {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("未登录", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = CinemaColors.TextPrimary)
        Text(message, fontSize = 13.sp, color = CinemaColors.TextMuted)
        Button(
            onClick = onLogin,
            colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.Primary)
        ) {
            Text("去登录")
        }
    }
}

@Composable
fun PosterImage(
    posterUrl: String?,
    name: String?,
    modifier: Modifier = Modifier
) {
    val resolved = resolveImageUrl(posterUrl)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    listOf(CinemaColors.SurfaceAlt, CinemaColors.Surface)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        if (resolved == null) {
            PosterPlaceholder(name)
        } else {
            SubcomposeAsyncImage(
                model = resolved,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = { PosterPlaceholder(name) },
                error = { PosterPlaceholder(name) }
            )
        }
    }
}

@Composable
private fun PosterPlaceholder(name: String?) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Movie,
            contentDescription = null,
            tint = CinemaColors.TextDim,
            modifier = Modifier.size(26.dp)
        )
        if (!name.isNullOrBlank()) {
            Text(
                text = name,
                fontSize = 10.sp,
                color = CinemaColors.TextMuted,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun MoviePosterCard(
    movie: Movie,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onBuy: (() -> Unit)? = null
) {
    SurfaceCard(modifier = modifier, onClick = onClick) {
        PosterImage(
            posterUrl = movie.posterUrl,
            name = movie.name,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.72f)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = movie.name ?: "未命名影片",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = CinemaColors.TextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            RatingStars(movie.score, size = 11.dp)
            Spacer(Modifier.width(4.dp))
            Text(
                text = String.format(java.util.Locale.CHINA, "%.1f", movie.score ?: 0.0),
                fontSize = 11.sp,
                color = CinemaColors.PriceLight
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = movieStatusText(movie.status),
                fontSize = 10.sp,
                color = if (movie.status == 1) CinemaColors.Success else CinemaColors.TextMuted
            )
            Spacer(Modifier.weight(1f))
            if (onBuy != null && movie.status != 2) {
                TextButton(
                    onClick = onBuy,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                ) {
                    Text("购票", fontSize = 11.sp, color = CinemaColors.PriceLight)
                }
            }
        }
    }
}

@Composable
fun RatingStars(score: Double?, size: Dp = 12.dp) {
    val filled = ((score ?: 0.0) / 2.0).toInt().coerceIn(0, 5)
    Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) {
        repeat(5) { index ->
            Icon(
                imageVector = Icons.Filled.Star,
                contentDescription = null,
                tint = if (index < filled) CinemaColors.Price else CinemaColors.TextDim,
                modifier = Modifier.size(size)
            )
        }
    }
}

@Composable
fun StatusChip(text: String, color: Color, background: Color = color.copy(alpha = 0.16f)) {
    Surface(
        color = background,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun OrderStatusChip(status: Int?) {
    val color = when (status) {
        1 -> CinemaColors.Warning
        2, 5 -> CinemaColors.Success
        4 -> CinemaColors.Danger
        else -> CinemaColors.TextMuted
    }
    StatusChip(orderStatusText(status), color)
}

@Composable
fun TicketStatusChip(status: Int?) {
    val color = when (status) {
        1 -> CinemaColors.Success
        2 -> CinemaColors.Info
        3, 4 -> CinemaColors.TextMuted
        else -> CinemaColors.Warning
    }
    StatusChip(ticketStatusText(status), color)
}

@Composable
fun InfoRow(
    label: String,
    value: String,
    valueColor: Color = CinemaColors.TextPrimary,
    valueWeight: FontWeight = FontWeight.Normal
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(text = label, fontSize = 12.sp, color = CinemaColors.TextMuted, modifier = Modifier.width(82.dp))
        Text(
            text = value,
            fontSize = 12.sp,
            color = valueColor,
            fontWeight = valueWeight,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun DividerLine(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier, thickness = 1.dp, color = CinemaColors.Border)
}

@Composable
fun SelectChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) CinemaColors.Primary else CinemaColors.Surface,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(1.dp, if (selected) CinemaColors.Primary else CinemaColors.Border),
        modifier = Modifier.clickable { onClick() }
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            color = if (selected) Color.White else CinemaColors.TextSecondary,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun PriceText(
    value: Double?,
    fontSize: Int = 18,
    color: Color = CinemaColors.PriceLight
) {
    Text(
        text = value.money(),
        fontSize = fontSize.sp,
        fontWeight = FontWeight.Bold,
        color = color
    )
}

@Composable
fun QrCodeImage(content: String, size: Dp = 220.dp) {
    val bitmap = remember(content) { generateQrBitmap(content, 640) }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "电子票二维码",
            modifier = Modifier
                .size(size)
                .background(Color.White)
                .padding(8.dp)
        )
    } else {
        Box(
            modifier = Modifier
                .size(size)
                .background(CinemaColors.SurfaceAlt),
            contentAlignment = Alignment.Center
        ) {
            Text("二维码生成失败", color = CinemaColors.TextMuted, fontSize = 12.sp)
        }
    }
}
