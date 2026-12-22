/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.utils.spotify.account

import com.metrolist.music.constants.FavoriteSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.datetime.LocalDateTime

class FavoriteSyncPolicyTest {
    @Test
    fun newStarSoundFavoriteSynchronizesToBothConnectedServices() {
        assertEquals(
            FavoriteSyncTargets(youtube = true, spotify = true),
            FavoriteSyncPolicy.targets(
                liked = true,
                youtubeConnected = true,
                spotifyConnected = true,
                inYouTube = false,
                inSpotify = false,
            ),
        )
    }

    @Test
    fun importedFavoriteStaysWithItsOriginalService() {
        assertEquals(
            FavoriteSyncTargets(youtube = true, spotify = false),
            FavoriteSyncPolicy.targets(true, true, true, inYouTube = true, inSpotify = false),
        )
        assertEquals(
            FavoriteSyncTargets(youtube = false, spotify = true),
            FavoriteSyncPolicy.targets(true, true, true, inYouTube = false, inSpotify = true),
        )
    }

    @Test
    fun favoritePresentInBothServicesRemainsSynchronizedWithBoth() {
        assertEquals(
            FavoriteSyncTargets(youtube = true, spotify = true),
            FavoriteSyncPolicy.targets(true, true, true, inYouTube = true, inSpotify = true),
        )
    }

    @Test
    fun removalTargetsOnlyServicesThatAlreadyContainTheFavorite() {
        assertEquals(
            FavoriteSyncTargets(youtube = true, spotify = false),
            FavoriteSyncPolicy.targets(false, true, true, inYouTube = true, inSpotify = false),
        )
        assertEquals(
            FavoriteSyncTargets(youtube = false, spotify = false),
            FavoriteSyncPolicy.targets(false, true, true, inYouTube = false, inSpotify = false),
        )
    }

    @Test
    fun importedFavoriteWithUnavailableOriginalAccountDoesNotFanOut() {
        assertEquals(
            FavoriteSyncTargets(youtube = false, spotify = false),
            FavoriteSyncPolicy.targets(
                liked = true,
                youtubeConnected = true,
                spotifyConnected = true,
                inYouTube = false,
                inSpotify = false,
                hasImportedOrigin = true,
            ),
        )
    }

    @Test
    fun initialImportDatesRetainServiceOriginBeforeIdsAreMatched() {
        val importOrder = LibraryImportOrder(startedAt = 1_700_000_000_000L)

        assertEquals(FavoriteSource.YOUTUBE_MUSIC, importOrder.source(LocalDateTime(2000, 1, 25, 0, 0)))
        assertEquals(FavoriteSource.SPOTIFY, importOrder.source(LocalDateTime(2000, 2, 25, 0, 0)))
        assertEquals(FavoriteSource.STARSOUND, importOrder.source(LocalDateTime(2023, 10, 1, 0, 0)))
    }
}
