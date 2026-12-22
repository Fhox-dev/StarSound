package com.metrolist.music.data.remote

import com.fleeksoft.ksoup.Ksoup
import kotlinx.serialization.Serializable

@Serializable
enum class ChartRankMovement { UP, DOWN, NEW }

@Serializable
data class ChartTrack(
    val rank: Int,
    val spotifyId: String,
    val title: String,
    val artists: List<String>,
    val streams: Long,
    val movement: ChartRankMovement? = null,
)

@Serializable
data class DailyChart(
    val marketCode: String,
    val date: String,
    val tracks: List<ChartTrack>,
    val checkedAt: Long,
    val sourceTrackCount: Int = DailyChartDocumentParser.TRACK_COUNT,
)

fun DailyChart.withRankMovements(previous: DailyChart?): DailyChart {
    // A cached chart from an earlier week cannot stand in for yesterday.
    val comparablePrevious = previous?.takeIf {
        it.marketCode == marketCode && ChartDatePolicy.dayNumber(date) - ChartDatePolicy.dayNumber(it.date) in 0L..1L
    }
    val previousRanks = comparablePrevious?.tracks?.associate { it.spotifyId to it.rank }
    val previousMovements = comparablePrevious?.tracks?.associate { it.spotifyId to it.movement }
    return copy(tracks = tracks.map { track ->
        val previousRank = previousRanks?.get(track.spotifyId)
        val movement = when {
            previousRanks == null -> track.movement
            date == comparablePrevious.date && previousRank == track.rank ->
                track.movement ?: previousMovements?.get(track.spotifyId)
            date == comparablePrevious.date && track.movement != null -> track.movement
            previousRank == null -> ChartRankMovement.NEW
            track.rank < previousRank -> ChartRankMovement.UP
            track.rank > previousRank -> ChartRankMovement.DOWN
            else -> null
        }
        track.copy(movement = movement)
    })
}

fun DailyChart.isUsableFor(marketCode: String): Boolean = runCatching {
    marketCode == this.marketCode && ChartDatePolicy.isValid(date) && checkedAt >= 0 &&
        sourceTrackCount > 0 &&
        tracks.map { it.rank } == (1..minOf(sourceTrackCount, DailyChartDocumentParser.TRACK_COUNT)).toList() &&
        tracks.distinctBy { it.spotifyId }.size == tracks.size &&
        tracks.all {
            it.spotifyId.matches(Regex("[A-Za-z0-9]{22}")) && it.title.isNotBlank() &&
                it.artists.isNotEmpty() && it.artists.all(String::isNotBlank) && it.streams >= 0
        }
}.getOrDefault(false)

fun DailyChart.isHistoricalOn(todayIsoDate: String): Boolean =
    ChartDatePolicy.dayNumber(date) < ChartDatePolicy.dayNumber(todayIsoDate) - 7

fun DailyChart.isCurrentForCode(marketCode: String, todayIsoDate: String): Boolean =
    isUsableFor(marketCode) && !isHistoricalOn(todayIsoDate) &&
        ChartDatePolicy.dayNumber(date) <= ChartDatePolicy.dayNumber(todayIsoDate) + 1

internal class EmptyChartException : IllegalArgumentException("The published chart has no tracks")

class InvalidChartDateException(val value: String) : IllegalArgumentException("Invalid chart date: $value")

/** Platform-neutral chart HTML parser. HTTP and cache policy stay in the platform repository. */
object DailyChartDocumentParser {
    const val TRACK_COUNT = 100

    private val datePattern = Regex("Spotify Daily Chart - .+? - (\\d{4}/\\d{2}/\\d{2})")
    private val trackIdPattern = Regex("(?:^|/)track/([A-Za-z0-9]{22})\\.html$")

    fun parse(html: String, marketCode: String, marketUrl: String, checkedAt: Long): DailyChart {
        val document = Ksoup.parse(html, marketUrl)
        val rawDate = datePattern.find(document.select(".pagetitle").text())?.groupValues?.get(1)
            ?: error("Missing chart date")
        val date = ChartDatePolicy.toIsoDate(rawDate)
        val rows = document.select("table#spotifydaily tbody tr")
        if (rows.isEmpty() && document.select("table#spotifydaily").isNotEmpty() &&
            html.trimEnd().endsWith("</html>", ignoreCase = true)
        ) throw EmptyChartException()
        val ranks = rows.map { it.select("td").firstOrNull()?.text()?.toIntOrNull() }
        require(ranks.isNotEmpty() && ranks == (1..rows.size).toList()) { "Incomplete chart" }
        if (rows.size < TRACK_COUNT) {
            require(marketCode != "global") { "Incomplete global chart" }
            // Smaller markets may publish fewer songs; a complete document distinguishes these from truncated responses.
            require(html.trimEnd().endsWith("</html>", ignoreCase = true)) { "Incomplete chart document" }
        }
        val tracks = rows.mapNotNull { row ->
            val cells = row.select("td")
            val rank = cells.firstOrNull()?.text()?.toIntOrNull() ?: return@mapNotNull null
            if (rank !in 1..TRACK_COUNT) return@mapNotNull null
            val cell = cells.getOrNull(2) ?: error("Missing track cell")
            val titleLink = cell.select("a[href]").firstOrNull {
                trackIdPattern.containsMatchIn(it.attr("href"))
            } ?: error("Missing track link")
            val id = trackIdPattern.find(titleLink.attr("href"))!!.groupValues[1]
            val artists = cell.select("a[href*=/artist/]").map { it.text().trim() }
            val title = titleLink.text().trim()
            val streams = cells.getOrNull(6)?.text()?.replace(",", "")?.toLongOrNull()
                ?: error("Missing stream count")
            require(title.isNotBlank() && artists.isNotEmpty() && artists.all { it.isNotBlank() } && streams >= 0)
            // The daily change column also works on the first visit, before a local cache exists.
            val change = cells.getOrNull(1)?.text()?.trim()?.uppercase()
            val delta = change?.toIntOrNull() ?: 0
            val movement = when {
                change == "NEW" || change == "RE" -> ChartRankMovement.NEW
                delta > 0 -> ChartRankMovement.UP
                delta < 0 -> ChartRankMovement.DOWN
                else -> null
            }
            ChartTrack(rank, id, title, artists, streams, movement)
        }.sortedBy { it.rank }
        // Never replace a valid cached chart with a changed layout or truncated response.
        require(tracks.map { it.rank } == (1..minOf(rows.size, TRACK_COUNT)).toList()) { "Incomplete chart" }
        require(tracks.distinctBy { it.spotifyId }.size == tracks.size) { "Duplicate chart tracks" }
        return DailyChart(marketCode, date, tracks, checkedAt, sourceTrackCount = rows.size)
    }
}

internal object ChartDatePolicy {
    private val slashDatePattern = Regex("(\\d{4})/(\\d{2})/(\\d{2})")
    private val isoDatePattern = Regex("(\\d{4})-(\\d{2})-(\\d{2})")

    fun toIsoDate(value: String): String {
        val parts = slashDatePattern.matchEntire(value)?.groupValues ?: throw InvalidChartDateException(value)
        val year = parts[1].toInt()
        val month = parts[2].toInt()
        val day = parts[3].toInt()
        if (!isValid(year, month, day)) throw InvalidChartDateException(value)
        return "${year.toString().padStart(4, '0')}-${month.toString().padStart(2, '0')}-${day.toString().padStart(2, '0')}"
    }

    fun isValid(value: String): Boolean {
        val parts = isoDatePattern.matchEntire(value)?.groupValues ?: return false
        return isValid(parts[1].toInt(), parts[2].toInt(), parts[3].toInt())
    }

    fun dayNumber(value: String): Long {
        val parts = isoDatePattern.matchEntire(value)?.groupValues
            ?: throw IllegalArgumentException("Invalid ISO chart date: $value")
        val year = parts[1].toInt()
        val month = parts[2].toInt()
        val day = parts[3].toInt()
        require(isValid(year, month, day)) { "Invalid ISO chart date: $value" }

        // Proleptic Gregorian ordinal, matching java.time.LocalDate for year 0000..9999.
        val adjustedYear = year - if (month <= 2) 1 else 0
        val era = floorDiv(adjustedYear, 400)
        val yearOfEra = adjustedYear - era * 400
        val adjustedMonth = month + if (month > 2) -3 else 9
        val dayOfYear = (153 * adjustedMonth + 2) / 5 + day - 1
        val dayOfEra = yearOfEra * 365 + yearOfEra / 4 - yearOfEra / 100 + dayOfYear
        return era * 146097L + dayOfEra
    }

    private fun isValid(year: Int, month: Int, day: Int): Boolean {
        if (month !in 1..12) return false
        val maxDay = when (month) {
            2 -> if (year % 4 == 0 && (year % 100 != 0 || year % 400 == 0)) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
        return day in 1..maxDay
    }

    private fun floorDiv(value: Int, divisor: Int): Int =
        if (value >= 0) value / divisor else (value - (divisor - 1)) / divisor
}
