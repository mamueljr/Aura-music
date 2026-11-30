package com.esiscom.music.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioFilterTest {

    private val defaultConfig = LibraryFilterConfig()

    @Test
    fun excludesWhatsAppVoiceNotesAndAudioByDefault() {
        assertFalse(
            AudioFilter.shouldInclude(
                rawPath = "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Voice Notes/202648/",
                folder = "202648",
                title = "PTT-20261129-WA0001",
                durationMs = 45_000L,
                config = defaultConfig,
            ),
        )
        assertFalse(
            AudioFilter.shouldInclude(
                rawPath = "WhatsApp/Media/WhatsApp Audio/",
                folder = "WhatsApp Audio",
                title = "AUD-20261129-WA0012",
                durationMs = 180_000L,
                config = defaultConfig,
            ),
        )
    }

    @Test
    fun excludesMiuiRecordingsAndShortClipsByDefault() {
        assertFalse(
            AudioFilter.shouldInclude(
                rawPath = "MIUI/sound_recorder/",
                folder = "sound_recorder",
                title = "Grabación 01",
                durationMs = 120_000L,
                config = defaultConfig,
            ),
        )
        assertFalse(
            AudioFilter.shouldInclude(
                rawPath = "Music/",
                folder = "Music",
                title = "Short jingle",
                durationMs = 12_000L,
                config = defaultConfig,
            ),
        )
    }

    @Test
    fun includesNormalMusicTracks() {
        assertTrue(
            AudioFilter.shouldInclude(
                rawPath = "Music/Rock/",
                folder = "Rock",
                title = "Bohemian Rhapsody",
                durationMs = 354_000L,
                config = defaultConfig,
            ),
        )
        assertTrue(
            AudioFilter.shouldInclude(
                rawPath = "Download/",
                folder = "Download",
                title = "Track 01",
                durationMs = 210_000L,
                config = defaultConfig,
            ),
        )
    }

    @Test
    fun respectsManualFolderOverrides() {
        val allowWhatsAppAudio = defaultConfig.copy(includedFolders = setOf("WhatsApp Audio"))
        assertTrue(
            AudioFilter.shouldInclude(
                rawPath = "Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Audio/",
                folder = "WhatsApp Audio",
                title = "Song Shared By Friend",
                durationMs = 200_000L,
                config = allowWhatsAppAudio,
            ),
        )

        val hideDownloads = defaultConfig.copy(excludedFolders = setOf("Download"))
        assertFalse(
            AudioFilter.shouldInclude(
                rawPath = "Download/",
                folder = "Download",
                title = "Random File",
                durationMs = 200_000L,
                config = hideDownloads,
            ),
        )
    }
}
