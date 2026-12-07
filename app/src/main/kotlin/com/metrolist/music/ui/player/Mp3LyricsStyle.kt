package com.metrolist.music.ui.player

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.palette.graphics.Palette
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.ui.component.BetterAnimatedGradientBackground
import com.metrolist.music.ui.component.GradientArtwork
import com.metrolist.music.ui.component.IrideFolio
import com.metrolist.music.ui.component.drawGradientArtworkFrame
import com.metrolist.music.ui.component.invalidateFrostOnChanges
import com.metrolist.music.ui.component.rememberLightweightFolioMode
import com.metrolist.music.ui.utils.rememberReducedMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal enum class Mp3LyricsStyle { GRADIENT, TV }

internal val Mp3LyricsStyleKey = stringPreferencesKey("mp3LyricsStyle")

internal suspend fun loadPlayerArtworkBitmap(
    context: Context,
    artworkUrl: String?,
    fallbackUrl: String? = null,
): Bitmap? = withContext(Dispatchers.IO) {
    listOfNotNull(artworkUrl, fallbackUrl).distinct().firstNotNullOfOrNull { url ->
        if (url.isBlank()) return@firstNotNullOfOrNull null
        val request = ImageRequest.Builder(context).data(url).size(100, 100).allowHardware(false).build()
        (context.imageLoader.execute(request) as? SuccessResult)?.image?.toBitmap()
    }
}

internal data class PlayerGradientArtwork(
    val displayed: Bitmap?,
    val incoming: Bitmap?,
    val progress: () -> Float,
)

@Composable
internal fun rememberPlayerGradientArtwork(
    artworkUrl: String?,
    fallbackUrl: String? = null,
    transitionMillis: Int = 0,
): PlayerGradientArtwork {
    val context = LocalContext.current
    var artwork by remember { mutableStateOf(PlayerGradientArtwork(null, null) { 0f }) }
    LaunchedEffect(context, artworkUrl, fallbackUrl, transitionMillis) {
        val bitmap = loadPlayerArtworkBitmap(context, artworkUrl, fallbackUrl) ?: return@LaunchedEffect
        val previous = artwork
        val displayed = if (previous.progress() >= 0.5f) {
            previous.incoming ?: previous.displayed
        } else previous.displayed
        if (transitionMillis > 0 && displayed != null && bitmap !== displayed) {
            // A draw can still hold the previous pair for a frame. Its progress must stay with that pair.
            val progress = Animatable(0f)
            artwork = PlayerGradientArtwork(displayed, bitmap) { progress.value }
            progress.animateTo(1f, tween(transitionMillis))
        }
        artwork = PlayerGradientArtwork(bitmap, null) { 0f }
    }
    return artwork
}

@Composable
internal fun Mp3LyricsGradient(
    metadata: MediaMetadata?,
    visible: Boolean = true,
    artworkUrl: String? = metadata?.thumbnailUrl,
    backgroundPager: Mp3BackgroundPager? = null,
    renderScale: Float = 1f,
) {
    val reducedMotion = rememberReducedMotion()
    val lightweightMode by rememberLightweightFolioMode()
    val transitionMillis = if (reducedMotion || lightweightMode) 0 else 700
    val artwork = rememberPlayerGradientArtwork(
        artworkUrl,
        fallbackUrl = metadata?.thumbnailUrl,
        transitionMillis = transitionMillis,
    )
    if (visible) {
        Mp3LyricsBackground(
            artwork = artwork.displayed,
            lightweight = lightweightMode,
            incomingArtwork = artwork.incoming,
            crossfadeProgress = artwork.progress,
            pages = backgroundPager?.pages,
            transitionMillis = transitionMillis,
            renderScale = renderScale,
        )
    }
}

@Composable
internal fun Mp3LyricsBackground(
    artwork: Bitmap?,
    lightweight: Boolean,
    incomingArtwork: Bitmap? = null,
    crossfadeProgress: () -> Float = { 0f },
    fallbackColor: Color = Color(0xFF39465D),
    pages: Mp3BackgroundPages? = null,
    transitionMillis: Int = 0,
    renderScale: Float = 1f,
) {
    if (lightweight) {
        val gradient = remember(artwork, fallbackColor) { mp3ArtworkBrush(artwork, fallbackColor) }
        if (pages != null) {
            val pagerFrame = rememberMp3PagerGradient(pages, transitionMillis) { page ->
                val bitmap = page.displayed
                val brush = remember(bitmap, fallbackColor) {
                    bitmap?.let { mp3ArtworkBrush(it, fallbackColor) }
                }
                brush?.let { GradientArtwork(it) }
            }
            Canvas(Modifier.fillMaxSize().invalidateFrostOnChanges { pagerFrame() }) {
                val frame = pagerFrame()
                if (frame == null) drawRect(gradient)
                else drawGradientArtworkFrame(frame, featherReveal = true) { drawRect(it) }
            }
        } else {
            Box(Modifier.fillMaxSize().background(gradient))
        }
    } else {
        val pagerFrame = if (pages == null) null else rememberMp3PagerGradient(pages, transitionMillis) { page ->
            val displayed = remember(page.displayed) { page.displayed?.asImageBitmap() }
            val incoming = remember(page.incoming) { page.incoming?.asImageBitmap() }
            displayed?.let { GradientArtwork(it, incoming, page.progress) }
        }
        BetterAnimatedGradientBackground(
            thumbnail = artwork,
            incomingThumbnail = incomingArtwork,
            crossfadeProgress = crossfadeProgress,
            fallbackColor = fallbackColor,
            grainOpacity = IrideFolio.LyricsGrainOpacity,
            pagerFrame = pagerFrame,
            renderScale = renderScale,
        )
    }
}

private fun mp3ArtworkBrush(artwork: Bitmap?, fallbackColor: Color): Brush {
    val artworkColor = artwork?.let {
        Palette.from(it).maximumColorCount(8).generate().dominantSwatch?.rgb?.let { rgb -> Color(rgb) }
    } ?: fallbackColor
    return Brush.verticalGradient(
        listOf(
            lerp(IrideMp3BackgroundColor, artworkColor, 0.48f),
            lerp(IrideMp3BackgroundColor, artworkColor, 0.25f),
            IrideMp3BackgroundColor,
        ),
    )
}
