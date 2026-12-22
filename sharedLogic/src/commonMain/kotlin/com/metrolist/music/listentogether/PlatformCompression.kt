package com.metrolist.music.listentogether

internal expect fun gzipPayload(bytes: ByteArray): ByteArray

internal expect fun gunzipPayload(bytes: ByteArray): ByteArray
