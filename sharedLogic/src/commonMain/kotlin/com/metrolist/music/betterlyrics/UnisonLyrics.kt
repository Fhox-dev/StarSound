package com.metrolist.music.betterlyrics

import com.metrolist.music.betterlyrics.models.UnisonApiResponse
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.http.HttpStatusCode

/**
 * Community-sourced word-by-word ("Unison") lyrics API, distinct from the
 * generic BetterLyrics aggregator (lyrics-api.boidu.dev). Endpoint and
 * response contract taken from better-lyrics/better-lyrics `unisonApi.ts`.
 */
object UnisonLyrics {
    private const val TAG = "UnisonLyrics"

    private val client by lazy {
        createLyricsHttpClient(
            baseUrl = "https://unison.boidu.dev",
            requestTimeoutMillis = 12000,
            socketTimeoutMillis = 12000,
        )
    }

    suspend fun getLyrics(
        title: String,
        artist: String,
        duration: Int,
        album: String? = null,
        videoId: String? = null,
    ) = runCatching {
        logLyricsDebug(TAG, "Fetching Unison lyrics for: $title by $artist (dur=$duration, album=$album, videoId=$videoId)")
        val response = client.get("/lyrics") {
            parameter("v", videoId.orEmpty())
            parameter("song", title)
            parameter("artist", artist)
            if (duration > 0) parameter("duration", duration)
            if (!album.isNullOrBlank()) parameter("album", album)
        }

        if (response.status != HttpStatusCode.OK) {
            throw IllegalStateException("Unison API returned status: ${response.status}")
        }

        val body = response.body<UnisonApiResponse>()
        val data = body.data
        if (!body.success) {
            throw IllegalStateException(body.error ?: "Lyrics unavailable")
        }
        val lyrics = data?.lyrics?.takeIf(String::isNotBlank)
            ?: throw IllegalStateException(body.error ?: "Lyrics unavailable")
        val format = data.format
            ?: throw IllegalStateException(body.error ?: "Lyrics unavailable")

        when (format) {
            "ttml" -> {
                val parsedLines = TTMLParser.parseTTML(lyrics)
                if (parsedLines.isEmpty()) throw IllegalStateException("Failed to parse Unison TTML lyrics")
                TTMLParser.toLRC(parsedLines)
            }
            "lrc" -> lyrics
            "plain" -> lyrics
            else -> throw IllegalStateException("Unknown Unison lyrics format: $format")
        }
    }.onFailure { e ->
        logLyricsWarning(TAG, "Failed to fetch Unison lyrics", e)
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
            .onSuccess { lyrics -> callback(lyrics) }
    }
}
