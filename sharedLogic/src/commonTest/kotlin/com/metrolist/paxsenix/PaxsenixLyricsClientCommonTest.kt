package com.metrolist.paxsenix

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PaxsenixLyricsClientCommonTest {
    @Test
    fun parsesSpotifySearchResultFieldsAndFallbacks() {
        val results = parseSpotifySearchResults(
            """
                [
                  {"trackId":"preferred","id":"fallback","name":"Song","duration_ms":123000,"artistName":"Artist"},
                  {"id":"legacy","name":"Legacy","duration_ms":"45000","artists":[{"name":"Legacy Artist"}]},
                  {"name":"No id"}
                ]
            """.trimIndent(),
        )

        assertEquals(2, results.size)
        assertEquals("preferred", results[0].trackId)
        assertEquals("Song", results[0].name)
        assertEquals(123000, results[0].duration_ms)
        assertEquals("Artist", results[0].artistName)
        assertEquals("legacy", results[1].trackId)
        assertEquals(45000, results[1].duration_ms)
        assertEquals("Legacy Artist", results[1].artistName)
    }

    @Test
    fun convertsTtmlToExistingWordTimedLrcFormat() {
        val ttml = """
            <tt xmlns="http://www.w3.org/ns/ttml">
              <body><div>
                <p begin="4.284"><span begin="4.284" end="4.392">Yeah,</span> <span begin="4.392" end="4.618">they</span></p>
              </div></body>
            </tt>
        """.trimIndent()

        val output = convertPaxsenixTtmlToAppFormat(ttml)

        assertTrue(output.startsWith("[00:04.28]{agent:v1}Yeah, they\n"))
        assertTrue(output.contains("<Yeah,:4.284:4.392|they:4.392:4.618>"))
    }

    @Test
    fun convertsEmptyTtmlToEmptyString() {
        assertEquals("", convertPaxsenixTtmlToAppFormat("<tt/>"))
    }
}
