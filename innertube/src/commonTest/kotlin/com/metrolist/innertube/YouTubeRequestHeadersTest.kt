package com.metrolist.innertube

import com.metrolist.innertube.models.YouTubeClient
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.http.HttpHeaders
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class YouTubeRequestHeadersTest {
    @Test
    fun configuresProtocolHeadersAndSapisidAuthorization() {
        val request = HttpRequestBuilder()
        request.configureYouTubeClientHeaders(
            client = YouTubeClient.WEB_REMIX,
            visitorData = "visitor-data",
            cookie = "SAPISID=cookie-secret",
            cookieValues = mapOf("SAPISID" to "cookie-secret"),
            setLogin = true,
            timestampSeconds = 1234L,
            sha1 = { "digest" },
        )

        assertEquals("application/json", request.headers[HttpHeaders.ContentType])
        assertEquals("1", request.headers["X-Goog-Api-Format-Version"])
        assertEquals("67", request.headers["X-YouTube-Client-Name"])
        assertEquals(YouTubeClient.WEB_REMIX.clientVersion, request.headers["X-YouTube-Client-Version"])
        assertEquals("https://music.youtube.com", request.headers["X-Origin"])
        assertEquals("https://music.youtube.com/", request.headers["Referer"])
        assertEquals("visitor-data", request.headers["X-Goog-Visitor-Id"])
        assertEquals("SAPISIDHASH 1234_digest", request.headers["Authorization"])
        assertEquals("SAPISID=cookie-secret", request.headers["cookie"])
        assertEquals(YouTubeClient.WEB_REMIX.userAgent, request.headers[HttpHeaders.UserAgent])
        assertEquals("false", request.url.parameters["prettyPrint"])
    }

    @Test
    fun omitsSapisidAuthorizationWhenLoginDisabledOrCookieMissing() {
        val loginDisabledRequest = HttpRequestBuilder()
        loginDisabledRequest.configureYouTubeClientHeaders(
            client = YouTubeClient.WEB_REMIX,
            visitorData = null,
            cookie = "SAPISID=cookie-secret",
            cookieValues = mapOf("SAPISID" to "cookie-secret"),
            setLogin = false,
            timestampSeconds = 1234L,
            sha1 = { "unused" },
        )

        val cookieWithoutSapisidRequest = HttpRequestBuilder()
        cookieWithoutSapisidRequest.configureYouTubeClientHeaders(
            client = YouTubeClient.WEB_REMIX,
            visitorData = null,
            cookie = "PREF=value",
            cookieValues = mapOf("PREF" to "value"),
            setLogin = true,
            timestampSeconds = 1234L,
            sha1 = { "unused" },
        )

        val unsupportedLoginRequest = HttpRequestBuilder()
        unsupportedLoginRequest.configureYouTubeClientHeaders(
            client = YouTubeClient.ANDROID_VR_NO_AUTH,
            visitorData = null,
            cookie = "SAPISID=cookie-secret",
            cookieValues = mapOf("SAPISID" to "cookie-secret"),
            setLogin = true,
            timestampSeconds = 1234L,
            sha1 = { "unused" },
        )

        assertNull(loginDisabledRequest.headers["Authorization"])
        assertNull(loginDisabledRequest.headers["cookie"])
        assertNull(cookieWithoutSapisidRequest.headers["Authorization"])
        assertNull(unsupportedLoginRequest.headers["Authorization"])
        assertNull(unsupportedLoginRequest.headers["cookie"])
        assertEquals(
            "PREF=value",
            cookieWithoutSapisidRequest.headers["cookie"],
        )
    }

    @Test
    fun doesNotReadTimestampWhenCookieHasNoSapisid() {
        var timestampReads = 0
        val request = HttpRequestBuilder()

        request.headers.appendYouTubeCookieAndAuthorization(
            cookie = "PREF=value",
            cookieValues = mapOf("PREF" to "value"),
            timestampSeconds = { timestampReads++; 1234L },
            origin = YouTubeClient.ORIGIN_YOUTUBE_MUSIC,
            sha1 = { error("SHA-1 must not run without SAPISID") },
        )

        assertEquals("PREF=value", request.headers["cookie"])
        assertNull(request.headers["Authorization"])
        assertEquals(0, timestampReads)
    }
}
