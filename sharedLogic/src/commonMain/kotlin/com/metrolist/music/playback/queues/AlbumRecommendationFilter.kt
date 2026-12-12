package com.metrolist.music.playback.queues

import com.metrolist.music.utils.decomposeUnicode

data class AlbumRecommendationTrack(
    val id: String,
    val title: String,
    val artists: List<String>,
)

/** Excludes duplicate tracks and alternate editions already represented by the album. */
class AlbumRecommendationFilter(albumTracks: List<AlbumRecommendationTrack>) {
    private val seenIds = albumTracks.mapTo(mutableSetOf()) { it.id }
    private val albumKeys = albumTracks.flatMap(::trackKeys).toSet()

    fun accept(track: AlbumRecommendationTrack): Boolean {
        if (!seenIds.add(track.id)) return false
        return trackKeys(track).none { it in albumKeys }
    }

    private fun trackKeys(track: AlbumRecommendationTrack): List<Pair<String, String>> {
        val artists = track.artists.map { normalize(it).removeSuffix(" topic") }.filter { it.isNotEmpty() }
        val titleForMatching = track.title.replace('\u2013', '-').replace('\u2014', '-')
        val normalizedTitle = normalize(titleForMatching.replace(videoLabel, " "))
        val title = artists.fold(normalizedTitle) { value, artist -> value.removePrefix("$artist ") }
            .ifEmpty { normalizedTitle }
        return artists.map { title to it }
    }

    private fun normalize(value: String): String =
        decomposeUnicode(value, compatibility = false)
            .replace(accents, "")
            .lowercase()
            .replace(separators, " ")
            .trim()

    private companion object {
        val accents = Regex("\\p{M}+")
        val separators = Regex("[^\\p{L}\\p{N}]+")
        val videoLabel = Regex(
            "[\\[(](?:official\\s+)?(?:music\\s+)?(?:video|audio|lyrics?|visuali[sz]er)(?:\\s+(?:video|hd|4k))*[\\])]|" +
                "\\s*[-|]\\s*(?:official\\s+)?(?:music\\s+)?(?:video|audio|lyrics?|visuali[sz]er)(?:\\s+(?:video|hd|4k))*\\s*$",
            RegexOption.IGNORE_CASE,
        )
    }
}
