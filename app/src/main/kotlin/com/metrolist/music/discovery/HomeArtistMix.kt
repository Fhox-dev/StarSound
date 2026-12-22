package com.metrolist.music.discovery

import com.metrolist.innertube.models.Artist
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.filterExplicit
import com.metrolist.innertube.models.filterVideoSongs
import com.metrolist.music.db.entities.GeneratedPlaylist
import java.time.LocalDate
import kotlinx.serialization.Serializable

internal const val MixLength = 25
internal const val MixMinimum = 4
internal const val MixShelfSize = 15
internal const val ArtistTrackViewRefreshIntervalMillis = 5 * 60_000L

@Serializable
internal data class MixPortrait(val id: String, val name: String, val url: String)

@Serializable
internal data class HomeArtistMix(
    val artist: MixPortrait,
    val tracks: List<SongItem>,
    val guests: List<MixPortrait> = emptyList(),
    val radio: Boolean = guests.isNotEmpty(),
    val viewCounts: Map<String, Long> = emptyMap(),
    val radioDay: String? = null,
    val viewCountRefreshedAt: Long = 0L,
) {
    val generated get() = if (radio) GeneratedPlaylist.ARTIST_RADIO else GeneratedPlaylist.ARTIST_TOP_TRACKS
    val id get() = (if (radio) "radio_" else "top_") + artist.id
    val title get() = if (radio) "Radio ${artist.name}" else "Best · ${artist.name}"
}

@Serializable
internal data class MixFilters(val explicit: Boolean, val videos: Boolean) {
    fun eligible(input: List<SongItem>) = input.filterExplicit(explicit).filterVideoSongs(videos)
        .filterNot { it.isEpisode || it.id.isBlank() || it.title.isBlank() }
        .distinctBy { it.id }

    fun tracks(input: List<SongItem>) = eligible(input).take(MixLength)
}

@Serializable
internal data class RadioSeed(val day: String, val songId: String)

/** Reuse today's seed on retries. Rotate by ID so reordered charts cannot repeat yesterday's seed. */
internal fun selectRadioSeed(
    candidates: List<SongItem>,
    previous: RadioSeed?,
    day: LocalDate,
    artistId: String,
): SongItem? {
    if (candidates.isEmpty()) return null
    val ordered = candidates.sortedBy { it.id }
    val index = ordered.indexOfFirst { it.id == previous?.songId }
    if (index >= 0) {
        return if (previous?.day == day.toString()) ordered[index] else ordered[(index + 1) % ordered.size]
    }
    return ordered[(day.toEpochDay() + artistId.hashCode()).mod(ordered.size)]
}

@Serializable
internal data class HomeMixCatalog(
    val day: String,
    val filters: MixFilters,
    val mixes: List<HomeArtistMix>,
    // Older cache files already have the seed at the head of each radio.
    val radioSeeds: Map<String, RadioSeed> = mixes.filter { it.radio }.mapNotNull { mix ->
        mix.tracks.firstOrNull()?.let { mix.artist.id to RadioSeed(day, it.id) }
    }.toMap(),
) {
    val radios get() = mixes.filter { it.radio && it.tracks.size == MixLength && it.guests.size == 2 }
        .distinctBy { it.artist.id }.take(MixShelfSize).takeIf { it.size >= MixMinimum }.orEmpty()
    val topTracks get() = mixes.filter { !it.radio && it.tracks.isNotEmpty() }
        .filterNot { top -> mixes.any { it.radio && it.artist.id == top.artist.id } }
        .distinctBy { it.artist.id }.take(MixShelfSize)
    val complete get() = radios.size == MixShelfSize && topTracks.size == MixShelfSize

    fun rotated(period: Int): HomeMixCatalog {
        fun rotate(items: List<HomeArtistMix>): List<HomeArtistMix> {
            val skip = period % items.size.coerceAtLeast(1)
            return items.drop(skip) + items.take(skip)
        }
        return copy(mixes = rotate(radios) + rotate(topTracks))
    }
}

@Serializable
internal data class StoredArtistMixes(
    val day: String,
    val filters: MixFilters,
    val mixes: Map<String, HomeArtistMix>,
)

/** Both guests must be credited on the final, filtered queue. */
internal fun radioGuests(lead: MixPortrait, tracks: List<SongItem>): List<Artist> =
    tracks.flatMap { it.artists }
        .filter { it.id?.startsWith("UC") == true && it.id != lead.id &&
            it.name.isNotBlank() && !it.name.trim().equals(lead.name.trim(), true) }
        .groupBy { it.id }.values.sortedByDescending { it.size }
        .map { it.first() }.distinctBy { it.name.trim().lowercase() }
