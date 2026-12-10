package com.metrolist.music.betterlyrics

import kotlin.test.Test
import kotlin.test.assertEquals

class BetterLyricsQueryPolicyTest {
    @Test
    fun preservesPrimaryArtistFallbacks() {
        assertEquals("Artist", BetterLyricsQueryPolicy.primaryArtistOf("Artist feat. Guest"))
        assertEquals("Artist", BetterLyricsQueryPolicy.primaryArtistOf("Artist and Guest"))
        assertEquals("Artist", BetterLyricsQueryPolicy.primaryArtistOf("Artist & Guest"))
        assertEquals("Artist", BetterLyricsQueryPolicy.primaryArtistOf(" Artist "))
        assertEquals("", BetterLyricsQueryPolicy.primaryArtistOf("   "))
    }
}
