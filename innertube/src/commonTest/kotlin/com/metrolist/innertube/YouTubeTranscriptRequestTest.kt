package com.metrolist.innertube

import com.metrolist.innertube.models.YouTubeClient
import com.metrolist.innertube.models.YouTubeLocale
import com.metrolist.innertube.models.body.GetTranscriptBody
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.http.HttpHeaders
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class YouTubeTranscriptRequestTest {
    @Test
    fun preservesTranscriptRequestKeyHeadersContextAndEncodedParams() {
        val client = YouTubeClient.WEB
        val locale = YouTubeLocale(gl = "IT", hl = "it-IT")
        val videoId = "dQw4w9WgXcQ"
        val request = HttpRequestBuilder()

        request.configureYouTubeTranscriptRequest(client, locale, videoId)

        assertEquals("AIzaSyC9XL3ZjWddXya6X74dJoCTL-WEYFDNX3", request.url.parameters["key"])
        assertEquals("application/json", request.headers[HttpHeaders.ContentType])
        val body = assertIs<GetTranscriptBody>(request.body)
        val expectedContext = client.toContext(locale, null, null)
        assertEquals(expectedContext.client, body.context.client)
        assertEquals(expectedContext.user, body.context.user)
        assertEquals("CgtkUXc0dzlXZ1hjUQ==", body.params)
    }
}
