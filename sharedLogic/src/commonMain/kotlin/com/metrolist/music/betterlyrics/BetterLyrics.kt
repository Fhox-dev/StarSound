package com.metrolist.music.betterlyrics

import com.metrolist.music.betterlyrics.models.TTMLResponse
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.HttpStatusCode

object BetterLyrics {
    private const val TAG = "BetterLyrics"
    private val client by lazy {
        createLyricsHttpClient(
            baseUrl = "https://lyrics-api.boidu.dev",
            requestTimeoutMillis = 15000,
            socketTimeoutMillis = 15000,
        )
    }

    private suspend fun fetchTTML(
        artist: String,
        title: String,
        duration: Int = -1,
        album: String? = null,
        videoId: String? = null,
        endpoint: String = "/getLyrics",
    ): String? = runCatching {
        logLyricsDebug(TAG, "Fetching TTML for: $title by $artist (dur=$duration, album=$album, videoId=$videoId, endpoint=$endpoint)")
        val response = client.get(endpoint) {
            parameter("s", title)
            parameter("a", artist)
            if (duration > 0) parameter("d", duration)
            if (!album.isNullOrBlank()) parameter("al", album)
            if (!videoId.isNullOrBlank()) parameter("videoId", videoId)
        }
        if (response.status == HttpStatusCode.OK) {
            response.body<TTMLResponse>().ttml?.trim()?.takeIf { it.isNotEmpty() }
        } else {
            logLyricsWarning(TAG, "API returned status: ${response.status} on $endpoint", null)
            null
        }
    }.getOrElse { e ->
        logLyricsError(TAG, "Exception during fetchTTML", e)
        null
    }

    suspend fun getLyrics(
        title: String,
        artist: String,
        duration: Int,
        album: String? = null,
        videoId: String? = null,
    ) = runCatching {
        // Primary query with all metadata, then relaxed fallbacks: the artist string
        // from players often contains featured artists ("A, B") while the API catalog
        // is keyed on the primary artist, so a strict first attempt misses tracks
        // that the API actually has word-level data for.
        val primaryArtist = BetterLyricsQueryPolicy.primaryArtistOf(artist)
        val attempts = listOf(
            Triple(title, artist, true),
            Triple(title, primaryArtist, true),
            Triple(title, primaryArtist, false),
        ).distinct()
        var lastError: Throwable? = null
        for ((t, a, full) in attempts) {
            val ttml = fetchTTML(
                artist = a,
                title = t,
                duration = duration.takeIf { full } ?: -1,
                album = album.takeIf { full },
                videoId = videoId.takeIf { full },
                endpoint = "/getLyrics",
            )
            if (!ttml.isNullOrBlank()) {
                val parsedLines = TTMLParser.parseTTML(ttml)
                if (parsedLines.isNotEmpty()) return@runCatching TTMLParser.toLRC(parsedLines)
                lastError = IllegalStateException("Failed to parse lyrics")
            } else {
                lastError = IllegalStateException("Lyrics unavailable")
            }
        }
        throw lastError ?: IllegalStateException("Lyrics unavailable")
    }

    suspend fun getAllLyrics(
        title: String,
        artist: String,
        duration: Int,
        album: String? = null,
        videoId: String? = null,
        callback: (String) -> Unit,
    ) {
        getLyrics(title, artist, duration, album, videoId)
            .onSuccess { lrcString -> callback(lrcString) }
    }
}
