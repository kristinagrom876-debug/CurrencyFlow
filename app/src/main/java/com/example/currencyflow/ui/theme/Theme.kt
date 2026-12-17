package com.example.currencyflow.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.darkColorScheme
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

private val night = darkColorScheme(
    primary = Color(0xFF76DDBB), onPrimary = Color(0xFF053C30),
    secondary = Color(0xFF76DDBB), secondaryContainer = Color(0xFF204C40),
    onSecondaryContainer = mint, background = Color(0xFF101A17),
    onBackground = Color(0xFFE9F4EF), surface = Color(0xFF1B2925),
    onSurface = Color(0xFFE9F4EF), surfaceVariant = Color(0xFF263B34),
    onSurfaceVariant = Color(0xFFB6CAC2), outline = Color(0xFF93ABA1)
)

@Composable
fun CurrencyFlowTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isSystemInDarkTheme()) night else colors, content = content)
}
