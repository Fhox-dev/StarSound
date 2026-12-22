package com.metrolist.innertube

import kotlin.JsFun
import kotlin.js.ExperimentalWasmJsInterop

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(value, compatibility) => value.normalize(compatibility ? 'NFKD' : 'NFD')")
private external fun normalizeWithBrowserUnicode(value: String, compatibility: Boolean): String

internal actual fun normalizeCatalogUnicode(value: String, compatibility: Boolean): String =
    normalizeWithBrowserUnicode(value, compatibility)
