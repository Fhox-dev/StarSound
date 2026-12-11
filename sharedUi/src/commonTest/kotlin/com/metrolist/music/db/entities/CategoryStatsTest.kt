package com.metrolist.music.db.entities

import kotlin.test.Test
import kotlin.test.assertEquals

class CategoryStatsTest {
    @Test
    fun statsProjectionRetainsItsQueryFields() {
        val stats = CategoryStats(
            name = "Ambient",
            colorHex = "#123456",
            songCountListened = 7,
            timeListened = 1200L,
        )

        assertEquals("Ambient", stats.name)
        assertEquals("#123456", stats.colorHex)
        assertEquals(7, stats.songCountListened)
        assertEquals(1200L, stats.timeListened)
    }
}
