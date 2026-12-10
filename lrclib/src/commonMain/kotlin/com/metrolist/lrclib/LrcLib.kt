package com.metrolist.lrclib

import com.metrolist.lrclib.models.Track
import com.metrolist.lrclib.models.bestMatchingFor
import com.metrolist.lrclib.models.bestMatchingForRelaxed
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.serialization.json.Json
import kotlin.jvm.JvmInline
import kotlin.math.abs

object LrcLib {
    private val client by lazy {
        HttpClient(lrcLibHttpClientEngine) {
            install(ContentNegotiation) {
                json(
                    Json {
                        isLenient = true
                        ignoreUnknownKeys = true
                    },
                )
            }

            defaultRequest {
                url("https://lrclib.net")
            }

            // Never hang forever on a dead network (wifi switch): bound every request.
            install(HttpTimeout) {
                requestTimeoutMillis = 15000
                connectTimeoutMillis = lrcLibConnectTimeoutMillis
                socketTimeoutMillis = 15000
            }

            expectSuccess = true
        }
    }

    private suspend fun queryLyricsWithParams(
        trackName: String? = null,
        artistName: String? = null,
        albumName: String? = null,
        query: String? = null,
    ): List<Track> = runCatching {
        client.get("/api/search") {
            if (query != null) parameter("q", query)
            if (trackName != null) parameter("track_name", trackName)
            if (artistName != null) parameter("artist_name", artistName)
            if (albumName != null) parameter("album_name", albumName)
        }.body<List<Track>>()
    }.getOrDefault(emptyList())

    private suspend fun queryLyrics(
        artist: String,
        title: String,
        album: String? = null,
    ): List<Track> {
        val cleanedTitle = LrcLibQueryPolicy.cleanTitle(title)
        val cleanedArtist = LrcLibQueryPolicy.cleanArtist(artist)
        val originalTitle = title.trim()
        val originalArtist = artist.trim()

        val fastResults = coroutineScope {
            listOf(
                async { queryLyricsWithParams(trackName = originalTitle, artistName = originalArtist, albumName = album) },
                async { queryLyricsWithParams(trackName = cleanedTitle, artistName = cleanedArtist, albumName = album) },
                async { queryLyricsWithParams(trackName = cleanedTitle, artistName = originalArtist) },
            ).awaitAll()
        }
        val fastHit = fastResults.flatten()
            .filter { it.syncedLyrics != null || it.plainLyrics != null }
            .distinctBy { it.id }
        if (fastHit.isNotEmpty()) return fastHit

        var results = queryLyricsWithParams(trackName = cleanedTitle)
            .filter { it.syncedLyrics != null || it.plainLyrics != null }
        if (results.isNotEmpty()) return results

        results = queryLyricsWithParams(query = "$cleanedArtist $cleanedTitle")
            .filter { it.syncedLyrics != null || it.plainLyrics != null }
        if (results.isNotEmpty()) return results

        results = queryLyricsWithParams(query = cleanedTitle)
            .filter { it.syncedLyrics != null || it.plainLyrics != null }
        return results
    }

    suspend fun getLyrics(
        title: String,
        artist: String,
        duration: Int,
        album: String? = null,
    ) = runCatching {
        val tracks = queryLyrics(artist, title, album)
        val cleanedTitle = LrcLibQueryPolicy.cleanTitle(title)
        val cleanedArtist = LrcLibQueryPolicy.cleanArtist(artist)

        val res = when {
            duration == -1 -> {
                tracks.bestMatchingFor(duration, cleanedTitle, cleanedArtist)?.let { track ->
                    track.syncedLyrics ?: track.plainLyrics
                }?.let(LrcLib::Lyrics)
            }
            else -> {
                tracks.bestMatchingForRelaxed(duration, cleanedArtist)?.let { track ->
                    track.syncedLyrics ?: track.plainLyrics
                }?.let(LrcLib::Lyrics)
            }
        }

        if (res != null) {
            return@runCatching res.text
        } else {
            throw IllegalStateException("Lyrics unavailable")
        }
    }

    suspend fun getAllLyrics(
        title: String,
        artist: String,
        duration: Int,
        album: String? = null,
        callback: (String) -> Unit,
    ) {
        val tracks = queryLyrics(artist, title, album)
        val cleanedTitle = LrcLibQueryPolicy.cleanTitle(title)
        val cleanedArtist = LrcLibQueryPolicy.cleanArtist(artist)
        var count = 0
        var plain = 0

        val sortedTracks = when {
            duration == -1 -> {
                tracks.sortedByDescending { track ->
                    var score = 0.0

                    if (track.syncedLyrics != null) score += 1.0

                    val titleSimilarity = LrcLibQueryPolicy.calculateStringSimilarity(cleanedTitle, track.trackName)
                    val artistSimilarity = LrcLibQueryPolicy.calculateStringSimilarity(cleanedArtist, track.artistName)
                    score += (titleSimilarity + artistSimilarity) / 2.0
                    score
                }
            }
            else -> {
                val artistFiltered = if (cleanedArtist.isNotBlank()) {
                    tracks.filter { track ->
                        LrcLibQueryPolicy.calculateStringSimilarity(cleanedArtist, track.artistName) >= 0.4
                    }
                } else {
                    tracks
                }
                artistFiltered.sortedBy { abs(it.duration.toInt() - duration) }
            }
        }

        sortedTracks.forEach { track ->
            currentCoroutineContext().ensureActive()
            if (count <= 4) {
                val syncedLyrics = track.syncedLyrics
                val plainLyrics = track.plainLyrics
                if (syncedLyrics != null && duration == -1) {
                    count++
                    callback(syncedLyrics)
                } else {
                    if (syncedLyrics != null && abs(track.duration.toInt() - duration) <= 5) {
                        count++
                        callback(syncedLyrics)
                    }
                    if (plainLyrics != null && abs(track.duration.toInt() - duration) <= 5 && plain == 0) {
                        count++
                        plain++
                        callback(plainLyrics)
                    }
                }
            }
        }
    }

    suspend fun lyrics(
        artist: String,
        title: String,
    ) = runCatching {
        queryLyrics(artist = artist, title = title, album = null)
    }

    @JvmInline
    value class Lyrics(
        val text: String,
    ) {
        val sentences
            get() =
                runCatching {
                    buildMap {
                        put(0L, "")
                        text.trim().lines().filter { it.length >= 10 }.forEach {
                            put(
                                it[8].digitToInt() * 10L +
                                    it[7].digitToInt() * 100 +
                                    it[5].digitToInt() * 1000 +
                                    it[4].digitToInt() * 10000 +
                                    it[2].digitToInt() * 60 * 1000 +
                                    it[1].digitToInt() * 600 * 1000,
                                it.substring(10),
                            )
                        }
                    }
                }.getOrNull()
    }
}


