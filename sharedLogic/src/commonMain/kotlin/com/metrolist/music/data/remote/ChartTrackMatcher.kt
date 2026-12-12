package com.metrolist.music.data.remote

import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_ATV
import com.metrolist.music.utils.decomposeUnicode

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

    private fun normalized(text: String) = decomposeUnicode(text, compatibility = false)
        .replace(diacritics, "").lowercase()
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

    fun bestMatch(track: ChartTrack, candidates: List<SongItem>): SongItem? {
        val primaryArtist = track.artists.firstOrNull()?.let(::artistWords)?.takeIf { it.isNotEmpty() } ?: return null
        return candidates.mapNotNull { candidate ->
            if (candidate.isEpisode || candidate.musicVideoType != MUSIC_VIDEO_TYPE_ATV) null
            else {
                val creditedArtists = candidate.artists.map { it.name }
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
