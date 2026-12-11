package com.metrolist.innertube.utils

import com.metrolist.innertube.retryInnerTubeRequest
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CommonUtilsTest {
    private class RetryableFailure : Exception()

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
    fun sapisidHeaderUsesExactTimestampCookieAndOriginPayload() {
        var digestInput: String? = null
        val header = sapisidAuthorizationHeader(
            cookieValues = mapOf("SAPISID" to "cookie-secret"),
            timestampSeconds = 1_234L,
            origin = "https://music.youtube.com",
            sha1 = { input -> digestInput = input; "digest" },
        )

        assertEquals("1234 cookie-secret https://music.youtube.com", digestInput)
        assertEquals("SAPISIDHASH 1234_digest", header)
        assertNull(sapisidAuthorizationHeader(emptyMap(), 1234L, "https://music.youtube.com") { "unused" })
    }

    @Test
    fun sha1MatchesStandardDigestVectors() {
        assertEquals("da39a3ee5e6b4b0d3255bfef95601890afd80709", sha1(""))
        assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d", sha1("abc"))
        assertEquals(
            "84983e441c3bd26ebaae4aa1f95129e5e54670f1",
            sha1("abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq"),
        )
        assertEquals("bf15be717ac1b080b4f1c456692825891ff5073d", sha1("é"))

        assertEquals("da39a3ee5e6b4b0d3255bfef95601890afd80709", sha1PureKotlin(""))
        assertEquals("a9993e364706816aba3e25717850c26c9cd0d89d", sha1PureKotlin("abc"))
        assertEquals(
            "84983e441c3bd26ebaae4aa1f95129e5e54670f1",
            sha1PureKotlin("abcdbcdecdefdefgefghfghighijhijkijkljklmklmnlmnomnopnopq"),
        )
        assertEquals("bf15be717ac1b080b4f1c456692825891ff5073d", sha1PureKotlin("é"))
    }

    @Test
    fun innerTubeRetryUsesBackoffAndPlatformRetryHook() = runTest {
        var attempts = 0
        var retryHooks = 0

        val result = retryInnerTubeRequest(
            maxAttempts = 3,
            initialDelayMillis = 10,
            factor = 2.0,
            shouldRetry = { it is RetryableFailure },
            onRetry = { retryHooks++ },
        ) {
            attempts++
            if (attempts < 3) throw RetryableFailure()
            "success"
        }

        assertEquals("success", result)
        assertEquals(3, attempts)
        assertEquals(2, retryHooks)
    }

    @Test
    fun innerTubeRetryDoesNotRunHookForNonRetryableFailures() = runTest {
        var retryHooks = 0

        assertFailsWith<IllegalStateException> {
            retryInnerTubeRequest(
                shouldRetry = { it is RetryableFailure },
                onRetry = { retryHooks++ },
            ) {
                throw IllegalStateException("permanent")
            }
        }

        assertEquals(0, retryHooks)
    }

    @Test
    fun innerTubeRetryRunsHookBeforeRethrowingLastRetryableFailure() = runTest {
        var attempts = 0
        var retryHooks = 0

        assertFailsWith<RetryableFailure> {
            retryInnerTubeRequest(
                maxAttempts = 2,
                initialDelayMillis = 0,
                shouldRetry = { it is RetryableFailure },
                onRetry = { retryHooks++ },
            ) {
                attempts++
                throw RetryableFailure()
            }
        }

        assertEquals(2, attempts)
        assertEquals(2, retryHooks)
    }

    @Test
    fun identifiesPrivateBrowseIdsByExistingMarker() {
        assertTrue(isPrivateId("VLprivately-owned"))
        assertFalse(isPrivateId("VLpublic"))
    }
}
