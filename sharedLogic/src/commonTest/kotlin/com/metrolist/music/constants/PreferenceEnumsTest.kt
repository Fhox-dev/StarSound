package com.metrolist.music.constants

import kotlin.test.Test
import kotlin.test.assertEquals

class PreferenceEnumsTest {
    @Test
    fun persistedPreferenceNamesRemainStable() {
        assertEquals(listOf("DEFAULT", "TRANSPARENT", "GRADIENT", "PURE_BLACK"), MiniPlayerBackgroundStyle.entries.map { it.name })
        assertEquals(listOf("DEFAULT", "WAVY", "SLIM"), SliderStyle.entries.map { it.name })
        assertEquals(listOf("AUTO", "HIGH", "HIGHEST", "LOW"), AudioQuality.entries.map { it.name })
        assertEquals(listOf("P144", "P240", "P360", "P480", "P720", "P1080", "P1440", "P2160"), VideoQuality.entries.map { it.name })
        assertEquals(listOf("SHORT", "MEDIUM", "LONG", "FULL"), ScratchBufferSize.entries.map { it.name })
        assertEquals(listOf("DEFAULT", "GRADIENT", "ANIMATED_GRADIENT", "BLUR", "BETTER_ANIMATED_GRADIENT"), PlayerBackgroundStyle.entries.map { it.name })
        assertEquals(listOf("DEFAULT", "PRIMARY", "TERTIARY"), PlayerButtonsStyle.entries.map { it.name })
        assertEquals(listOf("NONE", "FADE", "GLOW", "SLIDE", "KARAOKE", "APPLE"), LyricsAnimationStyle.entries.map { it.name })
        assertEquals(listOf("QUICK_PICKS", "LAST_LISTEN"), QuickPicks.entries.map { it.name })
        assertEquals(listOf("AUTOMATIC", "YOUTUBE_MUSIC", "SPOTIFY"), FavoriteSourcePriority.entries.take(3).map { it.name })
        assertEquals(listOf("LRCLIB", "KUGOU", "BETTER_LYRICS", "PAXSENIX"), PreferredLyricsProvider.entries.map { it.name })
        assertEquals(listOf("LIST", "GRID", "GRID_WIDE"), LibraryViewType.entries.map { it.name })
        assertEquals(listOf("LOCAL", "ONLINE"), SearchSource.entries.map { it.name })
    }

    @Test
    fun displayPlaybackAndSearchMappingsRemainStable() {
        assertEquals(1.0f, DensityScale.NATIVE.value)
        assertEquals("Native (100%)", DensityScale.NATIVE.label)
        assertEquals(DensityScale.NATIVE, DensityScale.fromValue(99f))
        assertEquals(2160, VideoQuality.P2160.maxHeight)
        assertEquals(0, ScratchBufferSize.FULL.seconds)
        assertEquals(PlayerWheelAction.RADIO, PlayerWheelAction.fromPreferenceValue("unknown"))
        assertEquals("radio", PlayerWheelAction.RADIO.preferenceValue)
        assertEquals(LibraryViewType.GRID, LibraryViewType.LIST.toggle())
        assertEquals(SearchSource.ONLINE, SearchSource.LOCAL.toggle())
    }
}