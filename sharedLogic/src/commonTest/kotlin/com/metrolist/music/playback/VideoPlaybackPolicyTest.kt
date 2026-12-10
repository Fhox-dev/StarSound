package com.metrolist.music.playback

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class VideoPlaybackPolicyTest {
    @Test
    fun keepsExistingDefaultHeightAndFallsBackOneTierAtATime() {
        assertEquals(720, VideoPlaybackPolicy.DEFAULT_HEIGHT)
        assertEquals(1440, VideoPlaybackPolicy.lowerHeight(2160))
        assertEquals(1080, VideoPlaybackPolicy.lowerHeight(1440))
        assertEquals(720, VideoPlaybackPolicy.lowerHeight(1080))
        assertEquals(480, VideoPlaybackPolicy.lowerHeight(720))
        assertEquals(360, VideoPlaybackPolicy.lowerHeight(480))
        assertEquals(240, VideoPlaybackPolicy.lowerHeight(360))
        assertEquals(144, VideoPlaybackPolicy.lowerHeight(240))
        assertNull(VideoPlaybackPolicy.lowerHeight(144))
        assertNull(VideoPlaybackPolicy.lowerHeight(0))
    }

    @Test
    fun retryDelayUsesExistingThreeAttemptsThenStops() {
        assertNull(VideoPlaybackPolicy.retryDelay(-1))
        assertEquals(500L, VideoPlaybackPolicy.retryDelay(0))
        assertEquals(1_500L, VideoPlaybackPolicy.retryDelay(1))
        assertEquals(3_000L, VideoPlaybackPolicy.retryDelay(2))
        assertNull(VideoPlaybackPolicy.retryDelay(3))
    }
}
