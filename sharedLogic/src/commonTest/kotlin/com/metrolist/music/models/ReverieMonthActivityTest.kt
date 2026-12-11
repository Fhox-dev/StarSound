package com.metrolist.music.models

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ReverieMonthActivityTest {
    @Test
    fun eligibilityUsesTheExistingTrackTimeAndDayThresholds() {
        assertTrue(ReverieMonthActivity("2026-01", 9, 1_800_000L, 3).eligible)
        assertFalse(ReverieMonthActivity("2026-01", 8, 9_000_000L, 20).eligible)
        assertFalse(ReverieMonthActivity("2026-01", 90, 1_799_999L, 20).eligible)
        assertFalse(ReverieMonthActivity("2026-01", 90, 9_000_000L, 2).eligible)
    }
}
