package com.metrolist.music.playback.melo

import android.net.Uri
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.HttpDataSource
import com.metrolist.innertube.models.response.PlayerResponse
import com.metrolist.music.constants.AudioQuality
import com.metrolist.music.utils.YTPlayerUtils
import kotlinx.coroutines.CancellationException
import timber.log.Timber
import java.util.Locale

/** Bridges Melo's InnerTubeX result to Iride's Media3 stream and format metadata. */
@androidx.annotation.OptIn(UnstableApi::class)
internal object MeloPlayback {
    val refusedCodes = setOf(401, 403, 404, 410)
    const val maxAttempts = 3

    fun prefersAccount(videoId: String, quality: AudioQuality): Boolean =
        InnerTubeXResolver.signedIn &&
            (quality == AudioQuality.HIGHEST || InnerTubeXResolver.needsAccount(videoId))

    suspend fun resolve(
        videoId: String,
        quality: AudioQuality,
        metered: Boolean,
        asAccount: Boolean,
    ): YTPlayerUtils.PlaybackData? {
        if (!InnerTubeXResolver.canExtract() || (asAccount && !InnerTubeXResolver.signedIn)) return null
        val ceiling = if (quality == AudioQuality.LOW) 64 else Int.MAX_VALUE
        val premium = quality == AudioQuality.HIGHEST || (quality == AudioQuality.AUTO && !metered)
        val result = try {
            InnerTubeXResolver.extract(videoId, ceiling, asAccount, InnerTubeXResolver.needsAccount(videoId), premium)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Timber.d(error, "InnerTubeX stream resolution failed")
            return null
        } ?: return null
        val uri = Uri.parse(result.url)
        val itag = uri.getQueryParameter("itag")?.toIntOrNull() ?: return null
        val expire = uri.getQueryParameter("expire")?.toLongOrNull() ?: return null
        val mimeType = result.mimeType.substringBefore(';').ifBlank {
            uri.getQueryParameter("mime").orEmpty()
        }
        // Keep the imported resolver on audio-only formats. The established InnerTube
        // resolver remains the fallback when the external catalog returns anything else.
        if (!mimeType.startsWith("audio/", ignoreCase = true)) return null
        val codecs = result.codecs?.let { "; codecs=\"$it\"" }.orEmpty()
        val client = uri.getQueryParameter("c")?.uppercase(Locale.ROOT)
        val chunkSize = if (client == "ANDROID_VR" || client?.startsWith("TVHTML5_SIMPLY") == true) {
            512L * 1024
        } else {
            1024L * 1024
        }
        return YTPlayerUtils.PlaybackData(
            audioConfig = PlayerResponse.PlayerConfig.AudioConfig(result.loudnessDb, null),
            videoDetails = null,
            playbackTracking = null,
            format = PlayerResponse.StreamingData.Format(
                itag = itag,
                url = result.url,
                mimeType = mimeType + codecs,
                bitrate = result.kbps * 1000,
                width = null,
                height = null,
                contentLength = result.contentLength,
                quality = "",
                fps = null,
                qualityLabel = null,
                averageBitrate = null,
                audioQuality = null,
                approxDurationMs = null,
                audioSampleRate = null,
                audioChannels = null,
                loudnessDb = result.loudnessDb,
                lastModified = null,
                signatureCipher = null,
                cipher = null,
                audioTrack = null,
            ),
            streamUrl = result.url,
            streamExpiresInSeconds = (expire - System.currentTimeMillis() / 1000 - 300).coerceIn(0, Int.MAX_VALUE.toLong()).toInt(),
            requestHeaders = result.headers.filterKeys { !it.equals("User-Agent", ignoreCase = true) } +
                ("User-Agent" to (result.userAgent ?: browserAgent)),
            rangeBytes = chunkSize,
            meloProfile = result.profileId,
        )
    }

    fun refusalCode(error: Throwable): Int? =
        generateSequence(error) { it.cause }
            .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
            .firstOrNull()?.responseCode?.takeIf { it in refusedCodes }

    private const val browserAgent =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
}
