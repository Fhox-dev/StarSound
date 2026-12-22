package com.metrolist.innertube

import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.pages.AlbumPage
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Catalog metadata only; playable IDs always come from YouTube. */
internal object ExternalAlbumCatalog {
    private val client by lazy {
        HttpClient(OfflineAwareOkHttp) {
            expectSuccess = true
            install(HttpTimeout) {
                requestTimeoutMillis = 5_000
                connectTimeoutMillis = 3_000
            }
        }
    }
    private data class Entry(val rows: List<JsonObject>, val expires: Long)
    private val cache = linkedMapOf<String, Entry>()
    private val locks = Array(16) { Mutex() }
    private val requests = Semaphore(2)
    private val resolutions = Semaphore(3)
    private data class ResolvedEntry(val page: AlbumPage, val expires: Long)
    private val resolvedPages = linkedMapOf<String, ResolvedEntry>()
    private val albumLocks = Array(16) { Mutex() }

    suspend fun search(query: String, country: String): List<AlbumItem> = optional {
        if (query.isBlank()) return@optional emptyList()
        rows("search", mapOf("term" to query, "entity" to "album", "country" to country, "limit" to "50"))
            .mapNotNull { album(it, country) }
            .distinctBy { it.id }
    }.orEmpty()

    suspend fun artistAlbums(name: String, country: String): List<AlbumItem> = optional {
        if (name.isBlank()) return@optional emptyList()
        val artists = rows("search", mapOf("term" to name, "entity" to "musicArtist", "country" to country, "limit" to "25"))
        val artistId = matchingArtistId(name, artists) ?: return@optional emptyList()
        rows("lookup", mapOf("id" to artistId, "entity" to "album", "country" to country, "limit" to "200"))
            .mapNotNull { album(it, country) }
            .filter { release -> release.artists.orEmpty().any { ExternalAlbumCatalogPolicy.hasArtistCredit(name, it.name) } }
            .distinctBy { it.id }
    }.orEmpty()

    suspend fun releaseDate(title: String, artist: String?, year: Int?, country: String): String? =
        release(title, artist, year, country)?.releaseDate

    suspend fun genre(id: String, title: String, artist: String?, year: Int?, country: String): String? {
        if (!id.startsWith("itunes:")) return release(title, artist, year, country)?.genre
        val parts = id.split(':')
        if (parts.size != 3 || !parts[2].all(Char::isDigit)) return null
        return optional {
            albumRows(parts[2], parts[1]).firstOrNull {
                it.text("wrapperType") == "collection" && it.text("collectionId") == parts[2]
            }?.text("primaryGenreName")?.takeIf(String::isNotBlank)
        }
    }

    private suspend fun release(
        title: String, artist: String?, year: Int?, country: String,
    ): ExternalAlbumCatalogPolicy.Release? = optional {
        if (title.isBlank() || artist.isNullOrBlank()) return@optional null
        ExternalAlbumCatalogPolicy.matchingRelease(title, artist, year, rows("search", mapOf(
            "term" to "$artist $title",
            "entity" to "album",
            "country" to country,
            "limit" to "50",
        )))
    }

    internal fun matchingReleaseDate(title: String, artist: String, year: Int?, rows: List<JsonObject>): String? =
        ExternalAlbumCatalogPolicy.matchingReleaseDate(title, artist, year, rows)

    internal fun matchingArtistId(name: String, artists: List<JsonObject>): String? =
        ExternalAlbumCatalogPolicy.matchingArtistId(name, artists)

    suspend fun album(id: String, withSongs: Boolean): AlbumPage {
        if (!withSongs) return fetchAlbum(id, false)
        return albumLocks[(id.hashCode() and Int.MAX_VALUE) % albumLocks.size].withLock {
            synchronized(resolvedPages) {
                resolvedPages[id]?.takeIf { it.expires > System.currentTimeMillis() }
            }?.let { return@withLock it.page }
            val page = fetchAlbum(id, true)
            synchronized(resolvedPages) {
                val lifetime = if (page.unavailableSongs.isEmpty()) 10 * 60_000L else 30_000L
                resolvedPages[id] = ResolvedEntry(page, System.currentTimeMillis() + lifetime)
                while (resolvedPages.size > 16) resolvedPages.remove(resolvedPages.keys.first())
            }
            page
        }
    }

    private suspend fun albumRows(id: String, country: String) =
        rows("lookup", mapOf("id" to id, "country" to country, "entity" to "song", "limit" to "200"))

    private suspend fun fetchAlbum(id: String, withSongs: Boolean): AlbumPage {
        val parts = id.split(':')
        require(parts.size == 3 && parts[0] == "itunes" && parts[1].matches(Regex("[a-z]{2}")) &&
            parts[2].isNotEmpty() && parts[2].all(Char::isDigit))
        val rows = albumRows(parts[2], parts[1])
        val album = rows.firstNotNullOfOrNull { album(it, parts[1]) } ?: error("Album not found in external catalog")
        val releaseDate = rows.firstOrNull { it.text("wrapperType") == "collection" }?.text("releaseDate")?.take(10)
        if (!withSongs) return AlbumPage(album, emptyList(), emptyList(), releaseDate = releaseDate)
        val tracks = rows.filter { it.text("kind") == "song" && it.text("collectionId") == parts[2] }
            .sortedWith(compareBy({ it.number("discNumber") ?: 1 }, { it.number("trackNumber") ?: 0 }))
        require(tracks.isNotEmpty()) { "External album has no track list" }
        val matches = arrayOfNulls<SongItem>(tracks.size)
        // Keep long releases within the album screen's loading deadline, preserving
        // completed matches when the remaining lookups run out of time.
        withTimeoutOrNull(40_000) {
            coroutineScope {
                tracks.mapIndexed { index, track ->
                    async {
                        resolutions.withPermit {
                            matches[index] = withTimeoutOrNull(10_000) { resolve(track) }?.let {
                                it.copy(explicit = it.explicit || track.text("trackExplicitness") == "explicit")
                            }
                        }
                    }
                }.awaitAll()
            }
        }
        val usedIds = mutableSetOf<String>()
        matches.indices.forEach { index ->
            matches[index]?.let { if (!usedIds.add(it.id)) matches[index] = null }
        }
        return AlbumPage(
            album = album,
            songs = matches.filterNotNull(),
            otherVersions = emptyList(),
            releaseDate = releaseDate,
            unavailableSongs = tracks.mapIndexedNotNull { index, track ->
                track.text("trackName").takeIf { matches[index] == null }
            },
        )
    }

    private suspend fun resolve(track: JsonObject): SongItem? {
        val title = track.text("trackName") ?: return null
        val artist = track.text("artistName") ?: return null
        val duration = track.number("trackTimeMillis")?.div(1000) ?: return null
        val query = "$artist $title"
        val songs = YouTube.search(query, YouTube.SearchFilter.FILTER_SONG).getOrNull()?.items.orEmpty().filterIsInstance<SongItem>()
        currentCoroutineContext().ensureActive()
        selectTrack(title, artist, duration, songs)?.let { return it }
        val videos = YouTube.search(query, YouTube.SearchFilter.FILTER_VIDEO).getOrNull()?.items.orEmpty().filterIsInstance<SongItem>()
        currentCoroutineContext().ensureActive()
        return selectTrack(title, artist, duration, videos)
    }

    internal fun selectTrack(title: String, artist: String, duration: Int, candidates: List<SongItem>): SongItem? =
        ExternalAlbumCatalogPolicy.selectTrack(title, artist, duration, candidates)

    internal fun merge(native: List<AlbumItem>, external: List<AlbumItem>): List<AlbumItem> =
        ExternalAlbumCatalogPolicy.merge(native, external)

    internal fun mergeArtistAlbums(
        native: List<AlbumItem>,
        nativeShortReleases: List<AlbumItem>,
        external: List<AlbumItem>,
    ): List<AlbumItem> = ExternalAlbumCatalogPolicy.mergeArtistAlbums(native, nativeShortReleases, external)

    internal fun album(row: JsonObject, country: String): AlbumItem? = ExternalAlbumCatalogPolicy.album(row, country)

    private suspend fun rows(path: String, parameters: Map<String, String>): List<JsonObject> {
        val key = path + parameters.entries.sortedBy { it.key }.joinToString()
        return locks[(key.hashCode() and Int.MAX_VALUE) % locks.size].withLock {
            synchronized(cache) { cache[key]?.takeIf { it.expires > System.currentTimeMillis() } }?.let { return@withLock it.rows }
            val result = requests.withPermit {
                val response = client.get("https://itunes.apple.com/$path") {
                    parameters.forEach { (key, value) -> parameter(key, value) }
                }
                Json.parseToJsonElement(response.bodyAsText()).jsonObject["results"]?.jsonArray
                    ?.map { it.jsonObject } ?: error("Invalid catalog response")
            }
            synchronized(cache) {
                cache[key] = Entry(result, System.currentTimeMillis() + 30 * 60_000)
                while (cache.size > 64) cache.remove(cache.keys.first())
            }
            result
        }
    }

    private suspend fun <T> optional(block: suspend () -> T): T? = try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }

    private fun JsonObject.text(key: String): String? = get(key)?.jsonPrimitive?.contentOrNull
    private fun JsonObject.number(key: String): Int? = text(key)?.toIntOrNull()
}
