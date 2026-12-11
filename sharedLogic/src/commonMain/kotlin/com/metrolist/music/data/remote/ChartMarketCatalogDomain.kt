package com.metrolist.music.data.remote

import com.fleeksoft.ksoup.Ksoup
import io.ktor.http.Url
import kotlinx.serialization.Serializable

@Serializable
data class ChartMarketCatalog(val codes: List<String>, val checkedAt: Long)

/** Platform-neutral parser and cache validation for the source market index. */
object ChartMarketCatalogParser {
    const val INDEX_URL = "https://kworb.net/spotify/"

    private val dailyPath = Regex("^/spotify/country/(global|[a-z]{2})_daily\\.html$")
    private val trustedHosts = setOf("kworb.net", "www.kworb.net")

    fun valid(catalog: ChartMarketCatalog, isoCountryCodes: Set<String>): Boolean =
        catalog.checkedAt >= 0 && catalog.codes.size >= 3 &&
            "global" in catalog.codes && catalog.codes.distinct().size == catalog.codes.size &&
            catalog.codes.all { it == "global" || it in isoCountryCodes }

    fun parse(html: String, checkedAt: Long, isoCountryCodes: Set<String>): ChartMarketCatalog {
        val codes = Ksoup.parse(html, INDEX_URL).select("a[href]").mapNotNull { link ->
            val url = runCatching { Url(link.absUrl("href")) }.getOrNull() ?: return@mapNotNull null
            if (url.protocol.name != "https" || url.host !in trustedHosts) return@mapNotNull null
            dailyPath.matchEntire(url.encodedPath)?.groupValues?.get(1)
                ?.takeIf { it == "global" || it in isoCountryCodes }
        }.distinct()
        return ChartMarketCatalog(codes, checkedAt).also {
            require(valid(it, isoCountryCodes)) { "Invalid country chart index" }
        }
    }
}
