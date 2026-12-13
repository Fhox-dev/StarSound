package com.metrolist.music.ui.screens.search

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SharedRockModuleFeedPolicyTest {
    @Test
    fun songMessageRetainsLoadingAndFailurePrecedence() {
        assertNull(SharedRockModuleFeedPolicy.songsMessage(true, false, true))
        assertNull(SharedRockModuleFeedPolicy.songsMessage(false, true, true))
        assertEquals(SharedRockModuleText.LOAD_ERROR, SharedRockModuleFeedPolicy.songsMessage(false, false, true))
        assertEquals(SharedRockModuleText.EMPTY_SONGS, SharedRockModuleFeedPolicy.songsMessage(false, false, false))
    }

    @Test
    fun playlistMessageShowsLoadingBeforeExistingRowsAndThenDistinguishesFailure() {
        assertEquals(SharedRockModuleText.LOADING_PLAYLISTS, SharedRockModuleFeedPolicy.playlistsMessage(true, true, false))
        assertNull(SharedRockModuleFeedPolicy.playlistsMessage(false, true, true))
        assertEquals(SharedRockModuleText.LOAD_ERROR, SharedRockModuleFeedPolicy.playlistsMessage(false, false, true))
        assertEquals(SharedRockModuleText.EMPTY_PLAYLISTS, SharedRockModuleFeedPolicy.playlistsMessage(false, false, false))
    }
}
