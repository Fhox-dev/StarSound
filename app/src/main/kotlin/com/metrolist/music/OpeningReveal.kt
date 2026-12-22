package com.metrolist.music

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.os.Build
import android.view.View
import android.view.ViewGroup
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.animation.LinearInterpolator
import android.view.animation.PathInterpolator
import androidx.core.animation.doOnEnd
import androidx.core.graphics.PathParser
import androidx.core.splashscreen.SplashScreen
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt

internal fun SplashScreen.installOpeningReveal(host: ViewGroup): Boolean {
    if (!ValueAnimator.areAnimatorsEnabled()) return false

    // The app draws the opening even if Android skips the splash or shows only a solid color.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        setOnExitAnimationListener { it.remove() }
    }
    val reveal = OpeningRevealView(host.context)
    reveal.removeWhenFinished { host.removeView(reveal) }
    host.addView(reveal, MATCH_PARENT, MATCH_PARENT)
    return true
}

private class OpeningRevealView(context: Context) : View(context) {
    private val background = Color.BLACK
    private val density = resources.displayMetrics.density
    private val launcherStar = requireNotNull(context.getDrawable(R.drawable.ic_logo))
        .mutate()
    // Same round strokes and three tips as ic_logo, expanded for the animated cutout.
    private val artwork = Path().apply {
        val stroke = Paint().apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = 32.843f
        }
        stroke.getFillPath(PathParser.createPathFromPathData(STROKES), this)
        addPath(PathParser.createPathFromPathData(TIPS))
    }
    private val bands = Path()
    private val apertures = Path()
    private var targetX = 0f
    private var targetY = 0f
    private val zoomTransform = Matrix()
    private var maxZoom = 1f
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val cutout = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_OUT)
    }
    private val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 2.5f * density
    }
    // Based on OpenTune's shared logo dive and screen-space rim, adapted to Iride's cutouts.
    // https://github.com/justshivv/Opentune/blob/2ace69b01ba96be62fc259195bf5d89361f324fb/app/src/main/java/com/opentune/ui/components/OpeningReveal.kt
    private val accelerate = PathInterpolator(0.6f, 0f, 0.85f, 0.35f)
    private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
        startDelay = 100L
        duration = 720L
        interpolator = LinearInterpolator()
        addUpdateListener { invalidate() }
    }
    private val startAnimation = Runnable { animator.start() }
    private var hasDrawn = false

    fun removeWhenFinished(onEnd: () -> Unit) {
        animator.doOnEnd { onEnd() }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        // Theme.SplashScreen uses a centered 288dp icon canvas without an icon background.
        val iconSize = (288f * density).roundToInt()
        val left = (w - iconSize) / 2
        val top = (h - iconSize) / 2
        launcherStar.setBounds(left, top, left + iconSize, top + iconSize)

        // Match the nested transforms of ic_logo on the 288dp system splash canvas.
        val scale = iconSize * 0.60f * 3.5f / 1080f
        val transform = Matrix().apply {
            setScale(scale, scale)
            postTranslate(left + iconSize / 2f - 130.948f * scale, top + iconSize / 2f - 118.259f * scale)
        }
        artwork.transform(transform, bands)
        // Zoom through the midpoint of the longest stroke.
        targetX = left + iconSize / 2f + (105.492f - 130.948f) * scale
        targetY = top + iconSize / 2f + (137.301f - 118.259f) * scale
        maxZoom = hypot(w.toFloat(), h.toFloat()) / (32.843f * scale) + 1f
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(startAnimation)
        animator.removeAllListeners()
        animator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onDraw(canvas: Canvas) {
        if (!hasDrawn) {
            hasDrawn = true
            postOnAnimation(startAnimation)
        }

        val progress = animator.animatedFraction
        if (progress == 0f) {
            canvas.drawColor(background)
            launcherStar.draw(canvas)
            return
        }

        val dive = accelerate.getInterpolation(progress)
        val zoom = maxZoom.pow(dive)
        val x = targetX
        val y = targetY
        zoomTransform.setScale(zoom, zoom, x, y)
        zoomTransform.postTranslate((width / 2f - x) * dive, (height / 2f - y) * dive)
        bands.transform(zoomTransform, apertures)

        val logoFade = smooth(0.10f, 0.43f, progress)
        val open = smooth(0.14f, 0.51f, progress)
        // Clear only the overlay so the live app shows through every opening.
        val layer = if (open > 0f) canvas.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null) else null
        canvas.drawColor(background)
        if (logoFade < 1f) {
            val saved = canvas.save()
            canvas.concat(zoomTransform)
            launcherStar.alpha = ((1f - logoFade) * 255).roundToInt()
            launcherStar.draw(canvas)
            canvas.restoreToCount(saved)
        }
        fill.alpha = (logoFade * (1f - open) * 255).roundToInt()
        canvas.drawPath(apertures, fill)
        if (layer != null) {
            cutout.alpha = (open * 255).roundToInt()
            canvas.drawPath(apertures, cutout)
            rim.alpha = (open * (1f - smooth(0.8f, 1f, progress)) * 255).roundToInt()
            canvas.drawPath(apertures, rim)
            canvas.restoreToCount(layer)
        }
    }

    private fun smooth(start: Float, end: Float, progress: Float): Float {
        val t = ((progress - start) / (end - start)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private companion object {
        const val STROKES = "M131.779 16.421 L111.636 47.439 M87.786 84.165 L61.626 124.447 M156.147 59.299 L54.837 215.303 M186.531 92.913 L134.895 172.426 M187.702 171.511 L170.522 197.968"
        const val TIPS =
            "M248.728 80.282 L225.92 80.282 C214.973 80.282 210.411 88.493 215.885 97.616 L224.096 111.3 C228.657 118.599 235.956 118.599 242.341 114.037 L256.026 104.002 C266.974 95.791 261.5 80.282 248.728 80.282 Z " +
            "M232.723 218.428 L223.308 199.05 C218.789 189.749 209.521 189.462 203.575 198.099 L194.655 211.055 C189.974 218.12 192.986 224.321 199.725 227.754 L214.401 234.995 C226.305 240.708 237.995 229.28 232.723 218.428 Z " +
            "M13.168 80.282 L35.975 80.282 C46.923 80.282 51.485 88.493 46.011 97.616 L37.8 111.3 C33.239 118.599 25.94 118.599 19.554 114.037 L5.87 104.002 C-5.078 95.791 0.396 80.282 13.168 80.282 Z"
    }
}
