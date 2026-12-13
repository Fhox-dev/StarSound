/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.models

import kotlin.test.Test
import kotlin.test.assertEquals

class ReverieAvailabilityTest {
    @Test
    fun detectsPartialUpcomingAndInsufficientMonthsWithoutCalendarDependencies() {
        val current = ReverieMonth(2026, 12)
        assertEquals(
            ReverieAvailability(ReverieAvailabilityStatus.PARTIAL, ReverieMonth(2026, 6), ReverieMonth(2026, 7)),
            reverieAvailability(ReverieMonth(2026, 5), ReverieMonth(2026, 6), current),
        )
        assertEquals(
            ReverieAvailability(ReverieAvailabilityStatus.UPCOMING, current, ReverieMonth(2027, 1)),
            reverieAvailability(ReverieMonth(2027, 1), null, current),
        )
        assertEquals(
            ReverieAvailability(ReverieAvailabilityStatus.INSUFFICIENT, current, ReverieMonth(2027, 1)),
            reverieAvailability(ReverieMonth(2026, 11), ReverieMonth(2026, 1), current),
        )
    }
}
