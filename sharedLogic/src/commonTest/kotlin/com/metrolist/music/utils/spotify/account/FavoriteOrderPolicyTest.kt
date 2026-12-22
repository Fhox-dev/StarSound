/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.utils.spotify.account

import com.metrolist.music.constants.FavoriteSource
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
                priority = FavoriteSourcePriority.YOUTUBE_MUSIC,
            ),
        )
    }

    @Test
    fun eachOfTheSixOrdersRoundTripsAndKeepsRecentLikesFirst() {
        val orders = FavoriteSourcePriority.entries.map { it.sources }.distinct()
        assertEquals(6, orders.size)
        assertEquals(FavoriteSource.STARSOUND, FavoriteSourcePriority.AUTOMATIC.sources.first())
        for (order in orders) {
            val priority = FavoriteSourcePriority.fromOrder(order)
            assertEquals(order, FavoriteSourcePriority.valueOf(priority.name).sources)
            assertEquals(
                listOf("new") + order.map { it.name },
                FavoriteOrderPolicy.mergeOrders(
                    youtube = listOf("new", "YOUTUBE_MUSIC"),
                    spotify = listOf("new", "SPOTIFY"),
                    local = listOf("STARSOUND"),
                    recent = listOf("new"),
                    priority = priority,
                ),
            )
        }
    }

    @Test
    fun ordersThreeThousandSongsWithoutDuplicatingOverlaps() {
        val local = List(1000) { "local-$it" }
        val youtube = List(1000) { "youtube-$it" }
        val spotify = List(1000) { "spotify-$it" }
        val snapshot = FavoriteSnapshot(
            youtubeOwner = "me", hasYouTubeSnapshot = true,
            youtubeOrder = youtube + spotify.first(),
            spotifyTrackBaseline = 1000L,
            spotifyMatches = spotify.associateBy { "uri-$it" },
            spotifyTracks = spotify.reversed().mapIndexed { i, id -> "uri-$id" to SpotifyLike(i.toLong()) }.toMap(),
            localLikes = local.reversed().mapIndexed { i, id -> id to LocalLike(true, i.toLong()) }.toMap(),
        )
        assertEquals(
            local + spotify + youtube,
            FavoriteOrderPolicy.orderedKeys(snapshot, "me", FavoriteSourcePriority.SPOTIFY_STARSOUND_YOUTUBE, local + youtube),
        )
        assertEquals(
            local + spotify + youtube,
            FavoriteOrderPolicy.orderedKeys(snapshot, "me", FavoriteSourcePriority.AUTOMATIC, local + youtube),
        )
    }

    @Test
    fun newerServiceActivityMovesAboveAppLikesWithoutDuplicatingCrossServiceLikes() {
        val snapshot = FavoriteSnapshot(
            youtubeOwner = "me", hasYouTubeSnapshot = true,
            youtubeOrder = listOf("new", "yt-new", "yt"),
            youtubeTrackAddedAt = mapOf("yt-new" to 15L),
            spotifyTrackBaseline = 10L,
            spotifyMatches = mapOf("uri1" to "sp", "uri2" to "new", "uri3" to "remote-new"),
            spotifyTracks = mapOf(
                "uri1" to SpotifyLike(10),
                "unmatched" to SpotifyLike(9),
                "uri3" to SpotifyLike(30),
            ),
            pendingSpotify = mapOf("new" to PendingLike(true, 20L)),
            localLikes = mapOf("new" to LocalLike(true, 20L), "local" to LocalLike(true, 5L)),
        )
        val confirmed = snapshot.copy(
            pendingSpotify = emptyMap(),
            spotifyTracks = snapshot.spotifyTracks + ("uri2" to SpotifyLike(20)),
        )
        for (state in listOf(snapshot, confirmed)) {
            assertEquals(
                listOf("remote-new", "new", "yt-new", "local", "yt", "sp", "unmatched", "legacy"),
                FavoriteOrderPolicy.orderedKeys(
                    state, "me", FavoriteSourcePriority.YOUTUBE_SPOTIFY_STARSOUND, listOf("new", "yt", "legacy"),
                ),
            )
        }
    }

    @Test
    fun appLikeBeforeLoginKeepsItsPriorityWhenSpotifyLaterFindsIt() {
        val snapshot = FavoriteSnapshot(
            spotifyTrackBaseline = 10L,
            spotifyMatches = mapOf("uri" to "shared"),
            spotifyTracks = mapOf("uri" to SpotifyLike(5)),
            localLikes = mapOf("shared" to LocalLike(true, 20L, spotifyConnected = false)),
        )
        assertEquals(
            listOf("shared", "local"),
            FavoriteOrderPolicy.orderedKeys(snapshot, null, FavoriteSourcePriority.AUTOMATIC, listOf("local", "shared")),
        )
    }

    @Test
    fun pendingRemovalDoesNotReappearFromRoomOrAnImport() {
        val snapshot = FavoriteSnapshot(
            spotifyTracks = mapOf("uri" to SpotifyLike(10)),
            spotifyMatches = mapOf("uri" to "sp"),
            pendingSpotify = mapOf("sp" to PendingLike(false, 20)),
            localLikes = mapOf("sp" to LocalLike(false, 20)),
        )
        assertEquals(emptyList(), FavoriteOrderPolicy.orderedKeys(snapshot, null, FavoriteSourcePriority.AUTOMATIC, listOf("sp")))
    }

    @Test
    fun initialImportUsesReservedMonthAndDescendingSeconds() {
        assertEquals(LocalDateTime(2000, 2, 25, 0, 0, 0), FavoriteOrderPolicy.initialLibraryDate(true, 0))
        assertEquals(LocalDateTime(2000, 2, 24, 23, 59, 59), FavoriteOrderPolicy.initialLibraryDate(true, 1))
        assertEquals(LocalDateTime(2000, 1, 25, 0, 0, 0), FavoriteOrderPolicy.initialLibraryDate(false, 0))
    }

    @Test
    fun onlyFirstImportCanPlaceAServiceAndNewActionsStayAboveHistory() {
        val first = FavoriteOrderPolicy.beginImport(FavoriteSnapshot(), FavoriteSource.SPOTIFY,
            FavoriteSourcePriority.SPOTIFY_STARSOUND_YOUTUBE, 10)
        val again = FavoriteOrderPolicy.beginImport(first, FavoriteSource.SPOTIFY, FavoriteSourcePriority.AUTOMATIC, 20)
        assertEquals(first, again)
        val state = FavoriteOrderPolicy.beginImport(again, FavoriteSource.YOUTUBE_MUSIC,
            FavoriteSourcePriority.SPOTIFY_YOUTUBE_STARSOUND, 30).copy(
            youtubeOwner = "owner", hasYouTubeSnapshot = true, youtubeOrder = listOf("yt", "new"),
            spotifyMatches = mapOf("uri" to "sp", "uri2" to "new"),
            spotifyTracks = mapOf("uri" to SpotifyLike(2), "uri2" to SpotifyLike(1)),
            localLikes = mapOf("old" to LocalLike(true, 5), "new" to LocalLike(true, 15)),
        )
        assertEquals(listOf("new", "sp", "yt", "old"), FavoriteOrderPolicy.orderedKeys(
            state, null, FavoriteSourcePriority.AUTOMATIC, listOf("new", "old")))
        assertEquals(emptyMap(), state.pendingSpotify)
        assertEquals(emptyMap(), state.pendingYouTube)
    }

    @Test
    fun savedSingleAppearsOnceOfflineAndCanBeRemoved() {
        val singles = mapOf("SINTOMI" to LocalDateTime(2026, 12, 4, 12, 0))
        fun ids(snapshot: FavoriteSnapshot) = FavoriteOrderPolicy.orderedGroups(
            snapshot, null, FavoriteSourcePriority.AUTOMATIC, listOf("SINTOMI"), singles).flatten()
        assertEquals(listOf("SINTOMI"), ids(FavoriteSnapshot()))
        assertEquals(emptyList(), ids(FavoriteSnapshot(localLikes = mapOf("SINTOMI" to LocalLike(false, 20)))))
    }
}
