package com.metrolist.music.data.remote

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppleMusicHlsVariantTest {
    @Test
    fun parserResolvesRelativeUrisAndReadsBandwidthAndCodecs() {
        val variants =
            parseAMHlsVariants(
                """
                #EXTM3U
                #EXT-X-I-FRAME-STREAM-INF:BANDWIDTH=120000,URI="iframe.m3u8"
                #EXT-X-STREAM-INF:BANDWIDTH=1600000,AVERAGE-BANDWIDTH=1400000,RESOLUTION=664x886,CODECS="avc1.4d401f,mp4a.40.2"
                video/avc.m3u8
                #EXT-X-STREAM-INF:BANDWIDTH=1000000,RESOLUTION=886x1182,CODECS="hvc1.2.4.L153.B0"
                /video/hevc.m3u8
                """.trimIndent(),
                "https://cdn.example/hls/master.m3u8",
            )

        assertEquals(2, variants.size)
        assertEquals("https://cdn.example/hls/video/avc.m3u8", variants[0].uri)
        assertEquals(1400000, variants[0].bandwidth)
        assertTrue(variants[0].isH264)
        assertEquals("https://cdn.example/video/hevc.m3u8", variants[1].uri)
        assertEquals(1_000_000, variants[1].bandwidth)
        assertFalse(variants[1].isH264)
    }

    @Test
    fun renditionSelectionPrefersH264ThenSmallestSufficientWidthAndBandwidth() {
        val variants =
            listOf(
                AMHlsVariant("hevc.m3u8", 886, 1182, 700_000, "hvc1.2.4.L153.B0"),
                AMHlsVariant("h264-small.m3u8", 486, 648, 800_000, "avc1.4d401f"),
                AMHlsVariant("h264-large-expensive.m3u8", 664, 886, 1_200_000, "avc1.4d401f"),
                AMHlsVariant("h264-large-cheap.m3u8", 664, 886, 900_000, "avc1.4d401f"),
            )

        assertEquals("h264-large-cheap.m3u8", variants.pickAMRendition(500)?.uri)
        assertEquals("h264-large-cheap.m3u8", variants.pickAMRendition(900)?.uri)
        assertNull(emptyList<AMHlsVariant>().pickAMRendition(500))
    }
}
