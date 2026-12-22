package com.metrolist.music.repository

import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.SongItem
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/** Hilt adapter for the shared global-chart data service. */
@Singleton
class GlobalTop50Repository @Inject constructor() {
    private val service = GlobalTop50Service(
        resolveSong = { artist, title ->
            YouTube.search("$artist - $title", YouTube.SearchFilter.FILTER_SONG)
                .getOrNull()?.items?.filterIsInstance<SongItem>()?.firstOrNull()
        },
        log = { message, error ->
            if (error == null) Timber.d(message) else Timber.e(error, message)
        },
    )

    suspend fun fetchGlobalTop50(): List<Pair<String, String>> = service.fetchGlobalTop50()

    suspend fun searchOnYouTubeMusic(artist: String, title: String) =
        service.searchOnYouTubeMusic(artist, title)

    suspend fun fetchAndSearchGlobalTop50() = service.fetchAndSearchGlobalTop50()
}
