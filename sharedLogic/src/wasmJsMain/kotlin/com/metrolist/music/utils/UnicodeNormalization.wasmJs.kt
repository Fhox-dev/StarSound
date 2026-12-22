package com.metrolist.music.utils

import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.js

@OptIn(ExperimentalWasmJsInterop::class)
internal actual fun decomposeUnicode(value: String, compatibility: Boolean): String =
    js("value.normalize(compatibility ? 'NFKD' : 'NFD')")
