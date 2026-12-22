package com.metrolist.music.data.remote

import com.metrolist.innertube.utils.albumReleaseDateParts
import com.metrolist.music.utils.decomposeUnicode
import io.ktor.client.HttpClient
import io.ktor.client.plugins.timeout
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLBuilder
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.jsonObject

/** Platform-neutral MusicBrainz release-date lookup used by Android, iOS and desktop. */
class MusicBrainzAlbumReleaseService(
    private val client: HttpClient,
    private val logError: (Throwable) -> Unit = {},
) {
    private val json = Json { ignoreUnknownKeys = true }

    suspend fun getAlbumReleaseDate(
        albumTitle: String,
        artistName: String?,
        year: Int?,
    ): String? {
        try {
            val query = buildString {
                append("release:\"${albumTitle.replace("\"", "\\\"")}\"")
                if (artistName != null) {
                    append(" AND artist:\"${artistName.replace("\"", "\\\"")}\"")
                }
            }

            // A deluxe can be a distinct release under the original album's release group.
            // Search releases directly first so its own title and date remain discoverable.
            val directReleaseDate = getJson(
                "https://musicbrainz.org/ws/2/release",
                mapOf("query" to query, "fmt" to "json"),
            )?.arrayObjects("releases")
                ?.asSequence()
                ?.filter { normalizeCatalogName(it.text("title")) == normalizeCatalogName(albumTitle) }
                ?.filter { release -> release.matchesArtist(artistName) }
                ?.mapNotNull { release ->
                    val date = release.text("date")
                    val parsedDate = albumReleaseDateParts(date, year = null) ?: return@mapNotNull null
                    date.takeIf { year == null || parsedDate.year == year }
                }
                ?.minWithOrNull(compareBy<String>({ it.length != 10 }, { it }))
            if (directReleaseDate != null) return directReleaseDate

            val releaseGroups = getJson(
                "https://musicbrainz.org/ws/2/release-group",
                mapOf("query" to query, "fmt" to "json"),
            )?.arrayObjects("release-groups") ?: return null

            var bestMbid: String? = null
            var firstReleaseDate: String? = null
            for (releaseGroup in releaseGroups) {
                val groupTitle = releaseGroup.text("title")
                val groupDate = releaseGroup.text("first-release-date")
                val groupId = releaseGroup.text("id")
                if (normalizeCatalogName(groupTitle) != normalizeCatalogName(albumTitle)) continue

                if (!releaseGroup.matchesArtist(artistName)) continue

                if (year == null || groupDate.startsWith(year.toString())) {
                    bestMbid = groupId
                    firstReleaseDate = groupDate.takeIf { albumReleaseDateParts(it, year = null) != null }
                    break
                }
            }
            val releaseGroupId = bestMbid ?: return null
            // The release group's first date avoids choosing an arbitrary regional reissue.
            if (firstReleaseDate?.length == 10) return firstReleaseDate

            val releases = getJson(
                "https://musicbrainz.org/ws/2/release",
                mapOf("release-group" to releaseGroupId, "fmt" to "json"),
            )?.arrayObjects("releases") ?: return firstReleaseDate

            var bestDate: String? = null
            val releaseYear = year ?: albumReleaseDateParts(firstReleaseDate, year = null)?.year
            for (release in releases) {
                val date = release.text("date")
                val parsedDate = albumReleaseDateParts(date, year = null) ?: continue
                if (releaseYear == null || parsedDate.year == releaseYear) {
                    if (bestDate == null || isBetterDate(date, bestDate)) bestDate = date
                }
            }
            return bestDate ?: firstReleaseDate
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            logError(error)
            return null
        }
    }

    private suspend fun getJson(baseUrl: String, parameters: Map<String, String>): JsonObject? {
        MusicBrainzRequestThrottle.awaitTurn()
        val url = URLBuilder(baseUrl).apply {
            parameters.forEach { (key, value) -> this.parameters.append(key, value) }
        }.buildString()
        val body = try {
            val response = client.get(url) {
                header(HttpHeaders.UserAgent, USER_AGENT)
                header(HttpHeaders.Accept, "application/json")
                timeout {
                    requestTimeoutMillis = REQUEST_TIMEOUT_MS
                    connectTimeoutMillis = REQUEST_TIMEOUT_MS
                    socketTimeoutMillis = REQUEST_TIMEOUT_MS
                }
            }
            if (response.status != HttpStatusCode.OK) return null
            response.bodyAsText()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            return null
        }
        return json.parseToJsonElement(body).jsonObject
    }

    private fun JsonObject.arrayObjects(key: String): List<JsonObject>? =
        this[key]?.jsonArrayOrNull()?.filterIsInstance<JsonObject>()

    private fun JsonObject.text(key: String): String =
        this[key]?.jsonPrimitive?.contentOrNull.orEmpty()

    private fun JsonObject.matchesArtist(artistName: String?): Boolean {
        if (artistName == null) return true
        val firstArtist = this["artist-credit"]
            ?.jsonArrayOrNull()
            ?.firstOrNull()
            ?.jsonObjectOrNull()
            ?.get("artist")
            ?.jsonObjectOrNull()
            ?.text("name")
        return firstArtist == null || normalizeCatalogName(firstArtist) == normalizeCatalogName(artistName)
    }

    private fun kotlinx.serialization.json.JsonElement.jsonArrayOrNull(): JsonArray? =
        this as? JsonArray

    private fun kotlinx.serialization.json.JsonElement.jsonObjectOrNull(): JsonObject? =
        this as? JsonObject

    private fun isBetterDate(newDate: String, oldDate: String): Boolean =
        newDate.length > oldDate.length || (newDate.length == oldDate.length && newDate < oldDate)

    private fun normalizeCatalogName(value: String): String = decomposeUnicode(value, compatibility = true)
        .replace(Regex("\\p{M}"), "")
        .lowercase()
        .replace(Regex("[^\\p{L}\\p{N}]"), "")

    private companion object {
        const val USER_AGENT = "StarSound/1.0 (https://github.com/Fhox-dev/StarSound)"
        const val REQUEST_TIMEOUT_MS = 5_000L
    }
}
