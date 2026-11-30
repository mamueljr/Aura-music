package com.esiscom.music.data

data class LibraryFilterConfig(
    val excludeNonMusicFolders: Boolean = true,
    val minDurationSec: Int = 30,
    val excludedFolders: Set<String> = emptySet(),
    val includedFolders: Set<String> = emptySet(),
)

data class FolderSummary(
    val name: String,
    val trackCount: Int,
    val isNonMusicByDefault: Boolean,
    val enabled: Boolean,
)

object AudioFilter {

    private val NON_MUSIC_PATH_TOKENS = listOf(
        "whatsapp",
        "telegram",
        "sound_recorder",
        "callrecord",
        "call_rec",
        "call recordings",
        "recordings",
        "ringtones",
        "notifications",
        "alarms",
        "voice notes",
        "voicenotes",
        "audiobooks",
        "podcasts",
    )

    private val VOICE_NOTE_TITLE_REGEX = Regex("^(ptt|aud)-\\d{8}-wa\\d+.*", RegexOption.IGNORE_CASE)

    fun isNonMusicPath(rawPath: String, folder: String = ""): Boolean {
        val normalized = "${rawPath.lowercase()}/${folder.lowercase()}"
        return NON_MUSIC_PATH_TOKENS.any { token -> normalized.contains(token) }
    }

    fun isVoiceNoteTitle(title: String): Boolean = VOICE_NOTE_TITLE_REGEX.matches(title.trim())

    fun isNonMusicAudio(rawPath: String, folder: String, title: String): Boolean =
        isNonMusicPath(rawPath, folder) || isVoiceNoteTitle(title)

    fun shouldInclude(
        rawPath: String,
        folder: String,
        title: String,
        durationMs: Long,
        config: LibraryFilterConfig,
    ): Boolean {
        if (folder.isNotEmpty() && folder in config.excludedFolders) return false
        if (config.minDurationSec > 0 && durationMs > 0L && durationMs < config.minDurationSec * 1_000L) {
            return false
        }
        if (folder.isNotEmpty() && folder in config.includedFolders) return true
        if (config.excludeNonMusicFolders && isNonMusicAudio(rawPath, folder, title)) return false
        return true
    }

    fun shouldInclude(track: Track, config: LibraryFilterConfig): Boolean =
        shouldInclude(
            rawPath = track.relativePath,
            folder = track.folder,
            title = track.title,
            durationMs = track.durationMs,
            config = config,
        )

    fun summarizeFolders(allTracks: List<Track>, config: LibraryFilterConfig): List<FolderSummary> =
        allTracks
            .filter { it.folder.isNotBlank() }
            .groupBy { it.folder }
            .map { (folder, list) ->
                val nonMusic = list.any { isNonMusicPath(it.relativePath, folder) }
                val enabled = when {
                    folder in config.excludedFolders -> false
                    folder in config.includedFolders -> true
                    config.excludeNonMusicFolders && nonMusic -> false
                    else -> true
                }
                FolderSummary(
                    name = folder,
                    trackCount = list.size,
                    isNonMusicByDefault = nonMusic,
                    enabled = enabled,
                )
            }
            .sortedWith(compareByDescending<FolderSummary> { it.enabled }.thenBy { it.name.lowercase() })
}
