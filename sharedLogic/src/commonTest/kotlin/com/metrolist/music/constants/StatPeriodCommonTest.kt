package com.metrolist.music.constants

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlin.test.Test
import kotlin.test.assertEquals

class StatPeriodCommonTest {
    private val now = LocalDateTime(2024, 3, 31, 23, 45, 12, 345_000_000)

    private fun millis(date: LocalDate): Long =
        LocalDateTime(date, now.time).toInstant(TimeZone.UTC).toEpochMilliseconds()

    @Test
    fun fixedRangesKeepCalendarBoundariesAndExistingAllTimeValue() {
        assertEquals(millis(LocalDate(2024, 3, 24)), StatPeriod.WEEK_1.toTimeMillis(now))
        assertEquals(millis(LocalDate(2024, 2, 29)), StatPeriod.MONTH_1.toTimeMillis(now))
        assertEquals(millis(LocalDate(2023, 12, 31)), StatPeriod.MONTH_3.toTimeMillis(now))
        assertEquals(millis(LocalDate(2023, 9, 30)), StatPeriod.MONTH_6.toTimeMillis(now))
        assertEquals(millis(LocalDate(2023, 3, 31)), StatPeriod.YEAR_1.toTimeMillis(now))
        assertEquals(0L, StatPeriod.ALL.toTimeMillis(now))
    }

    @Test
    fun groupedRangesKeepWeekOffsetAndMonthAndYearStarts() {
        assertEquals(
            millis(LocalDate(2024, 3, 16)),
            statsPeriodStartMillis(StatsPeriodSelection.WEEKS, test = 2, now = now),
        )
        assertEquals(
            millis(LocalDate(2024, 2, 1)),
            statsPeriodStartMillis(StatsPeriodSelection.MONTHS, test = 1, now = now),
        )
        assertEquals(
            millis(LocalDate(2023, 1, 1)),
            statsPeriodStartMillis(StatsPeriodSelection.YEARS, test = 1, now = now),
        )
    }

    @Test
    fun continuousSelectionKeepsFallbackToFirstRange() {
        assertEquals(
            StatPeriod.WEEK_1.toTimeMillis(now),
            statsPeriodStartMillis(StatsPeriodSelection.CONTINUOUS, test = 0, now = now),
        )
        assertEquals(
            StatPeriod.WEEK_1.toTimeMillis(now),
            statsPeriodStartMillis(StatsPeriodSelection.CONTINUOUS, test = StatPeriod.entries.size, now = now),
        )
    }
}
