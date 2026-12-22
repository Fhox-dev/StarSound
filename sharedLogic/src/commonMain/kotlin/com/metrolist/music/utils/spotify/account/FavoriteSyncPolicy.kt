/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.utils.spotify.account

data class FavoriteSyncTargets(
    val youtube: Boolean,
    val spotify: Boolean,
)

object FavoriteSyncPolicy {
    /** New StarSound favorites fan out to connected services; imported favorites stay with their source. */
    fun targets(
        liked: Boolean,
        youtubeConnected: Boolean,
        spotifyConnected: Boolean,
        inYouTube: Boolean,
        inSpotify: Boolean,
        hasImportedOrigin: Boolean = inYouTube || inSpotify,
    ): FavoriteSyncTargets {
        val newStarSoundFavorite = liked && !hasImportedOrigin && !inYouTube && !inSpotify
        return FavoriteSyncTargets(
            youtube = youtubeConnected && (inYouTube || newStarSoundFavorite),
            spotify = spotifyConnected && (inSpotify || newStarSoundFavorite),
        )
    }
}
