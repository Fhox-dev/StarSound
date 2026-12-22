package com.metrolist.music.navigation

import kotlin.test.Test
import kotlin.test.assertEquals

class AppRoutesTest {
    @Test
    fun encodesDynamicPathSegmentsWithoutChangingRouteNames() {
        assertEquals("album/AB%2FC%20D", AppRoutes.album("AB/C D"))
        assertEquals("search/caf%C3%A9%20%26%20jazz", AppRoutes.search("café & jazz"))
        assertEquals("online_playlist/RDPN", AppRoutes.onlinePlaylist("RDPN"))
    }

    @Test
    fun preservesOptionalFlagsAndArguments() {
        assertEquals("album/abc?offline=true", AppRoutes.album("abc", offline = true))
        assertEquals(
            "artist/abc?isPodcastChannel=true&portraitSource=home%2Ftile",
            AppRoutes.artist("abc", isPodcastChannel = true, portraitSource = "home/tile"),
        )
        assertEquals("artist/channel%2Fid?isPodcastChannel=true", AppRoutes.artist("channel/id", isPodcastChannel = true))
        assertEquals(
            "artist/abc/items?browseId=MPREb_123&params=EgWKAQ",
            AppRoutes.artistItems("abc", "MPREb_123", "EgWKAQ"),
        )
    }

    @Test
    fun buildsRoutesWithOptionalQueryValues() {
        assertEquals("video_player/video%2Fid?title=Live%20%26%20Loud", AppRoutes.videoPlayer("video/id", "Live & Loud"))
        assertEquals("youtube_browse/FEwhat_to_watch?params=param%2Fvalue", AppRoutes.youTubeBrowse("FEwhat_to_watch", "param/value"))
        assertEquals("youtube_browse/FEwhat_to_watch", AppRoutes.youTubeBrowse("FEwhat_to_watch"))
    }

    @Test
    fun selectsTheOwningPrimaryTabForDetailRoutes() {
        val tabs = AppRoutes.MainTabs
        assertEquals(true, isMainRouteSelected("settings/interface", AppRoutes.Account, tabs))
        assertEquals(true, isMainRouteSelected("search/ambient%20jazz", AppRoutes.Search, tabs))
        assertEquals(true, isMainRouteSelected("home", AppRoutes.Home, tabs))
        assertEquals(false, isMainRouteSelected("album/123", AppRoutes.Library, tabs))
        assertEquals(false, isMainRouteSelected(null, AppRoutes.Home, tabs))
    }

    @Test
    fun classifiesSharedMusicRoutesAndSettings() {
        assertEquals(true, AppRoutes.isMusicDetailRoute("artist/UC123"))
        assertEquals(true, AppRoutes.isMusicDetailRoute("browse/FEwhat_to_watch"))
        assertEquals(true, AppRoutes.isMusicDetailRoute("search/{query}"))
        assertEquals(false, AppRoutes.isMusicDetailRoute("settings/player"))
        assertEquals(true, AppRoutes.belongsToSettings("settings/interface"))
        assertEquals(false, AppRoutes.belongsToSettings("settingsx/interface"))
    }
}
