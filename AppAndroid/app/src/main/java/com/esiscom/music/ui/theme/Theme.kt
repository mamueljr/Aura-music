package com.esiscom.music.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val EsiscomBackground = Color(0xFF0B0A12)
val EsiscomSurface = Color(0xFF161423)
val EsiscomViolet = Color(0xFF8B5CF6)
val EsiscomVioletLight = Color(0xFFA78BFA)
val EsiscomCyan = Color(0xFF22D3EE)

private val DarkColors = darkColorScheme(
    primary = EsiscomViolet,
    onPrimary = Color.White,
    secondary = EsiscomCyan,
    onSecondary = EsiscomBackground,
    background = EsiscomBackground,
    onBackground = Color(0xFFF5F3FF),
    surface = EsiscomSurface,
    onSurface = Color(0xFFF5F3FF),
    surfaceVariant = Color(0xFF221E33),
    onSurfaceVariant = Color(0xFFB8B3D1),
)

private val LightColors = lightColorScheme(
    primary = EsiscomViolet,
    onPrimary = Color.White,
    secondary = Color(0xFF0891B2),
    onSecondary = Color.White,
    background = Color(0xFFFAFAFF),
    onBackground = EsiscomBackground,
    surface = Color.White,
    onSurface = EsiscomBackground,
    surfaceVariant = Color(0xFFEDE9FE),
    onSurfaceVariant = Color(0xFF4C4766),
)

@Composable
fun EsiscomTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
