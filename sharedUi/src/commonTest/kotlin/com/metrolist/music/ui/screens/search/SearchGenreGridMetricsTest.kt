/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.search

import kotlin.test.Test
import kotlin.test.assertEquals

class SearchGenreGridMetricsTest {
    @Test
    fun keepsSevenCardBlockAndRepeatsItsHeights() {
        assertEquals(7, SearchGenreGridBlockSize)
        val heights = List(SearchGenreGridBlockSize) { searchGenreCardHeight(it) }
        assertEquals(listOf(160, 100, 180, 90, 114, 184, 90), heights)
        assertEquals(heights.first(), searchGenreCardHeight(SearchGenreGridBlockSize))
    }
}
