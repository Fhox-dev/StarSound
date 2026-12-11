/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.lyrics

import com.metrolist.music.betterlyrics.lyricsHttpClientEngine
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal expect val lyricsPlusConnectTimeoutMillis: Long?
internal expect fun logLyricsPlusFailure(url: String, error: Throwable)

@Serializable
internal data class LyricLineResponse(
    val time: Long,
    val duration: Long,
    val text: String,
)

@Serializable
internal data class LyricsPlusResponse(
    val type: String? = null,
    val lyrics: List<LyricLineResponse>? = null,
    val cached: String? = null,
)

/** LyricsPlus network and LRC mapping shared by Android, iOS and desktop. */
object LyricsPlusClient {
    private val baseUrls = listOf(
        "https://lyricsplus.binimum.org",
        "https://lyricsplus.atomix.one",
        "https://lyricsplus-seven.vercel.app",
    )

    private val client by lazy {
        HttpClient(lyricsHttpClientEngine) {
            install(ContentNegotiation) {
                json(
                    Json {
                        isLenient = true
                        ignoreUnknownKeys = true
                    },
                )
            }

            install(HttpTimeout) {
                requestTimeoutMillis = 6_000
                lyricsPlusConnectTimeoutMillis?.let { connectTimeoutMillis = it }
                socketTimeoutMillis = 6_000
            }

            expectSuccess = false
        }
    }

    suspend fun getLyrics(
        title: String,
        artist: String,
        duration: Int,
        album: String?,
    ): String? {
        val response = fetchLyrics(title, artist, duration, album)
        return convertToLrc(response)
    }

    private suspend fun fetchFromUrl(
        url: String,
        title: String,
        artist: String,
        duration: Int,
        album: String?,
    ): LyricsPlusResponse? = runCatching {
        val response = client.get("$url/v2/lyrics/get") {
            parameter("title", title)
            parameter("artist", artist)
            parameter("duration", if (duration > 0) duration / 1000 else -1)
            if (!album.isNullOrBlank()) {
                parameter("album", album)
            }
            parameter("source", "apple,musixmatch-word")
        }

        if (response.status == HttpStatusCode.OK) {
            response.body<LyricsPlusResponse>()
        } else {
            null
        }
    }.getOrNull()

    private suspend fun fetchLyrics(
        title: String,
        artist: String,
        duration: Int,
        album: String?,
    ): LyricsPlusResponse? = coroutineScope {
        val jobs = baseUrls.map { url ->
            async {
                try {
                    fetchFromUrl(url, title, artist, duration, album)
                        ?.takeIf { !it.lyrics.isNullOrEmpty() }
                } catch (error: Exception) {
                    logLyricsPlusFailure(url, error)
                    null
                }
            }
        }
        var result: LyricsPlusResponse? = null
        for (job in jobs) {
            val res = job.await()
            if (res != null) {
                result = res
                jobs.forEach { it.cancel() }
                break
            }
        }
        result
    }
}

internal fun convertToLrc(response: LyricsPlusResponse?): String? {
    val lyrics = response?.lyrics?.takeIf { it.isNotEmpty() } ?: return null
    return lyrics.mapNotNull { line ->
        if (line.text.isBlank()) return@mapNotNull null
        val minutes = line.time / 60_000
        val seconds = (line.time / 1_000) % 60
        val centiseconds = line.time % 1_000 / 10
        "[${minutes.minimumWidthTwo()}:${seconds.minimumWidthTwo()}.${centiseconds.minimumWidthTwo()}]${line.text}"
    }.joinToString("\n")
}

private fun Long.minimumWidthTwo(): String = toString().let { value ->
    if (value.length >= 2) value else "0$value"
}
