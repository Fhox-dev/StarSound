package com.metrolist.lastfm

import io.ktor.client.engine.HttpClientEngineFactory
import okio.ByteString.Companion.toByteString

internal expect val lastFmHttpClientEngine: HttpClientEngineFactory<*>

internal fun Map<String, String>.lastFmApiSignature(secret: String): String {
    val toHash = entries.sortedBy { it.key }.joinToString("") { it.key + it.value } + secret
    return toHash.encodeToByteArray().toByteString().md5().hex()
}
