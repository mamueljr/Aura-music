package com.esiscom.music.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import com.esiscom.music.data.CoverStyle
import com.esiscom.music.player.AudioAnalysis
import com.esiscom.music.ui.theme.EsiscomBackground
import com.esiscom.music.ui.theme.EsiscomCyan
import com.esiscom.music.ui.theme.EsiscomViolet
import kotlin.math.sin

val LocalCoverStyle = compositionLocalOf { CoverStyle.BARS }

@Composable
fun CoverFallback(style: CoverStyle, playing: Boolean, modifier: Modifier = Modifier) {
    when (style) {
        CoverStyle.BARS -> PlayingBars(
            playing = playing,
            color = MaterialTheme.colorScheme.secondary,
            modifier = modifier.fillMaxWidth(0.6f).fillMaxHeight(0.6f),
            gap = 6.dp,
        )
        CoverStyle.EQUALIZER -> EqualizerBars(
            count = 7,
            playing = playing,
            modifier = modifier.fillMaxWidth(0.7f).fillMaxHeight(0.6f),
        )
        CoverStyle.PULSE -> PulseRings(playing = playing, modifier = modifier)
        CoverStyle.VINYL -> VinylDisc(playing = playing, modifier = modifier)
    }
}

@Composable
fun EqualizerBars(count: Int, playing: Boolean, modifier: Modifier = Modifier) {
    val levels by AudioAnalysis.levels.collectAsState()
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        for (i in 0 until count) {
            val position = if (count > 1) i / (count - 1f) else 0f
            val raw = when {
                position < 0.33f -> levels.bass
                position < 0.66f -> levels.mid
                else -> levels.treble
            }
            val wobble = 0.8f + 0.2f * sin(i * 1.7f)
            val target = if (playing) (raw * 5f * wobble).coerceIn(0.12f, 1f) else 0.12f
            val height by animateFloatAsState(
                targetValue = target,
                animationSpec = tween(durationMillis = 90),
                label = "eq$i",
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(height)
                    .clip(RoundedCornerShape(50))
                    .background(lerp(EsiscomViolet, EsiscomCyan, position)),
            )
        }
    }
}

@Composable
fun PulseRings(playing: Boolean, modifier: Modifier = Modifier) {
    val levels by AudioAnalysis.levels.collectAsState()
    val bass = if (playing) levels.bass * 4f else 0f
    val mid = if (playing) levels.mid * 4f else 0f
    val violet = MaterialTheme.colorScheme.primary
    val cyan = MaterialTheme.colorScheme.secondary
    Canvas(modifier = modifier) {
        val base = size.minDimension / 2f
        drawCircle(color = violet.copy(alpha = 0.18f), radius = base * (0.55f + bass.coerceIn(0f, 0.45f)))
        drawCircle(color = cyan.copy(alpha = 0.28f), radius = base * (0.35f + mid.coerceIn(0f, 0.35f)))
        drawCircle(color = violet, radius = base * 0.18f)
    }
}

@Composable
fun VinylDisc(playing: Boolean, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "vinyl")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 5000, easing = LinearEasing)),
        label = "spin",
    )
    val violet = MaterialTheme.colorScheme.primary
    Canvas(
        modifier = modifier.graphicsLayer { rotationZ = if (playing) angle else 0f },
    ) {
        val radius = size.minDimension / 2f * 0.95f
        drawCircle(color = Color(0xFF111018), radius = radius)
        for (groove in 1..4) {
            drawCircle(
                color = Color(0xFF2A2640),
                radius = radius * (1f - groove * 0.14f),
                style = Stroke(width = 2f),
            )
        }
        drawCircle(color = violet, radius = radius * 0.36f)
        drawCircle(color = EsiscomBackground, radius = radius * 0.05f)
    }
}
