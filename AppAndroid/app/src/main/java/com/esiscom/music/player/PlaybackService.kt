package com.esiscom.music.player

import android.content.Context
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSession.MediaItemsWithStartPosition
import com.esiscom.music.EsiscomApp
import com.esiscom.music.R
import com.esiscom.music.data.MediaStoreScanner
import com.esiscom.music.data.Track
import com.google.common.collect.ImmutableList
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.SettableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PlaybackService : MediaLibraryService() {

    private var librarySession: MediaLibrarySession? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink = DefaultAudioSink.Builder(context)
                .setAudioProcessors(arrayOf(LevelsProcessor()))
                .build()
        }
        val player = ExoPlayer.Builder(this, renderersFactory)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
        player.addListener(object : androidx.media3.common.Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                AudioEffectsManager.attach(audioSessionId)
            }
        })
        AudioEffectsManager.attach(player.audioSessionId)
        librarySession = MediaLibrarySession.Builder(this, player, LibraryCallback()).build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = librarySession

    override fun onDestroy() {
        AudioEffectsManager.release()
        librarySession?.run {
            player.release()
            release()
        }
        librarySession = null
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun <T> scoped(block: suspend () -> T): ListenableFuture<T> {
        val future = SettableFuture.create<T>()
        serviceScope.launch {
            try {
                future.set(block())
            } catch (e: Exception) {
                future.setException(e)
            }
        }
        return future
    }

    private suspend fun loadTracks(): List<Track> {
        val app = application as EsiscomApp
        return app.library.tracks.value.ifEmpty { MediaStoreScanner.scan(this) }
    }

    private fun folder(id: String, title: String): MediaItem = MediaItem.Builder()
        .setMediaId(id)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setIsBrowsable(true)
                .setIsPlayable(false)
                .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
                .build(),
        )
        .build()

    private suspend fun childrenOf(parentId: String): List<MediaItem> {
        val app = application as EsiscomApp
        return when {
            parentId == ROOT_ID -> listOf(
                folder(SONGS_ID, getString(R.string.tab_library)),
                folder(PLAYLISTS_ID, getString(R.string.tab_playlists)),
                folder(FAVORITES_ID, getString(R.string.tab_favorites)),
            )
            parentId == SONGS_ID -> loadTracks().map { it.toMediaItem() }
            parentId == FAVORITES_ID -> {
                val favoriteIds = app.userData.favoriteIds.first()
                loadTracks().filter { it.id in favoriteIds }.map { it.toMediaItem() }
            }
            parentId == PLAYLISTS_ID -> app.userData.playlists.first().map {
                folder("$PLAYLIST_PREFIX${it.id}", it.name)
            }
            parentId.startsWith(PLAYLIST_PREFIX) -> {
                val playlistId = parentId.removePrefix(PLAYLIST_PREFIX).toLongOrNull()
                if (playlistId == null) {
                    emptyList()
                } else {
                    val byId = loadTracks().associateBy { it.id }
                    app.userData.playlistTrackIds(playlistId).first().mapNotNull { byId[it]?.toMediaItem() }
                }
            }
            else -> emptyList()
        }
    }

    private inner class LibraryCallback : MediaLibrarySession.Callback {

        override fun onGetLibraryRoot(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            params: MediaLibraryService.LibraryParams?,
        ): ListenableFuture<LibraryResult<MediaItem>> =
            Futures.immediateFuture(LibraryResult.ofItem(folder(ROOT_ID, getString(R.string.app_name)), params))

        override fun onGetChildren(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            parentId: String,
            page: Int,
            pageSize: Int,
            params: MediaLibraryService.LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = scoped {
            val items = childrenOf(parentId)
            val slice = items.drop(page * pageSize).take(pageSize)
            LibraryResult.ofItemList(ImmutableList.copyOf(slice), params)
        }

        override fun onSetMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
            startIndex: Int,
            startPositionMs: Long,
        ): ListenableFuture<MediaItemsWithStartPosition> = scoped {
            val selectedId = mediaItems.singleOrNull()?.mediaId?.toLongOrNull()
            val tracks = if (selectedId == null) emptyList() else loadTracks()
            val index = tracks.indexOfFirst { it.id == selectedId }
            if (index < 0) {
                MediaItemsWithStartPosition(mediaItems, startIndex, startPositionMs)
            } else {
                MediaItemsWithStartPosition(tracks.map { it.toMediaItem() }, index, 0L)
            }
        }
    }

    private companion object {
        const val ROOT_ID = "root"
        const val SONGS_ID = "songs"
        const val PLAYLISTS_ID = "playlists"
        const val FAVORITES_ID = "favorites"
        const val PLAYLIST_PREFIX = "playlist/"
    }
}
