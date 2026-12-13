/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.utils.spotify.account

import com.metrolist.music.constants.FavoriteSourcePriority
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals

class FavoriteOrderPolicyTest {
    @Test
    fun mergesByConfiguredSourcePriorityAndKeepsFirstOccurrence() {
        assertEquals(
            listOf("spotify-1", "shared", "youtube-1"),
            FavoriteOrderPolicy.mergeOrders(
                youtube = listOf("shared", "youtube-1"),
                spotify = listOf("spotify-1", "shared"),
                priority = FavoriteSourcePriority.SPOTIFY,
            ),
        )
        assertEquals(
            listOf("shared", "youtube-1", "spotify-1"),
            FavoriteOrderPolicy.mergeOrders(
                youtube = listOf("shared", "youtube-1"),
                spotify = listOf("spotify-1", "shared"),
                priority = FavoriteSourcePriority.AUTOMATIC,
            ),
        )
    }

    @Test
    fun initialImportUsesReservedMonthAndDescendingSeconds() {
        assertEquals(LocalDateTime(2000, 2, 25, 0, 0, 0), FavoriteOrderPolicy.initialLibraryDate(true, 0))
        assertEquals(LocalDateTime(2000, 2, 24, 23, 59, 59), FavoriteOrderPolicy.initialLibraryDate(true, 1))
        assertEquals(LocalDateTime(2000, 1, 25, 0, 0, 0), FavoriteOrderPolicy.initialLibraryDate(false, 0))
    }

    @Test
    fun normalizesReservedImportMonthOnlyWhenSpotifyIsNotFirst() {
        assertEquals(
            LocalDateTime(2000, 2, 25, 0, 0, 0),
            FavoriteOrderPolicy.libraryOrderDate(LocalDateTime(2000, 1, 25, 0, 0, 0), spotifyFirst = false),
        )
        assertEquals(
            LocalDateTime(2000, 1, 25, 0, 0, 0),
            FavoriteOrderPolicy.libraryOrderDate(LocalDateTime(2000, 2, 25, 0, 0, 0), spotifyFirst = false),
        )
        assertEquals(
            LocalDateTime(2000, 1, 25, 0, 0, 0),
            FavoriteOrderPolicy.libraryOrderDate(LocalDateTime(2000, 1, 25, 0, 0, 0), spotifyFirst = true),
        )
        assertEquals(
            LocalDateTime(2000, 2, 29, 0, 0, 0),
            FavoriteOrderPolicy.libraryOrderDate(LocalDateTime(2000, 1, 31, 0, 0, 0), spotifyFirst = false),
        )
    }
}
