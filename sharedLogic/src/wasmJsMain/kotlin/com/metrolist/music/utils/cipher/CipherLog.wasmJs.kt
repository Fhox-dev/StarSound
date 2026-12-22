package com.metrolist.music.utils.cipher

internal actual fun writeCipherLog(level: CipherLogLevel, tag: String, message: String) {
    val prefix = when (level) {
        CipherLogLevel.VERBOSE -> "V"
        CipherLogLevel.DEBUG -> "D"
        CipherLogLevel.WARNING -> "W"
        CipherLogLevel.ERROR -> "E"
    }
    println("$prefix/$tag: $message")
}
