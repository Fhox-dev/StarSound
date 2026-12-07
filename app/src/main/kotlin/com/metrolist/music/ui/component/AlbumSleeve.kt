package com.metrolist.music.ui.component

import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
import coil3.compose.AsyncImagePainter
import coil3.compose.rememberAsyncImagePainter
import coil3.toBitmap
import androidx.core.content.res.ResourcesCompat
import com.metrolist.music.R
import com.metrolist.music.ui.utils.rememberReducedMotion

private const val AlbumSleeveFlipEnabled = true

/** Album-only physical sleeve. The whole cover blocks touches to the disc behind it. */
@Composable
fun AlbumSleeve(
    albumId: String,
    title: String,
    trackTitles: List<String>,
    thumbnailUrl: String?,
    accentColor: Color,
    isPlaying: Boolean,
    onArtworkState: (AsyncImagePainter.State) -> Unit,
    modifier: Modifier = Modifier,
    artwork: Bitmap? = null,
    canFlip: Boolean = true,
) {
    var backVisible by remember(albumId) { mutableStateOf(false) }
    val reducedMotion = rememberReducedMotion()
    val visibility = LocalAnimatedVisibilityScope.current
    val expansion = LocalIrideExpansionContentMotion.current
    val exiting = visibility?.transition?.targetState != EnterExitState.Visible &&
        (visibility?.transition?.targetState == EnterExitState.PostExit || LocalIrideExpansionBackdrop.current?.returning == true)
    val closing = exiting || expansion?.gesture?.backActive == true
    val context = LocalContext.current
    val rotation = remember(albumId) { Animatable(0f) }
    val renderedRotation by remember(rotation, expansion, closing) {
        derivedStateOf {
            if (!closing || expansion == null) rotation.value else {
                AlbumSleeveMotion.rotation(rotation.value, 1f - expansion.detail)
            }
        }
    }
    val painter = rememberAsyncImagePainter(rememberCollectionArtworkRequest(thumbnailUrl))
    val artworkState by painter.state.collectAsState()
    var decodedCover by remember(albumId) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(albumId, artworkState) {
        val image = (artworkState as? AsyncImagePainter.State.Success)?.result?.image
        if (image != null) decodedCover = image.toBitmap()
        onArtworkState(artworkState)
    }
    val cover = artwork ?: decodedCover
    val pigment = remember(cover, accentColor) {
        cover?.let { image ->
            val sample = Bitmap.createScaledBitmap(image, 32, 32, false)
            val readable = if (sample.config == Bitmap.Config.HARDWARE) {
                sample.copy(Bitmap.Config.ARGB_8888, false)
            } else sample
            val pixels = IntArray(32 * 32)
            readable.getPixels(pixels, 0, 32, 0, 0, 32, 32)
            val color = albumArtworkPigments(pixels, 32, 32).firstOrNull()?.color
            if (readable !== sample) readable.recycle()
            if (sample !== image) sample.recycle()
            color
        } ?: accentColor.toArgb()
    }
    var print by remember(albumId) { mutableStateOf<AlbumSleeveRenderer.PrintedSleeve?>(null) }
    LaunchedEffect(backVisible, albumId, title, trackTitles, pigment, context, canFlip) {
        if (!AlbumSleeveFlipEnabled || !canFlip || !backVisible || print != null) return@LaunchedEffect
        val heading = ResourcesCompat.getFont(context, R.font.satoshi_variable)
        val body = ResourcesCompat.getFont(context, R.font.inter_variable)
        print = AlbumSleeveRenderer.printBack(albumId, title, trackTitles, pigment, heading, body)
    }
    LaunchedEffect(backVisible, isPlaying, closing, reducedMotion, print) {
        if (!AlbumSleeveFlipEnabled) return@LaunchedEffect
        if (closing && expansion != null) return@LaunchedEffect
        val duration = if (reducedMotion) 0 else if (closing) {
            ((visibility?.transition?.totalDurationNanos ?: 0L) / 1_000_000L).coerceIn(0L, 150L).toInt()
        } else 1050
        rotation.animateTo(
            if (backVisible && print != null && !closing) 180f else 0f,
            tween(duration, easing = FastOutSlowInEasing),
        )
    }
    val renderer = remember(albumId) { AlbumSleeveRenderer(albumId, albumSleeveContour()) }
    Canvas(
        modifier.pointerInput(albumId, isPlaying, closing, canFlip) {
            // The front of the sleeve blocks touches to the disc behind it.
            detectTapGestures(onTap = {
                if (AlbumSleeveFlipEnabled && canFlip && !closing) backVisible = !backVisible
            })
        },
    ) {
        drawIntoCanvas {
            renderer.draw(
                it.nativeCanvas,
                size.width,
                size.height,
                cover,
                if (AlbumSleeveFlipEnabled) print?.bitmap else null,
                if (AlbumSleeveFlipEnabled) renderedRotation else 0f,
            )
        }
    }
}
