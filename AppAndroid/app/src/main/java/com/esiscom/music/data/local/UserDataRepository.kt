package com.esiscom.music.data.local

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class UserDataRepository(private val dao: UserDataDao) {

    val playlists: Flow<List<PlaylistEntity>> = dao.playlists()

    val favoriteIds: Flow<Set<Long>> = dao.favoriteIds().map { it.toSet() }

    val coverOverrides: Flow<Map<Long, String>> = dao.covers().map { covers ->
        covers.associate { it.trackId to it.localPath }
    }

    val recentTrackIds: Flow<List<Long>> = dao.recentHistory().map { list ->
        list.map { it.trackId }
    }

    val playCounts: Flow<Map<Long, Int>> = dao.allHistory().map { list ->
        list.associate { it.trackId to it.playCount }
    }

    fun playlist(id: Long): Flow<PlaylistEntity?> = dao.playlist(id)

    fun playlistTrackIds(playlistId: Long): Flow<List<Long>> = dao.playlistTrackIds(playlistId)

    suspend fun createPlaylist(name: String): Long =
        dao.insertPlaylist(PlaylistEntity(name = name.trim()))

    suspend fun renamePlaylist(id: Long, name: String) {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) dao.renamePlaylist(id, trimmed)
    }

    suspend fun deletePlaylist(id: Long) = dao.deletePlaylist(id)

    suspend fun addToPlaylist(playlistId: Long, trackId: Long) {
        val position = dao.playlistSize(playlistId)
        dao.addPlaylistTrack(PlaylistTrackEntity(playlistId, trackId, position))
    }

    suspend fun createPlaylistFromTracks(name: String, trackIds: List<Long>): Long {
        val id = createPlaylist(name)
        trackIds.distinct().forEachIndexed { idx, trackId ->
            dao.addPlaylistTrack(PlaylistTrackEntity(id, trackId, idx))
        }
        return id
    }

    suspend fun removeFromPlaylist(playlistId: Long, trackId: Long) =
        dao.removePlaylistTrack(playlistId, trackId)

    suspend fun setFavorite(trackId: Long, favorite: Boolean) {
        if (favorite) dao.addFavorite(FavoriteEntity(trackId)) else dao.removeFavorite(trackId)
    }

    suspend fun setCover(trackId: Long, localPath: String) =
        dao.upsertCover(CoverEntity(trackId, localPath))

    suspend fun removeCover(trackId: Long) = dao.deleteCover(trackId)

    suspend fun recordPlay(trackId: Long) {
        val current = dao.historyFor(trackId)
        dao.upsertHistory(
            PlayHistoryEntity(
                trackId = trackId,
                playCount = (current?.playCount ?: 0) + 1,
                lastPlayedAt = System.currentTimeMillis(),
            ),
        )
    }
}
