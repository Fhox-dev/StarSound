package com.metrolist.innertube

import com.metrolist.innertube.models.YouTubeLocale
import java.util.Locale

internal actual fun defaultYouTubeLocale(): YouTubeLocale {
    val locale = Locale.getDefault()
    return YouTubeLocale(
        gl = locale.country,
        hl = locale.toLanguageTag(),
    )
}
