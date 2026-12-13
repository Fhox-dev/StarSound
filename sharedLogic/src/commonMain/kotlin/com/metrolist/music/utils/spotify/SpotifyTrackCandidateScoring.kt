/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.utils.spotify

object SpotifyTrackCandidateScoring {
    private val versionMarkers = Regex("\\b(remaster(?:ed)?|deluxe|anniversary)\\b", RegexOption.IGNORE_CASE)

    fun score(
        source: SpotifyExportTrack,
        sourceAlbum: String?,
        title: String,
        artists: List<String>,
        durationSeconds: Int?,
        album: String?,
    ): Double? {
        val score = SpotifyTrackMatcher.score(source, title, artists, durationSeconds) ?: return null
        if (versions(source.title, sourceAlbum) != versions(title, album)) return null
        if (score < 0.91) return null
        return score + if (sourceAlbum != null && sourceAlbum.equals(album, ignoreCase = true)) 0.08 else 0.0
    }

    private fun versions(title: String, album: String?): Set<String> =
        versionMarkers.findAll("$title ${album.orEmpty()}")
            .map { it.value.lowercase().removeSuffix("ed") }
            .toSet()
}
