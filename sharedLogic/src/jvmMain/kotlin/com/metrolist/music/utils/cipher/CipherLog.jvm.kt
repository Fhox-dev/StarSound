package com.metrolist.music.utils.cipher

import java.util.logging.Level
import java.util.logging.Logger

internal actual fun writeCipherLog(level: CipherLogLevel, tag: String, message: String) {
    val logger = Logger.getLogger(tag)
    val javaLevel = when (level) {
        CipherLogLevel.VERBOSE -> Level.FINEST
        CipherLogLevel.DEBUG -> Level.FINE
        CipherLogLevel.WARNING -> Level.WARNING
        CipherLogLevel.ERROR -> Level.SEVERE
    }
    logger.log(javaLevel, message)
}
