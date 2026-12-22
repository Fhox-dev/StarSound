package com.metrolist.music.db

import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.js

@OptIn(ExperimentalWasmJsInterop::class)
private fun comparePlatformLocale(first: String, second: String): Int =
    js("new Intl.Collator(undefined, { sensitivity: 'base' }).compare(first, second)")

internal actual fun platformLocalePrimaryComparator(): Comparator<String> =
    Comparator(::comparePlatformLocale)
