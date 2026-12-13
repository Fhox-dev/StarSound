package com.metrolist.music.search

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class MusicTextSearchPolicyTest {
    private data class Track(val title: String, val artists: List<String>)

    @Test
    fun matchesTitleAndArtistWithoutCaseSensitivityAndKeepsOrder() {
        val items = listOf(
            Track("Blue Monday", listOf("New Order")),
            Track("Bizarre Love Triangle", listOf("New Order")),
            Track("Enjoy the Silence", listOf("Depeche Mode")),
        )

        val result = filterMusicTextSearch(
            items = items,
            query = "NEW order",
            title = Track::title,
            artistMatches = { item, query ->
                item.artists.any { it.contains(query, ignoreCase = true) }
            },
        )

        assertEquals(items.take(2), result)
    }

    @Test
    fun emptyQueryReturnsOriginalCollectionAndSpacesRemainSearchTerms() {
        val items = listOf(Track("Blue Monday", listOf("New Order")))

        assertSame(
            items,
            filterMusicTextSearch(items, "", Track::title) { item, query ->
                item.artists.any { it.contains(query, ignoreCase = true) }
            },
        )
        assertEquals(
            emptyList(),
            filterMusicTextSearch(items, " ", Track::title) { item, query ->
                item.artists.any { it.contains(query, ignoreCase = true) }
            },
        )
    }
}
