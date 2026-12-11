package com.metrolist.music.utils

import com.metrolist.music.data.remote.genreArtworkHttpClientEngine
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

data class LastFmGenreTag(val name: String?, val count: Int)

fun canonicalizeGenre(raw: String): String {
    val normalized = raw.lowercase()
        .replace(Regex("[-/_,]"), " ")
        .replace(Regex("\\s+"), " ")
        .trim()
    if (normalized.isEmpty()) return raw

    val tokens = normalized.split(" ").toSet()
    if (tokens.all { it in HIP_HOP_TOKENS }) return "Rap/Hip Hop"

    return normalized.split(" ").joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
}

fun canonicalizeLastFmGenres(tags: List<LastFmGenreTag>): List<String> = tags
    .sortedByDescending { it.count }
    .mapNotNull { it.name }
    .filter { it.lowercase() !in GENRE_TAG_BLACKLIST }
    .map(::canonicalizeGenre)
    .take(3)

fun combineGenreSources(lastFmTags: List<String>, appleGenre: String?): List<String> =
    (lastFmTags + listOfNotNull(appleGenre))
        .distinctBy { it.lowercase() }
        .take(6)

private val HIP_HOP_TOKENS = setOf("rap", "hip", "hop", "hiphop")
private val GENRE_TAG_BLACKLIST = setOf(
    "seen live", "favorite", "favorites", "favourite", "favourites",
    "awesome", "amazing", "love", "loved", "cool", "beautiful",
    "best", "great", "good", "check out", "spotify", "youtube",
    "music", "song", "songs", "my music", "sexy", "party",
)

@Serializable
private data class ITunesSearchResponse(val results: List<ITunesTrack> = emptyList())

@Serializable
private data class ITunesTrack(val primaryGenreName: String? = null)

/** Platform-neutral genre cache, source selection, canonicalization and iTunes lookup. */
class SharedGenreProvider(
    private val lastFmTags: suspend (artist: String, title: String) -> List<LastFmGenreTag>,
) {
    private val found = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    private val notFoundUntil = MutableStateFlow<Map<String, Long>>(emptyMap())
    private val orderCache = MutableStateFlow<Map<String, List<String>>>(emptyMap())
    private val dirty = MutableStateFlow(false)
    private var cacheDirectory: String? = null
    private val ioScope = CoroutineScope(SupervisorJob() + genreProviderIoDispatcher)
    private val json = Json { isLenient = true; ignoreUnknownKeys = true }
    private val client by lazy {
        HttpClient(genreArtworkHttpClientEngine) {
            install(HttpTimeout) { requestTimeoutMillis = 8_000 }
        }
    }

    /** Loads the same versioned cache files and periodically flushes updates. */
    fun init(directory: String) {
        if (cacheDirectory != null) return
        cacheDirectory = directory
        loadCache()
        loadOrderCache()

        ioScope.launch {
            while (true) {
                delay(3_000)
                if (dirty.compareAndSet(expect = true, update = false)) {
                    persistCache()
                    persistOrderCache()
                }
            }
        }
    }

    fun getSavedOrder(key: String): List<String>? = orderCache.value[key]

    fun saveOrder(key: String, order: List<String>) {
        orderCache.update { it + (key to order) }
        dirty.value = true
    }

    fun cachedGenres(songId: String): List<String>? = found.value[songId]
        ?: emptyList<String>().takeIf { (notFoundUntil.value[songId] ?: 0L) > genreProviderCurrentTimeMillis() }

    suspend fun getGenres(songId: String, title: String, artist: String?): List<String> {
        found.value[songId]?.let { return it }
        if ((notFoundUntil.value[songId] ?: 0L) > genreProviderCurrentTimeMillis()) return emptyList()

        val (folksonomy, appleGenre) = coroutineScope {
            val lastFm = async {
                if (!artist.isNullOrBlank()) lastFmTags(artist, title) else emptyList()
            }
            val apple = async { fetchITunesGenre(title, artist) }
            lastFm.await() to apple.await()
        }
        val result = combineGenreSources(canonicalizeLastFmGenres(folksonomy), appleGenre)

        if (result.isNotEmpty()) {
            found.update { it + (songId to result) }
        } else {
            // Transient misses remain retryable after 15 minutes.
            notFoundUntil.update { it + (songId to genreProviderCurrentTimeMillis() + 15 * 60 * 1000L) }
        }
        dirty.value = true
        return result
    }

    private fun loadCache() {
        val directory = cacheDirectory ?: return
        try {
            val contents = readGenreProviderFile(directory, "genre_cache_v2.json") ?: return
            found.value = json.decodeFromString<Map<String, List<String>>>(contents)
        } catch (error: Exception) {
            logGenreProviderError("Failed to load genre cache", error)
        }
    }

    private fun persistCache() = persist("genre_cache_v2.json", json.encodeToString(found.value), "Failed to persist genre cache")

    private fun loadOrderCache() {
        val directory = cacheDirectory ?: return
        try {
            val contents = readGenreProviderFile(directory, "genre_order_cache.json") ?: return
            orderCache.update { it + json.decodeFromString<Map<String, List<String>>>(contents) }
        } catch (error: Exception) {
            logGenreProviderError("Failed to load genre order cache", error)
        }
    }

    private fun persistOrderCache() = persist(
        "genre_order_cache.json",
        json.encodeToString(orderCache.value),
        "Failed to persist genre order cache",
    )

    private fun persist(fileName: String, contents: String, message: String) {
        val directory = cacheDirectory ?: return
        try {
            if (!writeGenreProviderFile(directory, fileName, contents)) logGenreProviderError(message, null)
        } catch (error: Exception) {
            logGenreProviderError(message, error)
        }
    }

    private suspend fun fetchITunesGenre(title: String, artist: String?): String? = try {
        val term = listOfNotNull(artist, title).joinToString(" ")
        val body = client.get("https://itunes.apple.com/search") {
            parameter("term", term)
            parameter("media", "music")
            parameter("entity", "song")
            parameter("limit", 1)
        }.bodyAsText()
        json.decodeFromString<ITunesSearchResponse>(body)
            .results.firstOrNull()?.primaryGenreName?.let(::canonicalizeGenre)
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        logGenreProviderError("Failed to fetch iTunes genre for $title", error)
        null
    }
}
