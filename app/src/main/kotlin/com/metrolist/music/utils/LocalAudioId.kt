package com.metrolist.music.utils

import android.content.ContentResolver
import android.net.Uri
import android.util.Base64
import androidx.core.net.toUri

private const val LocalAudioPrefix = "local:"
private const val LocalAudioEncoding = Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING

internal fun Uri.toLocalAudioId(): String =
    LocalAudioPrefix + Base64.encodeToString(toString().encodeToByteArray(), LocalAudioEncoding)

internal fun String.localAudioUri(): Uri? {
    if (!startsWith(LocalAudioPrefix)) return null
    return try {
        Base64.decode(removePrefix(LocalAudioPrefix), LocalAudioEncoding).decodeToString().toUri()
            .takeIf { it.scheme == ContentResolver.SCHEME_CONTENT }
    } catch (_: IllegalArgumentException) {
        null
    }
}
