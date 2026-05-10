package com.personal.taskai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// TaskAI Dark color palette
val Background = Color(0xFF0D1117)
val BackgroundSecondary = Color(0xFF161B22)
val BackgroundTertiary = Color(0xFF21262D)
val Border = Color(0xFF30363D)
val TextPrimary = Color(0xFFF1F5F9)
val TextSecondary = Color(0xFF94A3B8)
val TextMuted = Color(0xFF475569)
val AccentViolet = Color(0xFF818CF8)
val PriorityHigh = Color(0xFFF87171)
val PriorityMedium = Color(0xFFFBBF24)
val PriorityLow = Color(0xFF60A5FA)
val Success = Color(0xFF34D399)
val ListWork = Color(0xFFFB923C)
val ListPersonal = Color(0xFF34D399)
val ListHealth = Color(0xFFF472B6)
val QuadDo = Color(0xFFF87171)
val QuadSchedule = Color(0xFF60A5FA)
val QuadDelegate = Color(0xFFFBBF24)
val QuadEliminate = Color(0xFF94A3B8)

private val DarkColorScheme = darkColorScheme(
    primary = AccentViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF3730A3),
    onPrimaryContainer = TextPrimary,
    secondary = TextSecondary,
    onSecondary = Background,
    background = Background,
    onBackground = TextPrimary,
    surface = BackgroundSecondary,
    onSurface = TextPrimary,
    surfaceVariant = BackgroundTertiary,
    onSurfaceVariant = TextSecondary,
    outline = Border,
    error = PriorityHigh,
    onError = Color.White,
)

@Composable
fun TaskAITheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = TaskAITypography,
        content = content
    )
}
