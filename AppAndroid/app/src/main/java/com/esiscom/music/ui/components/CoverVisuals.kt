package com.esiscom.music.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.esiscom.music.data.CoverStyle
import com.esiscom.music.player.AudioAnalysis
import com.esiscom.music.ui.theme.EsiscomBackground
import com.esiscom.music.ui.theme.EsiscomCyan
import com.esiscom.music.ui.theme.EsiscomViolet
import com.esiscom.music.ui.theme.EsiscomVioletLight
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class CoverDisplayMode { COVER, VINYL_LP, ANIMATION }

val LocalCoverStyle = compositionLocalOf { CoverStyle.BARS }

@Composable
fun SpinningVinylCover(
    uri: Uri?,
    playing: Boolean,
    modifier: Modifier = Modifier,
) {
    var angle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = (now - lastNanos) / 1_000_000_000f
                    angle = (angle + dt * 42f) % 360f
                }
                lastNanos = now
            }
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension / 2f * 0.96f
            rotate(degrees = angle) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            Color(0xFF0E0D15),
                            Color(0xFF25213A),
                            Color(0xFF0E0D15),
                            Color(0xFF1E1B2F),
                            Color(0xFF0E0D15),
                        ),
                    ),
                    radius = radius,
                )
                for (groove in 1..4) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.07f),
                        radius = radius * (1f - groove * 0.08f),
                        style = Stroke(width = 1.dp.toPx()),
                    )
                }
            }
        }
        if (uri != null) {
            AsyncImage(
                model = uri,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize(0.58f)
                    .clip(CircleShape)
                    .border(2.dp, Color.White.copy(alpha = 0.18f), CircleShape),
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize(0.11f)
                .clip(CircleShape)
                .background(EsiscomBackground)
                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
        )
    }
}

@Composable
fun CoverFallback(style: CoverStyle, playing: Boolean, modifier: Modifier = Modifier) {
    when (style) {
        CoverStyle.BARS -> HarmonicBars(
            playing = playing,
            modifier = modifier.fillMaxWidth(0.76f).fillMaxHeight(0.62f),
        )
        CoverStyle.EQUALIZER -> EqualizerBars(
            count = 9,
            playing = playing,
            showPeaks = true,
            modifier = modifier.fillMaxWidth(0.78f).fillMaxHeight(0.62f),
        )
        CoverStyle.PULSE -> PulseRings(playing = playing, modifier = modifier.fillMaxSize())
        CoverStyle.VINYL -> VinylDisc(playing = playing, modifier = modifier.fillMaxSize(0.86f))
    }
}

@Composable
fun HarmonicBars(playing: Boolean, modifier: Modifier = Modifier) {
    val levels by AudioAnalysis.levels.collectAsStateWithLifecycle()
    val count = 11
    val center = (count - 1) / 2f
    val animated = List(count) { i ->
        val dist = abs(i - center) / center
        val band = when {
            dist < 0.35f -> levels.bass
            dist < 0.7f -> levels.mid
            else -> levels.treble
        }
        val harmonic = 0.78f + 0.22f * cos(i * 1.1f)
        val idle = 0.14f + 0.08f * (1f - dist)
        val target = if (playing) (band * 5.2f * harmonic).coerceIn(0.14f, 1f) else idle
        animateFloatAsState(
            targetValue = target,
            animationSpec = tween(durationMillis = 85),
            label = "hb$i",
        ).value
    }

    Canvas(modifier = modifier) {
        val gap = 6.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(3f)
        val centerY = size.height / 2f
        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

        animated.forEachIndexed { i, level ->
            val t = i / (count - 1f)
            val topColor = lerp(EsiscomVioletLight, EsiscomCyan, t)
            val bottomColor = lerp(EsiscomViolet, EsiscomCyan.copy(alpha = 0.7f), t)
            val barHeight = (size.height * level).coerceAtLeast(barWidth)
            val x = i * (barWidth + gap)
            val top = centerY - barHeight / 2f

            drawRoundRect(
                color = topColor.copy(alpha = 0.16f),
                topLeft = Offset(x - 2f, top - 4f),
                size = Size(barWidth + 4f, barHeight + 8f),
                cornerRadius = radius,
            )
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(topColor, bottomColor), startY = top, endY = top + barHeight),
                topLeft = Offset(x, top),
                size = Size(barWidth, barHeight),
                cornerRadius = radius,
            )
        }
    }
}

@Composable
fun EqualizerBars(
    count: Int,
    playing: Boolean,
    modifier: Modifier = Modifier,
    showPeaks: Boolean = false,
) {
    val levels by AudioAnalysis.levels.collectAsStateWithLifecycle()
    val peaks = remember(count) { mutableStateListOf<Float>().apply { repeat(count) { add(0.12f) } } }

    val heights = List(count) { i ->
        val position = if (count > 1) i / (count - 1f) else 0f
        val raw = when {
            position < 0.33f -> levels.bass
            position < 0.66f -> levels.mid
            else -> levels.treble
        }
        val wobble = 0.8f + 0.2f * sin(i * 1.7f)
        val target = if (playing) (raw * 5f * wobble).coerceIn(0.1f, 1f) else 0.1f
        val animated by animateFloatAsState(
            targetValue = target,
            animationSpec = tween(durationMillis = 85),
            label = "eq$i",
        )
        if (showPeaks) {
            peaks[i] = maxOf(animated, (peaks[i] - 0.015f).coerceAtLeast(0.1f))
        }
        animated
    }

    Canvas(modifier = modifier) {
        val gap = (size.width / (count * 3.4f)).coerceIn(3f, 10f)
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(3f)
        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

        heights.forEachIndexed { i, h ->
            val pos = if (count > 1) i / (count - 1f) else 0f
            val baseColor = lerp(EsiscomViolet, EsiscomCyan, pos)
            val topColor = lerp(EsiscomVioletLight, EsiscomCyan, pos)
            val barHeight = (size.height * h).coerceAtLeast(barWidth)
            val x = i * (barWidth + gap)
            val y = size.height - barHeight

            drawRoundRect(
                brush = Brush.verticalGradient(listOf(topColor, baseColor.copy(alpha = 0.75f)), startY = y, endY = size.height),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = radius,
            )

            if (showPeaks) {
                val peakY = (size.height * (1f - peaks[i])).coerceIn(0f, size.height - 4f)
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.85f),
                    topLeft = Offset(x, peakY),
                    size = Size(barWidth, 3.dp.toPx().coerceAtMost(barWidth)),
                    cornerRadius = radius,
                )
            }
        }
    }
}

@Composable
fun PulseRings(playing: Boolean, modifier: Modifier = Modifier) {
    val levels by AudioAnalysis.levels.collectAsStateWithLifecycle()
    val bassTarget = if (playing) (levels.bass * 4.5f).coerceIn(0f, 0.45f) else 0f
    val midTarget = if (playing) (levels.mid * 4.5f).coerceIn(0f, 0.35f) else 0f
    val bass by animateFloatAsState(bassTarget, tween(90), label = "pulseBass")
    val mid by animateFloatAsState(midTarget, tween(90), label = "pulseMid")
    val violet = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary

    Canvas(modifier = modifier) {
        val base = size.minDimension / 2f
        val outerRadius = base * (0.62f + bass * 0.75f)
        val midRadius = base * (0.44f + mid * 0.65f)
        val coreRadius = base * (0.22f + bass * 0.14f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(violet.copy(alpha = 0.34f), cyan.copy(alpha = 0.12f), Color.Transparent),
                center = center,
                radius = outerRadius,
            ),
            radius = outerRadius,
        )
        drawCircle(
            color = violet.copy(alpha = 0.35f),
            radius = outerRadius * 0.86f,
            style = Stroke(width = 2.dp.toPx()),
        )
        drawCircle(
            color = cyan.copy(alpha = 0.48f),
            radius = midRadius,
            style = Stroke(width = 2.5.dp.toPx()),
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(EsiscomVioletLight, violet),
                center = center,
                radius = coreRadius,
            ),
            radius = coreRadius,
        )
        drawCircle(
            color = cyan.copy(alpha = 0.7f),
            radius = coreRadius * 0.32f,
        )
    }
}

@Composable
fun VinylDisc(playing: Boolean, modifier: Modifier = Modifier) {
    var angle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = (now - lastNanos) / 1_000_000_000f
                    angle = (angle + dt * 54f) % 360f
                }
                lastNanos = now
            }
        }
    }

    val levels by AudioAnalysis.levels.collectAsStateWithLifecycle()
    val pulse by animateFloatAsState(
        targetValue = if (playing) (levels.bass * 3f).coerceIn(0f, 0.08f) else 0f,
        animationSpec = tween(90),
        label = "vinylPulse",
    )

    Canvas(modifier = modifier) {
        val radius = size.minDimension / 2f * 0.94f
        rotate(degrees = angle) {
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color(0xFF0E0D15),
                        Color(0xFF231F36),
                        Color(0xFF0E0D15),
                        Color(0xFF1F1C30),
                        Color(0xFF0E0D15),
                    ),
                ),
                radius = radius,
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.09f),
                radius = radius,
                style = Stroke(width = 1.5.dp.toPx()),
            )
            for (groove in 1..5) {
                drawCircle(
                    color = Color.White.copy(alpha = if (groove % 2 == 0) 0.08f else 0.04f),
                    radius = radius * (1f - groove * 0.11f),
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
            val labelRadius = radius * (0.36f + pulse)
            drawCircle(
                brush = Brush.linearGradient(listOf(EsiscomViolet, EsiscomCyan)),
                radius = labelRadius,
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.25f),
                radius = labelRadius * 0.72f,
                style = Stroke(width = 1.dp.toPx()),
            )
            drawCircle(color = EsiscomBackground, radius = radius * 0.06f)
        }
    }
}
