package com.metrolist.music.playback

import com.metrolist.music.constants.AudioQuality

/** Platform-independent choices for adapting an InnerTubeX stream to the player. */
object MeloPlaybackPolicy {
    val refusedCodes = setOf(401, 403, 404, 410)
    const val maxAttempts = 3

    fun prefersAccount(signedIn: Boolean, quality: AudioQuality, needsAccount: () -> Boolean): Boolean =
        signedIn && (quality == AudioQuality.HIGHEST || needsAccount())

    fun bitrateCeilingKbps(quality: AudioQuality): Int =
        if (quality == AudioQuality.LOW) 64 else Int.MAX_VALUE

    fun requestPremium(quality: AudioQuality, metered: Boolean): Boolean =
        quality == AudioQuality.HIGHEST || (quality == AudioQuality.AUTO && !metered)

    fun audioMimeType(primary: String, fromUrl: String?): String? {
        val mimeType = primary.substringBefore(';').ifBlank { fromUrl.orEmpty() }
        return mimeType.takeIf { it.startsWith("audio/", ignoreCase = true) }
    }

    fun chunkSizeBytes(client: String?): Long {
        val normalized = client?.uppercase()
        return if (normalized == "ANDROID_VR" || normalized?.startsWith("TVHTML5_SIMPLY") == true) {
            512L * 1024
        } else {
            1024L * 1024
        }
    }

    fun streamExpirySeconds(expireEpochSeconds: Long, nowEpochMillis: Long): Int =
        (expireEpochSeconds - nowEpochMillis / 1000 - 300)
            .coerceIn(0, Int.MAX_VALUE.toLong())
            .toInt()

    fun requestHeaders(headers: Map<String, String>, userAgent: String?, fallbackAgent: String): Map<String, String> =
        headers.filterKeys { !it.equals("User-Agent", ignoreCase = true) } +
            ("User-Agent" to (userAgent ?: fallbackAgent))
}
