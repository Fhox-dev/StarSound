package com.metrolist.music.betterlyrics.models

import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LyricsModelsTest {
    @Test
    fun decodesBetterLyricsWordTimingModel() {
        val track = Json.decodeFromString<Track>(
            """{"title":"Song","artist":"Artist","duration":180.5,"lyrics":{"lines":[{"text":"Hello","startTime":1.0,"words":[{"text":"Hello","startTime":1.0,"endTime":1.5}]}]}}""",
        )

        assertEquals("Song", track.title)
        assertEquals("Hello", track.lyrics?.lines?.single()?.words?.single()?.text)
    }

    @Test
    fun decodesUnisonLyricsResponseWithOptionalFields() {
        val response = Json.decodeFromString<UnisonApiResponse>(
            """{"success":true,"data":{"lyrics":"[00:00.00]Hello","syncType":"Line"}}""",
        )

        assertTrue(response.success)
        assertEquals("[00:00.00]Hello", response.data?.lyrics)
        assertEquals("Line", response.data?.syncType)
    }
}
