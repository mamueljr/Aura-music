package com.esiscom.music.data.covers

import android.content.ContentUris
import android.content.Context
import android.media.MediaMetadataRetriever
import android.provider.MediaStore
import com.esiscom.music.data.local.UserDataRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

suspend fun autoCover(
    context: Context,
    userData: UserDataRepository,
    trackId: Long,
    title: String,
    artist: String,
) {
    if (hasEmbeddedArt(context, trackId)) return

    val cleanTitle = CoverSearch.cleanTerm(title)
    val cleanArtist = CoverSearch.cleanTerm(artist)
    if (cleanTitle.isBlank()) return

    val query = listOf(cleanArtist, cleanTitle).filter { it.isNotBlank() }.joinToString(" ")
    val results = CoverSearch.search(query).ifEmpty {
        if (cleanArtist.isNotBlank()) CoverSearch.search(cleanTitle) else emptyList()
    }
    if (results.isEmpty()) return

    val normTitle = CoverSearch.normalizeForMatch(cleanTitle)
    val normArtist = CoverSearch.normalizeForMatch(cleanArtist)

    val best = results.firstOrNull { result ->
        val rTitle = CoverSearch.normalizeForMatch(result.title)
        val rArtist = CoverSearch.normalizeForMatch(result.artist)
        val titleMatch = rTitle == normTitle || (normTitle.length >= 4 && rTitle.contains(normTitle))
        val artistMatch = normArtist.isBlank() || rArtist == normArtist || rArtist.contains(normArtist) || normArtist.contains(rArtist)
        titleMatch && artistMatch
    } ?: results.firstOrNull { result ->
        val rTitle = CoverSearch.normalizeForMatch(result.title)
        rTitle == normTitle || (normTitle.length >= 4 && (rTitle.contains(normTitle) || normTitle.contains(rTitle)))
    } ?: if (cleanArtist.isNotBlank()) results.firstOrNull() else null

    best ?: return
    val file = CoverSearch.coverFile(context, trackId)
    if (CoverSearch.download(best.largeUrl, file)) {
        userData.setCover(trackId, file.absolutePath)
    }
}

private suspend fun hasEmbeddedArt(context: Context, trackId: Long): Boolean = withContext(Dispatchers.IO) {
    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, trackId)
    val retriever = MediaMetadataRetriever()
    try {
        retriever.setDataSource(context, uri)
        retriever.embeddedPicture != null
    } catch (_: Exception) {
        false
    } finally {
        retriever.release()
    }
}
