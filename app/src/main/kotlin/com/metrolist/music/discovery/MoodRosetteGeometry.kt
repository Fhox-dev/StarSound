package com.metrolist.music.discovery

import android.graphics.Path
import com.metrolist.music.discovery.writeMoodRosettePoints

internal fun moodPhotoColorFilter(pigment: Int): android.graphics.ColorMatrixColorFilter {
    val red = .94f + .06f * android.graphics.Color.red(pigment) / 255f
    val green = .94f + .06f * android.graphics.Color.green(pigment) / 255f
    val blue = .94f + .06f * android.graphics.Color.blue(pigment) / 255f
    return android.graphics.ColorMatrixColorFilter(floatArrayOf(
        1.05f * red, 0f, 0f, 0f, -6f,
        0f, 1.05f * green, 0f, 0f, -6f,
        0f, 0f, 1.05f * blue, 0f, -6f,
        0f, 0f, 0f, 1f, 0f,
    ))
}

/** Shared print ornament: the static Mood posters and the film use the same petal geometry. */
internal fun moodRosettePath(
    x: Float, y: Float, radius: Float, petals: Int, sharpness: Float, rotation: Float,
    morphPetals: Int = petals, morph: Float = 0f, result: Path = Path(),
): Path {
    result.rewind()
    val points = FloatArray(480)
    val samples = writeMoodRosettePoints(x, y, radius, petals, sharpness, rotation, points, morphPetals, morph)
    repeat(samples) { i ->
        val px = points[i * 2]
        val py = points[i * 2 + 1]
        if (i == 0) result.moveTo(px, py) else result.lineTo(px, py)
    }
    result.close()
    return result
}
