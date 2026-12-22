package com.metrolist.lastfm

import com.metrolist.lastfm.models.Authentication
import com.metrolist.lastfm.models.LastFmError
import com.metrolist.lastfm.models.TokenResponse
import com.metrolist.lastfm.models.TopTagsResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.*
import io.ktor.client.request.forms.FormDataContent
import io.ktor.client.statement.bodyAsText
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.Json

data class LastFmArtistInfo(
    val biography: String?,
    val listeners: Long?,
    val scrobbles: Long?,
    val genres: List<String>,
    val profileUrl: String?,
)

object LastFM {
    var sessionKey: String? = null

    private val json = Json {
        isLenient = true
        ignoreUnknownKeys = true
    }

    private val client by lazy {
        HttpClient(lastFmHttpClientEngine) {
            install(ContentNegotiation) {
                json(json)
            }
            defaultRequest { url("https://ws.audioscrobbler.com/2.0/") }
            expectSuccess = false
        }
    }

    private fun HttpRequestBuilder.lastfmParams(
        method: String,
        apiKey: String,
        secret: String,
        sessionKey: String? = null,
        extra: Map<String, String> = emptyMap(),
        format: String = "json"
    ) {
        contentType(ContentType.Application.FormUrlEncoded)
        userAgent("Metrolist (https://github.com/MetrolistGroup/Metrolist)")
        val paramsForSig = mutableMapOf(
            "method" to method,
            "api_key" to apiKey
        ).apply {
            sessionKey?.let { put("sk", it) }
            putAll(extra)
        }
        val apiSig = paramsForSig.lastFmApiSignature(secret)
        setBody(FormDataContent(Parameters.build {
            paramsForSig.forEach { (k, v) -> append(k, v) }
            append("api_sig", apiSig)
            append("format", format)
        }))
    }

    suspend fun getToken() = runCatching {
        client.post {
            lastfmParams(
                method = "auth.getToken",
                apiKey = API_KEY,
                secret = SECRET
            )
        }.body<TokenResponse>()
    }

    suspend fun getSession(token: String) = runCatching {
        client.post {
            lastfmParams(
                method = "auth.getSession",
                apiKey = API_KEY,
                secret = SECRET,
                extra = mapOf("token" to token)
            )
        }.body<Authentication>()
    }

    fun getAuthUrl(token: String): String {
        return "https://www.last.fm/api/auth/?api_key=$API_KEY&token=$token"
    }

    suspend fun getMobileSession(username: String, password: String) = runCatching {
        val response = client.post {
            lastfmParams(
                method = "auth.getMobileSession",
                apiKey = API_KEY,
                secret = SECRET,
                extra = mapOf("username" to username, "password" to password)
            )
            parameter("format", "json")
        }

        val responseText = response.bodyAsText()
        if (responseText.contains("\"error\"")) {
            val error = json.decodeFromString<LastFmError>(responseText)
            throw LastFmException(error.error, error.message)
        }
        json.decodeFromString<Authentication>(responseText)
    }

    class LastFmException(val code: Int, override val message: String) : Exception(message) {
        override fun toString(): String = "LastFmException(code=$code, message=$message)"
    }

    suspend fun updateNowPlaying(
        artist: String, track: String,
        album: String? = null, trackNumber: Int? = null, duration: Int? = null
    ) = runCatching {
        client.post {
            lastfmParams(
                method = "track.updateNowPlaying",
                apiKey = API_KEY,
                secret = SECRET,
                sessionKey = requireNotNull(sessionKey) { "LastFM not authenticated" },
                extra = buildMap {
                    put("artist", artist)
                    put("track", track)
                    album?.let { put("album", it) }
                    trackNumber?.let { put("trackNumber", it.toString()) }
                    duration?.let { put("duration", it.toString()) }
                }
            )
            parameter("format", "json")
        }
    }

    suspend fun scrobble(
        artist: String, track: String, timestamp: Long,
        album: String? = null, trackNumber: Int? = null, duration: Int? = null
    ) = runCatching {
        client.post {
            lastfmParams(
                method = "track.scrobble",
                apiKey = API_KEY,
                secret = SECRET,
                sessionKey = requireNotNull(sessionKey) { "LastFM not authenticated" },
                extra = buildMap {
                    put("artist[0]", artist)
                    put("track[0]", track)
                    put("timestamp[0]", timestamp.toString())
                    album?.let { put("album[0]", it) }
                    trackNumber?.let { put("trackNumber[0]", it.toString()) }
                    duration?.let { put("duration[0]", it.toString()) }
                }
            )
            parameter("format", "json")
        }
    }


    suspend fun setLoveStatus(
        artist: String, track: String, love: Boolean
    ) = runCatching {
        val method = if (love) "track.love" else "track.unlove"
        client.post {
            lastfmParams(
                method = method,
                apiKey = API_KEY,
                secret = SECRET,
                sessionKey = requireNotNull(sessionKey) { "LastFM not authenticated" },
                extra = buildMap {
                    put("artist", artist)
                    put("track", track)
                }
            )
            parameter("format", "json")
        }
    }

    suspend fun getTopTags(artist: String, track: String) = runCatching {
        val response = client.get {
            parameter("method", "track.gettoptags")
            parameter("artist", artist)
            parameter("track", track)
            parameter("api_key", API_KEY)
            parameter("format", "json")
        }
        val text = response.bodyAsText()
        if (text.contains("\"error\"")) {
            val error = json.decodeFromString<LastFmError>(text)
            throw LastFmException(error.error, error.message)
        }
        json.decodeFromString<TopTagsResponse>(text)
    }

    /**
     * About-artist lookup and parsing adapted from Mochy's GPL-3.0 About Artist feature:
     * https://github.com/NatuneGroup/Mochy/blob/main/shared/src/commonMain/kotlin/com/metrolist/shared/api/lastfm/LastFM.kt
     */
    suspend fun getArtistInfo(artist: String, language: String? = null): Result<LastFmArtistInfo> = runCatching {
        require(hasApiKey()) { "LastFM API key is not configured" }
        val response = client.get {
            parameter("method", "artist.getInfo")
            parameter("autocorrect", 1)
            parameter("artist", artist)
            parameter("api_key", API_KEY)
            language?.takeIf(String::isNotBlank)?.let { parameter("lang", it) }
            parameter("format", "json")
        }
        val text = response.bodyAsText()
        if (text.contains("\"error\"")) {
            val error = json.decodeFromString<LastFmError>(text)
            throw LastFmException(error.error, error.message)
        }

        val artistObject = json.parseToJsonElement(text).jsonObject["artist"] as? JsonObject
            ?: error("Last.fm artist data is missing")
        fun JsonObject.text(key: String) = (this[key] as? JsonPrimitive)?.contentOrNull
        fun genres(): List<String> {
            val entries = (artistObject["tags"] as? JsonObject)?.get("tag")
            val objects = when (entries) {
                is JsonArray -> entries
                is JsonObject -> listOf(entries)
                else -> emptyList()
            }
            return objects.mapNotNull { (it as? JsonObject)?.text("name")?.trim()?.takeIf(String::isNotEmpty) }
                .distinct()
        }

        val biography = ((artistObject["bio"] as? JsonObject)?.text("summary"))
            ?.replace(Regex("<[^>]+>"), "")
            ?.replace(Regex("\\s*Read more on Last\\.fm\\s*$"), "")
            ?.replace("&amp;", "&")
            ?.replace("&#x27;", "'")
            ?.replace("&quot;", "\"")
            ?.trim()
            ?.ifBlank { null }
        val stats = artistObject["stats"] as? JsonObject
        fun count(key: String) = stats?.text(key)?.toLongOrNull()?.takeIf { it >= 0 }

        LastFmArtistInfo(
            biography = biography,
            listeners = count("listeners"),
            scrobbles = count("playcount"),
            genres = genres(),
            profileUrl = artistObject.text("url")?.takeIf(String::isNotBlank),
        )
    }

    private var API_KEY = ""
    private var SECRET = ""

    /**
     * Initialize LastFM with API credentials
     * @param apiKey LastFM API key
     * @param secret LastFM secret key
     */
    fun initialize(apiKey: String, secret: String) {
        API_KEY = apiKey
        SECRET = secret
    }

    fun isInitialized(): Boolean = API_KEY.isNotEmpty() && SECRET.isNotEmpty()

    fun hasApiKey(): Boolean = API_KEY.isNotEmpty()

    const val DEFAULT_SCROBBLE_DELAY_PERCENT = 0.5f
    const val DEFAULT_SCROBBLE_MIN_SONG_DURATION = 30
    const val DEFAULT_SCROBBLE_DELAY_SECONDS = 180
}
