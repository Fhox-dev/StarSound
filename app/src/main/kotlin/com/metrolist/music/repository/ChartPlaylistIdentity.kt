package com.metrolist.music.repository

import com.metrolist.music.data.remote.ChartMarket
import com.metrolist.music.data.remote.ChartBackendPolicy
import java.time.LocalDate
import java.util.Locale
import java.security.MessageDigest

/** Stable local bookmarks retain their chart source instead of becoming a fixed song snapshot. */
object ChartPlaylistIdentity {
    const val PREFIX = ChartBackendPolicy.PLAYLIST_PREFIX
    private val countryCodes = Locale.getISOCountries().map { it.lowercase(Locale.ROOT) }.toSet()

    fun id(market: ChartMarket): String = ChartBackendPolicy.playlistId(market.code)

    fun market(playlistId: String): ChartMarket? =
        ChartBackendPolicy.marketCode(playlistId, countryCodes)?.let(::ChartMarket)
}

internal fun shouldUpdateSavedChart(sourceDate: String, savedDate: LocalDate?, today: LocalDate): Boolean =
    ChartBackendPolicy.shouldUpdateSavedChart(sourceDate, savedDate?.toString(), today.toString())

internal fun chartRankingFingerprint(date: String, orderedTrackIds: List<String>): String {
    val source = "$date\n${orderedTrackIds.joinToString("\n")}".toByteArray(Charsets.UTF_8)
    return "IRIDE_CHART_V1:" + MessageDigest.getInstance("SHA-256").digest(source)
        .joinToString("") { "%02x".format(Locale.ROOT, it.toInt() and 0xff) }
}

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
