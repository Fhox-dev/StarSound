package com.metrolist.music.data.remote

import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.darwin.Darwin
import io.ktor.http.Url
import io.ktor.http.decodeURLPart
import com.fleeksoft.ksoup.Ksoup
import platform.Foundation.*

internal actual val genreArtworkHttpClientEngine: HttpClientEngineFactory<*> = Darwin
internal actual val genreArtworkConnectTimeoutMillis: Long? = null

@OptIn(kotlinx.cinterop.BetaInteropApi::class)
internal actual fun normalizeGenreArtworkUnicode(value: String): String =
    NSString.create(value).decomposedStringWithCompatibilityMapping

internal actual fun genreArtworkAppleServerData(html: String): String? =
    Ksoup.parse(html).select("script#serialized-server-data").firstOrNull()?.data()

private fun parseHttpsUrl(value: String): Url? {
    if (!value.startsWith("https://")) return null
    val parsed = runCatching { Url(value) }.getOrNull() ?: return null
    if (parsed.protocol.name != "https" || parsed.port != 443) return null
    val authority = value.removePrefix("https://")
        .substringBefore('/')
        .substringBefore('?')
        .substringBefore('#')
    if ('@' in authority) return null
    return parsed
}

private fun rawHost(value: String): String? {
    val authority = value.removePrefix("https://")
        .substringBefore('/')
        .substringBefore('?')
        .substringBefore('#')
    if ('@' in authority || authority.count { it == ':' } > 1) return null
    return if (':' in authority) authority.substringBeforeLast(':') else authority
}

private fun decodedPath(url: Url): String? =
    runCatching { url.encodedPath.decodeURLPart() }.getOrNull()

internal actual fun genreArtworkImageIdentity(url: String): String? {
    val normalized = url.replace("{w}", "1000").replace("{h}", "1000").replace("{f}", "jpg")
    val parsed = parseHttpsUrl(normalized) ?: return null
    val host = rawHost(normalized)?.lowercase() ?: return null
    val path = decodedPath(parsed) ?: return null
    if (host.endsWith(".mzstatic.com") && path.startsWith("/image/thumb/")) {
        val asset = path.removePrefix("/image/thumb/").substringBeforeLast('/')
        if (Regex("(?:^|/)(?:Music|AMCArtistImages|ArtistImages)[0-9]*(?:/|$)").containsMatchIn(asset) ||
            path.contains("SC.FP")) return null
        return "apple:$asset"
    }
    if ((host == "dzcdn.net" || host.endsWith(".dzcdn.net")) && path.startsWith("/images/playlist/")) {
        val hash = path.removePrefix("/images/playlist/").substringBefore('/')
        return hash.takeIf { it.matches(Regex("[a-f0-9]{32}")) }?.let { "deezer:$it" }
    }
    return null
}

internal actual fun genreArtworkIsPlaylistPage(url: String): Boolean {
    val parsed = parseHttpsUrl(url) ?: return false
    val host = rawHost(url) ?: return false
    val path = decodedPath(parsed) ?: return false
    return (host == "music.apple.com" &&
        path.matches(Regex("/[a-z]{2}/playlist/[^/]+/pl\\.[a-zA-Z0-9]+"))) ||
        (host == "api.deezer.com" && path.matches(Regex("/playlist/[0-9]+")))
}
