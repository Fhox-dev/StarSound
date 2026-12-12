package com.metrolist.music.playback.queues

import androidx.media3.common.MediaItem
import com.metrolist.music.extensions.metadata
import com.metrolist.music.models.MediaMetadata
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class AlbumRadioContinuation(albumTracks: List<MediaMetadata>) {
    private val radio = albumTracks.firstOrNull()?.let(YouTubeQueue::radio)
    private val filter =
        AlbumRecommendationFilter(
            albumTracks.map { track ->
                AlbumRecommendationTrack(track.id, track.title, track.artists.map { it.name })
            },
        )
    private val mutex = Mutex()
    private var initialized = false

    fun hasNextPage(): Boolean = radio != null && (!initialized || radio.hasNextPage())

    suspend fun nextPage(): List<MediaItem> = mutex.withLock {
        val queue = radio ?: return@withLock emptyList()
        var pagesLoaded = 0
        do {
            if (!hasNextPage()) return@withLock emptyList()
            val items = if (!initialized) {
                queue.getInitialStatus().items.also { initialized = true }
            } else {
                queue.nextPage()
            }
            val recommendations =
                items.filter { item ->
                    item.metadata?.let { track ->
                        filter.accept(AlbumRecommendationTrack(track.id, track.title, track.artists.map { it.name }))
                    } == true
                }
            if (recommendations.isNotEmpty()) return@withLock recommendations
            pagesLoaded++
            // Skip album-only pages without allowing an unbounded background fetch.
        } while (pagesLoaded < 3 && queue.hasNextPage())
        emptyList()
    }
}
