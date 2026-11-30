package com.esiscom.music.ui.player

import android.net.Uri
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.esiscom.music.R
import com.esiscom.music.player.PlayerState
import com.esiscom.music.ui.components.Artwork
import com.esiscom.music.ui.components.PlayingBars
import com.esiscom.music.ui.theme.rememberCoverColors
import kotlinx.coroutines.delay

@Composable
fun MiniPlayer(
    state: PlayerState,
    artwork: Uri?,
    currentPositionMs: () -> Long = { 0L },
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit = {},
) {
    val title = state.title ?: return
    var progress by remember(state.mediaId) { mutableFloatStateOf(0f) }
    var dragX by remember { mutableFloatStateOf(0f) }
    val haptics = LocalHapticFeedback.current
    val coverColors = rememberCoverColors(artwork)

    LaunchedEffect(state.mediaId, state.isPlaying, state.durationMs) {
        val duration = state.durationMs.coerceAtLeast(1L)
        while (true) {
            progress = (currentPositionMs().toFloat() / duration).coerceIn(0f, 1f)
            if (!state.isPlaying) break
            delay(500)
        }
    }

    val shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = shape,
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp)
            .graphicsLayer { translationX = dragX * 0.35f }
            .pointerInput(state.mediaId) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        when {
                            dragX < -90f -> {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNext()
                            }
                            dragX > 90f -> {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPrevious()
                            }
                        }
                        dragX = 0f
                    },
                    onDragCancel = { dragX = 0f },
                    onHorizontalDrag = { _, amount -> dragX += amount },
                )
            }
            .border(1.dp, coverColors.accent.copy(alpha = 0.25f), shape)
            .clip(shape),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp),
                color = coverColors.accent,
                trackColor = Color.White.copy(alpha = 0.08f),
            )
            Row(
                modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpen),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val artShape = RoundedCornerShape(10.dp)
                    Artwork(
                        uri = artwork,
                        animated = true,
                        playing = state.isPlaying,
                        shape = artShape,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(artShape),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee(
                                iterations = Int.MAX_VALUE,
                                initialDelayMillis = 1_500,
                                repeatDelayMillis = 2_000,
                                velocity = 36.dp,
                            ),
                        )
                        Text(
                            text = state.artist ?: stringResource(R.string.unknown_artist),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    PlayingBars(
                        playing = state.isPlaying,
                        color = coverColors.accent,
                        modifier = Modifier.size(width = 16.dp, height = 16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                }
                IconButton(onClick = onToggle, modifier = Modifier.size(48.dp)) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(
                            if (state.isPlaying) R.string.player_pause else R.string.player_play,
                        ),
                        modifier = Modifier.size(28.dp),
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.size(48.dp)) {
                    Icon(
                        Icons.Filled.SkipNext,
                        contentDescription = stringResource(R.string.player_next),
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
    }
}
