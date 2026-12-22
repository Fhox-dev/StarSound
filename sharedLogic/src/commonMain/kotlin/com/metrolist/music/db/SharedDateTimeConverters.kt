/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db

import androidx.room3.ColumnTypeConverter
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock
import kotlin.time.Instant

/** Preserves the existing database representation: wall time is encoded as UTC epoch milliseconds. */
class SharedDateTimeConverters {
    @ColumnTypeConverter
    fun fromTimestampToLocalDateTime(value: Long?): LocalDateTime? =
        value?.let { Instant.fromEpochMilliseconds(it).toLocalDateTime(TimeZone.UTC) }

    @ColumnTypeConverter
    fun localDateTimeToTimestamp(value: LocalDateTime?): Long? =
        value?.toInstant(TimeZone.UTC)?.toEpochMilliseconds()
}

fun currentLocalDateTime(): LocalDateTime =
    Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault())
