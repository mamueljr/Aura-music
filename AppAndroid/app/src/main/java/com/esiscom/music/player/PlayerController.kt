package com.esiscom.music.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.esiscom.music.data.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class PlayerState(
    val mediaId: Long? = null,
    val title: String? = null,
    val artist: String? = null,
    val album: String? = null,
    val artworkUri: Uri? = null,
    val isPlaying: Boolean = false,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val durationMs: Long = 0L,
    val currentIndex: Int = 0,
)

data class QueueItem(
    val index: Int,
    val mediaId: Long?,
    val title: String,
    val artist: String,
    val artworkUri: Uri?,
)

class PlayerController(context: Context) {

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    private val _queue = MutableStateFlow<List<QueueItem>>(emptyList())
    val queue: StateFlow<List<QueueItem>> = _queue.asStateFlow()

    val sleepTimerRemainingMs: StateFlow<Long?> = SleepTimerManager.remainingMs

    private var controller: MediaController? = null
    private val pending = mutableListOf<(MediaController) -> Unit>()

    init {
        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        future.addListener({
            val c = try {
                future.get()
            } catch (_: Exception) {
                pending.clear()
                return@addListener
            }
            c.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) = publish(c)
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) = publish(c)
                override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) = publish(c)
                override fun onRepeatModeChanged(repeatMode: Int) = publish(c)
                override fun onPlaybackStateChanged(playbackState: Int) = publish(c)
                override fun onTimelineChanged(timeline: Timeline, reason: Int) = publish(c)
            })
            controller = c
            pending.forEach { it(c) }
            pending.clear()
            publish(c)
        }, ContextCompat.getMainExecutor(context))
    }

    fun playTracks(tracks: List<Track>, startIndex: Int, shuffle: Boolean = false) = withController { c ->
        c.shuffleModeEnabled = shuffle
        c.setMediaItems(tracks.map { it.toMediaItem() }, startIndex, 0L)
        c.prepare()
        c.play()
    }

    fun playNext(track: Track) = withController { c ->
        if (c.mediaItemCount == 0) {
            c.setMediaItems(listOf(track.toMediaItem()), 0, 0L)
            c.prepare()
            c.play()
        } else {
            val insertAt = (c.currentMediaItemIndex + 1).coerceAtMost(c.mediaItemCount)
            c.addMediaItem(insertAt, track.toMediaItem())
            publish(c)
        }
    }

    fun addToQueue(track: Track) = withController { c ->
        if (c.mediaItemCount == 0) {
            c.setMediaItems(listOf(track.toMediaItem()), 0, 0L)
            c.prepare()
            c.play()
        } else {
            c.addMediaItem(track.toMediaItem())
            publish(c)
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) = withController { c ->
        if (fromIndex in 0 until c.mediaItemCount && toIndex in 0 until c.mediaItemCount && fromIndex != toIndex) {
            c.moveMediaItem(fromIndex, toIndex)
            publish(c)
        }
    }

    fun jumpTo(index: Int) = withController { c ->
        if (index in 0 until c.mediaItemCount) {
            c.seekToDefaultPosition(index)
            c.play()
        }
    }

    fun removeFromQueue(index: Int) = withController { c ->
        if (index in 0 until c.mediaItemCount && index != c.currentMediaItemIndex) {
            c.removeMediaItem(index)
            publish(c)
        }
    }

    fun togglePlayPause() = withController { c ->
        if (c.isPlaying) c.pause() else c.play()
    }

    fun next() = withController { it.seekToNext() }

    fun previous() = withController { it.seekToPrevious() }

    fun seekTo(positionMs: Long) = withController { it.seekTo(positionMs) }

    fun toggleShuffle() = withController { c ->
        c.shuffleModeEnabled = !c.shuffleModeEnabled
    }

    fun cycleRepeat() = withController { c ->
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun currentPositionMs(): Long = controller?.currentPosition ?: 0L

    fun setSleepTimer(minutes: Int?) {
        SleepTimerManager.setTimer(minutes)
    }

    private fun withController(block: (MediaController) -> Unit) {
        val c = controller
        if (c != null) block(c) else pending.add(block)
    }

    private fun publish(c: MediaController) {
        val metadata = c.mediaMetadata
        _state.value = PlayerState(
            mediaId = c.currentMediaItem?.mediaId?.toLongOrNull(),
            title = metadata.title?.toString(),
            artist = metadata.artist?.toString(),
            album = metadata.albumTitle?.toString(),
            artworkUri = metadata.artworkUri,
            isPlaying = c.isPlaying,
            shuffle = c.shuffleModeEnabled,
            repeatMode = c.repeatMode,
            durationMs = c.duration.takeIf { it > 0 } ?: 0L,
            currentIndex = c.currentMediaItemIndex,
        )
        _queue.value = buildList(c.mediaItemCount) {
            for (i in 0 until c.mediaItemCount) {
                val item = c.getMediaItemAt(i)
                val meta = item.mediaMetadata
                add(
                    QueueItem(
                        index = i,
                        mediaId = item.mediaId.toLongOrNull(),
                        title = meta.title?.toString().orEmpty(),
                        artist = meta.artist?.toString().orEmpty(),
                        artworkUri = meta.artworkUri,
                    ),
                )
            }
        }
    }
}
