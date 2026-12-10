package com.metrolist.paxsenix

import kotlin.math.abs

object PaxsenixSearchPolicy {
    private val titleCleanupPatterns = listOf(
        Regex("""\s*\(.*?(official|video|audio|lyrics|lyric|visualizer|hd|hq|4k|remaster|remix|live|acoustic|version|edit|extended|radio|clean|explicit).*?\)""", RegexOption.IGNORE_CASE),
        Regex("""\s*\[.*?(official|video|audio|lyrics|lyric|visualizer|hd|hq|4k|remaster|remix|live|acoustic|version|edit|extended|radio|clean|explicit).*?\]""", RegexOption.IGNORE_CASE),
        Regex("""\s*\(feat\..*?\)""", RegexOption.IGNORE_CASE),
        Regex("""\s*\(ft\..*?\)""", RegexOption.IGNORE_CASE),
        Regex("""\s*feat\..*$""", RegexOption.IGNORE_CASE),
        Regex("""\s*ft\..*$""", RegexOption.IGNORE_CASE),
    )

    private val artistSeparators = listOf(
        " & ", " and ", ", ", " x ", " X ", " feat. ", " feat ", " ft. ", " ft ", " featuring ", " with ",
    )

    fun cleanTitle(title: String): String {
        var cleaned = title.trim()
        for (pattern in titleCleanupPatterns) cleaned = cleaned.replace(pattern, "")
        return cleaned.trim()
    }

    fun cleanArtist(artist: String): String {
        var cleaned = artist.trim()
        for (separator in artistSeparators) {
            if (cleaned.contains(separator, ignoreCase = true)) {
                cleaned = cleaned.split(separator, ignoreCase = true, limit = 2)[0]
                break
            }
        }
        return cleaned.trim()
    }

    fun rankForLyrics(
        results: List<SpotifySearchResult>,
        title: String,
        artist: String,
        durationMs: Int,
    ): List<Pair<SpotifySearchResult, Double>> {
        val cleanedTitle = cleanTitle(title)
        val cleanedArtist = cleanArtist(artist)
        return results.mapNotNull { result ->
            var score = 0.0
            result.duration_ms?.let { duration ->
                val difference = abs(duration - durationMs)
                score += when {
                    difference <= 2_000 -> 100.0
                    difference <= 5_000 -> 50.0
                    difference <= 10_000 -> 10.0
                    else -> -50.0
                }
            }
            val resultArtist = result.artistName?.lowercase() ?: ""
            val targetArtist = cleanedArtist.lowercase()
            if (resultArtist.contains(targetArtist) || targetArtist.contains(resultArtist)) {
                score += 50.0
            } else {
                val words = targetArtist.split(Regex("\\s+")).filter { it.length > 2 }
                if (words.any { resultArtist.contains(it) }) score += 25.0
            }
            val resultTitle = result.name?.lowercase() ?: ""
            val targetTitle = cleanedTitle.lowercase()
            if (resultTitle == targetTitle) score += 80.0
            else if (resultTitle.contains(targetTitle) || targetTitle.contains(resultTitle)) score += 40.0
            if (score > 0) result to score else null
        }.sortedByDescending { it.second }
    }

    fun rankForAllLyrics(
        results: List<SpotifySearchResult>,
        artist: String,
        durationMs: Int,
    ): List<Pair<SpotifySearchResult, Double>> {
        val cleanedArtist = cleanArtist(artist).lowercase()
        return results.mapNotNull { result ->
            var score = 0.0
            result.duration_ms?.let { duration ->
                val difference = abs(duration - durationMs)
                score += when {
                    difference <= 2_000 -> 100.0
                    difference <= 5_000 -> 50.0
                    else -> -50.0
                }
            }
            val resultArtist = result.artistName?.lowercase() ?: ""
            if (resultArtist.contains(cleanedArtist)) score += 50.0
            if (score > 0) result to score else null
        }.sortedByDescending { it.second }
    }
}
