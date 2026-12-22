package com.metrolist.music.listentogether

import okio.Buffer
import okio.GzipSink
import okio.GzipSource

internal actual fun gzipPayload(bytes: ByteArray): ByteArray {
    val output = Buffer()
    val sink = GzipSink(output)
    try {
        val input = Buffer().write(bytes)
        sink.write(input, input.size)
    } finally {
        sink.close()
    }
    return output.readByteArray()
}

internal actual fun gunzipPayload(bytes: ByteArray): ByteArray {
    val output = Buffer()
    val source = GzipSource(Buffer().write(bytes))
    try {
        while (source.read(output, GZIP_BUFFER_SIZE) != -1L) Unit
    } finally {
        source.close()
    }
    return output.readByteArray()
}

private const val GZIP_BUFFER_SIZE = 8_192L
