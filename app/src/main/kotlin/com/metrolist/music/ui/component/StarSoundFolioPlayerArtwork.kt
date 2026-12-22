package com.metrolist.music.ui.component

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.core.net.toUri
import coil3.Image
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.metrolist.innertube.OfflineNetwork
import com.metrolist.music.shared.logic.PerformanceState
import com.metrolist.music.utils.OfflineArtwork

internal const val IridePlayerArtworkSize = 1200
internal const val IridePlayerPreviewArtworkSize = 480
internal const val IridePlayerRowArtworkSize = 160
private const val MinimumCoverSide = 480
private val youtubeSize = Regex("""w\d+-h\d+""")
private val googleSize = Regex("""=s\d+(?=[-?]|$)""")
private val appleSize = Regex("""/\d+x\d+[a-z]*\.(?:jpg|jpeg|png|webp)$""")
private val deezerSize = Regex("""/\d+x\d+-""")
private val archiveSize = Regex("""/front-\d+$""")

internal val PerformanceState.playerArtworkSize: Int
    get() = if (smallerPlayerCover) IridePlayerPreviewArtworkSize else IridePlayerArtworkSize

@Composable
internal fun starSoundFolioPlayerArtworkRequest(context: Context, thumbnailUrl: String?): ImageRequest =
    starSoundFolioPlayerArtworkRequest(context, thumbnailUrl, LocalPerformance.current.playerArtworkSize)

// Keep the resize parameters and the request identity identical for playback warmup and display.
internal fun starSoundFolioPlayerArtworkRequest(
    context: Context,
    thumbnailUrl: String?,
    size: Int,
): ImageRequest {
    val url = thumbnailUrl?.let { artworkAt(it, size) }
    val saved = thumbnailUrl?.takeIf {
        size == IridePlayerRowArtworkSize || OfflineNetwork.enabled.value
    }?.let { OfflineArtwork.savedFile(context, it) }
    return ImageRequest.Builder(context)
        // The global String mapper normally prefers the downloaded 512px image.
        .data(saved ?: url?.toUri())
        .size(size, size)
        .memoryCacheKey("iride_player_art:$size:${saved?.path ?: url}")
        .crossfade(false)
        .build()
}

internal fun isDetailedPlayerArtwork(image: Image): Boolean =
    minOf(image.width, image.height) >= MinimumCoverSide

private fun artworkAt(url: String, size: Int): String = when {
    ".mzstatic.com/" in url -> url.replace(appleSize, "/${size}x${size}bb.jpg")
    ".dzcdn.net/" in url -> url.replace(deezerSize, "/${size}x${size}-")
    "coverartarchive.org/" in url && !url.endsWith("-500") ->
        url.replace(archiveSize, "/front-${when {
            size <= 250 -> 250
            size <= IridePlayerPreviewArtworkSize -> 500
            else -> 1200
        }}")
    "googleusercontent.com/" in url || "ggpht.com/" in url ->
        url.replace(youtubeSize, "w$size-h$size").replace(googleSize, "=s$size")
    else -> url
}
