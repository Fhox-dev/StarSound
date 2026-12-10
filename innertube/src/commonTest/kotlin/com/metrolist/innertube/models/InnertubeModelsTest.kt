package com.metrolist.innertube.models

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class InnertubeModelsTest {
    @Test
    fun clientBuildsLocaleAwareContextAndRoundTripsThroughSerialization() {
        val locale = YouTubeLocale(gl = "US", hl = "en")
        val client = YouTubeClient.WEB_REMIX
        val context = client.toContext(locale, visitorData = "visitor", dataSyncId = "sync")

        assertEquals("WEB_REMIX", client.clientName)
        assertEquals("US", context.client.gl)
        assertEquals("en", context.client.hl)
        assertEquals("visitor", context.client.visitorData)
        assertEquals("sync", context.user.onBehalfOfUser)

        val encoded = Json.encodeToString(Context.serializer(), context)
        val decoded = Json.decodeFromString(Context.serializer(), encoded)

        assertEquals("WEB_REMIX", decoded.client.clientName)
        assertEquals("US", decoded.client.gl)
        assertEquals("en", decoded.client.hl)
        assertEquals("sync", decoded.user.onBehalfOfUser)
    }

    @Test
    fun clientWithoutLoginDoesNotAttachAccountSyncId() {
        val context = YouTubeClient.WEB.toContext(
            locale = YouTubeLocale(gl = "IT", hl = "it"),
            visitorData = null,
            dataSyncId = "private-sync-id",
        )

        assertEquals("IT", context.client.gl)
        assertEquals("it", context.client.hl)
        assertNull(context.client.visitorData)
        assertNull(context.user.onBehalfOfUser)
    }

    @Test
    fun commentContinuationCanBeReadFromNestedButtonPayload() {
        val renderer = Json.decodeFromString<ContinuationItemRenderer>(
            """{"button":{"buttonRenderer":{"serviceEndpoint":{"continuationCommand":{"token":"comment-page-token"}}}}}""",
        )

        assertEquals("comment-page-token", renderer.commentContinuationToken())
        assertTrue(renderer.button != null)
    }
}
