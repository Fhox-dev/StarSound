package com.metrolist.shazamkit

import kotlin.test.Test
import kotlin.test.assertEquals

class ShazamPolicyTest {
    @Test
    fun retryBackoffDoublesAfterEachAttempt() {
        assertEquals(2_000L, shazamBackoffDelay(0))
        assertEquals(4_000L, shazamBackoffDelay(1))
        assertEquals(8_000L, shazamBackoffDelay(2))
    }

    @Test
    fun cacheKeyUsesSignatureHash() {
        assertEquals("96354", shazamCacheKey("abc"))
    }
}
