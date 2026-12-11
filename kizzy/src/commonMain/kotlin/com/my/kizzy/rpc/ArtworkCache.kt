package com.my.kizzy.rpc

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

internal object ArtworkCache {
    private val cache = MutableStateFlow<Map<String, String>>(emptyMap())

    suspend fun getOrFetch(key: String, fetch: suspend () -> String?): String? {
        return cache.value[key] ?: fetch()?.also { value ->
            cache.update { it + (key to value) }
        }
    }
}
