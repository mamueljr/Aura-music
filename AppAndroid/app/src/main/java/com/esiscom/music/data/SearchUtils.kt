package com.esiscom.music.data

import java.text.Normalizer

object SearchUtils {

    private val DIACRITICS_REGEX = Regex("\\p{InCombiningDiacriticalMarks}+")

    fun normalize(text: String): String {
        if (text.isBlank()) return ""
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        return DIACRITICS_REGEX.replace(decomposed, "").lowercase().trim()
    }

    fun matches(
        title: String,
        artist: String,
        album: String,
        folder: String,
        query: String,
    ): Boolean {
        val q = normalize(query)
        if (q.isEmpty()) return false
        return normalize(title).contains(q) ||
            normalize(artist).contains(q) ||
            normalize(album).contains(q) ||
            normalize(folder).contains(q)
    }

    fun filterTracks(tracks: List<Track>, query: String): List<Track> {
        val q = normalize(query)
        if (q.isEmpty()) return emptyList()
        return tracks.filter { track ->
            matches(track.title, track.artist, track.album, track.folder, q)
        }
    }
}
