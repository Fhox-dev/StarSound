package com.metrolist.music.constants

import kotlin.test.Test
import kotlin.test.assertEquals

class HistoryEnumsTest {
    @Test
    fun historyAndLibraryFilterNamesRemainStable() {
        assertEquals(listOf("LOCAL", "REMOTE"), HistorySource.entries.map { it.name })
        assertEquals(listOf("SONGS", "ARTISTS", "ALBUMS", "PLAYLISTS", "PODCASTS", "LIBRARY"), LibraryFilter.entries.map { it.name })
    }
}