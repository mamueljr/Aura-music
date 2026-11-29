package com.esiscom.music.data.covers

import android.content.Context
import android.net.Uri
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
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
        if (term.isBlank()) return@withContext emptyList()
        val query = URLEncoder.encode(term, "UTF-8")
        val body = get("https://itunes.apple.com/search?term=$query&entity=song&limit=15")
            ?: return@withContext emptyList()
        val results = JSONObject(body).optJSONArray("results") ?: return@withContext emptyList()
        buildList {
            for (i in 0 until results.length()) {
                val item = results.getJSONObject(i)
                val art = item.optString("artworkUrl100")
                if (art.isEmpty()) continue
                add(
                    CoverResult(
                        title = item.optString("trackName"),
                        artist = item.optString("artistName"),
                        album = item.optString("collectionName"),
                        thumbUrl = art,
                        largeUrl = art.replace("100x100bb", "600x600bb"),
                    ),
                )
            }
        }
    }

    suspend fun download(url: String, target: File): Boolean = withContext(Dispatchers.IO) {
        try {
            target.parentFile?.mkdirs()
            val connection = URL(url).openConnection() as HttpURLConnection
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            connection.inputStream.use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
            true
        } catch (e: Exception) {
            target.delete()
            false
        }
    }

    fun coverFile(context: Context, trackId: Long): File =
        File(context.filesDir, "covers/$trackId-${System.currentTimeMillis()}.jpg")

    private fun get(url: String): String? = try {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        connection.inputStream.bufferedReader().use { it.readText() }
    } catch (e: Exception) {
        null
    }

    private const val TIMEOUT_MS = 10_000
}

fun Map<Long, String>.coverUri(trackId: Long?): Uri? {
    val path = if (trackId == null) null else this[trackId]
    return path?.let { Uri.fromFile(File(it)) }
}
