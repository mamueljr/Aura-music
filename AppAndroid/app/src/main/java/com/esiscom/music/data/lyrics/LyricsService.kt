package com.esiscom.music.data.lyrics

import android.content.Context
import com.esiscom.music.BuildConfig
import com.esiscom.music.data.covers.CoverSearch
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class LyricLine(
    val timeMs: Long,
    val text: String,
)

data class LyricsResult(
    val synced: List<LyricLine>,
    val plain: String?,
) {
    val isEmpty: Boolean get() = synced.isEmpty() && plain.isNullOrBlank()
}

private sealed interface HttpResponse {
    data class Ok(val body: String) : HttpResponse
    data object NotFound : HttpResponse
    data object NetworkError : HttpResponse
}

object LyricsService {

    suspend fun fetch(
        context: Context,
        trackId: Long,
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
        forceRefresh: Boolean = false,
    ): LyricsResult = withContext(Dispatchers.IO) {
        val cacheFile = File(context.filesDir, "lyrics/$trackId.json")
        if (!forceRefresh && cacheFile.exists()) {
            parseCached(cacheFile)?.let { return@withContext it }
        }

        val cleanTitle = CoverSearch.cleanTerm(title)
        val cleanArtist = CoverSearch.cleanTerm(artist)
        if (cleanTitle.isBlank()) return@withContext LyricsResult(emptyList(), null)

        var networkFailed = false
        val exact = queryExact(cleanTitle, cleanArtist, album, durationMs) { networkFailed = true }
        val fetched = exact
            ?: querySearch(listOf(cleanArtist, cleanTitle).filter { it.isNotBlank() }.joinToString(" ")) {
                networkFailed = true
            }

        if (fetched != null) {
            saveCache(cacheFile, fetched)
            return@withContext fetched
        }
        val empty = LyricsResult(emptyList(), null)
        // Only cache negative results when the server actually responded (not on offline/timeout errors).
        if (!networkFailed) {
            saveCache(cacheFile, empty)
        }
        empty
    }

    private fun queryExact(
        title: String,
        artist: String,
        album: String,
        durationMs: Long,
        onNetworkError: () -> Unit,
    ): LyricsResult? {
        if (artist.isBlank()) return null
        val params = buildString {
            append("track_name=").append(URLEncoder.encode(title, "UTF-8"))
            append("&artist_name=").append(URLEncoder.encode(artist, "UTF-8"))
            if (album.isNotBlank()) {
                append("&album_name=").append(URLEncoder.encode(CoverSearch.cleanTerm(album), "UTF-8"))
            }
            if (durationMs > 0) {
                append("&duration=").append(durationMs / 1000)
            }
        }
        return when (val res = get("https://lrclib.net/api/get?$params")) {
            is HttpResponse.Ok -> try {
                parseItem(JSONObject(res.body))
            } catch (_: Exception) {
                null
            }
            HttpResponse.NotFound -> null
            HttpResponse.NetworkError -> {
                onNetworkError()
                null
            }
        }
    }

    private fun querySearch(query: String, onNetworkError: () -> Unit): LyricsResult? {
        if (query.isBlank()) return null
        val encoded = URLEncoder.encode(query, "UTF-8")
        val body = when (val res = get("https://lrclib.net/api/search?q=$encoded")) {
            is HttpResponse.Ok -> res.body
            HttpResponse.NotFound -> return null
            HttpResponse.NetworkError -> {
                onNetworkError()
                return null
            }
        }
        val arr = try {
            JSONArray(body)
        } catch (_: Exception) {
            return null
        }
        if (arr.length() == 0) return null
        for (i in 0 until arr.length()) {
            val item = arr.getJSONObject(i)
            if (item.optString("syncedLyrics").isNotBlank()) {
                return parseItem(item)
            }
        }
        return parseItem(arr.getJSONObject(0))
    }

    private fun parseItem(obj: JSONObject): LyricsResult? {
        val syncedRaw = obj.optString("syncedLyrics").takeIf { it.isNotBlank() }
        val plainRaw = obj.optString("plainLyrics").takeIf { it.isNotBlank() }
        val synced = if (syncedRaw != null) parseLrc(syncedRaw) else emptyList()
        if (synced.isEmpty() && plainRaw.isNullOrBlank()) return null
        return LyricsResult(synced = synced, plain = plainRaw)
    }

    fun parseLrc(lrc: String): List<LyricLine> {
        val regex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?](.*)""")
        return buildList {
            for (rawLine in lrc.lines()) {
                val match = regex.find(rawLine.trim()) ?: continue
                val min = match.groupValues[1].toLongOrNull() ?: continue
                val sec = match.groupValues[2].toLongOrNull() ?: continue
                val fracStr = match.groupValues[3]
                val ms = when (fracStr.length) {
                    1 -> (fracStr.toLongOrNull() ?: 0L) * 100
                    2 -> (fracStr.toLongOrNull() ?: 0L) * 10
                    3 -> fracStr.toLongOrNull() ?: 0L
                    else -> 0L
                }
                val text = match.groupValues[4].trim()
                if (text.isNotEmpty()) {
                    add(LyricLine(timeMs = (min * 60 + sec) * 1000 + ms, text = text))
                }
            }
        }.sortedBy { it.timeMs }
    }

    private fun parseCached(file: File): LyricsResult? = try {
        val obj = JSONObject(file.readText())
        val syncedRaw = obj.optString("synced").takeIf { it.isNotBlank() }
        val plainRaw = obj.optString("plain").takeIf { it.isNotBlank() }
        LyricsResult(
            synced = if (syncedRaw != null) parseLrc(syncedRaw) else emptyList(),
            plain = plainRaw,
        )
    } catch (_: Exception) {
        null
    }

    private fun saveCache(file: File, result: LyricsResult) {
        try {
            file.parentFile?.mkdirs()
            val syncedText = result.synced.joinToString("\n") { line ->
                val min = line.timeMs / 60000
                val sec = (line.timeMs % 60000) / 1000
                val cs = (line.timeMs % 1000) / 10
                "[%02d:%02d.%02d]%s".format(min, sec, cs, line.text)
            }
            val obj = JSONObject()
                .put("synced", syncedText)
                .put("plain", result.plain.orEmpty())
            file.writeText(obj.toString())
        } catch (_: Exception) {
        }
    }

    private fun get(url: String): HttpResponse {
        var connection: HttpURLConnection? = null
        return try {
            connection = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = TIMEOUT_MS
                readTimeout = TIMEOUT_MS
                setRequestProperty("User-Agent", userAgent)
            }
            when (connection.responseCode) {
                in 200..299 -> HttpResponse.Ok(connection.inputStream.bufferedReader().use { it.readText() })
                404 -> HttpResponse.NotFound
                else -> HttpResponse.NetworkError
            }
        } catch (_: Exception) {
            HttpResponse.NetworkError
        } finally {
            connection?.disconnect()
        }
    }

    private const val TIMEOUT_MS = 10_000
    private val userAgent: String = "ESISCOM-Music-Android/${BuildConfig.VERSION_NAME} (https://www.esiscom.com)"
}
