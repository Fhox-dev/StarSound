package com.metrolist.music.utils.cipher

import timber.log.Timber

internal actual fun writeCipherLog(level: CipherLogLevel, tag: String, message: String) {
    val logger = Timber.tag(tag)
    when (level) {
        CipherLogLevel.VERBOSE -> logger.v(message)
        CipherLogLevel.DEBUG -> logger.d(message)
        CipherLogLevel.WARNING -> logger.w(message)
        CipherLogLevel.ERROR -> logger.e(message)
    }
}
