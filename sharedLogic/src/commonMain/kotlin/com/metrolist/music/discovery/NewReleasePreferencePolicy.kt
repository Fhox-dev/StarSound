/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.discovery

import com.metrolist.music.utils.decomposeUnicode

/** Stable catalog artist/title normalization shared by release and recommendation code. */
object NewReleasePreferencePolicy {
    private val releaseSuffix = Regex("(?i)\\s*[-\\u2013:]\\s*(single|ep)\\s*$")
    private val edition = Regex("(?i)\\s*[\\[(][^\\])]*\\b(?:deluxe|expanded|extended edition|bonus|edition|anniversary|explicit|clean)\\b[^\\])]*[\\])]")
    private val editionSuffix = Regex("(?i)\\s*[-\\u2013:]\\s*(?:deluxe|expanded|bonus|special|standard|clean|explicit)(?:\\s+(?:edition|version|tracks))?\\s*$")
    private val recordingVersion = Regex("(?i)\\b(?:live|acoustic|remix|remaster(?:ed)?|instrumental|demo|re-recorded|rerecorded)\\b")
    private val bareEditionSuffix = Regex("(?i)\\s+(?:deluxe|expanded)(?:\\s+(?:edition|version))?\\s*$")

    fun normalize(value: String): String = decomposeUnicode(value, compatibility = false)
        .replace(Regex("\\p{M}+"), "")
        .lowercase()
        .replace(Regex("[^\\p{L}\\p{N}]+"), " ")
        .trim()
        .replace(Regex("\\s+"), " ")

    fun genreFamily(value: String?): String {
        val genre = normalize(value.orEmpty())
        return when {
            listOf("rap", "hip hop", "hiphop", "trap", "drill", "phonk").any { it in genre } -> "rap"
            listOf("r b", "soul", "funk").any { it in genre } -> "soul"
            listOf("electronic", "dance", "house", "techno", "edm").any { it in genre } -> "electronic"
            listOf("ambient", "chill", "new age").any { it in genre } -> "ambient"
            listOf("rock", "alternative", "indie", "punk", "metal").any { it in genre } -> "rock"
            listOf("classical", "soundtrack", "orchestral").any { it in genre } -> "classical"
            "pop" in genre -> "pop"
            "jazz" in genre -> "jazz"
            "latin" in genre || "reggaeton" in genre -> "latin"
            "country" in genre || "folk" in genre || "acoustic" in genre -> "folk"
            else -> genre
        }
    }

    fun albumFamilyTitle(title: String): String = title.replace(releaseSuffix, "").replace(edition) { match ->
        if (recordingVersion.containsMatchIn(match.value)) match.value else ""
    }.replace(editionSuffix, "").replace(bareEditionSuffix, "").trim()

    fun isAlbumEdition(title: String): Boolean =
        albumFamilyTitle(title) != title.replace(releaseSuffix, "").trim()

    fun kind(title: String, trackCount: Int? = null): NewReleaseKind = when {
        releaseSuffix.find(title)?.groupValues?.get(1).equals("single", true) -> NewReleaseKind.SINGLE
        releaseSuffix.find(title)?.groupValues?.get(1).equals("ep", true) -> NewReleaseKind.EP
        trackCount != null && trackCount <= 3 -> NewReleaseKind.SINGLE
        trackCount != null && trackCount <= 6 -> NewReleaseKind.EP
        else -> NewReleaseKind.ALBUM
    }

    fun familyKey(artistName: String, title: String, isTrack: Boolean): String =
        normalize(artistName) + "|" + normalize(if (isTrack) title else albumFamilyTitle(title)) + "|" + isTrack

    fun artistNames(sourceArtistNames: Set<String>, artistName: String): Set<String> =
        (sourceArtistNames + artistName + artistName.split(Regex("\\s*(?:,|&| x )\\s*")))
            .map(::normalize)
            .filter(String::isNotBlank)
            .toSet()
}
