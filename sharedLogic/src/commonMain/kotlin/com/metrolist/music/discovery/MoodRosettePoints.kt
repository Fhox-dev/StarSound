/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.discovery

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Writes the shared poster rosette outline into an interleaved x/y buffer. */
fun writeMoodRosettePoints(
    x: Float,
    y: Float,
    radius: Float,
    petals: Int,
    sharpness: Float,
    rotation: Float,
    result: FloatArray,
    morphPetals: Int = petals,
    morph: Float = 0f,
): Int {
    val sharp = sharpness > .6f && morph == 0f
    val samples = if (sharp) petals * 2 else 240
    require(result.size >= samples * 2)
    repeat(samples) { i ->
        val angle = i * 2 * PI / samples
        val wave = cos(angle * petals) * (1 - morph) + cos(angle * morphPetals) * morph
        val r = if (sharp) radius * if (i % 2 == 0) 1f else .42f
            else radius * (.82f + .18f * wave.toFloat())
        result[i * 2] = x + r * cos(angle + rotation).toFloat()
        result[i * 2 + 1] = y + r * sin(angle + rotation).toFloat()
    }
    return samples
}
