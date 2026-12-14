package com.example.currencyflow.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ink = Color(0xFF172B26)
private val mint = Color(0xFFDDF5EC)
private val green = Color(0xFF147D64)
private val colors = lightColorScheme(
    primary = green, onPrimary = Color.White,
    secondary = green, secondaryContainer = mint, onSecondaryContainer = ink,
    background = Color(0xFFF5F7F6), onBackground = ink,
    surface = Color.White, onSurface = ink,
    surfaceVariant = mint, onSurfaceVariant = Color(0xFF536760),
    outline = Color(0xFF657871)
)

@Composable
fun CurrencyFlowTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = colors, content = content)
}
