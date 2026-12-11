package com.metrolist.music.ui.component

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GenreFilterStateTest {
    @Test
    fun keepsPersistedGenreOrderWhileLoading() {
        val state = GenreFilterState(
            genreBySongId = mapOf("one" to listOf("Jazz")),
            selectedGenre = null,
            isLoading = true,
            onSelect = {},
            displayOrder = listOf("Rock", "Jazz", "Soul"),
        )

        assertEquals(listOf("Rock", "Jazz", "Soul"), state.sortedGenres)
    }

    @Test
    fun filtersMissingGenresAfterLoadingAndMatchesSelectedSongGenre() {
        val state = GenreFilterState(
            genreBySongId = mapOf("one" to listOf("Jazz", "Soul"), "two" to listOf("Jazz")),
            selectedGenre = "Jazz",
            isLoading = false,
            onSelect = {},
            displayOrder = listOf("Soul", "Jazz", "Rock"),
        )

        assertEquals(listOf("Soul", "Jazz"), state.sortedGenres)
        assertTrue(state.matches("one"))
        assertTrue(state.matches("two"))
        assertFalse(state.matches("missing"))
    }

    @Test
    fun noSelectionMatchesEverySong() {
        val state = GenreFilterState(emptyMap(), null, false, {})

        assertTrue(state.matches("unknown"))
    }
}
