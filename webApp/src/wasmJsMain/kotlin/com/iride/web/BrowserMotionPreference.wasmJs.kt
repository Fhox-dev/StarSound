package com.iride.web

import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.js

@OptIn(ExperimentalWasmJsInterop::class)
private fun readBrowserReducedMotion(): Boolean =
    js("typeof window !== 'undefined' && !!window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches")

internal actual fun browserPrefersReducedMotion(): Boolean = readBrowserReducedMotion()
