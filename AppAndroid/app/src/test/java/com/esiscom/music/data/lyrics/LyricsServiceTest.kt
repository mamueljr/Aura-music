package com.esiscom.music.data.lyrics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LyricsServiceTest {

    @Test
    fun parseLrc_parsesTimestampsAndSortsLines() {
        val raw = """
            [ar:Artist Name]
            [ti:Song Title]
            [01:05.50]Second verse
            [00:10.5]First line
            [00:10.005]Earlier line
            [00:20.00]
            [00:30]Exact second
        """.trimIndent()

        val result = LyricsService.parseLrc(raw)

        assertEquals(4, result.size)
        assertEquals(LyricLine(10_005L, "Earlier line"), result[0])
        assertEquals(LyricLine(10_500L, "First line"), result[1])
        assertEquals(LyricLine(30_000L, "Exact second"), result[2])
        assertEquals(LyricLine(65_500L, "Second verse"), result[3])
    }

    @Test
    fun parseLrc_returnsEmptyForBlankOrInvalidInput() {
        assertTrue(LyricsService.parseLrc("").isEmpty())
        assertTrue(LyricsService.parseLrc("Just plain lyrics without timestamps").isEmpty())
    }
}
