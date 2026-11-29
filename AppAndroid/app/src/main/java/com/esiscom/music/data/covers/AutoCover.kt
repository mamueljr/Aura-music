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
    val results = CoverSearch.search("$artist $title".trim())
    val best = results.firstOrNull {
        it.title.equals(title, ignoreCase = true) && it.artist.equals(artist, ignoreCase = true)
    } ?: results.firstOrNull { it.title.equals(title, ignoreCase = true) } ?: return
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
    } catch (e: Exception) {
        false
    } finally {
        retriever.release()
    }
}
