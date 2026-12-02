package com.esiscom.music.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchUtilsTest {

    @Test
    fun normalize_stripsDiacriticsAndLowercases() {
        assertEquals("cancion de otono", SearchUtils.normalize("  Canción de Otoño  "))
        assertEquals("musica electronica", SearchUtils.normalize("MÚSICA Electrónica"))
    }

    @Test
    fun matches_ignoresAccentsAcrossFields() {
        assertTrue(
            SearchUtils.matches(
                title = "Canción Bonita",
                artist = "Carlos Vives",
                album = "Vives",
                folder = "Pop",
                query = "cancion",
            ),
        )
        assertTrue(
            SearchUtils.matches(
                title = "Éxitos del Ayer",
                artist = "José José",
                album = "Románticas",
                folder = "Clásicos",
                query = "jose",
            ),
        )
        assertTrue(
            SearchUtils.matches(
                title = "Éxitos del Ayer",
                artist = "José José",
                album = "Románticas",
                folder = "Clásicos",
                query = "clasicos",
            ),
        )
        assertFalse(
            SearchUtils.matches(
                title = "Canción Bonita",
                artist = "Carlos Vives",
                album = "Vives",
                folder = "Pop",
                query = "   ",
            ),
        )
    }
}
