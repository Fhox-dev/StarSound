package com.metrolist.music.data.remote

import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_ATV
import com.metrolist.music.utils.decomposeUnicode
import com.metrolist.music.utils.TitleFeaturingParser

object ChartTrackMatcher {
    private val diacritics = Regex("\\p{M}+")
    private val punctuation = Regex("[^\\p{L}\\p{N}]+")
    private val whitespace = Regex("\\s+")
    private val eastAsian = Regex("[\u3040-\u30ff\u3400-\u9fff\uac00-\ud7af]")
    private val titleSeparator = Regex("\\s+[-–—]\\s+")
    private val localizedCredit = Regex("^(.+?)\\s*[（(]([^()（）]+)[）)]$")
    private val unofficialCredit = Regex("\\b(?:tribute|cover|karaoke|instrumental|parody)\\b")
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

    private fun normalized(text: String) = decomposeUnicode(text, compatibility = false)
        .replace(diacritics, "").lowercase()
        .replace(punctuation, " ").trim().replace(whitespace, " ")

    private fun canonicalTitle(text: String) = normalized(text).replace(remixAlias, "remix")
        .replace(repeatedRemix, "$1")

    private fun artistWords(name: String) = normalized(name).removePrefix("the ")
        .split(' ').filter { it.isNotEmpty() && it != "and" }.toSet()

    // A credit such as "EBiDAN (恵比寿学園男子部)" can expand to a romanized name.
    private fun artistAlias(name: String): String? {
        val credit = localizedCredit.matchEntire(name.replace(featured, "").trim()) ?: return null
        if (!eastAsian.containsMatchIn(credit.groupValues[2])) return null
        return normalized(credit.groupValues[1]).takeIf { it.length >= 4 }
    }

    private fun localizedTitle(title: String): String? {
        val parts = title.split(titleSeparator, limit = 2)
        if (parts.size != 2 || !eastAsian.containsMatchIn(parts[0]) ||
            eastAsian.containsMatchIn(parts[1]) || parts[1].none { it in 'A'..'Z' || it in 'a'..'z' }
        ) return null
        return canonicalTitle(parts[0])
    }

    private fun titleParts(title: String, artists: List<String>): Pair<Set<String>, Set<String>> {
        var clean = title.replace(featured, "").replace(remaster, "")
        clean = clean.replace(brackets) { group ->
            if (bracketCredit.containsMatchIn(group.groupValues[1].trim())) ""
            else group.value
        }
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
        return setOf(canonicalTitle(clean), fullTitle).filter(String::isNotEmpty).toSet() to versionWords
    }

    fun bestMatch(
        track: ChartTrack,
        candidates: List<SongItem>,
        allowAlbumAudio: Boolean = false,
    ): SongItem? {
        val primaryArtist = track.artists.firstOrNull()?.let(::artistWords)?.takeIf { it.isNotEmpty() } ?: return null
        val alias = artistAlias(track.artists.first())
        val cleanTitle = TitleFeaturingParser.extract(track.title)?.first ?: track.title
        val originalTitle = normalized(track.title)
        val sourceTitle = if (cleanTitle == track.title) originalTitle else normalized(cleanTitle)
        val sourceBase = localizedTitle(cleanTitle)
        return candidates.mapNotNull { candidate ->
            // Some Songs results omit the type. Require a release or a timed, linked artist
            // recording and an exact or bilingual title for chart rows.
            val audio = candidate.musicVideoType == MUSIC_VIDEO_TYPE_ATV
            val untyped = allowAlbumAudio && candidate.musicVideoType == null &&
                (candidate.album != null || ((candidate.duration ?: 0) > 0 && candidate.artists.any { !it.id.isNullOrBlank() }))
            if (candidate.id.isBlank() || candidate.isEpisode || (!audio && !untyped)) null
            else {
                val creditedArtists = candidate.artists.map { it.name }
                val candidateArtists = creditedArtists.map(::artistWords)
                    .filter { it.isNotEmpty() && primaryArtist.containsAll(it) }.flatten().toSet()
                val sameArtist = candidateArtists == primaryArtist
                if (!sameArtist) {
                    if (alias == null) return@mapNotNull null
                    val name = creditedArtists.firstOrNull()?.let(::normalized) ?: return@mapNotNull null
                    if ((name != alias && !name.startsWith("$alias ")) || unofficialCredit.containsMatchIn(name)) {
                        return@mapNotNull null
                    }
                }
                val candidateTitle = normalized(candidate.title)
                val exact = originalTitle == candidateTitle
                val translated = !exact && (localizedTitle(candidate.title) == sourceTitle || sourceBase == candidateTitle)
                if ((!audio || !sameArtist) && !exact && !translated) return@mapNotNull null
                if (track.title != candidate.title) {
                    val allArtists = track.artists + creditedArtists
                    val (sourceTitles, sourceVersions) = titleParts(track.title, allArtists)
                    val (candidateTitles, candidateVersions) = titleParts(candidate.title, allArtists)
                    if (sourceVersions != candidateVersions ||
                        (!translated && sourceTitles.intersect(candidateTitles).isEmpty())
                    ) return@mapNotNull null
                }
                candidate to ((if (sameArtist) 8 else 0) + (if (audio) 4 else 0) +
                    (if (exact) 2 else 0) + (if (candidate.album != null) 1 else 0))
            }
        }.maxByOrNull { it.second }?.first
    }
}
