/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db.entities

import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.metrolist.music.db.currentLocalDateTime
import kotlinx.datetime.LocalDateTime

/**
 * Podcast library entries with YouTube Music "Save to Library" sync support.
 *
 * Podcasts are saved using the likePlaylist API (like/like endpoint with playlistId).
 * The podcast ID format is "MPSP<playlistId>", e.g., "MPSPPLxxx..." where the
 * playlistId is extracted by removing the "MPSP" prefix.
 *
 * Note: channelId, libraryAddToken, libraryRemoveToken are legacy fields kept
 * for backwards compatibility. The correct API is likePlaylist().
 */
@Entity(tableName = "podcast")
data class PodcastEntity(
    @PrimaryKey val id: String,
    val title: String,
    val author: String? = null,
    val thumbnailUrl: String? = null,
    val channelId: String? = null,
    val bookmarkedAt: LocalDateTime? = null,
    val lastUpdateTime: LocalDateTime = currentLocalDateTime(),
    val libraryAddToken: String? = null,
    val libraryRemoveToken: String? = null,
) {
    fun toggleBookmark() = copy(
        bookmarkedAt = if (bookmarkedAt != null) null else currentLocalDateTime(),
        lastUpdateTime = currentLocalDateTime(),
    )

    val inLibrary: Boolean get() = bookmarkedAt != null
}
