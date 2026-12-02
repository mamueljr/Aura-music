package com.esiscom.music.player

import android.content.Context
import android.content.SharedPreferences
import android.os.Bundle
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.session.CommandButton
import androidx.media3.session.LibraryResult
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaLibraryService.MediaLibrarySession
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSession.ConnectionResult
import androidx.media3.session.MediaSession.MediaItemsWithStartPosition
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.esiscom.music.EsiscomApp
import com.esiscom.music.R
import com.esiscom.music.data.MediaStoreScanner
import com.esiscom.music.data.Track
import com.esiscom.music.widget.MusicWidgetProvider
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
    private var crossfadeController: CrossfadeController? = null
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var resumePrefs: SharedPreferences
    @Volatile
    private var favoriteIdsCache: Set<Long> = emptySet()

    override fun onCreate() {
        super.onCreate()
        AudioEffectsManager.init(this)
        resumePrefs = getSharedPreferences(RESUME_PREFS, MODE_PRIVATE)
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
        val crossfade = CrossfadeController(this, player, mainScope)
        crossfadeController = crossfade
        crossfade.start()

        player.addListener(object : Player.Listener {
            override fun onAudioSessionIdChanged(audioSessionId: Int) {
                AudioEffectsManager.attach(audioSessionId)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                saveResumeState(player)
                updateFavoriteCustomLayout(player)
                syncWidget(player)
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (!isPlaying) {
                    crossfade.cancelFade()
                    saveResumeState(player)
                }
                syncWidget(player)
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK) {
                    crossfade.cancelFade()
                }
            }
        })
        AudioEffectsManager.attach(player.audioSessionId)
        SleepTimerManager.attach(player)
        val session = MediaLibrarySession.Builder(this, player, LibraryCallback()).build()
        librarySession = session

        val app = application as EsiscomApp
        mainScope.launch {
            app.userData.favoriteIds.collect { ids ->
                favoriteIdsCache = ids
                updateFavoriteCustomLayout(player)
            }
        }
        mainScope.launch {
            AudioEffectsManager.state.collect { fx ->
                player.setPlaybackSpeed(fx.playbackSpeed)
                player.skipSilenceEnabled = fx.skipSilence
                crossfade.updateConfig(fx.crossfadeEnabled, fx.crossfadeSeconds)
            }
        }
        updateFavoriteCustomLayout(player)

        // Restore last played song (paused) so MiniPlayer is ready immediately on app launch.
        serviceScope.launch {
            val lastId = resumePrefs.getLong(KEY_LAST_TRACK_ID, -1L)
            if (lastId <= 0L) return@launch
            val tracks = try {
                loadTracks()
            } catch (_: Exception) {
                emptyList()
            }
            val index = tracks.indexOfFirst { it.id == lastId }
            if (index < 0) return@launch
            val lastPos = resumePrefs.getLong(KEY_LAST_POSITION_MS, 0L).coerceAtLeast(0L)
            val mediaItems = tracks.map { it.toMediaItem() }
            mainScope.launch {
                if (player.mediaItemCount == 0) {
                    player.setMediaItems(mediaItems, index, lastPos)
                    player.prepare()
                    updateFavoriteCustomLayout(player)
                    syncWidget(player)
                }
            }
        }
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaLibrarySession? = librarySession

    override fun onDestroy() {
        librarySession?.player?.let { saveResumeState(it) }
        crossfadeController?.release()
        crossfadeController = null
        SleepTimerManager.detach()
        AudioEffectsManager.release()
        librarySession?.run {
            player.release()
            release()
        }
        librarySession = null
        mainScope.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun updateFavoriteCustomLayout(player: Player) {
        val session = librarySession ?: return
        val currentId = player.currentMediaItem?.mediaId?.toLongOrNull()
        val isFav = currentId != null && currentId in favoriteIdsCache
        val button = CommandButton.Builder()
            .setDisplayName(
                getString(if (isFav) R.string.action_favorite_remove else R.string.action_favorite_add),
            )
            .setIconResId(if (isFav) R.drawable.ic_favorite_filled else R.drawable.ic_favorite_border)
            .setSessionCommand(COMMAND_TOGGLE_FAVORITE)
            .build()
        session.setCustomLayout(ImmutableList.of(button))
    }

    private fun syncWidget(player: Player) {
        val meta = player.mediaMetadata
        MusicWidgetProvider.updateWidgets(
            context = this,
            title = meta.title?.toString(),
            artist = meta.artist?.toString(),
            isPlaying = player.isPlaying,
        )
    }

    private fun saveResumeState(player: Player) {
        val trackId = player.currentMediaItem?.mediaId?.toLongOrNull() ?: return
        val positionMs = player.currentPosition.coerceAtLeast(0L)
        resumePrefs.edit()
            .putLong(KEY_LAST_TRACK_ID, trackId)
            .putLong(KEY_LAST_POSITION_MS, positionMs)
            .apply()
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
        return app.library.tracks.value.ifEmpty {
            MediaStoreScanner.scan(this, app.libraryFilter.config.value)
        }
    }

    private suspend fun loadFavoriteTracks(): List<Track> {
        val app = application as EsiscomApp
        val favoriteIds = app.userData.favoriteIds.first()
        return loadTracks().filter { it.id in favoriteIds }
    }

    private suspend fun loadPlaylistTracks(playlistId: Long): List<Track> {
        val app = application as EsiscomApp
        val byId = loadTracks().associateBy { it.id }
        return app.userData.playlistTrackIds(playlistId).first().mapNotNull { byId[it] }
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
            parentId == FAVORITES_ID -> loadFavoriteTracks().map { it.toMediaItem("$FAVORITE_ITEM_PREFIX${it.id}") }
            parentId == PLAYLISTS_ID -> app.userData.playlists.first().map {
                folder("$PLAYLIST_PREFIX${it.id}", it.name)
            }
            parentId.startsWith(PLAYLIST_PREFIX) -> {
                val playlistId = parentId.removePrefix(PLAYLIST_PREFIX).toLongOrNull()
                if (playlistId == null) {
                    emptyList()
                } else {
                    loadPlaylistTracks(playlistId).map {
                        it.toMediaItem("$PLAYLIST_ITEM_PREFIX$playlistId/${it.id}")
                    }
                }
            }
            else -> emptyList()
        }
    }

    private suspend fun searchTracks(query: String): List<Track> =
        com.esiscom.music.data.SearchUtils.filterTracks(loadTracks(), query)

    private inner class LibraryCallback : MediaLibrarySession.Callback {

        override fun onConnect(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): ConnectionResult {
            val sessionCommands = ConnectionResult.DEFAULT_SESSION_AND_LIBRARY_COMMANDS
                .buildUpon()
                .add(COMMAND_TOGGLE_FAVORITE)
                .build()
            return ConnectionResult.AcceptedResultBuilder(session)
                .setAvailableSessionCommands(sessionCommands)
                .build()
        }

        override fun onCustomCommand(
            session: MediaSession,
            controller: MediaSession.ControllerInfo,
            customCommand: SessionCommand,
            args: Bundle,
        ): ListenableFuture<SessionResult> {
            if (customCommand.customAction == ACTION_TOGGLE_FAVORITE) {
                val trackId = session.player.currentMediaItem?.mediaId?.toLongOrNull()
                if (trackId != null) {
                    val app = application as EsiscomApp
                    val nextFav = trackId !in favoriteIdsCache
                    serviceScope.launch { app.userData.setFavorite(trackId, nextFav) }
                }
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }
            return super.onCustomCommand(session, controller, customCommand, args)
        }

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

        override fun onSearch(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            query: String,
            params: MediaLibraryService.LibraryParams?,
        ): ListenableFuture<LibraryResult<Void>> = scoped {
            val count = searchTracks(query).size
            session.notifySearchResultChanged(browser, query, count, params)
            LibraryResult.ofVoid(params)
        }

        override fun onGetSearchResult(
            session: MediaLibrarySession,
            browser: MediaSession.ControllerInfo,
            query: String,
            page: Int,
            pageSize: Int,
            params: MediaLibraryService.LibraryParams?,
        ): ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> = scoped {
            val items = searchTracks(query).map { it.toMediaItem() }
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
            val rawId = mediaItems.singleOrNull()?.mediaId
            if (rawId == null) {
                return@scoped MediaItemsWithStartPosition(mediaItems, startIndex, startPositionMs)
            }

            val (queueTracks, targetId) = when {
                rawId.startsWith(FAVORITE_ITEM_PREFIX) -> {
                    val trackId = rawId.removePrefix(FAVORITE_ITEM_PREFIX).toLongOrNull()
                    loadFavoriteTracks() to trackId
                }
                rawId.startsWith(PLAYLIST_ITEM_PREFIX) -> {
                    val parts = rawId.removePrefix(PLAYLIST_ITEM_PREFIX).split('/')
                    val playlistId = parts.getOrNull(0)?.toLongOrNull()
                    val trackId = parts.getOrNull(1)?.toLongOrNull()
                    if (playlistId != null) loadPlaylistTracks(playlistId) to trackId else emptyList<Track>() to null
                }
                else -> {
                    val trackId = rawId.toLongOrNull()
                    if (trackId != null) loadTracks() to trackId else emptyList<Track>() to null
                }
            }

            val index = if (targetId != null) queueTracks.indexOfFirst { it.id == targetId } else -1
            if (index < 0) {
                MediaItemsWithStartPosition(mediaItems, startIndex, startPositionMs)
            } else {
                MediaItemsWithStartPosition(queueTracks.map { it.toMediaItem() }, index, 0L)
            }
        }

        override fun onPlaybackResumption(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
        ): ListenableFuture<MediaItemsWithStartPosition> = scoped {
            val tracks = loadTracks()
            if (tracks.isEmpty()) {
                return@scoped MediaItemsWithStartPosition(emptyList(), C.INDEX_UNSET, C.TIME_UNSET)
            }
            val lastId = resumePrefs.getLong(KEY_LAST_TRACK_ID, -1L)
            val lastPos = resumePrefs.getLong(KEY_LAST_POSITION_MS, 0L).coerceAtLeast(0L)
            val index = tracks.indexOfFirst { it.id == lastId }.takeIf { it >= 0 } ?: 0
            val startPos = if (tracks[index].id == lastId) lastPos else 0L
            MediaItemsWithStartPosition(tracks.map { it.toMediaItem() }, index, startPos)
        }
    }

    private companion object {
        const val ROOT_ID = "root"
        const val SONGS_ID = "songs"
        const val PLAYLISTS_ID = "playlists"
        const val FAVORITES_ID = "favorites"
        const val PLAYLIST_PREFIX = "playlist/"
        const val PLAYLIST_ITEM_PREFIX = "playlist_item/"
        const val FAVORITE_ITEM_PREFIX = "favorite_item/"
        const val RESUME_PREFS = "esiscom_playback_resume"
        const val KEY_LAST_TRACK_ID = "last_track_id"
        const val KEY_LAST_POSITION_MS = "last_position_ms"
        const val ACTION_TOGGLE_FAVORITE = "com.esiscom.music.action.TOGGLE_FAVORITE"
        val COMMAND_TOGGLE_FAVORITE = SessionCommand(ACTION_TOGGLE_FAVORITE, Bundle.EMPTY)
    }
}
