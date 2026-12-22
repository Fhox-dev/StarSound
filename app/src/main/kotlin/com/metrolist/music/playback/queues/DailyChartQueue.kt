package com.metrolist.music.playback.queues

import android.os.Bundle
import androidx.media3.common.MediaItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.music.data.remote.ChartTrack
import com.metrolist.music.extensions.toMediaItem
import com.metrolist.music.models.MediaMetadata

/** Resolves only upcoming tracks, preserving chart order without delaying the first song. */
class DailyChartQueue(
    private val title: String,
    private val marketCode: String,
    tracks: List<ChartTrack>,
    private val firstSong: SongItem,
    hideExplicit: Boolean,
    resolve: suspend (ChartTrack) -> SongItem?,
    override val sourceRoute: String? = null,
) : Queue {
    private val pager = ChartTrackPager(tracks, hideExplicit, resolve)
    override val preloadItem: MediaMetadata? = null
    override val initialItemsAreManualQueueItems: Boolean = true
    override val pagedItemsAreManualQueueItems: Boolean = true
    override val requiresPagination: Boolean = true

    // The active queue may already have changed when Media3 delivers the final playback stats.
    private fun SongItem.chartMediaItem(): MediaItem {
        val item = toMediaItem()
        val extras = Bundle(item.mediaMetadata.extras ?: Bundle.EMPTY).apply {
            putString(CHART_MARKET_EXTRA, marketCode)
        }
        return item.buildUpon()
            .setMediaMetadata(item.mediaMetadata.buildUpon().setExtras(extras).build())
            .build()
    }

    override suspend fun getInitialStatus() = Queue.Status(title, listOf(firstSong.chartMediaItem()), 0)

    override fun hasNextPage(): Boolean = pager.hasNextPage()

    override suspend fun nextPage(): List<MediaItem> = pager.nextPage().map { it.chartMediaItem() }
}

internal const val CHART_MARKET_EXTRA = "com.metrolist.music.CHART_MARKET"
