package com.esiscom.music.player

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.esiscom.music.data.Track

fun Track.toMediaItem(mediaId: String = id.toString()): MediaItem = MediaItem.Builder()
    .setMediaId(mediaId)
    .setUri(uri)
    .setMediaMetadata(
        MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(artworkUri)
            .setIsPlayable(true)
            .setIsBrowsable(false)
            .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
            .build(),
    )
    .build()
