package com.metrolist.music.ui.component

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.util.lerp

internal data class IrideArtworkBounds(val bounds: Rect, val visible: Rect = bounds)

/** Retarget a restored tile without changing the frame already on screen. */
internal class IrideExpansionAnchor(val key: String, initial: IrideArtworkBounds) {
    private var destination by mutableStateOf(initial)
    private var origin = initial
    private var retargetedAt = 1f

    fun at(progress: Float): IrideArtworkBounds {
        val end = destination
        val p = (progress / retargetedAt).coerceIn(0f, 1f)
        return IrideArtworkBounds(lerp(end.bounds, origin.bounds, p), lerp(end.visible, origin.visible, p))
    }

    fun retarget(next: IrideArtworkBounds, progress: Float) {
        if (next == destination || next.visible.isEmpty || progress <= 0f) return
        origin = at(progress)
        retargetedAt = progress
        destination = next
    }
}

/** A late header measurement preserves the current position and remaining flight time. */
internal class CollectionArtworkPath(
    source: Rect,
    destination: Rect,
) {
    private data class Keyframe(val progress: Float, val bounds: Rect)
    private val resolved = mutableListOf(Keyframe(0f, source))
    var destination = destination
        private set

    fun frame(progress: Float): Rect {
        if (progress >= 1f) return destination
        if (progress <= 0f) return resolved.first().bounds
        val index = resolved.indexOfLast { it.progress <= progress }
        val from = resolved[index]
        val to = resolved.getOrNull(index + 1)
        val fraction = (progress - from.progress) / ((to?.progress ?: 1f) - from.progress)
        return IrideExpansionMotion.cover(from.bounds, to?.bounds ?: destination, fraction)
    }

    fun resolveDestination(measured: Rect, progress: Float) {
        if (progress >= 1f || measured == destination) return
        if (progress > resolved.last().progress) resolved.add(Keyframe(progress, frame(progress)))
        destination = measured
    }
}

/** Shared timing and geometry for Folio artwork-to-page transitions. */
internal object IrideExpansionMotion {
    const val OpeningDuration = 560
    private const val MenuFlightDuration = 360
    private const val ClosingDuration = 560
    const val Dissolve = 300
    const val ArtworkCornerFraction = 0.05f
    const val ArtworkVisibleThreshold = 0.95f
    private const val PortraitOnlyProgress = 0.26f

    val OpeningEasing = CubicBezierEasing(0.38f, 0f, 0.30f, 1f)
    val ClosingEasing = CubicBezierEasing(0.38f, 0f, 0.56f, 1f)
    private val ReversedOpeningEasing = CubicBezierEasing(0.70f, 0f, 0.62f, 1f)

    fun <T> flightSpec(opening: Boolean) = if (opening) {
        tween<T>(OpeningDuration, easing = OpeningEasing)
    } else {
        tween<T>(ClosingDuration, easing = ClosingEasing)
    }

    fun <T> menuFlightSpec(opening: Boolean) =
        tween<T>(MenuFlightDuration, easing = if (opening) OpeningEasing else ReversedOpeningEasing)

    fun smoothstep(start: Float, end: Float, progress: Float): Float {
        val p = ((progress - start) / (end - start)).coerceIn(0f, 1f)
        return p * p * (3f - 2f * p)
    }

    // The gesture deforms the page. Its detail effects continue from that value on release.
    fun detailProgress(progress: Float, gesture: Float): Float =
        progress.coerceIn(0f, 1f) * (1f - 0.45f * gesture.coerceIn(0f, 1f))

    fun closingContentAlpha(progress: Float): Float = smoothstep(0.10f, 0.36f, progress)

    fun artistClosingContentAlpha(progress: Float): Float = smoothstep(0.28f, 0.54f, progress)

    fun tileArtworkAlpha(progress: Float): Float = 1f - smoothstep(0.02f, 0.48f, progress)

    fun discExposure(progress: Float): Float = smoothstep(0.24f, 1f, progress)

    /** The display edge stays fixed. An inset shelf clip releases as the artwork leaves it. */
    fun viewportClip(source: IrideArtworkBounds, viewport: Rect, progress: Float): Rect {
        val bounds = source.bounds
        val visible = source.visible
        if (visible.isEmpty) return viewport
        val release = smoothstep(0f, 0.30f, progress)
        return Rect(
            if (visible.left > bounds.left) lerp(visible.left, viewport.left, release) else viewport.left,
            if (visible.top > bounds.top) lerp(visible.top, viewport.top, release) else viewport.top,
            if (visible.right < bounds.right) lerp(visible.right, viewport.right, release) else viewport.right,
            if (visible.bottom < bounds.bottom) lerp(visible.bottom, viewport.bottom, release) else viewport.bottom,
        ).intersect(viewport)
    }

    fun isArtworkMostlyVisible(bounds: Rect, clippedBounds: Rect): Boolean {
        val visible = bounds.intersect(clippedBounds)
        return !visible.isEmpty &&
            visible.width * visible.height >= bounds.width * bounds.height * ArtworkVisibleThreshold
    }

    fun returnArtworkAlpha(progress: Float): Float =
        1f - smoothstep(0.05f, 0.38f, progress)

    fun aperture(source: Rect, destination: Rect, progress: Float): Rect =
        lerp(source, destination, progress.coerceIn(0f, 1f))

    /** Collapse the area below the portrait before the square finishes moving to the tile. */
    fun artistAperture(source: Rect, destination: Rect, progress: Float): Rect {
        val panel = aperture(source, destination, progress)
        if (progress <= 0f || progress >= 1f || source.isEmpty) return panel
        val portraitHeight = minOf(panel.height, panel.width * (source.height / source.width))
        val height = lerp(portraitHeight, panel.height, smoothstep(PortraitOnlyProgress, 1f, progress))
        return Rect(panel.left, panel.top, panel.right, panel.top + height)
    }

    fun artistGradientAlpha(progress: Float, photoBottom: Float, panelBottom: Float): Float {
        if (photoBottom <= 0f || panelBottom > photoBottom + 0.5f) return 1f
        return smoothstep(0f, PortraitOnlyProgress, progress)
    }

    /** Drag and flight share window coordinates; no second scale changes the trajectory. */
    fun gestureFrame(frame: Rect, shrink: Float, horizontal: Float, vertical: Float): Rect {
        val amount = shrink.coerceIn(0f, 0.35f)
        val inset = Offset(frame.width * amount / 2f, frame.height * amount / 2f)
        val travel = Offset(frame.width * horizontal * 0.65f,
            vertical.coerceIn(-frame.height * 0.18f, frame.height * 0.18f))
        return Rect(frame.topLeft + inset + travel, frame.bottomRight - inset + travel)
    }

    fun mapToPanel(rect: Rect, frame: Rect, panel: Rect): Rect {
        val scale = panel.width / frame.width
        return Rect(panel.topLeft + (rect.topLeft - frame.topLeft) * scale,
            panel.topLeft + (rect.bottomRight - frame.topLeft) * scale)
    }

    /** Apply drag to the in-flight cover while keeping the thumbnail endpoint fixed. */
    fun mapArtworkToDraggedPanel(artwork: Rect, source: Rect, frame: Rect, dragged: Rect, progress: Float): Rect {
        if (progress <= 0f) return source
        if (frame == dragged) return artwork
        val mappedSource = mapToPanel(source, frame, dragged)
        val anchor = lerp(source, mappedSource, progress)
        val mappedArtwork = mapToPanel(artwork, frame, dragged)
        return Rect(
            mappedArtwork.topLeft + (anchor.topLeft - mappedSource.topLeft),
            mappedArtwork.bottomRight + (anchor.bottomRight - mappedSource.bottomRight),
        )
    }

    /** Preserve relative roundness as the aperture changes aspect ratio. */
    fun cornerRadius(source: Rect, frame: Rect, aperture: Rect, sourceRadius: Float, deviceRadius: Float, progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        val start = sourceRadius / minOf(source.width, source.height).coerceAtLeast(1f)
        val end = deviceRadius / minOf(frame.width, frame.height).coerceAtLeast(1f)
        return ((start + (end - start) * p) * minOf(aperture.width, aperture.height)).coerceIn(0f,
            minOf(aperture.width, aperture.height).coerceAtLeast(0f) / 2f)
    }

    // Let the artwork lead the reveal, with the page content arriving as the artwork settles.
    fun contentAlpha(progress: Float): Float = smoothstep(0.52f, 0.92f, progress)

    fun menuContentAlpha(progress: Float): Float = smoothstep(0.08f, 0.48f, progress)

    fun controlsAlpha(progress: Float): Float = contentAlpha(progress)

    fun artistReturnPhotoRoundness(progress: Float): Float = (1f - progress).coerceIn(0f, 1f) / 2f

    fun restorationProgress(progress: Float): Float = smoothstep(0.30f, 1f, progress)

    fun restoredCover(initial: Rect, scrolled: Rect, progress: Float): Rect =
        aperture(initial, scrolled, restorationProgress(progress))

    /** Keep both endpoints exact, including artwork from a rectangular tile. */
    fun cover(source: Rect, destination: Rect, progress: Float): Rect {
        if (progress <= 0f) return source
        if (progress >= 1f) return destination
        val center = source.center + (destination.center - source.center) * progress
        val width = source.width + (destination.width - source.width) * progress
        val height = source.height + (destination.height - source.height) * progress
        val half = Offset(width / 2f, height / 2f)
        return Rect(center - half, center + half)
    }
}
