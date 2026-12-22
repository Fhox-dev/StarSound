package com.metrolist.innertube

import com.metrolist.innertube.models.YouTubeLocale
import kotlin.JsFun
import kotlin.js.ExperimentalWasmJsInterop

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => typeof navigator !== 'undefined' ? navigator.language : 'it-IT'")
private external fun browserLanguage(): String

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(tag) => { const parts = tag.split('-'); return parts.length > 1 ? parts[parts.length - 1].toUpperCase() : ''; }")
private external fun browserRegion(tag: String): String

internal actual fun defaultYouTubeLocale(): YouTubeLocale {
    val languageTag = browserLanguage().replace('_', '-').ifBlank { "it-IT" }
    return YouTubeLocale(
        gl = browserRegion(languageTag).ifBlank { "IT" },
        hl = languageTag,
    )
}
