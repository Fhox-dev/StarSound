package com.metrolist.music.lyrics

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LyricsPlusClientTest {
    @Test
    fun convertsLyricTimestampsToExistingLrcFormat() {
        val response = LyricsPlusResponse(
            lyrics = listOf(
                LyricLineResponse(time = 62_039, duration = 1_000, text = "First line"),
                LyricLineResponse(time = 7_380_990, duration = 2_000, text = "Long track"),
            ),
        )

        assertEquals(
            "[01:02.03]First line\n[123:00.99]Long track",
            convertToLrc(response),
        )
    }

    @Test
    fun conversionSkipsBlankLinesAndEmptyResponse() {
        assertEquals(
            "[00:00.00]Lyrics",
            convertToLrc(
                LyricsPlusResponse(
                    lyrics = listOf(
                        LyricLineResponse(time = 0, duration = 500, text = " "),
                        LyricLineResponse(time = 0, duration = 500, text = "Lyrics"),
                    ),
                ),
            ),
        )
        assertNull(convertToLrc(LyricsPlusResponse(lyrics = emptyList())))
        assertNull(convertToLrc(null))
    }
}
