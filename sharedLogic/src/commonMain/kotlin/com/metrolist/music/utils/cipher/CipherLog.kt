package com.metrolist.music.utils.cipher

internal enum class CipherLogLevel { VERBOSE, DEBUG, WARNING, ERROR }

internal expect fun writeCipherLog(level: CipherLogLevel, tag: String, message: String)

internal fun cipherLogVerbose(tag: String, message: String) = writeCipherLog(CipherLogLevel.VERBOSE, tag, message)
internal fun cipherLogDebug(tag: String, message: String) = writeCipherLog(CipherLogLevel.DEBUG, tag, message)
internal fun cipherLogWarning(tag: String, message: String) = writeCipherLog(CipherLogLevel.WARNING, tag, message)
internal fun cipherLogError(tag: String, message: String) = writeCipherLog(CipherLogLevel.ERROR, tag, message)
