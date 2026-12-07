/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.playback.queues

import androidx.media3.common.MediaItem
import com.metrolist.music.extensions.metadata
import com.metrolist.music.models.MediaMetadata

interface Queue {
    val preloadItem: MediaMetadata?

    val sourceRoute: String? get() = null

    /** True when initial tracks were intentionally selected as a user queue. */
    val initialItemsAreManualQueueItems: Boolean get() = false

    /** True when paginated tracks belong to an explicitly selected playlist. */
    val pagedItemsAreManualQueueItems: Boolean get() = false

    /** True when pagination completes a finite playlist rather than extending recommendations. */
    val requiresPagination: Boolean get() = false

    suspend fun getInitialStatus(): Status

    fun hasNextPage(): Boolean

    suspend fun nextPage(): List<MediaItem>

    data class Status(
        val title: String?,
        val items: List<MediaItem>,
        val mediaItemIndex: Int,
        val position: Long = 0L,
    ) {
        fun filterExplicit(enabled: Boolean = true) =
            if (enabled) filterItems { it.metadata?.explicit != true } else this

        fun filterVideoSongs(disableVideos: Boolean = false) =
            if (disableVideos) filterItems { !it.isFilteredVideo() } else this

        private fun filterItems(keep: (MediaItem) -> Boolean): Status {
            val retained = items.withIndex().filter { keep(it.value) }
            val requestedIndex = mediaItemIndex.coerceIn(0, items.lastIndex.coerceAtLeast(0))
            val index = retained.indexOfFirst { it.index >= requestedIndex }
                .takeIf { it >= 0 } ?: retained.lastIndex.coerceAtLeast(0)
            return copy(
                items = retained.map { it.value },
                mediaItemIndex = index,
                position = if (retained.getOrNull(index)?.index == requestedIndex) position else 0L,
            )
        }
    }
}

fun List<MediaItem>.filterExplicit(enabled: Boolean = true) =
    if (enabled) {
        filterNot {
            it.metadata?.explicit == true
        }
    } else {
        this
    }

fun List<MediaItem>.filterVideoSongs(disableVideos: Boolean = false) =
    if (disableVideos) {
        filterNot { it.isFilteredVideo() }
    } else {
        this
    }

private fun MediaItem.isFilteredVideo() =
    metadata?.isVideoSong == true && localConfiguration?.uri?.scheme != "iride-video"
