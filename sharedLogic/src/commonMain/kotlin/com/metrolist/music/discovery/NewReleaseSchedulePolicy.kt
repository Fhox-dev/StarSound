package com.metrolist.music.discovery

import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus

/** Time-zone-independent release week and refresh decisions shared by repository adapters. */
object NewReleaseSchedulePolicy {
    private const val HOUR_MILLIS = 3_600_000L
    private const val MAX_CHECK_DELAY_MILLIS = 15 * 60_000L

    fun weekStart(today: String): String {
        val date = LocalDate.parse(today)
        val daysSinceFriday = when (date.dayOfWeek) {
            DayOfWeek.FRIDAY -> 0
            DayOfWeek.SATURDAY -> 1
            DayOfWeek.SUNDAY -> 2
            DayOfWeek.MONDAY -> 3
            DayOfWeek.TUESDAY -> 4
            DayOfWeek.WEDNESDAY -> 5
            DayOfWeek.THURSDAY -> 6
        }
        return date.minus(DatePeriod(days = daysSinceFriday)).toString()
    }

    fun needsRefresh(
        checkedAt: Long,
        ttl: Long,
        now: Long,
        today: String,
        checkedDate: String,
        isFriday: Boolean,
    ): Boolean {
        if (checkedAt <= 0 || now < checkedAt) return true
        val interval = if (isFriday) minOf(ttl, HOUR_MILLIS) else ttl
        return checkedDate < weekStart(today) || now - checkedAt >= interval
    }

    fun nextCheckDelayMillis(millisecondsUntilNextLocalDay: Long): Long =
        minOf(MAX_CHECK_DELAY_MILLIS, millisecondsUntilNextLocalDay).coerceAtLeast(1L)
}
