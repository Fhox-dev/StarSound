package com.metrolist.music.data.remote

import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_ATV
import java.text.Normalizer
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.util.Locale

/** Every market uses the same source and parser; new countries need only their ISO code. */
@JvmInline
value class ChartMarket(val code: String) {
    init {
        require(code == "global" || code.matches(Regex("[a-z]{2}")))
    }

    val url: String get() = "https://kworb.net/spotify/country/${code}_daily.html"

    fun countryName(locale: Locale = Locale.getDefault()): String =
        Locale.Builder().setRegion(code.uppercase(Locale.ROOT)).build().getDisplayCountry(locale)

    companion object {
        val Global = ChartMarket("global")
        val Italy = ChartMarket("it")
        val UnitedStates = ChartMarket("us")
        val home = listOf(Global, Italy, UnitedStates)
    }
}

fun DailyChart.isHistorical(today: LocalDate = LocalDate.now(java.time.ZoneOffset.UTC)): Boolean =
    isHistoricalOn(today.toString())

fun DailyChart.isUsableFor(market: ChartMarket): Boolean = isUsableFor(market.code)

fun DailyChart.isCurrentFor(market: ChartMarket, today: LocalDate = LocalDate.now(java.time.ZoneOffset.UTC)): Boolean =
    isCurrentForCode(market.code, today.toString())

object DailyChartParser {
    const val TRACK_COUNT = DailyChartDocumentParser.TRACK_COUNT
    private val dateFormatter = DateTimeFormatter.ofPattern("uuuu/MM/dd").withResolverStyle(ResolverStyle.STRICT)

    fun parse(html: String, market: ChartMarket, checkedAt: Long): DailyChart {
        try {
            return DailyChartDocumentParser.parse(html, market.code, market.url, checkedAt)
        } catch (error: InvalidChartDateException) {
            // Preserve the Android-facing DateTimeParseException contract.
            LocalDate.parse(error.value, dateFormatter)
            throw error
        }
    }
}

object ChartTrackMatcher {
    private val diacritics = Regex("\\p{M}+")
    private val punctuation = Regex("[^\\p{L}\\p{N}]+")
    private val whitespace = Regex("\\s+")
    private val brackets = Regex("[\\[(]([^\\])]+)[\\])]")
    private val featured = Regex("(?i)\\s+(?:feat\\.?|ft\\.?|featuring)\\s+.*$")
    private val remaster = Regex("(?i)\\b(?:\\d{4}\\s+)?remaster(?:ed)?(?:\\s+\\d{4})?\\b")
    private val remixAlias = Regex("\\brmx\\b")
    private val repeatedRemix = Regex("\\b(remix)\\s+\\1\\b")
    private val bracketCredit = Regex("(?i)^(?:feat\\.?|ft\\.?|featuring|with|con|avec|mit|from)\\s")
    private val collaborationCredit = Regex("(?i)\\s+(?:con|with|feat\\.?|ft\\.?)\\s+(.+)$")
    private val versions = setOf(
        "live", "acoustic", "instrumental", "karaoke", "remix", "sped", "slowed", "cover", "demo",
        "unplugged", "version", "extended", "radio", "edit", "mix",
    )

    private fun normalized(text: String) = Normalizer.normalize(text, Normalizer.Form.NFD)
        .replace(diacritics, "").lowercase(Locale.ROOT)
        .replace(punctuation, " ").trim().replace(whitespace, " ")

    private fun canonicalTitle(text: String) = normalized(text).replace(remixAlias, "remix")
        .replace(repeatedRemix, "$1")

    private fun artistWords(name: String) = normalized(name).removePrefix("the ")
        .split(' ').filter { it.isNotEmpty() && it != "and" }.toSet()

    private fun titleParts(title: String, artists: List<String>): Pair<Set<String>, Set<String>> {
        var clean = title.replace(featured, "").replace(remaster, "")
        clean = clean.replace(brackets) { group ->
            if (bracketCredit.containsMatchIn(group.groupValues[1].trim())) ""
            else group.value
        }
        // Some catalogs append an unbracketed collaborator to the title. Strip it only
        // when the suffix actually names one of the credited artists.
        val collaboration = collaborationCredit.find(clean)
        if (collaboration != null && artists.any { artistWords(it) == artistWords(collaboration.groupValues[1]) }) {
            clean = clean.substring(0, collaboration.range.first)
        }
        val fullTitle = canonicalTitle(clean)
        val versionWords = fullTitle.split(' ').filter { it in versions }.toSet()
        clean = clean.replace(brackets) { group ->
            val text = group.groupValues[1].trim()
            if (normalized(text).split(' ').none { it in versions }) ""
            else group.value
        }
        // Preserve the full form as well: one catalog uses "Title - Subtitle", another
        // uses "Title (Subtitle)" for the same recording and soundtrack credit.
        return setOf(canonicalTitle(clean), fullTitle).filter(String::isNotEmpty).toSet() to versionWords
    }

    fun bestMatch(track: ChartTrack, candidates: List<SongItem>): SongItem? {
        val primaryArtist = track.artists.firstOrNull()?.let(::artistWords)?.takeIf { it.isNotEmpty() } ?: return null
        return candidates.mapNotNull { candidate ->
            // Unknown media types are deliberately excluded: these playlists promise audio tracks.
            if (candidate.isEpisode || candidate.musicVideoType != MUSIC_VIDEO_TYPE_ATV) null
            else {
                val creditedArtists = candidate.artists.map { it.name }
                // A joint Spotify artist credit may be split into separate YouTube artists.
                // Each participating name must match fully, excluding tribute-band names.
                val candidateArtists = creditedArtists.map(::artistWords)
                    .filter { it.isNotEmpty() && primaryArtist.containsAll(it) }.flatten().toSet()
                if (candidateArtists != primaryArtist) return@mapNotNull null
                val allArtists = track.artists + creditedArtists
                val (sourceTitles, sourceVersions) = titleParts(track.title, allArtists)
                val (candidateTitles, candidateVersions) = titleParts(candidate.title, allArtists)
                if (sourceTitles.intersect(candidateTitles).isEmpty() || sourceVersions != candidateVersions) null
                else candidate to (if (normalized(track.title) == normalized(candidate.title)) 2 else 1)
            }
        }.maxByOrNull { it.second }?.first
    }
}
