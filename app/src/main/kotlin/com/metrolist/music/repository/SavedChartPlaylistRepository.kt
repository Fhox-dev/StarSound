package com.metrolist.music.repository

import android.content.Context
import com.metrolist.innertube.models.SongItem
import com.metrolist.music.R
import com.metrolist.music.data.remote.ChartMarket
import com.metrolist.music.data.remote.ChartTrack
import com.metrolist.music.data.remote.DailyChart
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.ui.component.chartCountryName
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Supplies Android localization to the shared saved-chart persistence rules. */
@Singleton
class SavedChartPlaylistRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: MusicDatabase,
) {
    private val store = database.savedChartPlaylistStore

    fun playlist(market: ChartMarket) = store.playlist(market)

    suspend fun toggleBookmark(chart: DailyChart, songs: Map<String, SongItem>) = withContext(Dispatchers.IO) {
        store.toggleBookmark(chart, songs, title(ChartMarket(chart.marketCode)))
    }

    /** Called centrally after a source refresh, including chart discovery and Library opening. */
    suspend fun synchronize(chart: DailyChart, songs: Map<String, SongItem>) = withContext(Dispatchers.IO) {
        store.synchronize(chart, songs, title(ChartMarket(chart.marketCode)))
    }

    /** Fill resolved rows incrementally; shared store keeps ranking writes atomic. */
    suspend fun resolved(track: ChartTrack, song: SongItem, charts: Collection<DailyChart>) =
        withContext(Dispatchers.IO) {
            store.resolved(track, song, charts)
        }

    private fun title(market: ChartMarket) =
        context.getString(
            R.string.new_charts_playlist_title,
            chartCountryName(
                market.code,
                context.resources.configuration.locales[0],
                context.getString(R.string.new_charts_global),
            ),
        )
}
