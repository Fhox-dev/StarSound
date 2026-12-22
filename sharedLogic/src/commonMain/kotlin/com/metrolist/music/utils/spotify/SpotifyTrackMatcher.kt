package com.metrolist.music.utils.spotify

import com.metrolist.music.utils.decomposeUnicode
import kotlin.math.abs

/** Conservative matching keeps covers and alternate versions out of imported playlists. */
object SpotifyTrackMatcher {
    private val FEATURED_ARTISTS = Regex("(?i)\\s*[\\[(](?:feat\\.?|ft\\.?|featuring|with|con)\\s+[^\\])]+[\\])]")
    private val TRAILING_CREDIT = Regex("(?i)\\s+(?:feat\\.?|ft\\.?|featuring)\\s+.+$")
    private val APOSTROPHE = Regex("['’‘ʼ]")
    private val DIACRITICS = Regex("\\p{M}+")
    private val PUNCTUATION = Regex("[^\\p{L}\\p{N}]+")
    private val WHITESPACE = Regex("\\s+")
    private val VERSIONS = setOf(
        "live", "acoustic", "instrumental", "karaoke", "remix", "sped", "slowed", "cover", "demo",
        "unplugged", "extended", "radio", "edit", "version", "mix",
    )

    fun cacheKey(track: SpotifyExportTrack) = listOf(
        normalized(track.title), track.artists.joinToString(";") { normalized(it) }, track.durationSeconds.toString(),
    ).joinToString("\u0000")

    fun score(
        source: SpotifyExportTrack,
        title: String,
        artists: List<String>,
        duration: Int?,
    ): Double? {
        if (source.artists.isEmpty()) return null
        val sourceTitle = normalizedTitle(source.title)
        val candidateTitle = normalizedTitle(title)
        val titleScore = similarity(sourceTitle, candidateTitle)
        if (titleScore < 0.8) return null
        val primary = normalized(source.artists.first())
        val credits = if (source.artists.size > 1) normalized(source.artists.joinToString(" ")) else null
        val artistScore = artists.maxOfOrNull {
            val name = normalized(it)
            // Some suggestions expose the complete credit in one artist field.
            if (name.isNotEmpty() && name == credits) 1.0 else similarity(primary, name)
        } ?: return null
        if (artistScore < 0.8) return null
        if (sourceTitle.split(' ').filter { it in VERSIONS }.toSet() !=
            candidateTitle.split(' ').filter { it in VERSIONS }.toSet()) return null
        val expectedDuration = source.durationSeconds
        val durationDifference = expectedDuration?.let { expected -> duration?.let { abs(expected - it) } }
        if (durationDifference != null &&
            durationDifference > maxOf(12, minOf(20, (expectedDuration * 0.08).toInt()))) return null
        val durationScore = durationDifference?.let { 1.0 - it.coerceAtMost(20) / 20.0 } ?: 0.5
        return titleScore * 0.55 + artistScore * 0.35 + durationScore * 0.1
    }

    private fun normalizedTitle(value: String): String {
        val title = FEATURED_ARTISTS.replace(value) {
            if (normalized(it.value).split(' ').any { word -> word in VERSIONS }) it.value else ""
        }
        val credit = TRAILING_CREDIT.find(title)
        return normalized(
            if (credit != null && normalized(credit.value).split(' ').none { it in VERSIONS }) {
                title.substring(0, credit.range.first)
            } else title,
        )
    }

    private fun normalized(value: String) = decomposeUnicode(value, compatibility = false)
        .replace(DIACRITICS, "").lowercase().replace(APOSTROPHE, "").replace(PUNCTUATION, " ")
        .trim().replace(WHITESPACE, " ")

    private fun similarity(first: String, second: String): Double {
        if (first.isEmpty() || second.isEmpty()) return 0.0
        if (first == second) return 1.0
        val firstWords = first.split(' ').toSet()
        val secondWords = second.split(' ').toSet()
        return firstWords.intersect(secondWords).size.toDouble() / firstWords.union(secondWords).size
    }
}
