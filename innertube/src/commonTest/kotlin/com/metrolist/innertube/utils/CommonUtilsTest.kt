package com.metrolist.innertube.utils

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CommonUtilsTest {
    @Test
    fun parseTimeKeepsMinuteAndHourFormats() {
        assertEquals(187, "3:07".parseTime())
        assertEquals(3723, "1:02:03".parseTime())
        assertNull("".parseTime())
        assertNull("1:two".parseTime())
        assertNull("1:2:3:4".parseTime())
    }

    @Test
    fun cookieParserSplitsOnlyAtTheFirstEqualsSign() {
        assertEquals(
            mapOf("SAPISID" to "secret", "token" to "one=two"),
            parseCookieString("SAPISID=secret; token=one=two"),
        )
    }

    @Test
    fun identifiesPrivateBrowseIdsByExistingMarker() {
        assertTrue(isPrivateId("VLprivately-owned"))
        assertFalse(isPrivateId("VLpublic"))
    }
}
