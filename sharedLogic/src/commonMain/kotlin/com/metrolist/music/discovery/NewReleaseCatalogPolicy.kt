package com.metrolist.music.discovery

import com.metrolist.innertube.models.AlbumItem
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** Platform-neutral catalog parsing, freshness, and release matching rules. */
object NewReleaseCatalogPolicy {
    private val numericId = Regex("[0-9]+")
    private val releaseSuffix = Regex("(?i)\\s*[-\\u2013:]\\s*(single|ep)\\s*$")
    private val genreNames = mapOf(
        "2" to "Blues", "3" to "Comedy", "4" to "Children's Music", "5" to "Classical",
        "6" to "Country", "7" to "Electronic", "8" to "Holiday", "9" to "Opera", "10" to "Singer/Songwriter",
        "11" to "Jazz", "12" to "Latin", "13" to "New Age", "14" to "Pop", "15" to "R&B/Soul",
        "16" to "Soundtrack", "17" to "Dance", "18" to "Hip-Hop/Rap", "19" to "World", "20" to "Alternative",
        "21" to "Rock", "22" to "Christian", "24" to "Reggae", "27" to "J-Pop", "51" to "K-Pop",
    )

    fun albumFamilyTitle(title: String): String = NewReleasePreferencePolicy.albumFamilyTitle(title)

    fun isAlbumEdition(title: String): Boolean = NewReleasePreferencePolicy.isAlbumEdition(title)

    fun standardAlbums(edition: JsonObject, candidates: List<JsonObject>): List<JsonObject> {
        val title = edition.text("collectionName") ?: return emptyList()
        val artist = normalize(edition.text("artistName").orEmpty())
        val released = edition.text("releaseDate")?.take(10) ?: return emptyList()
        return candidates.filter { candidate ->
            val candidateTitle = candidate.text("collectionName") ?: return@filter false
            val date = candidate.text("releaseDate")?.take(10) ?: return@filter false
            candidate.text("wrapperType") == "collection" &&
                candidate.text("collectionId") != edition.text("collectionId") &&
                normalize(candidate.text("artistName").orEmpty()) == artist &&
                !isAlbumEdition(candidateTitle) &&
                normalize(albumFamilyTitle(candidateTitle)) == normalize(albumFamilyTitle(title)) && date <= released
        }.distinctBy { it.text("collectionId") }
    }

    /** Album packaging may change song IDs and dates, but must not turn existing recordings into new tracks. */
    fun reissuedTrackIds(editionTracks: List<JsonObject>, standardTracks: List<JsonObject>): Set<String> {
        fun key(track: JsonObject): String = normalize(track.text("artistName").orEmpty()) + "|" +
            normalize(albumFamilyTitle(track.text("trackName").orEmpty()))
        val originals = standardTracks.filter { it.text("kind") == "song" }.map(::key).toSet()
        return editionTracks.filter { it.text("kind") == "song" && key(it) in originals }
            .mapNotNull { it.text("trackId")?.let { id -> "apple:song:$id" } }.toSet()
    }

    fun familyKey(release: NewRelease): String = NewReleasePreferencePolicy.familyKey(
        release.artistName, release.title, release.isTrack,
    )

    fun artistNames(release: NewRelease): Set<String> =
        NewReleasePreferencePolicy.artistNames(release.sourceArtistNames, release.artistName)

    fun bestEdition(variants: List<NewRelease>): NewRelease? = variants
        .sortedWith(compareByDescending<NewRelease> { it.playable }.thenByDescending { it.trackCount ?: 0 }
            .thenByDescending { it.title != albumFamilyTitle(it.title) }.thenByDescending { it.explicit })
        .firstOrNull()

    /** Date bounds are ISO strings so JVM and native adapters share one strict rule. */
    fun date(raw: String?, today: String, weekStart: String): String? {
        val parsed = parseDate(raw)?.toString() ?: return null
        return parsed.takeIf { it >= weekStart && it <= today }
    }

    fun isFresh(release: NewRelease, today: String, weekStart: String): Boolean =
        date(release.releaseDate, today, weekStart) != null

    /** A changing chart or partial catalog must not erase releases already found this week. */
    fun mergeCached(
        previous: List<NewRelease>,
        incoming: List<NewRelease>,
        today: String,
        weekStart: String,
    ): List<NewRelease> = (incoming + previous).distinctBy { it.id }
        .filter { isFresh(it, today, weekStart) }

    fun collectionsMissingTracks(
        collections: List<JsonObject>,
        tracks: List<JsonObject>,
        today: String,
        weekStart: String,
    ): List<JsonObject> {
        val counts = tracks.filter { it.text("wrapperType") == "track" }
            .distinctBy { it.text("trackId") }.groupingBy { it.text("collectionId") }.eachCount()
        return collections.filter { collection ->
            val id = collection.text("collectionId")
            val expected = collection.text("trackCount")?.toIntOrNull()
            collection.text("wrapperType") == "collection" && id != null &&
                date(collection.text("releaseDate"), today, weekStart) != null &&
                (expected == null || (counts[id] ?: 0) < expected)
        }.distinctBy { it.text("collectionId") }
    }

    fun recordingKey(item: JsonObject): String = normalize(item.text("artistName").orEmpty()) + "|" +
        normalize((item.text("trackName") ?: item.text("collectionName").orEmpty()).replace(releaseSuffix, "")) +
        "|" + (item.text("kind") == "song")

    fun recordingKey(release: NewRelease): String = normalize(release.artistName) + "|" +
        normalize(release.title) + "|" + release.isTrack

    fun originalDates(items: List<JsonObject>): Map<String, String> = items
        .filter { it.text("wrapperType") == "collection" || it.text("kind") == "song" }
        .groupBy(::recordingKey).mapNotNull { (key, editions) ->
            editions.mapNotNull { item -> parseDate(item.text("releaseDate"))?.toString() }
                .minOrNull()?.let { key to it }
        }.toMap()

    fun parseCatalog(
        items: List<JsonObject>,
        country: String,
        today: String,
        weekStart: String,
    ): List<NewRelease> {
        val originals = originalDates(items)
        return items.mapNotNull { item ->
            val release = parse(item, country, today, weekStart) ?: return@mapNotNull null
            if (date(originals[recordingKey(item)], today, weekStart) == null) null else release
        }
    }

    /** Lookup returns each requested artist followed by their catalog, including collaborators. */
    fun lookupGroups(items: List<JsonObject>, requestedIds: Set<String>): Map<String, List<JsonObject>> {
        val groups = mutableMapOf<String, MutableList<JsonObject>>()
        var current: String? = null
        items.forEach { item ->
            if (item.text("wrapperType") == "artist") current = item.text("artistId")?.takeIf { it in requestedIds }
            current?.let { groups.getOrPut(it) { mutableListOf() }.add(item) }
        }
        return groups
    }

    fun kind(title: String, trackCount: Int? = null): NewReleaseKind = NewReleasePreferencePolicy.kind(title, trackCount)

    fun parse(item: JsonObject, country: String, today: String, weekStart: String, feed: Boolean = false): NewRelease? {
        if (feed && item.text("kind") !in setOf("songs", "albums")) return null
        val track = item.text("kind") in setOf("song", "songs")
        if (!feed && item.text("wrapperType") != "collection" && !track) return null
        val rawId = item.text(if (feed) "id" else if (track) "trackId" else "collectionId")
            ?.takeIf { numericId.matches(it) } ?: return null
        val title = item.text(if (feed) "name" else if (track) "trackName" else "collectionName")
            ?.takeIf(String::isNotBlank) ?: return null
        val artist = item.text("artistName")?.takeIf(String::isNotBlank) ?: return null
        val date = date(item.text("releaseDate"), today, weekStart) ?: return null
        val artwork = item.text("artworkUrl100")?.takeIf { it.startsWith("https://") } ?: return null
        val count = item.text("trackCount")?.toIntOrNull()
        val genre = if (feed) item.objects("genres").firstNotNullOfOrNull { genreNames[it.text("genreId")] }
            else genreNames[item.text("primaryGenreId")] ?: item.text("primaryGenreName")
        val rating = listOf("collectionExplicitness", "trackExplicitness", "contentAdvisoryRating")
            .mapNotNull { item.text(it)?.lowercase() }
        return NewRelease(
            id = "apple:${if (track) "song" else "album"}:$rawId",
            title = if (track) title else title.replace(releaseSuffix, "").trim(),
            artistName = artist,
            artworkUrl = artwork.replace(Regex("/\\d+x\\d+bb\\."), "/1200x1200bb."),
            releaseDate = date,
            kind = if (track) item.text("collectionName")?.let { kind(it, count) } ?: NewReleaseKind.SINGLE
                else kind(title, count),
            genre = genre,
            country = country.lowercase(),
            explicit = rating.any { it == "explicit" || it == "explict" },
            appleArtistId = item.text("artistId")?.takeIf { numericId.matches(it) },
            catalogUrl = item.text(if (feed) "url" else if (track) "trackViewUrl" else "collectionViewUrl"),
            trackCount = count,
            collectionId = if (track) item.text("collectionId") else rawId,
            isTrack = track,
            collectionTitle = if (track) item.text("collectionName") else title,
        )
    }

    fun albumMatch(release: NewRelease, candidates: List<AlbumItem>): AlbumItem? = candidates.firstOrNull { item ->
        normalize(item.title.replace(releaseSuffix, "")) == normalize(release.title) &&
            item.artists.orEmpty().any { artist -> normalize(artist.name) == normalize(release.artistName) ||
                release.artistName.split(Regex("\\s*(?:,|&| x )\\s*")).any { normalize(it) == normalize(artist.name) } ||
                release.artistId != null && artist.id == release.artistId } &&
            (item.year == null || item.year == release.releaseDate.take(4).toIntOrNull())
    }

    fun normalize(value: String): String = NewReleasePreferencePolicy.normalize(value)
    fun genreFamily(value: String?): String = NewReleasePreferencePolicy.genreFamily(value)

    fun JsonObject.text(key: String): String? = (get(key) as? JsonPrimitive)?.contentOrNull
    fun JsonObject.objects(key: String): List<JsonObject> = (get(key) as? JsonArray)?.filterIsInstance<JsonObject>().orEmpty()

    private fun parseDate(raw: String?): LocalDate? {
        if (raw.isNullOrBlank()) return null
        return runCatching {
            if (raw.length == 10) LocalDate.parse(raw)
            else Instant.parse(raw).toLocalDateTime(TimeZone.UTC).date
        }.getOrNull()
    }
}
