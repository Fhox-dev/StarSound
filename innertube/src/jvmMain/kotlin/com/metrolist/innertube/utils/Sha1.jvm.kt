package com.metrolist.innertube.utils

import java.security.MessageDigest

actual fun sha1(str: String): String = MessageDigest.getInstance("SHA-1")
    .digest(str.toByteArray(Charsets.UTF_8))
    .toLowerHex()

private fun ByteArray.toLowerHex(): String = buildString(size * 2) {
    val hex = "0123456789abcdef"
    for (byte in this@toLowerHex) {
        val value = byte.toInt() and 0xff
        append(hex[value ushr 4])
        append(hex[value and 0x0f])
    }
}
