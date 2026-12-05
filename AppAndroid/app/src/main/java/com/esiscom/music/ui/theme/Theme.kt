package com.esiscom.music.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Winamp-inspired Graphite & Phosphor ramp
val EsiscomBackground = Color(0xFF111214)
val EsiscomSurface = Color(0xFF191B1F)
val EsiscomSurfaceRaised = Color(0xFF23262C)
val EsiscomLcdBg = Color(0xFF090C0A)
val EsiscomHairline = Color(0x1AEAECEF)

val EsiscomTextPrimary = Color(0xFFEAECEF)
val EsiscomTextSecondary = Color(0xFF9AA0AA)
val EsiscomTextMuted = Color(0xFF666C75)

val EsiscomPhosphor = Color(0xFF2EE66B)
val EsiscomAmber = Color(0xFFF5A623)
val EsiscomPeakRed = Color(0xFFE5484D)

// Legacy aliases kept for compatibility with CoverVisuals
val EsiscomViolet = EsiscomPhosphor
val EsiscomVioletLight = EsiscomAmber
val EsiscomCyan = EsiscomPhosphor

val EsiscomLcdTextStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Medium,
    fontFeatureSettings = "tnum",
    letterSpacing = 0.5.sp,
)

private val EsiscomTypography = Typography(
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.2).sp,
    ),
    headlineSmall = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Medium,
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium,
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Medium,
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodyMedium = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Normal,
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal,
    ),
    labelLarge = TextStyle(
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontWeight = FontWeight.Medium,
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium,
    ),
)

private val DarkColors = darkColorScheme(
    primary = EsiscomTextPrimary,
    onPrimary = EsiscomBackground,
    secondary = EsiscomPhosphor,
    onSecondary = EsiscomLcdBg,
    tertiary = EsiscomAmber,
    onTertiary = EsiscomLcdBg,
    background = EsiscomBackground,
    onBackground = EsiscomTextPrimary,
    surface = EsiscomSurface,
    onSurface = EsiscomTextPrimary,
    surfaceVariant = EsiscomSurfaceRaised,
    onSurfaceVariant = EsiscomTextSecondary,
    outline = EsiscomHairline,
    outlineVariant = EsiscomHairline,
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF181A1F),
    onPrimary = Color(0xFFF6F7F8),
    secondary = Color(0xFF14853B),
    onSecondary = Color.White,
    tertiary = Color(0xFFB87408),
    onTertiary = Color.White,
    background = Color(0xFFF2F3F5),
    onBackground = Color(0xFF141619),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF141619),
    surfaceVariant = Color(0xFFE5E7EB),
    onSurfaceVariant = Color(0xFF525864),
    outline = Color(0x1F141619),
    outlineVariant = Color(0x14141619),
)

@Composable
fun EsiscomTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = EsiscomTypography,
        content = content,
    )
}
