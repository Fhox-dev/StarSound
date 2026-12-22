package com.metrolist.music.utils.cipher

internal actual fun writeCipherLog(level: CipherLogLevel, tag: String, message: String) {
    println("[$tag][$level] $message")
}
