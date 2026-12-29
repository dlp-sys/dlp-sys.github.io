package com.movie.ticket.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CinemaColorScheme = darkColorScheme(
    primary = CinemaColors.Primary,
    onPrimary = Color.White,
    primaryContainer = CinemaColors.PrimaryDark,
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = CinemaColors.Secondary,
    onSecondary = Color.White,
    tertiary = CinemaColors.Price,
    onTertiary = Color(0xFF1E293B),
    background = CinemaColors.Page,
    onBackground = CinemaColors.TextPrimary,
    surface = CinemaColors.Surface,
    onSurface = CinemaColors.TextPrimary,
    surfaceVariant = CinemaColors.SurfaceAlt,
    onSurfaceVariant = CinemaColors.TextSecondary,
    outline = CinemaColors.Border,
    error = CinemaColors.Danger,
    onError = Color.White
)

@Composable
fun MovieTicketTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = CinemaColorScheme,
        content = content
    )
}
