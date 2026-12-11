package com.metrolist.music.data.remote

import com.metrolist.innertube.OfflineAwareOkHttp
import io.ktor.client.engine.HttpClientEngineFactory
import java.net.URI
import java.text.Normalizer
import java.util.Locale
import org.jsoup.Jsoup

internal actual val genreArtworkHttpClientEngine: HttpClientEngineFactory<*> = OfflineAwareOkHttp
internal actual val genreArtworkConnectTimeoutMillis: Long? = 5_000

internal actual fun normalizeGenreArtworkUnicode(value: String): String =
    Normalizer.normalize(value, Normalizer.Form.NFKD)

internal actual fun genreArtworkAppleServerData(html: String): String? =
    Jsoup.parse(html).selectFirst("script#serialized-server-data")?.data()

internal actual fun genreArtworkImageIdentity(url: String): String? {
    val uri = runCatching { URI(url.replace("{w}", "1000").replace("{h}", "1000").replace("{f}", "jpg")) }
        .getOrNull() ?: return null
    if (uri.scheme != "https" || uri.userInfo != null || (uri.port != -1 && uri.port != 443)) return null
    val host = uri.host.orEmpty().lowercase(Locale.ROOT)
    if (host.endsWith(".mzstatic.com") && uri.path.startsWith("/image/thumb/")) {
        val asset = uri.path.removePrefix("/image/thumb/").substringBeforeLast('/')
        if (Regex("(?:^|/)(?:Music|AMCArtistImages|ArtistImages)[0-9]*(?:/|$)").containsMatchIn(asset) ||
            uri.path.contains("SC.FP")) return null
        return "apple:$asset"
    }
    if ((host == "dzcdn.net" || host.endsWith(".dzcdn.net")) && uri.path.startsWith("/images/playlist/")) {
        val hash = uri.path.removePrefix("/images/playlist/").substringBefore('/')
        return hash.takeIf { it.matches(Regex("[a-f0-9]{32}")) }?.let { "deezer:$it" }
    }
    return null
}

internal actual fun genreArtworkIsPlaylistPage(url: String): Boolean {
    val uri = runCatching { URI(url) }.getOrNull() ?: return false
    return uri.scheme == "https" && uri.userInfo == null && (uri.port == -1 || uri.port == 443) &&
        ((uri.host == "music.apple.com" &&
            uri.path.matches(Regex("/[a-z]{2}/playlist/[^/]+/pl\\.[a-zA-Z0-9]+"))) ||
            (uri.host == "api.deezer.com" && uri.path.matches(Regex("/playlist/[0-9]+"))))
}
