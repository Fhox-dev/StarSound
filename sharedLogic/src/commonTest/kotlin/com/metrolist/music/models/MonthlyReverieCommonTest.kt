package com.metrolist.music.models

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atStartOfDayIn
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class MonthlyReverieCommonTest {
    private val september = ReverieMonth(2026, 9)
    private val october = ReverieMonth(2026, 10)

    @Test
    fun partialInstallationMonthIsExcludedAndFirstDayInstallationIsKept() {
        val november = ReverieMonth(2026, 11)
        val december = november.plusMonths(1)
        assertEquals(december, firstFullReverieMonth(LocalDate(2026, 11, 10)))
        assertEquals(
            emptyList(),
            coveredReverieMonths(listOf(november), LocalDate(2026, 12, 1), LocalDate(2026, 11, 10)),
        )
        assertEquals(
            listOf(december),
            coveredReverieMonths(listOf(november, december), LocalDate(2027, 1, 1), LocalDate(2026, 11, 10)),
        )
        assertEquals(september, firstFullReverieMonth(LocalDate(2026, 9, 1)))
    }

    @Test
    fun sparseListeningStillCoversElapsedMonthsAfterTrackingStarted() {
        assertEquals(
            listOf(october, september),
            coveredReverieMonths(listOf(september, october), LocalDate(2026, 11, 1), LocalDate(2026, 6, 10)),
        )
    }

    @Test
    fun archiveExcludesCurrentAndFutureMonthsAndSortsNewestFirst() {
        assertEquals(
            listOf(september, september.minusMonths(1)),
            completedReverieMonths(
                listOf(october.plusMonths(1), september.minusMonths(1), september, october, september),
                LocalDate(2026, 10, 1),
            ),
        )
    }

    @Test
    fun leapYearAndYearBoundaryKeepCurrentMonthLocked() {
        val february = ReverieMonth(2028, 2)
        assertEquals(emptyList(), coveredReverieMonths(
            listOf(february), LocalDate(2028, 2, 29), LocalDate(2027, 12, 31),
        ))
        assertEquals(listOf(february), coveredReverieMonths(
            listOf(february), LocalDate(2028, 3, 1), LocalDate(2027, 12, 31),
        ))
    }

    @Test
    fun homeCardOnlyPromotesPreviousMonthDuringFirstSevenDays() {
        for (day in 1..7) {
            assertEquals(september, homeReverieMonth(listOf(september), LocalDate(2026, 10, day), emptySet(), emptySet()))
        }
        assertNull(homeReverieMonth(listOf(september), LocalDate(2026, 10, 8), emptySet(), emptySet()))
        val seen = setOf(september.toString())
        assertEquals(september, homeReverieMonth(listOf(september), LocalDate(2026, 10, 1), seen, seen))
        assertNull(homeReverieMonth(listOf(september), LocalDate(2026, 10, 1), seen, emptySet()))
        assertNull(homeReverieMonth(listOf(september.minusMonths(1)), LocalDate(2026, 10, 1), emptySet(), emptySet()))
    }

    @Test
    fun monthBoundsMatchStoredUtcMidnightConventionAcrossLeapFebruary() {
        val month = ReverieMonth(2028, 2)
        val start = LocalDate(2028, 2, 1).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
        val next = LocalDate(2028, 3, 1).atStartOfDayIn(TimeZone.UTC).toEpochMilliseconds()
        val bounds = month.listeningBounds()
        assertEquals((start - 1)..(next - 1), bounds)
        assertEquals(29L * 24 * 60 * 60 * 1000, bounds.last - bounds.first)
    }

    @Test
    fun monthArithmeticUsesIsoYearBoundariesAndRejectsOverflow() {
        assertEquals(ReverieMonth(2027, 1), ReverieMonth(2026, 12).plusMonths(1))
        assertEquals(ReverieMonth(2026, 12), ReverieMonth(2027, 1).minusMonths(1))
        assertEquals("-0001-12", ReverieMonth(-1, 12).toString())
        assertEquals("+10000-01", ReverieMonth(10_000, 1).toString())
        assertFailsWith<IllegalArgumentException> { ReverieMonth(2026, 1).plusMonths(Long.MAX_VALUE) }
        assertFailsWith<IllegalArgumentException> { ReverieMonth(2026, 1).minusMonths(Long.MIN_VALUE) }
        assertTrue(ReverieMonth(-1, 12) < ReverieMonth(0, 1))
    }
}
