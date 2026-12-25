package com.dailyspark.wallpaper.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.dailyspark.wallpaper.data.AccentTheme

@Composable
fun DailySparkTheme(
    accent: AccentTheme,
    content: @Composable () -> Unit
) {
    val accentColor = Color(accent.colorHex)
    val scheme = darkColorScheme(
        primary = accentColor,
        onPrimary = Color.Black,
        secondary = accentColor,
        onSecondary = Color.Black,
        background = Color.Black,
        onBackground = Color.White,
        surface = Color(0xFF0A0A0A),
        onSurface = Color.White,
        surfaceVariant = Color(0xFF141414),
        onSurfaceVariant = Color(0xFFB3B3B3),
        outline = Color(0xFF262626)
    )

    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}
