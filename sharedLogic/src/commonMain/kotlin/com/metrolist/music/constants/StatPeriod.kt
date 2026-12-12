/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.constants

import com.metrolist.music.db.currentLocalDateTime
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant

enum class StatPeriod {
    WEEK_1,
    MONTH_1,
    MONTH_3,
    MONTH_6,
    YEAR_1,
    ALL,
    ;

    fun toTimeMillis(): Long =
        if (this == ALL) {
            0L
        } else {
            toTimeMillis(currentLocalDateTime())
        }

    fun toTimeMillis(now: LocalDateTime): Long {
        val date =
            when (this) {
                WEEK_1 -> now.date.minus(1L, DateTimeUnit.WEEK)
                MONTH_1 -> now.date.minus(1L, DateTimeUnit.MONTH)
                MONTH_3 -> now.date.minus(3L, DateTimeUnit.MONTH)
                MONTH_6 -> now.date.minus(6L, DateTimeUnit.MONTH)
                YEAR_1 -> now.date.minus(12L, DateTimeUnit.MONTH)
                ALL -> return 0L
            }
        return LocalDateTime(date, now.time).toInstant(TimeZone.UTC).toEpochMilliseconds()
    }
}

enum class StatsPeriodSelection {
    WEEKS,
    MONTHS,
    YEARS,
    CONTINUOUS,
}

/** Uses the device's current local calendar date, then preserves the stored UTC-wall-time encoding. */
fun statsPeriodStartMillis(
    selection: StatsPeriodSelection,
    test: Int,
    now: LocalDateTime = currentLocalDateTime(),
): Long {
    if (selection == StatsPeriodSelection.CONTINUOUS) {
        val index = if (test >= StatPeriod.entries.size) 0 else test
        return StatPeriod.entries[index].toTimeMillis(now)
    }

    val date =
        when (selection) {
            StatsPeriodSelection.WEEKS ->
                now.date.minus(test.toLong(), DateTimeUnit.WEEK).minus(1, DateTimeUnit.DAY)
            StatsPeriodSelection.MONTHS ->
                LocalDate(now.year, now.monthNumber, 1).minus(test.toLong(), DateTimeUnit.MONTH)
            StatsPeriodSelection.YEARS ->
                LocalDate(now.year, 1, 1).minus(test.toLong(), DateTimeUnit.YEAR)
            StatsPeriodSelection.CONTINUOUS -> error("Handled above")
        }
    return LocalDateTime(date, now.time).toInstant(TimeZone.UTC).toEpochMilliseconds()
}
