// Adapted from Melo (aarush-io/melo, commit 8bc9c96), licensed under GPL-3.0.
package com.metrolist.music.utils.spotify.account

import java.util.Locale
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

internal class SpotifyFavoritesApi(
    private val transport: SpotifyTransport,
    private val session: SpotifySession,
) {
    suspend fun savedTracks(): Map<String, Long?> = savedCollection().filterKeys(::isTrack)

    suspend fun savedCollection(set: String = "collection"): Map<String, Long?> {
        val username = session.username()
        val results = linkedMapOf<String, Long?>()
        val visited = mutableSetOf<String>()
        var page = ""
        do {
            if (!visited.add(page)) throw SpotifyFailure("Spotify library pagination repeated a page.")
            val response = request("collection/v2/paging", "Spotify library", proto {
                writeString(1, username)
                writeString(2, set)
                writeString(3, page)
                writeInt32(4, 300)
            }, COLLECTION)
            response.messages(1).forEach { row ->
                val uri = row.text(1)?.takeIf { libraryUri.matches(it) } ?: return@forEach
                if (row.number(3) == 1) results.remove(uri)
                else results[uri] = row.long(2)?.takeIf { it > 0 }
            }
            page = response.text(2).orEmpty()
        } while (page.isNotEmpty())
        return results
    }

    suspend fun setSaved(uri: String, savedAt: Long?) {
        require(libraryUri.matches(uri))
        val username = session.username()
        request("collection/v2/write", "Spotify favorites", proto {
            writeString(1, username)
            writeString(2, if (uri.startsWith("spotify:artist:")) "artist" else "collection")
            writeByteArray(3, proto {
                writeString(1, uri)
                writeInt64(2, savedAt ?: 0L)
                writeBool(3, savedAt == null)
            })
            writeString(4, UUID.randomUUID().toString())
        }, COLLECTION)
    }

    suspend fun playlists(): List<SpotifyLibraryItem> {
        val root = base.newBuilder().addPathSegments("playlist/v2/user").addPathSegment(session.username())
            .addPathSegment("rootlist").build()
        val results = linkedMapOf<String, SpotifyLibraryItem>()
        loadPlaylistPages(root, 300) { _, contents ->
            val info = contents.messages(4)
            contents.messages(3).forEachIndexed { index, row ->
                val uri = row.text(1)?.takeIf { playlistUri.matches(it) } ?: return@forEachIndexed
                val metadata = info.getOrNull(index)
                if (metadata?.number(9)?.let(::unZigZag) in 400..599) return@forEachIndexed
                val attrs = metadata?.message(2)
                val title = attrs?.text(1)?.takeIf(String::isNotBlank) ?: "Playlist"
                results[uri] = SpotifyLibraryItem(uri, title, artwork = playlistArtwork(attrs), songCount = metadata?.number(3))
            }
        }
        return results.values.toList()
    }

    suspend fun playlistContents(id: String): SpotifyPlaylistContents {
        val url = base.newBuilder().addPathSegments("playlist/v2/playlist").addPathSegment(id).build()
        val tracks = mutableListOf<String>()
        var artwork: String? = null
        var title: String? = null
        var total = 0
        loadPlaylistPages(url, 100) { page, contents ->
            val attributes = page.message(3)
            artwork = artwork ?: playlistArtwork(attributes)
            title = title ?: attributes?.text(1)?.takeIf(String::isNotBlank)
            total = page.number(2) ?: total + contents.messages(3).size
            tracks += contents.messages(3).mapNotNull { it.text(1)?.takeIf(::isTrack) }
        }
        return SpotifyPlaylistContents(tracks, artwork, total, title = title)
    }

    suspend fun unfollowPlaylist(id: String) {
        require(playlistUri.matches("spotify:playlist:$id"))
        val username = session.username()
        val uri = "spotify:playlist:$id"
        val body = JSONObject()
            .put(
                "deltas",
                JSONArray().put(
                    JSONObject()
                        .put(
                            "ops",
                            JSONArray().put(
                                JSONObject()
                                    .put("kind", "REM")
                                    .put(
                                        "rem",
                                        JSONObject()
                                            .put("items", JSONArray().put(JSONObject().put("uri", uri)))
                                            .put("itemsAsKey", true),
                                    ),
                            ),
                        )
                        .put("info", JSONObject().put("source", JSONObject().put("client", "WEBPLAYER"))),
                ),
            )
            .toString()
        val url = base.newBuilder()
            .addPathSegments("playlist/v2/user")
            .addPathSegment(username)
            .addPathSegments("rootlist/changes")
            .build()
        val contentType = "application/json;charset=UTF-8"

        suspend fun send(headers: SpotifySession.Headers) {
            val request = Request.Builder()
                .url(url)
                .header("Authorization", "Bearer ${headers.user}")
                .header("client-token", headers.client)
                .header("Accept", "application/json")
                .header("app-platform", "WebPlayer")
                .header("Origin", "https://open.spotify.com")
                .post(body.toRequestBody(contentType.toMediaType()))
                .build()
            transport.send(request, "Spotify playlist removal")
        }

        val headers = session.headers(url.host)
        try {
            send(headers)
        } catch (error: SpotifyFailure) {
            if (error.status != 401) throw error
            send(session.headers(url.host, rejected = headers))
        }
    }

    // Melo uses Spotify's public embed for first-page metadata if Playlist4 refuses the read.
    suspend fun publicPlaylistContents(id: String, expectedCount: Int?): SpotifyPlaylistContents {
        require(playlistUri.matches("spotify:playlist:$id"))
        val request = Request.Builder().url("https://open.spotify.com/embed/playlist/$id")
            .header("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/120.0.0.0 Mobile Safari/537.36")
            .build()
        val html = transport.send(request, "Spotify public playlist").decodeToString()
        val data = embedData.find(html)?.groupValues?.get(1)
            ?: throw SpotifyFailure("Spotify playlist embed does not contain track information.")
        val entity = JSONObject(data).optJSONObject("props")?.optJSONObject("pageProps")
            ?.optJSONObject("state")?.optJSONObject("data")?.optJSONObject("entity")
            ?: throw SpotifyFailure("Spotify playlist embed does not contain track information.")
        val items = entity.optJSONArray("trackList")
            ?: throw SpotifyFailure("Spotify playlist embed does not contain a track list.")
        val artwork = entity.optJSONObject("coverArt")?.optJSONArray("sources")?.let { sources ->
            (0 until sources.length()).mapNotNull { sources.optJSONObject(it) }
                .sortedByDescending { it.optInt("width") }
                .firstNotNullOfOrNull { artworkFromText(it.optString("url")) }
        }
        val tracks = (0 until items.length()).mapNotNull { index ->
            val row = items.optJSONObject(index) ?: return@mapNotNull null
            val uri = row.optString("uri").takeIf(::isTrack) ?: return@mapNotNull null
            val title = row.optString("title").takeIf(String::isNotBlank) ?: return@mapNotNull null
            SpotifyFavoriteTrack(uri, title, row.optString("subtitle").split(", ").filter(String::isNotBlank),
                row.optInt("duration").takeIf { it > 0 }?.div(1000), null)
        }
        val total = maxOf(items.length(), expectedCount ?: 0)
        return SpotifyPlaylistContents(tracks.map { it.uri }, artwork, total, tracks.associateBy { it.uri },
            complete = expectedCount != null && items.length() >= expectedCount,
            title = entity.optString("name").ifBlank { entity.optString("title") }.takeIf(String::isNotBlank))
    }

    private suspend fun loadPlaylistPages(url: HttpUrl, length: Int, consume: (Proto, Proto) -> Unit) {
        var from = 0
        while (true) {
            val page = request(url.newBuilder().addQueryParameter("from", from.toString())
                .addQueryParameter("length", length.toString())
                .addQueryParameter("decorate", "revision,attributes,length,owner,capabilities,status_code")
                .build(), "Spotify playlists", null, PROTOBUF)
            val contents = page.message(5) ?: if (page.number(2) == 0) return
                else throw SpotifyFailure("Spotify playlist contents are missing.")
            consume(page, contents)
            val count = contents.messages(3).size
            if (count == 0) return
            val next = (contents.number(1) ?: from) + count
            if (next <= from) throw SpotifyFailure("Spotify playlist pagination did not advance.")
            from = next
            if (contents.number(2) != 1 && from >= (page.number(2) ?: from)) return
        }
    }

    suspend fun entries(uris: List<String>): List<SpotifyLibraryItem> =
        uris.chunked(40).flatMap { batch ->
            val entities = readMetadata(batch)
            batch.mapNotNull { uri ->
                val entity = entities[uri] ?: return@mapNotNull null
                val title = entity.text(2)?.takeIf(String::isNotBlank) ?: return@mapNotNull null
                val album = uri.startsWith("spotify:album:")
                val subtitle = if (album) entity.messages(3).mapNotNull { it.text(2) }.joinToString(", ") else null
                val images = if (album) entity.message(17)?.messages(1).orEmpty() + entity.messages(9)
                    else entity.messages(17).flatMap { it.messages(1) } + entity.messages(11)
                SpotifyLibraryItem(uri, title, subtitle, metadataArtwork(images))
            }
        }

    suspend fun metadata(uris: List<String>): List<SpotifyFavoriteTrack> =
        readMetadata(uris).mapNotNull { (uri, track) ->
            val title = track.text(2)?.takeIf(String::isNotBlank) ?: return@mapNotNull null
            val album = track.message(3)
            val images = album?.message(17)?.messages(1).orEmpty() + album?.messages(9).orEmpty()
            SpotifyFavoriteTrack(
                uri, title, track.messages(4).mapNotNull { it.text(2) },
                track.number(7)?.let(::unZigZag)?.takeIf { it > 0 }?.div(1000), album?.text(2),
                metadataArtwork(images),
            )
        }

    private var catalogue: String? = null

    private suspend fun readMetadata(uris: List<String>): Map<String, Proto> {
        if (uris.isEmpty()) return emptyMap()
        val first = requestMetadata(uris, null)
        val missing = uris.filterNot(first::containsKey)
        if (missing.isEmpty()) return first
        val name = catalogue ?: loadCatalogue()?.also { catalogue = it } ?: return first
        return first + requestMetadata(missing, name)
    }

    private suspend fun loadCatalogue(): String? {
        val url = base.newBuilder().addPathSegments("nebula/v1/configuration/attributes").build()
        val headers = session.headers(url.host)
        val request = Request.Builder().url(url).header("Authorization", "Bearer ${headers.user}")
            .header("client-token", headers.client).header("Accept", PROTOBUF)
            .header("Spotify-App-Version", SpotifyAndroid.VERSION).header("X-Client-Id", SpotifyAndroid.CLIENT_ID)
            .header("App-Platform", "Android").build()
        return Proto(transport.send(request, "Spotify catalogue")).messages(1)
            .firstOrNull { it.text(1) == "catalogue" }?.message(2)?.text(4)
    }

    private suspend fun requestMetadata(uris: List<String>, catalogue: String?): Map<String, Proto> {
        val response = request("extended-metadata/v0/extended-metadata", "Spotify metadata", proto {
            catalogue?.let { writeByteArray(1, proto { writeString(2, it) }) }
            uris.forEach { uri ->
                val kind = when (uri.split(':').getOrNull(1)) { "artist" -> 8; "album" -> 9; else -> 10 }
                writeByteArray(2, proto {
                    writeString(1, uri)
                    writeByteArray(2, proto { writeEnum(1, kind) })
                })
            }
        })
        return buildMap {
            for (provider in response.messages(2)) {
                for (extension in provider.messages(3)) {
                    val uri = extension.text(2)?.takeIf { it in uris } ?: continue
                    val value = extension.message(3)?.message(2) ?: continue
                    put(uri, value)
                }
            }
        }
    }

    private fun metadataArtwork(images: List<Proto>): String? =
        images.sortedByDescending { it.number(3)?.let(::unZigZag) ?: 0 }
            .firstNotNullOfOrNull { it.bytes(1)?.takeIf { id -> id.size == 20 }?.let(::artworkFromBytes) }

    private fun playlistArtwork(attrs: Proto?): String? {
        attrs ?: return null
        attrs.messages(13).firstNotNullOfOrNull { artworkFromText(it.text(2)) }?.let { return it }
        val raw = attrs.bytes(3) ?: return null
        return if (raw.size == 20) artworkFromBytes(raw) else artworkFromText(raw.decodeToString())
    }

    private fun artworkFromBytes(bytes: ByteArray): String =
        "https://i.scdn.co/image/" + bytes.joinToString("") { "%02x".format(it.toInt() and 255) }

    private fun artworkFromText(text: String?): String? {
        val encoded = text?.takeIf { it.startsWith("spotify:image:") }?.substringAfterLast(':')
        if (encoded?.matches(Regex("[A-Fa-f0-9]{40}")) == true) return "https://i.scdn.co/image/$encoded"
        val url = text?.let { runCatching { it.toHttpUrl() }.getOrNull() } ?: return null
        return url.toString().takeIf {
            url.isHttps && url.port == 443 && url.username.isEmpty() && url.password.isEmpty() &&
                (url.host in spotifyArtworkHosts || url.host.endsWith(".spotifycdn.com"))
        }
    }

    private fun unZigZag(number: Int) = (number ushr 1) xor -(number and 1)

    suspend fun search(query: String): List<SpotifyFavoriteTrack> = metadata(searchUris(query, "track"))

    suspend fun searchEntries(query: String, kind: String): List<SpotifyLibraryItem> =
        entries(searchUris(query, kind))

    private suspend fun searchUris(query: String, kind: String): List<String> {
        val url = base.newBuilder().addPathSegments("searchview/v3/search")
            .addQueryParameter("query", query)
            .addQueryParameter("locale", Locale.getDefault().toLanguageTag())
            .addQueryParameter("entity_types", kind)
            .addQueryParameter("limit", "20")
            .addQueryParameter("page_token", "")
            .addQueryParameter("album_states", "live,prerelease")
            .addQueryParameter("request_id", UUID.randomUUID().toString())
            .addQueryParameter("timestamp", System.currentTimeMillis().toString())
            .build()
        return request(url, "Spotify search", null, "application/protobuf").messages(1).mapNotNull { entity ->
            entity.text(1)?.takeIf { libraryUri.matches(it) && it.startsWith("spotify:$kind:") &&
                (kind != "track" || entity.message(5)?.number(14) !in 3..4) }
        }.distinct()
    }

    private suspend fun request(
        path: String,
        operation: String,
        body: ByteArray,
        contentType: String = "application/x-protobuf",
    ) = request(base.newBuilder().addPathSegments(path).build(), operation, body, contentType)

    private suspend fun request(url: HttpUrl, operation: String, body: ByteArray?, contentType: String): Proto {
        suspend fun send(headers: SpotifySession.Headers): Proto {
            val request = Request.Builder().url(url)
                .header("Authorization", "Bearer ${headers.user}")
                .header("client-token", headers.client)
                .header("Accept", contentType)
            if (body != null) request.post(body.toRequestBody(contentType.toMediaType()))
            else if (url.encodedPath.startsWith("/playlist/")) request.header("x-accept-list-items", "audio-track")
            return Proto(transport.send(request.build(), operation))
        }
        val headers = session.headers(url.host)
        return try {
            send(headers)
        } catch (error: SpotifyFailure) {
            if (error.status != 401) throw error
            send(session.headers(url.host, rejected = headers))
        }
    }

    private companion object {
        val base = "https://spclient.wg.spotify.com/".toHttpUrl()
        val trackUri = Regex("spotify:track:[0-9A-Za-z]{22}")
        val libraryUri = Regex("spotify:(track|album|artist):[0-9A-Za-z]{22}")
        val albumUri = Regex("spotify:album:[0-9A-Za-z]{22}")
        val playlistUri = Regex("spotify:playlist:[0-9A-Za-z]{22}")
        val spotifyArtworkHosts = setOf("i.scdn.co", "mosaic.scdn.co", "seeded-session-images.scdn.co")
        val embedData = Regex("""<script id="__NEXT_DATA__" type="application/json">(.*?)</script>""", RegexOption.DOT_MATCHES_ALL)
        const val PROTOBUF = "application/x-protobuf"
        fun isTrack(uri: String) = trackUri.matches(uri)
        fun isAlbum(uri: String) = albumUri.matches(uri)
        const val COLLECTION = "application/vnd.collection-v2.spotify.proto"
    }
}

