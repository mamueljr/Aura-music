package com.esiscom.music.player

import android.content.Context
import android.os.SystemClock
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Dual-player crossfade controller: when enabled, spins up a short-lived secondary ExoPlayer
 * (without requesting audio focus) to fade out the outgoing track while fading in the next track
 * on the primary player.
 */
class CrossfadeController(
    private val context: Context,
    private val mainPlayer: ExoPlayer,
    private val scope: CoroutineScope,
) {
    private var monitorJob: Job? = null
    private var fadeJob: Job? = null
    private var outgoingPlayer: ExoPlayer? = null
    private var enabled: Boolean = false
    private var durationSeconds: Int = 5

    fun updateConfig(enabled: Boolean, seconds: Int) {
        this.enabled = enabled
        this.durationSeconds = seconds
        if (!enabled) {
            cancelFade()
        }
    }

    fun start() {
        if (monitorJob != null) return
        monitorJob = scope.launch {
            while (true) {
                delay(200L)
                if (!enabled || fadeJob?.isActive == true) continue
                if (!mainPlayer.isPlaying) continue
                if (mainPlayer.nextMediaItemIndex == C.INDEX_UNSET) continue

                val duration = mainPlayer.duration
                val position = mainPlayer.currentPosition
                val fadeMs = durationSeconds * 1_000L
                if (duration <= fadeMs * 2L || position <= 0L) continue

                val sleepRemaining = SleepTimerManager.remainingMs.value
                if (sleepRemaining != null && sleepRemaining <= fadeMs + 1_000L) continue

                val remaining = duration - position
                if (remaining in 350L..fadeMs) {
                    beginCrossfade(remaining)
                }
            }
        }
    }

    fun cancelFade() {
        fadeJob?.cancel()
        fadeJob = null
        mainPlayer.volume = 1f
        releaseOutgoing()
    }

    fun release() {
        monitorJob?.cancel()
        monitorJob = null
        cancelFade()
    }

    private fun beginCrossfade(fadeMs: Long) {
        val currentItem = mainPlayer.currentMediaItem ?: return
        val currentPos = mainPlayer.currentPosition.coerceAtLeast(0L)
        val speed = mainPlayer.playbackParameters.speed

        val attrs = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val secondary = ExoPlayer.Builder(context)
            .setAudioAttributes(attrs, false)
            .build()
        outgoingPlayer = secondary

        secondary.setMediaItem(currentItem, currentPos)
        secondary.setPlaybackSpeed(speed)
        secondary.volume = 1f
        secondary.prepare()
        secondary.play()

        mainPlayer.volume = 0f
        mainPlayer.seekToNextMediaItem()

        fadeJob = scope.launch {
            val startElapsed = SystemClock.elapsedRealtime()
            try {
                while (true) {
                    val elapsed = SystemClock.elapsedRealtime() - startElapsed
                    val t = (elapsed.toFloat() / fadeMs.toFloat()).coerceIn(0f, 1f)
                    secondary.volume = (1f - t).coerceIn(0f, 1f)
                    mainPlayer.volume = t
                    if (t >= 1f) break
                    delay(40L)
                }
            } finally {
                mainPlayer.volume = 1f
                releaseOutgoing()
            }
        }
    }

    private fun releaseOutgoing() {
        try {
            outgoingPlayer?.stop()
            outgoingPlayer?.release()
        } catch (_: Exception) {
        }
        outgoingPlayer = null
    }
}
