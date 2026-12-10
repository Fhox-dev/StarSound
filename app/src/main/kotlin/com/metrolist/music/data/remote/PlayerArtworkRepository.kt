/* SPDX-License-Identifier: GPL-3.0-or-later
 * Catalogue matching and motion asset selection adapted from OpenTune contributors.
 * https://github.com/justshivv/Opentune/tree/0eff07f/core/src/main/java/com/opentune/data/covers
 */
package com.metrolist.music.data.remote

import android.content.Context
import android.util.LruCache
import com.metrolist.innertube.OfflineAwareOkHttp
import com.metrolist.music.data.remote.ArtistArtworkParser.text
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.utils.ArtistNameMatcher
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.head
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.URLBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.net.URI
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

@Singleton
class PlayerArtworkRepository @Inject constructor(
    private val artistArtwork: ArtistArtworkRepository,
    @ApplicationContext private val context: Context,
) {
    private data class Track(val title: String, val artist: String, val album: String?, val durationMs: Long)
    private data class AppleRelease(val cover: String?, val albumId: String?, val country: String)
    private data class AppleMatch(val release: AppleRelease?, val validUntil: Long)

    private val client = HttpClient(OfflineAwareOkHttp) {
        install(HttpTimeout) { requestTimeoutMillis = 5_000 }
    }
    private val appleReleases = LruCache<Track, AppleMatch>(128)
    private val appleSearchGate = Mutex()
    private val coverCache by lazy { context.getSharedPreferences("player_catalogue_covers_v1", Context.MODE_PRIVATE) }
    private val motion = LruCache<String, List<String>>(96)
    private val userAgent = "Iride (https://github.com/Fhox-dev/StarSound)"

    internal suspend fun cachedCover(metadata: MediaMetadata): String? {
        val track = track(metadata, 0) ?: return null
        return readCover(track)?.takeIf(String::isNotEmpty)
    }

    internal suspend fun coverFor(
        metadata: MediaMetadata,
        durationMs: Long,
        decode: suspend (String) -> Boolean,
    ): String? {
        val track = track(metadata, durationMs) ?: return null
        val cached = readCover(track)
        if (cached == "") return null
        if (cached != null && decode(cached)) return cached
        var failed = false
        suspend fun lookup(provider: suspend () -> String?): String? = try {
            provider()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
            null
        }
        suspend fun verified(url: String?): String? {
            if (url == null || url == cached) return null
            return if (decode(url)) url else {
                failed = true
                null
            }
        }

        val country = Locale.getDefault().country.takeIf { it.length == 2 } ?: "US"
        val cover = lookup { verified(appleRelease(track, country)?.cover) }
            ?: lookup { verified(deezerCover(track)) }
            ?: lookup { archiveCover(track, ::verified) }
        if (cover != null || (!failed && cached == null && durationMs > 0)) {
            withContext(Dispatchers.IO) {
                val keys = coverCache.all.keys
                coverCache.edit().apply {
                    keys.take((keys.size - 2_999).coerceAtLeast(0)).forEach { remove(it) }
                    putString(coverKey(track), cover.orEmpty())
                }.apply()
            }
        }
        return cover
    }

    private suspend fun readCover(track: Track): String? = withContext(Dispatchers.IO) {
        coverCache.getString(coverKey(track), null)
    }

    private fun coverKey(track: Track): String =
        listOf(track.title, track.artist, track.album.orEmpty()).joinToString("|") { it.lowercase(Locale.ROOT) }

    internal suspend fun motionFor(metadata: MediaMetadata, durationMs: Long): List<String> {
        val track = track(metadata, durationMs) ?: return emptyList()
        return attempt {
            val country = Locale.getDefault().country.takeIf { it.length == 2 } ?: "US"
            val release = appleRelease(track, country) ?: return@attempt emptyList()
            val id = release.albumId ?: return@attempt emptyList()
            val albumKey = "${release.country}/$id"
            motion.get(albumKey)?.let { return@attempt it }
            val response = artistArtwork.appleMusicApi(
                "https://amp-api.music.apple.com/v1/catalog/${release.country}/albums/$id",
                mapOf("extend" to "editorialVideo"),
            )
            val editorials = response.rows("data").firstOrNull()?.obj("attributes")?.obj("editorialVideo")
            listOf("motionDetailSquare", "motionSquareVideo1x1", "motionDetailRaw", "motionDetailTall", "motionTallVideo3x4")
                .mapNotNull { name ->
                    val asset = editorials?.obj(name)
                    listOf("video", "videoUrl", "hlsUrl", "url").firstNotNullOfOrNull { field ->
                        asset?.text(field)?.takeIf(::isAppleUrl)
                    }
                }.distinct().also { motion.put(albumKey, it) }
        }.orEmpty()
    }

    private suspend fun appleRelease(track: Track, country: String): AppleRelease? = appleSearchGate.withLock {
        val now = android.os.SystemClock.elapsedRealtime()
        val cacheTrack = track.copy(durationMs = (track.durationMs + 500) / 1_000)
        appleReleases.get(cacheTrack)?.takeIf { it.validUntil > now }?.let { return@withLock it.release }
        if (track.durationMs <= 0) return@withLock null
        for (store in listOf(country, "US").distinct()) {
            AppleMusicRequestThrottle.awaitTurn()
            val rows = jsonGet("https://itunes.apple.com/search", mapOf(
                "term" to "${track.title} ${track.artist}", "media" to "music", "entity" to "song",
                "country" to store, "limit" to "25",
            )).rows("results")
            val candidates = rows.filter {
                it.text("kind") == "song" &&
                    matches(track, it.text("trackName"), it.text("artistName"), it.text("collectionName"), it.text("trackTimeMillis")?.toLongOrNull())
            }
            val albums = candidates.mapNotNull { it.text("collectionName") }
                .distinctBy(ReleaseEditorialArtworkParser::normalizedReleaseTitle)
            val match = candidates.firstOrNull { it.text("collectionId")?.toLongOrNull()?.let { id -> id > 0 } == true }
                ?.takeIf { albums.size == 1 } ?: continue
            val art = match.text("artworkUrl100")?.takeIf(::isAppleUrl)
            val release = AppleRelease(art, match.text("collectionId"), store.lowercase(Locale.ROOT))
            appleReleases.put(cacheTrack, AppleMatch(release, now + 86_400_000))
            return@withLock release
        }
        appleReleases.put(cacheTrack, AppleMatch(null, now + 15 * 60_000))
        null
    }

    private suspend fun deezerCover(track: Track): String? {
        if (track.durationMs <= 0) return null
        val response = jsonGet("https://api.deezer.com/search", mapOf("q" to "${track.title} ${track.artist}", "limit" to "15"))
        if ("error" in response) throw IOException("Deezer catalogue unavailable")
        return response.rows("data").firstNotNullOfOrNull { row ->
            val album = row.obj("album")
            val duration = row.text("duration")?.toLongOrNull()?.times(1_000)
            if (matches(track, row.text("title_short") ?: row.text("title"), row.obj("artist")?.text("name"), album?.text("title"), duration)) {
                album?.text("cover_xl")?.takeIf { it.startsWith("https://") }
            } else null
        }
    }

    private suspend fun archiveCover(track: Track, verified: suspend (String?) -> String?): String? {
        fun escape(value: String) = value.replace("\\", "\\\\").replace("\"", "\\\"")
        val query = "recording:\"${escape(track.title)}\" AND artist:\"${escape(track.artist)}\""
        MusicBrainzRequestThrottle.awaitTurn()
        val response = jsonGet("https://musicbrainz.org/ws/2/recording", mapOf("query" to query, "fmt" to "json", "limit" to "5"))
        val groups = response.rows("recordings").asSequence()
            .filter { (it.text("score")?.toIntOrNull() ?: 0) >= 90 && sameName(track.title, it.text("title")?.let(::cleanTitle)) }
            .filter { recording ->
                recording.rows("artist-credit").any { sameArtist(track.artist, it.text("name") ?: it.obj("artist")?.text("name")) }
            }
            .filter {
                val length = it.text("length")?.toLongOrNull()
                length == null || track.durationMs <= 0 || abs(length - track.durationMs) <= 3_000
            }
            .flatMap { it.rows("releases").asSequence() }
            .mapNotNull { release ->
                val group = release.obj("release-group") ?: return@mapNotNull null
                val id = group.text("id")?.takeIf { it.matches(ReleaseGroupId) } ?: return@mapNotNull null
                val secondary = group["secondary-types"] as? JsonArray
                if (secondary.orEmpty().any { it.toString().trim('"') in NonOriginalReleases }) return@mapNotNull null
                if (track.album != null && !ReleaseEditorialArtworkParser.sameReleaseTitle(track.album, group.text("title") ?: release.text("title"))) {
                    return@mapNotNull null
                }
                val official = release.text("status") == "Official"
                val primary = group.text("primary-type")
                val rank = when {
                    official && secondary.isNullOrEmpty() && primary in OriginalReleaseTypes -> 0
                    official && secondary.isNullOrEmpty() -> 1
                    official -> 2
                    else -> 3
                }
                rank to id
            }
            .sortedBy { it.first }.map { it.second }.distinct().take(3)
        for (id in groups) {
            for (size in listOf(1200, 500)) {
                val url = "https://coverartarchive.org/release-group/$id/front-$size"
                val status = client.head(url) { header(HttpHeaders.UserAgent, userAgent) }.status.value
                if (status == 404 || status == 410) continue
                if (status !in 200..299) throw IOException("Cover Art Archive returned HTTP $status")
                verified(url)?.let { return it }
            }
        }
        return null
    }

    private fun track(metadata: MediaMetadata, durationMs: Long): Track? {
        val artist = metadata.artists.firstOrNull()?.name?.takeIf(String::isNotBlank) ?: return null
        if (metadata.title.isBlank() || metadata.isEpisode || metadata.uploadEntityId != null ||
            metadata.thumbnailUrl?.let { it.startsWith("content:") || it.startsWith("file:") } == true
        ) return null
        return Track(cleanTitle(metadata.title), artist, metadata.album?.title?.takeIf(String::isNotBlank), durationMs)
    }

    private fun matches(track: Track, title: String?, artist: String?, album: String?, duration: Long?): Boolean =
        title != null && sameName(track.title, cleanTitle(title)) && sameArtist(track.artist, artist) &&
            duration != null && abs(duration - track.durationMs) <= 3_000 &&
            (track.album == null || ReleaseEditorialArtworkParser.sameReleaseTitle(track.album, album))

    private fun cleanTitle(title: String): String =
        title.replace(ArtworkTitleSuffix, "").trim().ifEmpty { title }

    private fun sameArtist(expected: String, actual: String?): Boolean =
        actual != null && (sameName(expected, actual) || actual.split(ArtistCredits).any { sameName(expected, it) })

    private fun sameName(expected: String, actual: String?): Boolean =
        actual != null && ArtistNameMatcher.normalize(expected) == ArtistNameMatcher.normalize(actual)

    private fun isAppleUrl(url: String): Boolean {
        val uri = URI(url)
        val host = uri.host ?: return false
        return uri.scheme == "https" && uri.userInfo == null &&
            (host.endsWith(".apple.com") || host.endsWith(".mzstatic.com"))
    }

    private suspend fun jsonGet(endpoint: String, parameters: Map<String, String>): JsonObject {
        val url = URLBuilder(endpoint).apply { parameters.forEach { (key, value) -> this.parameters.append(key, value) } }
        val response = client.get(url.buildString()) { header(HttpHeaders.UserAgent, userAgent) }
        if (response.status.value !in 200..299) throw IOException("Catalogue returned HTTP ${response.status.value}")
        return Json.parseToJsonElement(response.bodyAsText()) as? JsonObject ?: throw IOException("Invalid catalogue response")
    }

    private suspend fun <T> attempt(block: suspend () -> T): T? = try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: Exception) {
        null
    }

    private fun JsonObject.obj(key: String) = this[key] as? JsonObject
    private fun JsonObject.rows(key: String) = (this[key] as? JsonArray)?.filterIsInstance<JsonObject>().orEmpty()

    private companion object {
        val ReleaseGroupId = Regex("[0-9a-f-]{36}")
        val OriginalReleaseTypes = setOf("Album", "Single", "EP")
        val NonOriginalReleases = setOf("Compilation", "DJ-mix", "Live", "Remix", "Mixtape/Street", "Demo")
        val ArtistCredits = Regex("""[,;&]|\s+(?:feat\.|ft\.|x)\s+""", RegexOption.IGNORE_CASE)
        val ArtworkTitleSuffix = Regex(
            """\s*(?:\(|\[|[-\u2013])\s*(?:(?:official\s+)?(?:music\s+)?(?:video|audio)|lyrics?(?:\s+video)?|visuali[sz]er)\s*[)\]]?\s*$""",
            RegexOption.IGNORE_CASE,
        )
    }

}
