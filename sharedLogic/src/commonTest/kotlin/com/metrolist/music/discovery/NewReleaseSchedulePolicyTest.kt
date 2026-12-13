package com.metrolist.music.discovery

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NewReleaseSchedulePolicyTest {
    @Test
    fun releaseWeekStartsOnFridayIncludingThatDay() {
        assertEquals("2026-10-02", NewReleaseSchedulePolicy.weekStart("2026-10-02"))
        assertEquals("2026-10-02", NewReleaseSchedulePolicy.weekStart("2026-10-07"))
        assertEquals("2026-10-09", NewReleaseSchedulePolicy.weekStart("2026-10-11"))
    }

    @Test
    fun refreshKeepsClockRollbackAndFridayShortTtlRules() {
        assertTrue(NewReleaseSchedulePolicy.needsRefresh(0, 60_000, 10_000, "2026-10-02", "2026-10-02", true))
        assertTrue(NewReleaseSchedulePolicy.needsRefresh(20_000, 60_000, 10_000, "2026-10-02", "2026-10-02", true))
        assertTrue(NewReleaseSchedulePolicy.needsRefresh(1_000, 10_000, 3_601_000, "2026-10-02", "2026-10-02", true))
        assertFalse(NewReleaseSchedulePolicy.needsRefresh(1_000, 10_000, 5_000, "2026-10-03", "2026-10-03", false))
        assertTrue(NewReleaseSchedulePolicy.needsRefresh(1_000, 60_000, 2_000, "2026-10-02", "2026-10-01", false))
    }
}
