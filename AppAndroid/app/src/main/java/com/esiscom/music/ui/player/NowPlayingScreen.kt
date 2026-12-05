package com.esiscom.music.ui.player

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.ImageSearch
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.Player
import com.esiscom.music.EsiscomApp
import com.esiscom.music.R
import com.esiscom.music.data.CoverStyle
import com.esiscom.music.data.covers.coverUri
import com.esiscom.music.data.lyrics.LyricsResult
import com.esiscom.music.data.lyrics.LyricsService
import com.esiscom.music.ui.components.Artwork
import com.esiscom.music.ui.components.CoverDisplayMode
import com.esiscom.music.ui.components.CoverPickerDialog
import com.esiscom.music.ui.components.EqualizerBars
import com.esiscom.music.ui.components.LocalCoverStyle
import com.esiscom.music.ui.components.formatTime
import com.esiscom.music.ui.theme.EsiscomAmber
import com.esiscom.music.ui.theme.EsiscomBackground
import com.esiscom.music.ui.theme.EsiscomHairline
import com.esiscom.music.ui.theme.EsiscomLcdBg
import com.esiscom.music.ui.theme.EsiscomLcdTextStyle
import com.esiscom.music.ui.theme.EsiscomPhosphor
import com.esiscom.music.ui.theme.EsiscomSurfaceRaised
import com.esiscom.music.ui.theme.EsiscomTextMuted
import com.esiscom.music.ui.theme.EsiscomTextPrimary
import com.esiscom.music.ui.theme.EsiscomTextSecondary
import com.esiscom.music.ui.theme.rememberCoverColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun NowPlayingScreen(app: EsiscomApp, onClose: () -> Unit) {
    val state by app.player.state.collectAsStateWithLifecycle()
    val favoriteIds by app.userData.favoriteIds.collectAsStateWithLifecycle(initialValue = emptySet())
    val scope = rememberCoroutineScope()
    val covers by app.userData.coverOverrides.collectAsStateWithLifecycle(initialValue = emptyMap())
    val haptics = LocalHapticFeedback.current
    var pickingCover by remember { mutableStateOf(false) }
    var queueOpen by remember { mutableStateOf(false) }
    var effectsOpen by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    var stageOpen by remember { mutableStateOf(false) }
    var lyrics by remember { mutableStateOf<LyricsResult?>(null) }
    var lyricsLoading by remember { mutableStateOf(false) }
    var lyricsReloadTick by remember { mutableIntStateOf(0) }

    var displayMode by rememberSaveable { mutableStateOf(CoverDisplayMode.COVER) }
    var animStepsRemaining by remember { mutableIntStateOf(0) }
    var styleToastTick by remember { mutableIntStateOf(0) }
    var pillLabelRes by remember { mutableIntStateOf(R.string.cover_mode_original) }
    var showStylePill by remember { mutableStateOf(false) }
    val currentStyle = LocalCoverStyle.current

    LaunchedEffect(state.mediaId) {
        if (displayMode == CoverDisplayMode.ANIMATION) {
            displayMode = CoverDisplayMode.COVER
            animStepsRemaining = 0
        }
    }

    LaunchedEffect(state.mediaId, showLyrics, lyricsReloadTick) {
        val id = state.mediaId ?: return@LaunchedEffect
        if (!showLyrics) return@LaunchedEffect
        lyricsLoading = true
        lyrics = LyricsService.fetch(
            context = app,
            trackId = id,
            title = state.title.orEmpty(),
            artist = state.artist.orEmpty(),
            album = state.album.orEmpty(),
            durationMs = state.durationMs,
            forceRefresh = lyricsReloadTick > 0,
        )
        lyricsLoading = false
    }

    LaunchedEffect(styleToastTick) {
        if (styleToastTick > 0) {
            showStylePill = true
            delay(1300)
            showStylePill = false
        }
    }

    var position by remember { mutableLongStateOf(0L) }
    var seeking by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(Unit) {
        while (true) {
            if (seeking == null) position = app.player.currentPositionMs()
            delay(250)
        }
    }

    val artScale by animateFloatAsState(
        targetValue = if (state.isPlaying) 1f else 0.94f,
        animationSpec = tween(durationMillis = 180),
        label = "artScale",
    )

    val activeArtwork = covers.coverUri(state.mediaId) ?: state.artworkUri
    val coverColors = rememberCoverColors(activeArtwork)

    val duration = state.durationMs.coerceAtLeast(1L)
    val shownPosition = (seeking ?: position).coerceIn(0L, duration)
    val mediaId = state.mediaId
    val isFavorite = mediaId != null && mediaId in favoriteIds

    var dragOffset by remember { mutableFloatStateOf(0f) }

    if (pickingCover && mediaId != null) {
        CoverPickerDialog(
            app = app,
            trackId = mediaId,
            initialQuery = listOf(state.artist.orEmpty(), state.title.orEmpty()).filter { it.isNotBlank() }.joinToString(" "),
            titleOnlyQuery = state.title.orEmpty(),
            hasCustomCover = mediaId in covers,
            onDismiss = { pickingCover = false },
        )
    }

    if (queueOpen) {
        QueueSheet(app = app, onDismiss = { queueOpen = false })
    }

    if (effectsOpen) {
        AudioEffectsSheet(app = app, onDismiss = { effectsOpen = false })
    }

    val backdrop = Brush.verticalGradient(
        colors = listOf(
            coverColors.backdrop,
            EsiscomBackground,
            EsiscomBackground,
        ),
    )

    val topBtnShape = RoundedCornerShape(8.dp)

    CompositionLocalProvider(LocalContentColor provides EsiscomTextPrimary) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = dragOffset.coerceAtLeast(0f) }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragEnd = {
                            if (dragOffset > 180f) onClose()
                            dragOffset = 0f
                        },
                        onDragCancel = { dragOffset = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            if (dragAmount > 0 || dragOffset > 0f) {
                                dragOffset = (dragOffset + dragAmount).coerceAtLeast(0f)
                            }
                        },
                    )
                }
                .background(backdrop)
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = onClose, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.Filled.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.player_close),
                            tint = EsiscomTextPrimary,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                    Text(
                        text = stringResource(if (showLyrics) R.string.lyrics_title else R.string.now_playing),
                        style = MaterialTheme.typography.labelLarge,
                        color = EsiscomTextSecondary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        FilledTonalIconButton(
                            onClick = { showLyrics = !showLyrics },
                            shape = topBtnShape,
                            modifier = Modifier
                                .size(36.dp)
                                .border(1.dp, EsiscomHairline, topBtnShape),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = if (showLyrics) EsiscomPhosphor.copy(alpha = 0.16f) else EsiscomSurfaceRaised,
                                contentColor = if (showLyrics) EsiscomPhosphor else EsiscomTextPrimary,
                            ),
                        ) {
                            Icon(
                                Icons.Filled.Lyrics,
                                contentDescription = stringResource(R.string.lyrics_title),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        FilledTonalIconButton(
                            onClick = { stageOpen = true },
                            shape = topBtnShape,
                            modifier = Modifier
                                .size(36.dp)
                                .border(1.dp, EsiscomHairline, topBtnShape),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = EsiscomSurfaceRaised,
                                contentColor = EsiscomTextPrimary,
                            ),
                        ) {
                            Icon(
                                Icons.Filled.Fullscreen,
                                contentDescription = stringResource(R.string.stage_mode),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        FilledTonalIconButton(
                            onClick = { effectsOpen = true },
                            shape = topBtnShape,
                            modifier = Modifier
                                .size(36.dp)
                                .border(1.dp, EsiscomHairline, topBtnShape),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = EsiscomSurfaceRaised,
                                contentColor = EsiscomTextPrimary,
                            ),
                        ) {
                            Icon(
                                Icons.Filled.Tune,
                                contentDescription = stringResource(R.string.audio_effects_title),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        FilledTonalIconButton(
                            onClick = { queueOpen = true },
                            shape = topBtnShape,
                            modifier = Modifier
                                .size(36.dp)
                                .border(1.dp, EsiscomHairline, topBtnShape),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = EsiscomSurfaceRaised,
                                contentColor = EsiscomTextPrimary,
                            ),
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.QueueMusic,
                                contentDescription = stringResource(R.string.queue_title),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        FilledTonalIconButton(
                            onClick = { pickingCover = true },
                            shape = topBtnShape,
                            modifier = Modifier
                                .size(36.dp)
                                .border(1.dp, EsiscomHairline, topBtnShape),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = EsiscomSurfaceRaised,
                                contentColor = EsiscomTextPrimary,
                            ),
                        ) {
                            Icon(
                                Icons.Filled.ImageSearch,
                                contentDescription = stringResource(R.string.cover_search),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                AnimatedContent(
                    targetState = showLyrics,
                    transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(180)) },
                    label = "artOrLyrics",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) { lyricsVisible ->
                    if (lyricsVisible) {
                        LyricsView(
                            lyrics = lyrics,
                            loading = lyricsLoading,
                            positionMs = shownPosition,
                            accentColor = coverColors.accent,
                            onSeek = { app.player.seekTo(it) },
                            onRetry = { lyricsReloadTick++ },
                        )
                    } else {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            val artShape = RoundedCornerShape(12.dp)
                            Artwork(
                                uri = activeArtwork,
                                animated = true,
                                playing = state.isPlaying,
                                displayMode = displayMode,
                                shape = artShape,
                                modifier = Modifier
                                    .fillMaxWidth(0.88f)
                                    .aspectRatio(1f)
                                    .graphicsLayer {
                                        scaleX = artScale
                                        scaleY = artScale
                                    }
                                    .border(1.dp, EsiscomHairline, artShape)
                                    .clip(artShape)
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        when (displayMode) {
                                            CoverDisplayMode.COVER -> {
                                                displayMode = CoverDisplayMode.VINYL_LP
                                                pillLabelRes = R.string.cover_mode_vinyl_lp
                                            }
                                            CoverDisplayMode.VINYL_LP -> {
                                                displayMode = CoverDisplayMode.ANIMATION
                                                animStepsRemaining = CoverStyle.entries.size - 1
                                                pillLabelRes = currentStyle.labelRes()
                                            }
                                            CoverDisplayMode.ANIMATION -> {
                                                if (animStepsRemaining > 0) {
                                                    app.visualPrefs.cycleStyle()
                                                    val next = CoverStyle.entries[(CoverStyle.entries.indexOf(currentStyle) + 1) % CoverStyle.entries.size]
                                                    animStepsRemaining--
                                                    pillLabelRes = next.labelRes()
                                                } else {
                                                    displayMode = CoverDisplayMode.COVER
                                                    pillLabelRes = R.string.cover_mode_original
                                                }
                                            }
                                        }
                                        styleToastTick++
                                    },
                            )

                            androidx.compose.animation.AnimatedVisibility(
                                visible = showStylePill,
                                enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.94f),
                                exit = fadeOut(tween(180)),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 12.dp),
                            ) {
                                Surface(
                                    color = EsiscomLcdBg.copy(alpha = 0.90f),
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier.border(1.dp, EsiscomHairline, RoundedCornerShape(6.dp)),
                                ) {
                                    Text(
                                        text = stringResource(pillLabelRes),
                                        style = EsiscomLcdTextStyle.copy(fontSize = 12.sp),
                                        color = EsiscomPhosphor,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Winamp LCD & Spectrum Analyzer Deck
                val lcdShape = RoundedCornerShape(10.dp)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(lcdShape)
                        .background(EsiscomLcdBg)
                        .border(1.dp, EsiscomHairline, lcdShape)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = formatTime(shownPosition),
                                style = EsiscomLcdTextStyle.copy(fontSize = 15.sp),
                                color = EsiscomPhosphor,
                            )
                            Text(
                                text = " / ${formatTime(state.durationMs)}",
                                style = EsiscomLcdTextStyle.copy(fontSize = 12.sp),
                                color = EsiscomTextSecondary,
                            )
                        }
                        Text(
                            text = if (state.isPlaying) "STEREO" else "PAUSED",
                            style = EsiscomLcdTextStyle.copy(fontSize = 11.sp),
                            color = if (state.isPlaying) EsiscomAmber else EsiscomTextMuted,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    EqualizerBars(
                        count = 20,
                        playing = state.isPlaying,
                        showPeaks = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp),
                    )
                }

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = state.title.orEmpty(),
                            style = MaterialTheme.typography.headlineSmall,
                            color = EsiscomTextPrimary,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee(
                                iterations = Int.MAX_VALUE,
                                initialDelayMillis = 1_500,
                                repeatDelayMillis = 2_000,
                                velocity = 36.dp,
                            ),
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = state.artist ?: stringResource(R.string.unknown_artist),
                            style = MaterialTheme.typography.titleMedium,
                            color = EsiscomTextSecondary,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee(
                                iterations = Int.MAX_VALUE,
                                initialDelayMillis = 2_000,
                                repeatDelayMillis = 2_500,
                                velocity = 32.dp,
                            ),
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            if (mediaId != null) scope.launch { app.userData.setFavorite(mediaId, !isFavorite) }
                        },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                            contentDescription = stringResource(
                                if (isFavorite) R.string.action_favorite_remove else R.string.action_favorite_add,
                            ),
                            tint = if (isFavorite) EsiscomPhosphor else EsiscomTextSecondary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                Slider(
                    value = shownPosition.toFloat(),
                    onValueChange = { seeking = it.toLong() },
                    onValueChangeFinished = {
                        seeking?.let { app.player.seekTo(it) }
                        seeking = null
                    },
                    valueRange = 0f..duration.toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = EsiscomPhosphor,
                        activeTrackColor = EsiscomPhosphor,
                        inactiveTrackColor = EsiscomSurfaceRaised,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Spacer(Modifier.height(8.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { app.player.toggleShuffle() }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            Icons.Filled.Shuffle,
                            contentDescription = stringResource(R.string.player_shuffle),
                            tint = if (state.shuffle) EsiscomPhosphor else EsiscomTextSecondary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    IconButton(onClick = { app.player.previous() }, modifier = Modifier.size(52.dp)) {
                        Icon(
                            Icons.Filled.SkipPrevious,
                            contentDescription = stringResource(R.string.player_previous),
                            tint = EsiscomTextPrimary,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                    FilledIconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            app.player.togglePlayPause()
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(
                            containerColor = EsiscomTextPrimary,
                            contentColor = EsiscomBackground,
                        ),
                        modifier = Modifier.size(68.dp),
                    ) {
                        AnimatedContent(
                            targetState = state.isPlaying,
                            transitionSpec = {
                                (fadeIn(tween(140)) + scaleIn(initialScale = 0.8f))
                                    .togetherWith(fadeOut(tween(100)) + scaleOut(targetScale = 0.8f))
                            },
                            label = "playPause",
                        ) { playing ->
                            Icon(
                                imageVector = if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = stringResource(
                                    if (playing) R.string.player_pause else R.string.player_play,
                                ),
                                modifier = Modifier.size(36.dp),
                            )
                        }
                    }
                    IconButton(onClick = { app.player.next() }, modifier = Modifier.size(52.dp)) {
                        Icon(
                            Icons.Filled.SkipNext,
                            contentDescription = stringResource(R.string.player_next),
                            tint = EsiscomTextPrimary,
                            modifier = Modifier.size(32.dp),
                        )
                    }
                    IconButton(onClick = { app.player.cycleRepeat() }, modifier = Modifier.size(48.dp)) {
                        Icon(
                            imageVector = if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                            contentDescription = stringResource(R.string.player_repeat),
                            tint = if (state.repeatMode == Player.REPEAT_MODE_OFF) EsiscomTextSecondary else EsiscomPhosphor,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = stageOpen,
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(180)),
            ) {
                StageVisualizerOverlay(
                    state = state,
                    backdropColor = coverColors.backdrop,
                    onCycleStyle = { app.visualPrefs.cycleStyle() },
                    onTogglePlayPause = { app.player.togglePlayPause() },
                    onClose = { stageOpen = false },
                )
            }
        }
    }
}

private fun CoverStyle.labelRes(): Int = when (this) {
    CoverStyle.BARS -> R.string.style_bars
    CoverStyle.EQUALIZER -> R.string.style_equalizer
    CoverStyle.PULSE -> R.string.style_pulse
    CoverStyle.VINYL -> R.string.style_vinyl
}
