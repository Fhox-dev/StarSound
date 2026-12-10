package com.metrolist.shazamkit

internal fun shazamBackoffDelay(attempt: Int): Long = 2_000L * (1 shl attempt)

internal fun shazamCacheKey(signature: String): String = signature.hashCode().toString()
