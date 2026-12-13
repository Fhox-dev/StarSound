package com.metrolist.music.discovery

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

internal object NewReleaseSchedule {
    fun weekStart(today: LocalDate): LocalDate =
        LocalDate.parse(NewReleaseSchedulePolicy.weekStart(today.toString()))

    fun needsRefresh(
        checkedAt: Long,
        ttl: Long,
        now: Long,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Boolean {
        if (checkedAt <= 0 || now < checkedAt) return true
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val checkedDate = Instant.ofEpochMilli(checkedAt).atZone(zone).toLocalDate()
        return NewReleaseSchedulePolicy.needsRefresh(
            checkedAt = checkedAt,
            ttl = ttl,
            now = now,
            today = today.toString(),
            checkedDate = checkedDate.toString(),
            isFriday = today.dayOfWeek == DayOfWeek.FRIDAY,
        )
    }

    fun nextCheckDelayMillis(now: ZonedDateTime = ZonedDateTime.now()): Long =
        minOf(
            15 * 60_000L,
            Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay(now.zone)).toMillis(),
        ).coerceAtLeast(1L)
}
