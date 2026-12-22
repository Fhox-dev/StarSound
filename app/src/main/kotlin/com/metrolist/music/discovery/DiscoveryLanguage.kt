package com.metrolist.music.discovery

import java.text.Collator
import java.util.Locale

/** A compact catalog of music scenes, displayed in the app's selected language. */
data class DiscoveryLanguage(val code: String, val country: String) {
    val lyricsCode: String get() = Locale.forLanguageTag(code).isO3Language
    fun countryName(displayLocale: Locale): String = Locale.Builder().setRegion(country).build().getDisplayCountry(displayLocale)
    fun languageName(displayLocale: Locale): String = Locale.forLanguageTag(code).getDisplayLanguage(displayLocale)
        .replaceFirstChar { it.titlecase(displayLocale) }

    companion object {
        val all = DiscoveryLanguageCatalog.all.map { DiscoveryLanguage(it.code, it.country) }

        fun defaultFor(locale: Locale): DiscoveryLanguage =
            all.first { it.code == DiscoveryLanguageCatalog.defaultCode(locale.language) }

        fun sections(selected: DiscoveryLanguage, locale: Locale): List<List<DiscoveryLanguage>> {
            val collator = Collator.getInstance(locale)
            val localizedNames = all.associate { it.code to it.languageName(locale) }
            return DiscoveryLanguageCatalog.sections(selected.code, localizedNames, collator::compare)
                .map { codes -> codes.map { code -> all.first { it.code == code } } }
        }
    }
}
