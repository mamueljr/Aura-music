package com.esiscom.music.ui.player

import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.esiscom.music.R
import com.esiscom.music.player.PlayerState
import com.esiscom.music.ui.components.Artwork
import com.esiscom.music.ui.components.PlayingBars
import com.esiscom.music.ui.components.formatTime
import com.esiscom.music.ui.theme.EsiscomLcdBg
import com.esiscom.music.ui.theme.EsiscomLcdTextStyle
import com.esiscom.music.ui.theme.EsiscomPhosphor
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
    var posMs by remember(state.mediaId) { mutableLongStateOf(0L) }
    var progress by remember(state.mediaId) { mutableFloatStateOf(0f) }
    var dragX by remember { mutableFloatStateOf(0f) }
    val haptics = LocalHapticFeedback.current

    LaunchedEffect(state.mediaId, state.isPlaying, state.durationMs) {
        val duration = state.durationMs.coerceAtLeast(1L)
        while (true) {
            val current = currentPositionMs()
            posMs = current
            progress = (current.toFloat() / duration).coerceIn(0f, 1f)
            if (!state.isPlaying) break
            delay(500)
        }
    }

    val shape = RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = shape,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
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
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .clip(shape),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = MaterialTheme.colorScheme.secondary,
                trackColor = EsiscomLcdBg,
            )
            Row(
                modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpen),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val artShape = RoundedCornerShape(6.dp)
                    Artwork(
                        uri = artwork,
                        animated = true,
                        playing = state.isPlaying,
                        shape = artShape,
                        modifier = Modifier
                            .size(44.dp)
                            .border(1.dp, MaterialTheme.colorScheme.outline, artShape)
                            .clip(artShape),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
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
                    Spacer(Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(EsiscomLcdBg)
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 4.dp),
                    ) {
                        PlayingBars(
                            playing = state.isPlaying,
                            color = EsiscomPhosphor,
                            modifier = Modifier.size(width = 12.dp, height = 12.dp),
                            gap = 2.dp,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = formatTime(posMs),
                            style = EsiscomLcdTextStyle.copy(fontSize = 11.sp),
                            color = EsiscomPhosphor,
                            maxLines = 1,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                IconButton(onClick = onToggle, modifier = Modifier.size(44.dp)) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(
                            if (state.isPlaying) R.string.player_pause else R.string.player_play,
                        ),
                        modifier = Modifier.size(24.dp),
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.size(44.dp)) {
                    Icon(
                        Icons.Filled.SkipNext,
                        contentDescription = stringResource(R.string.player_next),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}
