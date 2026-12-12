package com.metrolist.music.ui.player

import kotlin.test.Test
import kotlin.test.assertEquals

class QueueMoodPolicyTest {
    private data class Item(val artists: List<String>?, val genres: List<String>)

    private val items = listOf(
        Item(listOf("familiar"), listOf("rock", "electronic")),
        Item(listOf("new"), listOf("indie pop")),
        Item(null, listOf("metal")),
        Item(listOf("familiar", "new"), listOf("jazz")),
    )

    private fun match(filter: String, familiar: Set<String> = setOf("familiar")) =
        matchingQueueMoodItems(items, filter, familiar, Item::artists, Item::genres)

    @Test
    fun allAndPopularKeepWholeQueueAndDeepCutsDropFirstHalf() {
        assertEquals(items, match(AUTOMIX_FILTER_ALL))
        assertEquals(items, match(AUTOMIX_FILTER_POPULAR))
        assertEquals(items.drop(items.size / 2), match(AUTOMIX_FILTER_DEEP_CUTS))
    }

    @Test
    fun discoverAndFamiliarUseExistingArtistMembershipRules() {
        assertEquals(listOf(items[1]), match(AUTOMIX_FILTER_DISCOVER))
        assertEquals(listOf(items[0], items[3]), match(AUTOMIX_FILTER_FAMILIAR))
    }

    @Test
    fun partyWorkoutAndNamedGenresKeepTheirMatchingRules() {
        assertEquals(listOf(items[0], items[1]), match(AUTOMIX_FILTER_PARTY))
        assertEquals(listOf(items[0], items[2]), match(AUTOMIX_FILTER_WORKOUT))
        assertEquals(listOf(items[3]), match("JAZZ"))
        assertEquals(emptyList<Item>(), match("POP"))
    }
}
