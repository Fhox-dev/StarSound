/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db

import androidx.room3.ColumnTypeConverter
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset

class Converters {
    @ColumnTypeConverter
    fun fromTimestamp(value: Long?): LocalDateTime? =
        if (value != null) {
            LocalDateTime.ofInstant(Instant.ofEpochMilli(value), ZoneOffset.UTC)
        } else {
            null
        }

    @ColumnTypeConverter
    fun dateToTimestamp(date: LocalDateTime?): Long? =
        date?.atZone(ZoneOffset.UTC)?.toInstant()?.toEpochMilli()
}

fun java.time.LocalDateTime.toKotlinxLocalDateTime(): kotlinx.datetime.LocalDateTime =
    kotlinx.datetime.LocalDateTime(year, monthValue, dayOfMonth, hour, minute, second, nano)

fun kotlinx.datetime.LocalDateTime?.toJavaLocalDateTime(): LocalDateTime? =
    this?.let {
        LocalDateTime.of(
            it.year,
            it.month.ordinal + 1,
            it.day,
            it.hour,
            it.minute,
            it.second,
            it.nanosecond,
        )
    }
