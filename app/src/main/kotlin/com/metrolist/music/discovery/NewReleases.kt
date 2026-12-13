package com.metrolist.music.discovery

import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.music.data.remote.ChartTrack
import com.metrolist.music.data.remote.ChartTrackMatcher
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import java.time.LocalDate
import java.util.Locale

/** Android date and ChartTrack adapters for common catalog and matching policies. */
internal object NewReleaseCatalog {
    fun albumFamilyTitle(title: String): String = NewReleaseCatalogPolicy.albumFamilyTitle(title)
    fun isAlbumEdition(title: String): Boolean = NewReleaseCatalogPolicy.isAlbumEdition(title)
    fun standardAlbums(edition: JsonObject, candidates: List<JsonObject>): List<JsonObject> =
        NewReleaseCatalogPolicy.standardAlbums(edition, candidates)
    fun reissuedTrackIds(editionTracks: List<JsonObject>, standardTracks: List<JsonObject>): Set<String> =
        NewReleaseCatalogPolicy.reissuedTrackIds(editionTracks, standardTracks)
    fun familyKey(release: NewRelease): String = NewReleaseCatalogPolicy.familyKey(release)
    fun artistNames(release: NewRelease): Set<String> = NewReleaseCatalogPolicy.artistNames(release)
    fun bestEdition(variants: List<NewRelease>): NewRelease? = NewReleaseCatalogPolicy.bestEdition(variants)

    fun date(raw: String?, today: LocalDate): String? = NewReleaseCatalogPolicy.date(
        raw = raw,
        today = today.toString(),
        weekStart = NewReleaseSchedule.weekStart(today).toString(),
    )

    fun isFresh(release: NewRelease, today: LocalDate): Boolean = date(release.releaseDate, today) != null

    fun mergeCached(previous: List<NewRelease>, incoming: List<NewRelease>, today: LocalDate): List<NewRelease> =
        NewReleaseCatalogPolicy.mergeCached(
            previous, incoming, today.toString(), NewReleaseSchedule.weekStart(today).toString(),
        )

    fun collectionsMissingTracks(
        collections: List<JsonObject>,
        tracks: List<JsonObject>,
        today: LocalDate,
    ): List<JsonObject> = NewReleaseCatalogPolicy.collectionsMissingTracks(
        collections, tracks, today.toString(), NewReleaseSchedule.weekStart(today).toString(),
    )

    fun recordingKey(item: JsonObject): String = NewReleaseCatalogPolicy.recordingKey(item)
    fun recordingKey(release: NewRelease): String = NewReleaseCatalogPolicy.recordingKey(release)
    fun originalDates(items: List<JsonObject>): Map<String, String> = NewReleaseCatalogPolicy.originalDates(items)

    fun parseCatalog(items: List<JsonObject>, country: String, today: LocalDate): List<NewRelease> =
        NewReleaseCatalogPolicy.parseCatalog(
            items, country, today.toString(), NewReleaseSchedule.weekStart(today).toString(),
        )

    fun lookupGroups(items: List<JsonObject>, requestedIds: Set<String>): Map<String, List<JsonObject>> =
        NewReleaseCatalogPolicy.lookupGroups(items, requestedIds)

    fun kind(title: String, trackCount: Int? = null): NewReleaseKind =
        NewReleaseCatalogPolicy.kind(title, trackCount)

    fun parse(item: JsonObject, country: String, today: LocalDate, feed: Boolean = false): NewRelease? =
        NewReleaseCatalogPolicy.parse(
            item, country, today.toString(), NewReleaseSchedule.weekStart(today).toString(), feed,
        )

    fun normalize(value: String): String = NewReleaseCatalogPolicy.normalize(value)
    fun genreFamily(value: String?): String = NewReleaseCatalogPolicy.genreFamily(value)

    fun songMatch(release: NewRelease, candidates: List<SongItem>): SongItem? = ChartTrackMatcher.bestMatch(
        ChartTrack(1, "0000000000000000000000", release.title,
            release.artistName.split(Regex("\\s*(?:,|&| x )\\s*")).filter(String::isNotBlank), 0),
        candidates.filterNot { it.isEpisode },
    )

    fun albumMatch(release: NewRelease, candidates: List<AlbumItem>): AlbumItem? =
        NewReleaseCatalogPolicy.albumMatch(release, candidates)

    fun JsonObject.text(key: String): String? = (get(key) as? JsonPrimitive)?.contentOrNull
    fun JsonObject.objects(key: String): List<JsonObject> =
        (get(key) as? JsonArray)?.filterIsInstance<JsonObject>().orEmpty()
}
internal object NewReleaseSelection {
    fun orderedFollowedTracks(tracks: List<NewRelease>): List<NewRelease> =
        NewReleaseSelectionPolicy.orderedFollowedTracks(tracks)

    fun discoveryAlbums(candidates: List<AlbumItem>, shown: List<NewRelease>, hideExplicit: Boolean): List<AlbumItem> =
        NewReleaseSelectionPolicy.discoveryAlbums(candidates, shown, hideExplicit)

    fun page(
        releases: List<NewRelease>,
        trendingIds: Set<String>,
        profile: NewReleaseProfile,
        country: String,
        hideExplicit: Boolean,
        today: LocalDate,
        visit: Long,
        now: Long,
        checkedAt: Long,
    ): NewReleasePage {
        val fresh = releases.filter {
            NewReleaseCatalog.isFresh(it, today) && (!hideExplicit || !it.explicit || it.isTrack)
        }
        val region = country.uppercase(Locale.ROOT).takeIf { it.matches(Regex("[A-Z]{2}")) }
            ?: Locale.getDefault().country.takeIf { it.matches(Regex("[A-Z]{2}")) }
            ?: "US"
        val countryName = Locale.Builder().setRegion(region).build().getDisplayCountry(Locale.ENGLISH)
        return NewReleaseSelectionPolicy.page(
            freshReleases = fresh,
            trendingIds = trendingIds,
            profile = profile,
            countryName = countryName,
            visit = visit,
            now = now,
            checkedAt = checkedAt,
        )
    }
}
