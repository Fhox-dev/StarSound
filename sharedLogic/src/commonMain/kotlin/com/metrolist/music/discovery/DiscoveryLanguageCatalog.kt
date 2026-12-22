package com.metrolist.music.discovery

/** Platform-neutral language and country identifiers for the music discovery catalogue. */
data class DiscoveryLanguageEntry(val code: String, val country: String)

object DiscoveryLanguageCatalog {
    val all = listOf(
        DiscoveryLanguageEntry("ar", "SA"), DiscoveryLanguageEntry("zh", "CN"),
        DiscoveryLanguageEntry("cs", "CZ"), DiscoveryLanguageEntry("da", "DK"),
        DiscoveryLanguageEntry("nl", "NL"), DiscoveryLanguageEntry("en", "US"),
        DiscoveryLanguageEntry("fi", "FI"), DiscoveryLanguageEntry("fr", "FR"),
        DiscoveryLanguageEntry("de", "DE"), DiscoveryLanguageEntry("el", "GR"),
        DiscoveryLanguageEntry("hi", "IN"), DiscoveryLanguageEntry("id", "ID"),
        DiscoveryLanguageEntry("it", "IT"), DiscoveryLanguageEntry("ja", "JP"),
        DiscoveryLanguageEntry("ko", "KR"), DiscoveryLanguageEntry("no", "NO"),
        DiscoveryLanguageEntry("pl", "PL"), DiscoveryLanguageEntry("pt", "BR"),
        DiscoveryLanguageEntry("ro", "RO"), DiscoveryLanguageEntry("ru", "RU"),
        DiscoveryLanguageEntry("es", "ES"), DiscoveryLanguageEntry("sv", "SE"),
        DiscoveryLanguageEntry("tr", "TR"), DiscoveryLanguageEntry("uk", "UA"),
    )

    fun defaultCode(languageCode: String): String =
        all.firstOrNull { it.code == languageCode || (it.code == "no" && languageCode in setOf("nb", "nn")) }
            ?.code ?: "en"

    /** Keeps locale-specific display names and collation in the platform adapter. */
    fun sections(
        selectedCode: String,
        localizedNames: Map<String, String>,
        compareLocalizedNames: (String, String) -> Int,
    ): List<List<String>> {
        val selected = all.firstOrNull { it.code == selectedCode } ?: all.first { it.code == "en" }
        val popularCodes = listOf("en", "es", "fr", "de", "it", "pt")
            .filterNot { it == selected.code }
            .take(5)
        val remaining = all.filterNot { it == selected || it.code in popularCodes }
            .sortedWith { a, b ->
                compareLocalizedNames(
                    localizedNames[a.code].orEmpty(),
                    localizedNames[b.code].orEmpty(),
                )
            }
            .map(DiscoveryLanguageEntry::code)
        return listOf(listOf(selected.code) + popularCodes, remaining)
    }
}
