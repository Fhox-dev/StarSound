/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.utils.spotify.account

import com.metrolist.music.utils.decomposeUnicode
import kotlin.math.abs

data class SpotifyArtistNameCandidate(val id: String, val title: String)

object SpotifyArtistMatchPolicy {
    private val combiningMarks = Regex("\\p{M}+")

    fun select(title: String, candidates: List<SpotifyArtistNameCandidate>): SpotifyArtistNameCandidate? {
        val normalized = normalizeLibraryTitle(title)
        if (normalized.length < 2) return null

        val uniqueCandidates = candidates.distinctBy(SpotifyArtistNameCandidate::id)
        val exactMatches = uniqueCandidates.filter { normalizeLibraryTitle(it.title) == normalized }
        if (exactMatches.size == 1) return exactMatches.single()
        if (exactMatches.size > 1) return null

        val maxDistance = when {
            normalized.length < 7 -> 0
            normalized.length < 13 -> 1
            else -> 2
        }
        if (maxDistance == 0) return null

        val ranked = uniqueCandidates.mapNotNull { candidate ->
            val candidateName = normalizeLibraryTitle(candidate.title)
            if (candidateName.length < 2) return@mapNotNull null
            val distance = artistNameEditDistance(normalized, candidateName, maxDistance)
            if (distance > maxDistance) null else candidate to distance
        }.sortedBy { it.second }

        val best = ranked.firstOrNull() ?: return null
        val hasAmbiguousRunnerUp = ranked.drop(1).firstOrNull()?.second?.let { it <= best.second } == true
        return best.first.takeUnless { hasAmbiguousRunnerUp }
    }

    fun normalizeLibraryTitle(title: String): String =
        decomposeUnicode(title.lowercase(), compatibility = false)
            .replace(combiningMarks, "")
            .filter(Char::isLetterOrDigit)

    private fun artistNameEditDistance(first: String, second: String, cutoff: Int): Int {
        if (abs(first.length - second.length) > cutoff) return cutoff + 1
        var previous = IntArray(second.length + 1) { it }
        for (i in first.indices) {
            val current = IntArray(second.length + 1)
            current[0] = i + 1
            var rowMinimum = current[0]
            for (j in second.indices) {
                current[j + 1] = minOf(
                    current[j] + 1,
                    previous[j + 1] + 1,
                    previous[j] + if (first[i] == second[j]) 0 else 1,
                )
                rowMinimum = minOf(rowMinimum, current[j + 1])
            }
            if (rowMinimum > cutoff) return cutoff + 1
            previous = current
        }
        return previous[second.length]
    }
}
