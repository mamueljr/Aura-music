package com.esiscom.music.data.covers

import android.content.Context
import android.net.Uri
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.Normalizer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class CoverResult(
    val title: String,
    val artist: String,
    val album: String,
    val thumbUrl: String,
    val largeUrl: String,
)

object CoverSearch {

    suspend fun search(term: String): List<CoverResult> = withContext(Dispatchers.IO) {
        val cleaned = cleanTerm(term)
        if (cleaned.isBlank()) return@withContext emptyList()

        val songResults = queryItunes(cleaned, entity = "song", limit = 16)
        val combined = if (songResults.size >= 4) {
            songResults
        } else {
            val albumResults = queryItunes(cleaned, entity = "album", limit = 10)
            (songResults + albumResults).distinctBy { it.largeUrl }
        }
        combined
    }

    suspend fun download(url: String, target: File): Boolean = withContext(Dispatchers.IO) {
        var connection: HttpURLConnection? = null
        try {
            target.parentFile?.mkdirs()
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (connection.responseCode !in 200..299) {
                target.delete()
                return@withContext false
            }
            connection.inputStream.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
            if (target.length() < MIN_IMAGE_BYTES) {
                target.delete()
                return@withContext false
            }
            true
        } catch (_: Exception) {
            target.delete()
            false
        } finally {
            connection?.disconnect()
        }
    }

    fun coverFile(context: Context, trackId: Long): File =
        File(context.filesDir, "covers/$trackId-${System.currentTimeMillis()}.jpg")

    fun cleanTerm(raw: String): String {
        var s = raw.trim()
        // Strip common unknown placeholders
        s = s.replace(Regex("""(?i)<unknown>|unknown artist|artista desconocido"""), " ")
        // Strip file extensions and leading track numbers like "01 - " or "01."
        s = s.replace(Regex("""(?i)\.(mp3|flac|m4a|wav|ogg|aac|opus)$"""), "")
        s = s.replace(Regex("""^\d{1,3}\s*[-._)]\s*"""), "")
        // Strip bracketed noise like (Official Video), [Lyrics], (Audio), etc.
        s = s.replace(Regex("""[\(\[][^)\]]*(official|video|audio|lyric|lyrics|hd|hq|4k|remaster|live|explicit|visualizer)[^)\]]*[\)\]]""", RegexOption.IGNORE_CASE), " ")
        // Strip featuring suffixes
        s = s.replace(Regex("""(?i)\b(feat\.?|ft\.?)\b.*"""), " ")
        // Replace underscores and collapse whitespace
        s = s.replace('_', ' ').replace(Regex("""\s+"""), " ").trim()
        return s
    }

    fun normalizeForMatch(raw: String): String {
        val cleaned = cleanTerm(raw).lowercase()
        val decomposed = Normalizer.normalize(cleaned, Normalizer.Form.NFD)
        return decomposed
            .replace(Regex("""\p{InCombiningDiacriticalMarks}+"""), "")
            .replace(Regex("""[^\p{Alnum}\s]"""), " ")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    private fun queryItunes(term: String, entity: String, limit: Int): List<CoverResult> {
        val query = URLEncoder.encode(term, "UTF-8")
        val body = get("https://itunes.apple.com/search?term=$query&entity=$entity&limit=$limit")
            ?: return emptyList()
        val results = JSONObject(body).optJSONArray("results") ?: return emptyList()
        return buildList {
            for (i in 0 until results.length()) {
                val item = results.getJSONObject(i)
                val art = item.optString("artworkUrl100")
                if (art.isEmpty()) continue
                val title = item.optString("trackName").ifBlank { item.optString("collectionName") }
                add(
                    CoverResult(
                        title = title,
                        artist = item.optString("artistName"),
                        album = item.optString("collectionName"),
                        thumbUrl = art.replace("100x100bb", "300x300bb"),
                        largeUrl = art.replace("100x100bb", "600x600bb"),
                    ),
                )
            }
        }.distinctBy { it.largeUrl }
    }

    private fun get(url: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("User-Agent", USER_AGENT)
            }
            if (connection.responseCode !in 200..299) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private const val TIMEOUT_MS = 10_000
    private const val MIN_IMAGE_BYTES = 1024L
    private const val USER_AGENT = "ESISCOM-Music-Android/0.1"
}

fun Map<Long, String>.coverUri(trackId: Long?): Uri? {
    val path = if (trackId == null) null else this[trackId]
    return path?.let { Uri.fromFile(File(it)) }
}
