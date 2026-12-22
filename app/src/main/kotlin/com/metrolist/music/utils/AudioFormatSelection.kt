/*
 * ArchiveTune (2026)
 * © Rukamori — github.com/rukamori
 * GPL-3.0 License | Contributors: see git history for contributors
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */
/*
 * Adapted from ArchiveTune, GPL-3.0, by the Iride contributors (2026).
 * Source: https://github.com/rukamori/ArchiveTune/blob/cdf8d6c18ced70360668c88b45c303c550b11262/app/src/main/kotlin/moe/rukamori/archivetune/utils/YTPlayerUtils.kt
 * selectAudioFormatCandidates, extractCodec and codecRank; original contributors in upstream Git history.
 */
package com.metrolist.music.utils

import com.metrolist.innertube.models.response.PlayerResponse
import com.metrolist.music.constants.AudioQuality
import com.metrolist.music.playback.AudioFormatSelectionPolicy
import timber.log.Timber

/** Android logging adapter for the shared audio format ranking policy. */
internal object AudioFormatSelection {
    private const val logTag = "AudioFormatSelection"

    fun candidates(
        playerResponse: PlayerResponse,
        audioQuality: AudioQuality,
        networkMetered: Boolean,
    ): List<PlayerResponse.StreamingData.Format> {
        Timber.tag(logTag).i("Finding format with audioQuality: $audioQuality, network metered: $networkMetered")
        val candidates = AudioFormatSelectionPolicy.candidates(playerResponse, audioQuality, networkMetered)
        Timber.tag(logTag).v(
            "Available audio formats: ${candidates.take(12).map {
                val codec = AudioFormatSelectionPolicy.extractCodec(it.mimeType)
                val direct = if (it.url != null) "direct" else "cipher"
                "${it.mimeType} ($direct, codec=${codec ?: "unknown"}) @ ${it.bitrate}bps"
            }}",
        )
        return candidates
    }
}
