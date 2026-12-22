@file:OptIn(kotlin.js.ExperimentalWasmJsInterop::class)

package com.metrolist.music.listentogether

import kotlin.js.JsAny
import kotlin.js.js

internal actual fun gzipPayload(bytes: ByteArray): ByteArray =
    pakoGzip(bytes.toJsUint8Array()).toKotlinByteArray()

internal actual fun gunzipPayload(bytes: ByteArray): ByteArray =
    pakoUngzip(bytes.toJsUint8Array()).toKotlinByteArray()

private fun ByteArray.toJsUint8Array(): JsAny {
    val result = newUint8Array(size)
    forEachIndexed { index, value -> setUint8ArrayElement(result, index, value.toInt() and 0xFF) }
    return result
}

private fun JsAny.toKotlinByteArray(): ByteArray {
    val size = uint8ArrayLength(this)
    return ByteArray(size) { index -> uint8ArrayElement(this, index).toByte() }
}

private fun newUint8Array(length: Int): JsAny = js("new Uint8Array(length)")

private fun setUint8ArrayElement(array: JsAny, index: Int, value: Int): Unit =
    js("array[index] = value")

private fun uint8ArrayLength(array: JsAny): Int = js("array.length")

private fun uint8ArrayElement(array: JsAny, index: Int): Int = js("array[index]")
