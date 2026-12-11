package com.metrolist.music.data.remote

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ArtistVideoSegmentTest {
    @Test
    fun extractsInitializationAndFirstMediaByteRanges() {
        val playlist =
            """
            #EXTM3U
            #EXT-X-MAP:URI="init.mp4",BYTERANGE="16@0"
            #EXT-X-BYTERANGE:32@16
            segment.m4s
            """.trimIndent()

        val segment =
            firstArtistVideoSegment(playlist, "https://cdn.example/path/master.m3u8") { _, reference ->
                when (reference) {
                    "init.mp4" -> "https://cdn.example/path/init.mp4"
                    "segment.m4s" -> "https://cdn.example/path/segment.m4s"
                    else -> null
                }
            }

        assertEquals(0L until 16L, segment?.initialization?.range)
        assertEquals("https://cdn.example/path/init.mp4", segment?.initialization?.url)
        assertEquals(16L until 48L, segment?.media?.range)
        assertEquals("https://cdn.example/path/segment.m4s", segment?.media?.url)
    }

    @Test
    fun rejectsEncryptedMalformedAndNonMediaPlaylists() {
        val resolver: (String, String) -> String? = { base, reference -> "$base/$reference" }
        val encrypted = """
            #EXTM3U
            #EXT-X-KEY:METHOD=AES-128,URI="key"
            segment.m4s
        """.trimIndent()
        val implicitRange = """
            #EXTM3U
            #EXT-X-BYTERANGE:32
            segment.m4s
        """.trimIndent()

        assertNull(firstArtistVideoSegment("#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=1", "url", resolver))
        assertNull(firstArtistVideoSegment(encrypted, "url", resolver))
        assertNull(firstArtistVideoSegment(implicitRange, "url", resolver))
    }
}
