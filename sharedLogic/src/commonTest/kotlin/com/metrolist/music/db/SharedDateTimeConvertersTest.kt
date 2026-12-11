package com.metrolist.music.db

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class SharedDateTimeConvertersTest {
    private val converters = SharedDateTimeConverters()

    @Test
    fun preservesExistingEpochMillisecondEncoding() {
        val timestamp = 1_767_646_800_123L

        assertEquals(timestamp, converters.localDateTimeToTimestamp(converters.fromTimestampToLocalDateTime(timestamp)))
        assertEquals(0L, converters.localDateTimeToTimestamp(LocalDateTime(1970, 1, 1, 0, 0)))
    }
}
