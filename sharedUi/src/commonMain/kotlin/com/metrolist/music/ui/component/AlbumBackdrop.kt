package com.metrolist.music.ui.component

import kotlin.math.roundToInt

/** Group related shades before choosing one hue. Flat shadows and pale highlights carry little weight. */
fun albumBackdropColor(pixels: IntArray): Int {
    val weights = LongArray(12)
    val counts = IntArray(12)
    val swatches = IntArray(4096)
    val samples = IntArray(4096)
    val groups = IntArray(4096)
    var visible = 0
    var brightness = 0L
    for (pixel in pixels) {
        if (pixel ushr 24 < 128) continue
        val red = pixel ushr 16 and 255
        val green = pixel ushr 8 and 255
        val blue = pixel and 255
        visible++
        brightness += red + green + blue
        val peak = maxOf(red, green, blue)
        val chroma = peak - minOf(red, green, blue)
        if (chroma < 16 || peak < 36) continue
        val hue = when (peak) {
            red -> (green - blue).toFloat() / chroma
            green -> (blue - red).toFloat() / chroma + 2f
            else -> (red - green).toFloat() / chroma + 4f
        }
        val group = (hue * 2f + 12f).roundToInt() % 12
        weights[group] += chroma - 12L
        counts[group]++
        val bin = (red shr 4 shl 8) or (green shr 4 shl 4) or (blue shr 4)
        swatches[bin]++
        groups[bin] = group
        samples[bin] = pixel
    }
    val best = weights.indices.filter { counts[it] >= maxOf(1, visible / 1000) }.maxByOrNull { weights[it] }
    if (best == null) {
        val gray = (brightness / (3L * visible.coerceAtLeast(1))).toInt()
        return 0xFF000000.toInt() or (gray * 0x010101)
    }
    // Choose a real swatch. Pale edges around a small red mark must not dilute it into pink.
    var selected = 0
    var bestScore = -1L
    for (bin in swatches.indices) {
        if (swatches[bin] == 0 || groups[bin] != best) continue
        val pixel = samples[bin]
        val r = pixel ushr 16 and 255
        val g = pixel ushr 8 and 255
        val b = pixel and 255
        val chroma = (maxOf(r, g, b) - minOf(r, g, b)).toLong()
        val score = swatches[bin] * chroma * chroma * chroma * chroma
        if (score > bestScore) {
            selected = pixel
            bestScore = score
        }
    }
    return selected or 0xFF000000.toInt()
}

/** Ease into a bounded shift so even a long track list retains some color at the top. */
fun albumFadeTravel(distance: Float, height: Float): Float {
    if (height <= 0f || distance <= 0f) return 0f
    return height * 0.74f * (distance / (distance + 1.35f * height))
}
