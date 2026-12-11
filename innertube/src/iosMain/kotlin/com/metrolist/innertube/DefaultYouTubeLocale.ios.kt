package com.metrolist.innertube

import com.metrolist.innertube.models.YouTubeLocale
import platform.Foundation.NSLocale
import platform.Foundation.countryCode
import platform.Foundation.currentLocale
import platform.Foundation.localeIdentifier

internal actual fun defaultYouTubeLocale(): YouTubeLocale {
    val locale = NSLocale.currentLocale
    val languageTag = locale.localeIdentifier
        .substringBefore('@')
        .replace('_', '-')
        .ifBlank { "en-US" }

    return YouTubeLocale(
        gl = locale.countryCode.orEmpty(),
        hl = languageTag,
    )
}
