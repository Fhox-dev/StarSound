package com.metrolist.music.shared.logic

import com.metrolist.kugou.models.SearchLyricsResponse
import com.metrolist.lastfm.models.TopTagsResponse
import com.metrolist.shazamkit.models.ShazamRequestJson
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ApiModelSerializationTest {
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    @Test
    fun kugouKeepsSnakeCaseFieldNames() {
        val response = json.decodeFromString<SearchLyricsResponse>(
            """{"status":1,"info":"ok","errcode":0,"errmsg":"","expire":30,"candidates":[{"id":42,"product_from":"cloud","duration":180,"accesskey":"key"}]}""",
        )

        assertEquals("cloud", response.candidates.single().productFrom)
        assertTrue(json.encodeToString(response).contains("\"product_from\":\"cloud\""))
    }

    @Test
    fun lastFmKeepsNestedTagPayloadShape() {
        val response = json.decodeFromString<TopTagsResponse>(
            """{"toptags":{"tag":[{"name":"ambient","count":12}]}}""",
        )

        assertEquals("ambient", response.toptags?.tag?.single()?.name)
        assertTrue(json.encodeToString(response).contains("\"toptags\""))
        assertTrue(json.encodeToString(response).contains("\"tag\""))
    }

    @Test
    fun shazamKeepsLowercaseRequestFieldNames() {
        val request = json.decodeFromString<ShazamRequestJson>(
            """{"geolocation":{"altitude":10.0,"latitude":45.0,"longitude":9.0},"signature":{"samplems":5000,"timestamp":100,"uri":"audio-signature"},"timestamp":100,"timezone":"Europe/Rome"}""",
        )

        assertEquals(5000L, request.signature.samplems)
        val encoded = json.encodeToString(request)
        assertTrue(encoded.contains("\"geolocation\""))
        assertTrue(encoded.contains("\"samplems\""))
        assertTrue(encoded.contains("\"timezone\""))
    }
}
