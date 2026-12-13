package com.metrolist.music.data.remote

import com.metrolist.music.search.filterMusicTextSearch

/** Search rules for daily-chart rows; the platform adapter still owns focus and query state. */
object DailyChartSearchPolicy {
    fun filter(tracks: List<ChartTrack>, query: String): List<ChartTrack> =
        if (query.isBlank()) tracks
        else filterMusicTextSearch(
            items = tracks,
            query = query,
            title = ChartTrack::title,
            artistMatches = { track, text ->
                track.artists.any { artist -> artist.contains(text, ignoreCase = true) }
            },
        )
}
