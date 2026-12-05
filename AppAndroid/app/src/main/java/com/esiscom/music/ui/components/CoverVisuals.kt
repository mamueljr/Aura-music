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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.esiscom.music.data.CoverStyle
import com.esiscom.music.player.AudioAnalysis
import com.esiscom.music.ui.theme.EsiscomAmber
import com.esiscom.music.ui.theme.EsiscomBackground
import com.esiscom.music.ui.theme.EsiscomCyan
import com.esiscom.music.ui.theme.EsiscomPeakRed
import com.esiscom.music.ui.theme.EsiscomPhosphor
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
                    .graphicsLayer { rotationZ = angle }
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
private fun rememberWavePhase(playing: Boolean, speed: Float = 2.4f): Float {
    var phase by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(playing) {
        if (!playing) return@LaunchedEffect
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceAtMost(0.05f)
                    phase = (phase + dt * speed) % (2f * kotlin.math.PI.toFloat() * 16f)
                }
                lastNanos = now
            }
        }
    }
    return phase
}

private fun blendBands(position: Float, bass: Float, mid: Float, treble: Float): Float {
    val p = position.coerceIn(0f, 1f)
    val lowW = (1f - (p / 0.55f)).coerceIn(0f, 1f)
    val highW = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f)
    val midW = (1f - abs(p - 0.5f) * 2f).coerceIn(0f, 1f)
    val sum = (lowW + midW + highW).coerceAtLeast(0.001f)
    return (bass * lowW + mid * midW + treble * highW) / sum
}

@Composable
fun HarmonicBars(playing: Boolean, modifier: Modifier = Modifier) {
    val levels by AudioAnalysis.levels.collectAsStateWithLifecycle()
    val phase = rememberWavePhase(playing, speed = 3.2f)
    val count = 15
    val center = (count - 1) / 2f

    val animated = List(count) { i ->
        val dist = abs(i - center) / center
        val envelope = 0.42f + 0.58f * cos(dist * (kotlin.math.PI.toFloat() / 2f))
        val band = blendBands(dist, levels.bass, levels.mid, levels.treble)
        val wave = 0.72f + 0.28f * sin(phase - dist * 4.2f + i * 0.45f)
        val idle = 0.10f + 0.08f * envelope
        val target = if (playing) (band * 5.6f * envelope * wave + 0.08f * envelope).coerceIn(0.10f, 0.96f) else idle
        animateFloatAsState(
            targetValue = target,
            animationSpec = tween(durationMillis = 120),
            label = "hb$i",
        ).value
    }

    Canvas(modifier = modifier) {
        val gap = 5.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(3f)
        val centerY = size.height / 2f
        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

        animated.forEachIndexed { i, level ->
            val t = i / (count - 1f)
            val topColor = lerp(EsiscomVioletLight, EsiscomCyan, t)
            val bottomColor = lerp(EsiscomViolet, EsiscomCyan.copy(alpha = 0.75f), t)
            val barHeight = (size.height * level).coerceAtLeast(barWidth)
            val x = i * (barWidth + gap)
            val top = centerY - barHeight / 2f

            // Soft ambient bloom behind each capsule
            drawRoundRect(
                color = topColor.copy(alpha = 0.14f * level),
                topLeft = Offset(x - 3f, top - 6f),
                size = Size(barWidth + 6f, barHeight + 12f),
                cornerRadius = CornerRadius(barWidth, barWidth),
            )
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(topColor, bottomColor, topColor.copy(alpha = 0.85f)),
                    startY = top,
                    endY = top + barHeight,
                ),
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
    val phase = rememberWavePhase(playing, speed = 3.8f)
    val peaks = remember(count) { mutableStateListOf<Float>().apply { repeat(count) { add(0.10f) } } }

    val heights = List(count) { i ->
        val position = if (count > 1) i / (count - 1f) else 0f
        val raw = blendBands(position, levels.bass, levels.mid, levels.treble)
        val ripple = 0.74f + 0.26f * sin(phase + i * 0.75f)
        val target = if (playing) (raw * 5.2f * ripple + 0.06f).coerceIn(0.08f, 0.98f) else 0.08f
        val animated by animateFloatAsState(
            targetValue = target,
            animationSpec = tween(durationMillis = 115),
            label = "eq$i",
        )
        if (showPeaks) {
            peaks[i] = maxOf(animated, (peaks[i] - 0.012f).coerceAtLeast(0.08f))
        }
        animated
    }

    Canvas(modifier = modifier) {
        val gap = (size.width / (count * 3.4f)).coerceIn(2.dp.toPx(), 6.dp.toPx())
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(3.dp.toPx())
        val segmentGap = 1.5.dp.toPx()
        val segmentCount = 10
        val segmentHeight = ((size.height - segmentGap * (segmentCount - 1)) / segmentCount).coerceAtLeast(1.5.dp.toPx())
        val radius = CornerRadius(1.dp.toPx(), 1.dp.toPx())

        heights.forEachIndexed { i, h ->
            val x = i * (barWidth + gap)
            val litSegments = (h * segmentCount).toInt().coerceIn(if (playing) 1 else 0, segmentCount)

            for (seg in 0 until segmentCount) {
                val segY = size.height - (seg + 1) * segmentHeight - seg * segmentGap
                val segColor = when {
                    seg >= segmentCount - 2 -> EsiscomPeakRed
                    seg >= segmentCount - 5 -> EsiscomAmber
                    else -> EsiscomPhosphor
                }
                val isLit = seg < litSegments
                drawRoundRect(
                    color = if (isLit) segColor else segColor.copy(alpha = 0.08f),
                    topLeft = Offset(x, segY),
                    size = Size(barWidth, segmentHeight),
                    cornerRadius = radius,
                )
            }

            if (showPeaks) {
                val peakY = (size.height * (1f - peaks[i])).coerceIn(0f, size.height - 2.dp.toPx())
                drawRoundRect(
                    color = EsiscomAmber,
                    topLeft = Offset(x, peakY),
                    size = Size(barWidth, 2.dp.toPx()),
                    cornerRadius = radius,
                )
            }
        }
    }
}

@Composable
fun PulseRings(playing: Boolean, modifier: Modifier = Modifier) {
    val levels by AudioAnalysis.levels.collectAsStateWithLifecycle()
    val phase = rememberWavePhase(playing, speed = 1.4f)
    val bassTarget = if (playing) (levels.bass * 4.5f).coerceIn(0f, 0.48f) else 0f
    val midTarget = if (playing) (levels.mid * 4.2f).coerceIn(0f, 0.36f) else 0f
    val bass by animateFloatAsState(bassTarget, tween(130), label = "pulseBass")
    val mid by animateFloatAsState(midTarget, tween(130), label = "pulseMid")
    val violet = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary

    Canvas(modifier = modifier) {
        val base = size.minDimension / 2f
        val breathe = 0.04f * sin(phase)
        val outerRadius = base * (0.64f + bass * 0.72f + breathe)
        val coreRadius = base * (0.20f + bass * 0.16f)

        // Ambient aurora halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    violet.copy(alpha = 0.36f + bass * 0.25f),
                    cyan.copy(alpha = 0.16f + mid * 0.2f),
                    Color.Transparent,
                ),
                center = center,
                radius = outerRadius,
            ),
            radius = outerRadius,
        )

        // Three expanding translucent ripple rings
        for (ring in 0..2) {
            val progress = ((phase / (2f * kotlin.math.PI.toFloat())) + ring / 3f) % 1f
            val ringRadius = coreRadius + (base * 0.92f - coreRadius) * progress
            val ringAlpha = ((1f - progress) * (0.48f + mid * 0.45f)).coerceIn(0f, 0.75f)
            val ringColor = lerp(violet, cyan, progress)
            drawCircle(
                color = ringColor.copy(alpha = ringAlpha),
                radius = ringRadius,
                style = Stroke(width = (2.6f - progress * 1.4f).dp.toPx()),
            )
        }

        // Luminous orb core
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.9f), EsiscomVioletLight, violet),
                center = center,
                radius = coreRadius,
            ),
            radius = coreRadius,
        )
        drawCircle(
            color = cyan.copy(alpha = 0.65f),
            radius = coreRadius * 0.34f,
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
