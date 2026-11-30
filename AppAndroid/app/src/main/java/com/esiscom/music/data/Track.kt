package com.esiscom.music.data

import android.content.ContentUris
import android.net.Uri

data class Track(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val uri: Uri,
    val folder: String = "",
    val relativePath: String = "",
    val dateAdded: Long = 0L,
) {
    val artworkUri: Uri
        get() = ContentUris.withAppendedId(ALBUM_ART_URI, albumId)

    private companion object {
        val ALBUM_ART_URI: Uri = Uri.parse("content://media/external/audio/albumart")
    }
}
