package com.metrolist.music.repository

import com.metrolist.music.db.entities.GeneratedPlaylist
import com.metrolist.music.data.remote.ChartMarket
import com.metrolist.music.data.remote.ChartBackendPolicy
import java.time.LocalDate
import java.util.Locale

/** Stable local bookmarks retain their chart source instead of becoming a fixed song snapshot. */
object ChartPlaylistIdentity {
    const val PREFIX = ChartBackendPolicy.PLAYLIST_PREFIX
    private val countryCodes = Locale.getISOCountries().map { it.lowercase(Locale.ROOT) }.toSet()

    fun id(market: ChartMarket): String = ChartBackendPolicy.playlistId(market.code)

    fun market(playlistId: String): ChartMarket? =
        ChartBackendPolicy.marketCode(playlistId, countryCodes)?.let(::ChartMarket)

    // Utility collections such as Likes already have dedicated Library entries.
    fun visibleInLibrary(playlistId: String): Boolean =
        !playlistId.startsWith("LP_") || GeneratedPlaylist.fromId(playlistId) != null
}

internal fun shouldUpdateSavedChart(sourceDate: String, savedDate: LocalDate?, today: LocalDate): Boolean =
    ChartBackendPolicy.shouldUpdateSavedChart(sourceDate, savedDate?.toString(), today.toString())

internal fun chartRankingFingerprint(date: String, orderedTrackIds: List<String>): String =
    ChartBackendPolicy.rankingFingerprint(date, orderedTrackIds)

internal fun shouldReplaceSavedChart(
    previousFingerprint: String?,
    currentFingerprint: String,
    savedDate: LocalDate?,
    sourceDate: LocalDate,
): Boolean = ChartBackendPolicy.shouldReplaceSavedChart(
    previousFingerprint,
    currentFingerprint,
    savedDate?.toString(),
    sourceDate.toString(),
)
