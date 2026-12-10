package com.metrolist.music.ui.screens

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class HomePresentationCommonTest {
    @Test
    fun compactTitleNormalizesWhitespaceAndKeepsWholeWords() {
        assertEquals("Jazz Fusion Echo", compactHomeTitle("  Jazz   Fusion  Echo  "))
        assertEquals(
            "one two three four five six\u2026",
            compactHomeTitle("one two three four five six seven"),
        )
        assertEquals("", compactHomeTitle("  "))
    }

    @Test
    fun compactTitleHonorsRequestedWordLimit() {
        assertEquals("one two\u2026", compactHomeTitle("one two three", maxWords = 2))
        assertEquals("one\u2026", compactHomeTitle("one two", maxWords = 1))
    }

    @Test
    fun shelfOrderOnlyBlocksAdjacentShelvesWithFourRows() {
        val order = HomeShelfOrder()
        assertTrue(order.canAdd(hasFourRows = true))
        order.added(hasFourRows = true)
        assertFalse(order.canAdd(hasFourRows = true))
        assertTrue(order.canAdd(hasFourRows = false))
        order.added(hasFourRows = false)
        assertTrue(order.canAdd(hasFourRows = true))
    }

    @Test
    fun homeSectionIdsAndBaseWeightsStayStable() {
        assertEquals("speed_dial", HomeSection.SpeedDial.id)
        assertEquals(100, HomeSection.SpeedDial.baseWeight)
        assertEquals("similar_recommendation_3", HomeSection.SimilarRecommendation(3).id)
        assertEquals("home_page_section_2", HomeSection.HomePageSection(2).id)
        assertEquals(5, HomeSection.MoodAndGenres.baseWeight)
    }
}
