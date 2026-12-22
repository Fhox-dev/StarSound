package com.metrolist.innertube

import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.Artist
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.utils.albumReleaseDateParts
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlin.math.abs
import kotlin.math.max

/** Platform-neutral iTunes album parsing, matching, and merge decisions. */
object ExternalAlbumCatalogPolicy {
    fun hasArtistCredit(name: String, creditedName: String): Boolean = normalize(name) in credits(creditedName)

    fun matchingReleaseDate(title: String, artist: String, year: Int?, rows: List<JsonObject>): String? =
        matchingRelease(title, artist, year, rows)?.releaseDate

    internal data class Release(val releaseDate: String, val genre: String?)

    internal fun matchingRelease(title: String, artist: String, year: Int?, rows: List<JsonObject>): Release? =
        rows.asSequence()
            .filter { it.text("wrapperType") == "collection" && it.text("collectionType") == "Album" }
            .filter { releaseName(it.text("collectionName").orEmpty()) == releaseName(title) }
            .filter { row -> credits(row.text("artistName").orEmpty()).any { it == normalize(artist) } }
            .mapNotNull { row -> row.text("releaseDate")?.take(10)?.takeIf { date ->
                val parsed = albumReleaseDateParts(date, year = null)
                date.length == 10 && parsed != null && (year == null || parsed.year == year)
            }?.let { date -> Release(date, row.text("primaryGenreName")?.takeIf(String::isNotBlank)) } }
            .minByOrNull { it.releaseDate }

    fun matchingArtistId(name: String, artists: List<JsonObject>): String? = artists
        .filter { it.text("wrapperType") == "artist" && it.text("artistName")?.trim()?.equals(name.trim(), ignoreCase = true) == true }
        .mapNotNull { it.text("artistId")?.takeIf { id -> id.isNotEmpty() && id.all(Char::isDigit) } }
        .distinct().singleOrNull()

    fun selectTrack(title: String, artist: String, duration: Int, candidates: List<SongItem>): SongItem? {
        val names = credits(artist)
        return candidates.filter { song ->
            if (song.isEpisode) return@filter false
            val actualDuration = song.duration ?: return@filter false
            val credited = song.artists.any { candidate -> credits(candidate.name).any { it in names } }
            val cleanedTitle = song.title.replace(
                Regex("(?i)\\s*[\\[(](?:official (?:(?:music|visual|lyric) )?(?:video|audio)|official lyrics?|lyrics?|visuali[sz]er|audio)[\\])]"),
                "",
            )
            val withoutArtist = cleanedTitle.substringAfter(" - ", cleanedTitle)
            credited && (normalize(cleanedTitle) == normalize(title) ||
                (normalize(withoutArtist) == normalize(title) && names.any { normalize(cleanedTitle.substringBefore(" - ")) == it })) &&
                abs(actualDuration - duration) <= max(8, duration / 12)
        }.minByOrNull { abs(requireNotNull(it.duration) - duration) }
    }

    fun album(row: JsonObject, country: String): AlbumItem? {
        if (row.text("wrapperType") != "collection" || row.text("collectionType") != "Album") return null
        val id = row.text("collectionId")?.takeIf { it.isNotEmpty() && it.all(Char::isDigit) } ?: return null
        return AlbumItem(
            browseId = "itunes:$country:$id",
            playlistId = "",
            title = row.text("collectionName") ?: return null,
            artists = splitCredits(row.text("artistName") ?: return null).map { Artist(it, null) },
            year = row.text("releaseDate")?.take(4)?.toIntOrNull(),
            thumbnail = row.text("artworkUrl100")?.replace("100x100bb", "600x600bb") ?: return null,
            explicit = row.text("collectionExplicitness") == "explicit",
            albumType = when {
                row.text("collectionName")?.endsWith(" - Single") == true -> "Single"
                row.text("collectionName")?.endsWith(" - EP") == true -> "EP"
                else -> "Album"
            },
            releaseDate = row.text("releaseDate")?.take(10),
        )
    }

    fun merge(native: List<AlbumItem>, external: List<AlbumItem>): List<AlbumItem> {
        val merged = native.toMutableList()
        for (album in external) {
            val existingIndex = merged.indexOfFirst { other ->
                other.id == album.id || (releaseName(other.title) == releaseName(album.title) &&
                    (other.year == null || album.year == null || other.year == album.year) &&
                    other.artists.orEmpty().any { a -> album.artists.orEmpty().any { b ->
                        credits(a.name).intersect(credits(b.name)).isNotEmpty()
                    } })
            }
            if (existingIndex < 0) {
                merged += album
            } else {
                val existing = merged[existingIndex]
                if (existing.releaseDate == null && album.releaseDate != null) {
                    merged[existingIndex] = existing.copy(releaseDate = album.releaseDate)
                }
            }
        }
        return merged
    }

    fun mergeArtistAlbums(
        native: List<AlbumItem>,
        nativeShortReleases: List<AlbumItem>,
        external: List<AlbumItem>,
    ): List<AlbumItem> {
        val enrichedNative = native.map { release ->
            val catalogDate = external.firstOrNull { candidate ->
                releaseName(candidate.title) == releaseName(release.title) &&
                    release.artists.orEmpty().any { releaseArtist ->
                        candidate.artists.orEmpty().any { candidateArtist ->
                            credits(releaseArtist.name).intersect(credits(candidateArtist.name)).isNotEmpty()
                        }
                    }
            }?.releaseDate
            if (release.releaseDate == null && catalogDate != null) release.copy(releaseDate = catalogDate) else release
        }
        val additions = external.filterNot { candidate ->
            nativeShortReleases.any { shortRelease ->
                releaseName(candidate.title) == releaseName(shortRelease.title) &&
                    candidate.artists.orEmpty().any { candidateArtist ->
                        shortRelease.artists.orEmpty().any { shortArtist ->
                            credits(candidateArtist.name).intersect(credits(shortArtist.name)).isNotEmpty()
                        }
                    }
            }
        }
        return merge(enrichedNative, additions)
    }

    private fun JsonObject.text(key: String): String? = this[key]?.jsonPrimitive?.contentOrNull

    private fun credits(value: String): Set<String> = value.replace(Regex("(?i) - topic$"), "")
        .split(Regex("\\s*(?:&|,| feat\\.? | featuring )\\s*"))
        .map(::normalize).filter(String::isNotEmpty).toSet()

    private fun splitCredits(value: String): List<String> = value
        .split(Regex("\\s*(?:&|,| feat\\.? | featuring )\\s*", RegexOption.IGNORE_CASE))
        .map(String::trim)
        .filter(String::isNotEmpty)
        .distinctBy(::normalize)

    private fun releaseName(value: String): String = normalize(value.replace(Regex("(?i) - (?:Single|EP)$"), ""))

    private fun normalize(value: String): String = normalizeCatalogUnicode(value, compatibility = true)
        .replace(Regex("\\p{M}"), "")
        .lowercase()
        .replace(Regex("[^\\p{L}\\p{N}]"), "")
}
