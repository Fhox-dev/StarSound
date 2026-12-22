@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)
@file:JsModule("pako")

package com.metrolist.music.listentogether

import kotlin.js.JsAny
import kotlin.js.JsModule
import kotlin.js.JsName

@JsName("gzip")
internal external fun pakoGzip(data: JsAny): JsAny

@JsName("ungzip")
internal external fun pakoUngzip(data: JsAny): JsAny
