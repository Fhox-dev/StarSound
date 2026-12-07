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
import android.graphics.RectF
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
    private val background = context.getColor(R.color.ic_launcher_background)
    private val density = resources.displayMetrics.density
    private val launcherStar = requireNotNull(context.getDrawable(R.drawable.ic_launcher_foreground))
        .mutate()
    private val middleBand = PathParser.createPathFromPathData(CENTER_BAND)
    private val artwork = PathParser.createPathFromPathData(STAR_DETAILS).apply { addPath(middleBand) }
    private val bands = Path()
    private val apertures = Path()
    private val targetBounds = RectF()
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
        startDelay = 500L
        duration = 900L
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

        // The launcher PNG places the 1024-unit source artwork at 65% of its canvas.
        val artworkBounds = RectF(launcherStar.bounds).apply { inset(width() * 0.175f, height() * 0.175f) }
        val artworkTransform = Matrix().apply {
            setRectToRect(RectF(0f, 0f, 1024f, 1024f), artworkBounds, Matrix.ScaleToFit.CENTER)
        }
        artwork.transform(artworkTransform, bands)
        middleBand.computeBounds(targetBounds, true)
        artworkTransform.mapRect(targetBounds)
        // The middle band's inscribed circle covers all four corners at the end of the dive.
        val bandDiameter = 58f * artworkTransform.mapRadius(1f)
        maxZoom = hypot(w.toFloat(), h.toFloat()) / bandDiameter + 1f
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
        val x = targetBounds.centerX()
        val y = targetBounds.centerY()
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
        // Negative spaces from assets/starsound-launcher-geometric.svg.
        const val CENTER_BAND =
            "M374.410 689.187 L576.309 400.846 A29 29 0 0 0 528.798 367.578 L326.899 655.920 A29 29 0 0 0 374.410 689.187 Z"
        val STAR_DETAILS = """
            M494.691 386.650 L531.400 334.224 A29 29 0 0 0 483.889 300.956 L447.180 353.382 A29 29 0 0 0 494.691 386.650 Z
            M402.524 518.277 L447.263 454.383 A29 29 0 0 0 399.752 421.116 L355.013 485.010 A29 29 0 0 0 402.524 518.277 Z
            M521.276 610.199 L629.108 456.199 A29 29 0 0 0 581.597 422.931 L473.765 576.932 A29 29 0 0 0 521.276 610.199 Z
            M589.446 643.601 L630.743 584.622 A29 29 0 0 0 583.233 551.354 L541.935 610.333 A29 29 0 0 0 589.446 643.601 Z
            M286.201 466.103 A15 15 0 0 1 295.269 441.145 L321.009 437.635 A15 15 0 0 1 335.323 461.101 L322.740 479.072 A15 15 0 0 1 299.358 480.563 Z
            M662.691 404.859 A16 16 0 0 1 674.191 380.690 L708.722 375.964 A16 16 0 0 1 723.998 400.994 L703.983 429.578 A16 16 0 0 1 677.208 428.718 Z
            M629.991 623.864 A17 17 0 0 1 658.969 625.715 L683.751 672.941 A17 17 0 0 1 666.467 697.693 L613.525 690.685 A17 17 0 0 1 601.830 664.081 Z
        """.trimIndent()
    }
}
