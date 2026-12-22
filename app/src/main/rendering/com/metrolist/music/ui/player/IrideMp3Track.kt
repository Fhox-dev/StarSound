package com.metrolist.music.ui.player

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import coil3.compose.AsyncImage
import com.metrolist.music.R
import com.metrolist.music.constants.IrideSoftBorderWidth
import com.metrolist.music.extensions.metadata
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.ui.component.starSoundFolioPlayerArtworkRequest
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.drawFolioRoundRect
import com.metrolist.music.ui.theme.strokeItemSoft
import com.metrolist.music.ui.utils.irideArtworkOverlayBorder
import com.metrolist.music.ui.utils.IrideMotion
import com.metrolist.music.ui.utils.rememberReducedMotion
import androidx.compose.foundation.border
import kotlin.math.abs

internal val MinimalProgressSideExpansion = 8.dp

@Composable
internal fun IrideMp3Progress(
    position: () -> Long,
    duration: Long,
    dragFraction: Float?,
    enabled: Boolean,
    onDragFraction: (Float?) -> Unit,
    onSeek: (Float) -> Unit,
    touchTargetHeight: Dp = 20.dp,
    minimalExpansion: Float? = null,
    expandMinimalTrack: Boolean = true,
) {
    val progress = (dragFraction ?: if (duration > 0) position().toFloat() / duration else 0f)
        .coerceIn(0f, 1f)
    val minimal = minimalExpansion != null
    val latestExpansion by rememberUpdatedState(minimalExpansion)
    val latestProgress by rememberUpdatedState(progress)
    val updateDragFraction by rememberUpdatedState(onDragFraction)
    val seek by rememberUpdatedState(onSeek)
    Box(
        modifier = Modifier.fillMaxWidth().height(touchTargetHeight)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(progress, 0f..1f)
                if (enabled && duration > 0) {
                    setProgress { value -> onSeek(value.coerceIn(0f, 1f)); true }
                }
            }
            .pointerInput(duration, enabled, minimal, expandMinimalTrack) {
                if (duration <= 0 || !enabled) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val width = size.width.toFloat()
                    if (width <= 0f) return@awaitEachGesture
                    down.consume()
                    val sideExpansion = if (minimal && expandMinimalTrack) MinimalProgressSideExpansion.toPx() else 0f
                    val trackLeft = -sideExpansion * (latestExpansion ?: 0f)
                    val trackWidth = width - 2f * trackLeft
                    val dragWidth = width + 2f * sideExpansion
                    val progressAtDown = latestProgress
                    val playheadX = trackLeft + trackWidth * progressAtDown
                    val grabbedPlayhead = minimal && abs(down.position.x - playheadX) <= viewConfiguration.touchSlop
                    val startFraction = if (grabbedPlayhead) {
                        progressAtDown
                    } else {
                        (down.position.x - trackLeft) / trackWidth
                    }
                    var fraction = startFraction.coerceIn(0f, 1f)
                    updateDragFraction(fraction)
                    try {
                        val released = drag(down.id) { change ->
                            change.consume()
                            fraction = (startFraction + (change.position.x - down.position.x) / dragWidth)
                                .coerceIn(0f, 1f)
                            updateDragFraction(fraction)
                        }
                        if (released && (!grabbedPlayhead || fraction != progressAtDown)) seek(fraction)
                    } finally {
                        updateDragFraction(null)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        if (minimalExpansion == null) {
            IrideMp3ClassicProgressTrack(progress, dragFraction != null)
        } else {
            Canvas(Modifier.fillMaxWidth().height(touchTargetHeight)) {
                val sideExpansion = MinimalProgressSideExpansion.toPx() * minimalExpansion
                val width = size.width + 2f * sideExpansion
                val height = lerp(7f, 17f, minimalExpansion).dp.toPx()
                val topLeft = Offset(-sideExpansion, (size.height - height) / 2f)
                val trackSize = Size(width, height)
                val radius = CornerRadius(height / 2f)
                drawRoundRect(Color.White.copy(alpha = 0.30f), topLeft, trackSize, radius)
                if (progress > 0f) {
                    clipRect(left = topLeft.x, right = topLeft.x + width * progress) {
                        drawRoundRect(
                            Color.White.copy(alpha = lerp(0.65f, 1f, minimalExpansion)),
                            topLeft, trackSize, radius,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IrideMp3ClassicProgressTrack(progress: Float, isInteracting: Boolean) {
    val reducedMotion = rememberReducedMotion()
    val trackHeight = animateDpAsState(
        targetValue = if (isInteracting) 14.dp else 1.dp,
        animationSpec = if (reducedMotion) snap() else tween(
            IrideMotion.ProgressInteraction,
            easing = IrideMotion.EaseOutQuart,
        ),
        label = "mp3ProgressTrackHeight",
    ).value
    val trackScale = animateFloatAsState(
        targetValue = if (isInteracting) 1f else 0.955f,
        animationSpec = if (reducedMotion) snap() else tween(
            IrideMotion.ProgressInteraction,
            easing = IrideMotion.EaseOutQuart,
        ),
        label = "mp3ProgressTrackScale",
    ).value
    val displayedProgress = animateFloatAsState(
        targetValue = progress,
        animationSpec = if (reducedMotion || isInteracting) snap() else tween(
            IrideMotion.ProgressPlayback,
            easing = IrideMotion.EaseOutQuart,
        ),
        label = "mp3ProgressPlayback",
    ).value
    Canvas(
        Modifier.fillMaxWidth()
            .height(trackHeight)
            .graphicsLayer { scaleX = trackScale },
    ) {
        val radius = CornerRadius(size.height / 2f)
        drawFolioRoundRect(Color.White.copy(alpha = 0.30f), cornerRadius = radius)
        if (displayedProgress > 0f) {
            val fillWidth = size.width * displayedProgress.coerceIn(0f, 1f)
            val fillRadius = minOf(radius.x, fillWidth / 2f)
            val fill = Path().apply {
                moveTo(fillRadius, 0f)
                lineTo(fillWidth, 0f)
                lineTo(fillWidth, size.height)
                lineTo(fillRadius, size.height)
                quadraticTo(0f, size.height, 0f, size.height - fillRadius)
                lineTo(0f, fillRadius)
                quadraticTo(0f, 0f, fillRadius, 0f)
                close()
            }
            drawPath(fill, Color.White)
        }
    }
}

@Composable
internal fun IrideMp3CurrentTrack(
    metadata: MediaMetadata,
    remaining: Long,
    textScale: Float = 1f,
    selected: Boolean = true,
    onClick: () -> Unit,
) {
    val shape = IrideMp3MenuRowShape
    Row(
        Modifier.fillMaxWidth().clip(shape)
            .background(if (selected) IrideMp3SurfaceColor else Color.Transparent)
            .border(
                0.5.dp,
                if (selected) IrideMp3PanelBorderColor else Color.Transparent,
                shape,
            )
            .selectable(selected = selected, role = Role.Button, onClick = onClick)
            .padding(6.dp * textScale),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AsyncImage(
            model = starSoundFolioPlayerArtworkRequest(LocalContext.current, metadata.thumbnailUrl),
            contentDescription = null, contentScale = ContentScale.Crop,
            modifier = Modifier.size(44.dp * textScale)
                .irideArtworkOverlayBorder(IrideSoftBorderWidth, MaterialTheme.colorScheme.strokeItemSoft, IrideMp3ArtworkShape)
                .clip(IrideMp3ArtworkShape),
        )
        Column(Modifier.weight(1f).padding(start = 7.dp * textScale)) {
            Text(
                stringResource(R.string.mp3_now_playing), color = Color.White,
                fontFamily = IBMPlexMonoFontFamily, fontWeight = FontWeight.Bold,
                fontSize = (12 * textScale).sp, lineHeight = (16 * textScale).sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                metadata.title, color = Color.White.copy(alpha = 0.55f),
                fontFamily = IBMPlexMonoFontFamily, fontWeight = FontWeight.SemiBold,
                fontSize = (10 * textScale).sp, lineHeight = (13 * textScale).sp,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                stringResource(
                    R.string.mp3_time_left,
                    (remaining.coerceAtLeast(0) + 999) / 1000,
                ),
                color = Color.White.copy(alpha = 0.55f),
                fontFamily = IBMPlexMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = (10 * textScale).sp,
                lineHeight = (13 * textScale).sp,
            )
        }
        Icon(
            painterResource(R.drawable.expand_more),
            contentDescription = null,
            tint = if (selected) Color.White else IrideMp3DimIconColor,
            modifier = Modifier.size(26.dp * textScale).graphicsLayer { rotationZ = -90f },
        )
    }
}

internal val IrideMp3CurrentTrackEstimatedHeight = 60.dp
