package com.metrolist.music.data.remote

import android.content.Context
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.pages.ArtistPage
import com.metrolist.music.data.remote.ArtistArtworkParser.text
import com.metrolist.music.utils.ArtistNameMatcher
import com.metrolist.music.utils.TitleFeaturingParser
import com.metrolist.music.utils.canonicalizeGenre
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.*
import java.util.Locale
import kotlin.math.abs

private val creditSeparator = Regex("""\s*(?:,|&|\s+x\s+)\s*""", RegexOption.IGNORE_CASE)
private val guestCredit = Regex("""\s*[(\[]\s*(?:con|with)\s+[^)\]]+[)\]]""", RegexOption.IGNORE_CASE)
private fun titleKey(title: String) = ArtistNameMatcher.normalize(
    guestCredit.replace(TitleFeaturingParser.extract(title)?.first ?: title, ""),
)

internal data class CatalogSongGenre(
    val title: String, val artist: String, val durationMs: Long?, val genres: List<String>,
)

internal fun matchTrackGenres(
    artist: String, songs: List<SongItem>, catalog: List<CatalogSongGenre>,
): Map<String, List<String>> {
    val name = ArtistNameMatcher.normalize(artist)
    if (name.isBlank()) return emptyMap()
    val byTitle = catalog.filter {
        ArtistNameMatcher.normalize(it.artist) == name ||
            ArtistNameMatcher.normalize(creditSeparator.split(it.artist, limit = 2).first()) == name
    }.groupBy { titleKey(it.title) }
    val result = mutableMapOf<String, List<String>>()
    val matchedTitles = mutableSetOf<String>()
    for (song in songs) {
        if (song.isEpisode || song.artists.firstOrNull()?.let { ArtistNameMatcher.normalize(it.name) != name } == true) continue
        val title = titleKey(song.title)
        if (title.isBlank() || title in matchedTitles) continue
        val seconds = song.duration?.takeIf { it > 0 }
        val matches = byTitle[title].orEmpty().filter {
            seconds == null || it.durationMs == null || abs(it.durationMs - seconds * 1000L) <= 6_000
        }
        val genres = matches.map { row ->
            row.genres.map { canonicalizeGenre(it).lowercase() }
                .map { if (it == "rap/hip hop") "rap" else it }
                .filter { it.isNotBlank() && it != "music" && it != "musica" }.distinct()
        }.filter { it.isNotEmpty() }.distinct().singleOrNull() ?: continue
        matchedTitles.add(title)
        result[song.id] = genres
    }
    return result
}

internal fun rankedTrackGenres(tracks: Map<String, List<String>>): List<String> {
    val ranked = tracks.values.flatten().groupingBy { it }.eachCount().entries
        .sortedByDescending { it.value }
        .filter { tracks.size < 4 || it.value >= 2 }.map { it.key }
    if (ranked.isEmpty()) return tracks.values.flatten().distinct().take(3)
    return (ranked.distinctBy { it.substringAfterLast(' ') } + ranked).distinct().take(3)
}

private suspend fun ArtistArtworkRepository.catalogSongs(name: String, country: String): List<CatalogSongGenre> {
    val response = appleMusicApi(
        "https://amp-api-edge.music.apple.com/v1/catalog/$country/search",
        mapOf("term" to name, "types" to "songs", "limit" to "25", "l" to "en-US", "platform" to "web"),
    )
    val songs = response["results"]?.jsonObject?.get("songs")?.jsonObject?.get("data") as? JsonArray
    return songs.orEmpty().mapNotNull { item ->
        val row = item.jsonObject["attributes"] as? JsonObject ?: return@mapNotNull null
        CatalogSongGenre(
            row.text("name") ?: return@mapNotNull null,
            row.text("artistName") ?: return@mapNotNull null,
            row.text("durationInMillis")?.toLongOrNull(),
            (row["genreNames"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull },
        )
    }
}

private suspend fun lookupSongs(block: suspend () -> List<CatalogSongGenre>) = try {
    block()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    emptyList<CatalogSongGenre>()
}

internal fun artistTrackGenres(
    context: Context, artistId: String, repository: ArtistArtworkRepository,
    pages: Flow<ArtistPage?>, expanded: Flow<List<SongItem>?>,
) = flow {
    if (!artistId.startsWith("UC")) return@flow
    // Keep verified song IDs separate from the older, mixed Last.fm genre cache.
    val cache = context.getSharedPreferences("artist_song_genres_v1", Context.MODE_PRIVATE)
    val cached = cache.getString(artistId, null)?.let {
        runCatching { Json.decodeFromString<Map<String, List<String>>>(it) }.getOrNull()
    }.orEmpty()
    if (cached.isNotEmpty()) {
        emit(rankedTrackGenres(cached))
        if (System.currentTimeMillis() - cache.getLong("$artistId:time", 0) in 0L..604_800_000L) return@flow
    }
    val page = pages.filterNotNull().first()
    if (page.artist.isProfile) return@flow
    val name = page.artist.title
    val shelf = page.sections.firstOrNull { (it.items.firstOrNull() as? SongItem)?.album != null }
        ?.items?.filterIsInstance<SongItem>().orEmpty()
        .ifEmpty { page.sections.flatMap { it.items.filterIsInstance<SongItem>() }.take(20) }
    if (shelf.isEmpty() || name.isBlank()) return@flow
    val country = Locale.getDefault().country.takeIf { it.length == 2 }?.lowercase() ?: "us"
    val catalog = lookupSongs { repository.catalogSongs(name, country) }
    var fallback: List<CatalogSongGenre>? = null
    expanded.collect { more ->
        val songs = (shelf + more.orEmpty()).distinctBy { it.id }.take(40)
        var matches = matchTrackGenres(name, songs, catalog)
        if (matches.isEmpty()) {
            val extra = fallback ?: lookupSongs {
                repository.searchITunesSongs(name, country).filter { it.text("kind") == "song" }.map { row ->
                    CatalogSongGenre(
                        row.text("trackName").orEmpty(), row.text("artistName").orEmpty(),
                        row.text("trackTimeMillis")?.toLongOrNull(), listOfNotNull(row.text("primaryGenreName")),
                    )
                }
            }.also { fallback = it }
            matches = matchTrackGenres(name, songs, extra)
        }
        if (matches.isNotEmpty()) {
            emit(rankedTrackGenres(matches))
            cache.edit().putString(artistId, Json.encodeToString(matches))
                .putLong("$artistId:time", System.currentTimeMillis()).apply()
        }
    }
}
