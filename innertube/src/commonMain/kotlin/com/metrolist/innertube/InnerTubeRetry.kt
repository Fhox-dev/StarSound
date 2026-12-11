package com.metrolist.innertube

import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive

internal suspend fun <T> retryInnerTubeRequest(
    maxAttempts: Int = 2,
    initialDelayMillis: Long = 500L,
    factor: Double = 2.0,
    shouldRetry: (Throwable) -> Boolean,
    onRetry: () -> Unit,
    block: suspend () -> T,
): T {
    var currentDelayMillis = initialDelayMillis
    var attempt = 0

    while (true) {
        try {
            return block()
        } catch (error: Throwable) {
            if (!shouldRetry(error)) throw error

            currentCoroutineContext().ensureActive()
            onRetry()
            attempt++
            if (attempt >= maxAttempts) throw error

            delay(currentDelayMillis)
            currentDelayMillis = (currentDelayMillis * factor).toLong()
        }
    }
}
