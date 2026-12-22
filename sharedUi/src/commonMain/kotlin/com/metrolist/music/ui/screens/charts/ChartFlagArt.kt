package com.metrolist.music.ui.screens.charts

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import com.metrolist.music.ui.component.irideFadeStops
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val ice = Color(0xFFEBF6FF)
private val graphite = Color(0xFF454963)
private val blue = Color(0xFF1543FF)
private val indigo = Color(0xFF2524FF)
private val violet = Color(0xFF972AFF)
private val pink = Color(0xFFFF087E)
private val sky = Color(0xFF00CFFF)
private val red = Color(0xFFFF073B)
private val ruby = Color(0xFFD80057)
private val gold = Color(0xFFFFCE00)
private val orange = Color(0xFFFF6900)
private val green = Color(0xFF00EB87)
private val emerald = Color(0xFF00C69B)

/** Each field is a single hue. Widths describe the rhythm of the flag, without heraldry. */
private data class Field(val color: Color, val weight: Float = 1f)
private infix fun Color.span(width: Float) = Field(this, width)
private data class Flag(val fields: List<Field>, val horizontal: Boolean = false, val lens: Boolean = false)
private fun vertical(vararg fields: Field) = Flag(fields.toList())
private fun horizontal(vararg fields: Field) = Flag(fields.toList(), horizontal = true)
private fun focus(edge: Color, center: Color) = Flag(listOf(Field(edge), Field(center), Field(edge)), lens = true)
private fun v(a: Color, b: Color, c: Color) = vertical(Field(a), Field(b), Field(c))
private fun h(a: Color, b: Color, c: Color) = horizontal(Field(a), Field(b), Field(c))
private fun halves(a: Color, b: Color) = horizontal(Field(a), Field(b))
private fun nordic(field: Color, cross: Color) = vertical(field span 0.8f, cross span 0.55f, field span 1.3f)

private fun flag(code: String): Flag = when (code) {
    "global" -> v(sky, violet, pink)
    "it" -> v(green, ice, red)
    "fr" -> v(blue, ice, red)
    "be" -> v(graphite, gold, red)
    "ie" -> v(green, ice, orange)
    "ro" -> v(blue, gold, red)
    "ad" -> vertical(indigo span 1f, gold span 1.3f, ruby span 1f)
    "mx" -> vertical(emerald span 1f, ice span 0.7f, gold span 0.26f, red span 1f)
    "pe" -> v(red, ice, red)
    "gt" -> v(sky, ice, sky)
    "ca" -> focus(red, ice)
    "de" -> h(graphite, red, gold)
    "at" -> h(red, ice, red)
    "nl" -> h(red, ice, blue)
    "lu" -> h(red, ice, sky)
    "ru" -> h(ice, blue, red)
    "ee" -> h(blue, graphite, ice)
    "bg" -> h(ice, green, red)
    "bo" -> h(red, gold, green)
    "hu" -> h(red, ice, green)
    "lt" -> h(gold, emerald, red)
    "ua" -> halves(blue, gold)
    "pl" -> halves(ice, red)
    "id" -> halves(red, ice)
    "lv" -> horizontal(ruby span 1f, ice span 0.48f, ruby span 1f)
    "th" -> horizontal(red span 1f, ice span 0.6f, indigo span 1.8f, ice span 0.6f, red span 1f)
    "cr" -> horizontal(blue span 1f, ice span 0.6f, red span 1.8f, ice span 0.6f, blue span 1f)
    "eg" -> h(red, ice, graphite)
    "ar" -> horizontal(sky span 1f, ice span 0.7f, gold span 0.32f, sky span 1f)
    "co" -> horizontal(gold span 2f, blue span 1f, red span 1f)
    "ec" -> horizontal(gold span 1.6f, indigo span 0.9f, red span 0.9f)
    "ve" -> h(gold, blue, red)
    "py" -> h(red, ice, indigo)
    "sv" -> h(indigo, ice, indigo)
    "ni" -> h(blue, ice, blue)
    "hn" -> h(sky, ice, sky)
    "es" -> horizontal(red span 1f, gold span 1.7f, red span 1f)
    "in" -> h(orange, ice, green)
    "se" -> nordic(blue, gold)
    "dk" -> nordic(red, ice)
    "fi" -> nordic(ice, blue)
    "no" -> vertical(red span 1f, ice span 0.4f, indigo span 0.72f, red span 1.4f)
    "is" -> vertical(blue span 1f, ice span 0.4f, red span 0.72f, blue span 1.4f)
    "ch" -> vertical(red span 1f, ice span 0.54f, red span 1f)
    "cz" -> v(indigo, ice, red)
    "sk" -> horizontal(ice span 1f, blue span 1f, ruby span 1f)
    "gb" -> vertical(blue span 1f, ice span 0.52f, red span 0.8f, indigo span 1f)
    "us" -> horizontal(indigo span 1.45f, red span 0.8f, ice span 0.7f, red span 0.8f, ice span 0.7f)
    "jp" -> focus(ice, red)
    "ng" -> v(green, ice, green)
    "vn" -> focus(red, gold)
    "tr" -> vertical(red span 1.2f, ice span 0.55f, red span 1.6f)
    "pk" -> vertical(ice span 0.8f, emerald span 1.7f, ice span 0.5f)
    "sg" -> horizontal(ruby span 0.85f, ice span 1f)
    "my" -> horizontal(blue span 1.4f, gold span 0.4f, red span 0.8f, ice span 0.8f, red span 0.8f)
    "br" -> vertical(green span 1f, gold span 0.8f, blue span 1f, green span 0.8f)
    "pt" -> vertical(emerald span 1f, gold span 0.4f, red span 1.6f)
    "cl" -> horizontal(blue span 0.7f, ice span 0.8f, red span 1.3f)
    "tw" -> vertical(indigo span 1f, ice span 0.42f, red span 1.58f)
    "mt" -> vertical(ice span 1f, red span 1f)
    "by" -> horizontal(ice span 0.35f, ruby span 1.7f, emerald span 1f)
    "gr" -> horizontal(blue span 1.3f, ice span 0.8f, blue span 0.8f, ice span 0.8f, blue span 0.8f)
    "uy" -> horizontal(gold span 0.8f, ice span 1f, sky span 0.8f, ice span 1f, sky span 0.8f)
    "do" -> v(indigo, ice, ruby)
    "pa" -> vertical(ice span 1f, red span 0.8f, blue span 0.8f, ice span 1f)
    "ph" -> horizontal(blue span 1f, gold span 0.38f, ice span 0.62f, red span 1f)
    "ae" -> vertical(red span 1f, green span 1f, ice span 1f, graphite span 1f)
    "za" -> vertical(red span 1f, gold span 0.52f, emerald span 1.3f, ice span 0.52f, blue span 1f)
    "au" -> vertical(indigo span 1.6f, red span 0.4f, ice span 0.6f, blue span 1f)
    "nz" -> vertical(indigo span 1.5f, ruby span 0.6f, blue span 1f)
    "il" -> horizontal(ice span 0.6f, blue span 0.8f, ice span 1.5f, blue span 0.8f, ice span 0.6f)
    "hk" -> horizontal(red span 1f, ice span 0.45f, red span 1f)
    "kr" -> vertical(ice span 1f, red span 0.8f, indigo span 0.8f, graphite span 0.45f)
    "cy" -> h(ice, orange, emerald)
    "ma" -> focus(red, emerald)
    "kz" -> vertical(sky span 0.6f, gold span 0.5f, sky span 1.9f)
    "sa" -> horizontal(emerald span 1.3f, ice span 0.43f, emerald span 0.8f)
    else -> v(sky, violet, pink)
}

/**
 * Each ribbon uses Search's alpha curve, reversed from full strength to zero.
 * Transform a cached one-color shader along each scanline. Adjacent clips share a
 * boundary and never draw on top of each other, even around the folds.
 */
fun DrawScope.drawChartFlag(code: String) {
    val flag = flag(code)
    val side = size.minDimension.roundToInt()
    if (side <= 0) return
    // The fold stays constant across positions, recompositions and restarts.
    val fold = code.sumOf { it.code } % 4
    val weights = flag.fields.map { it.weight }
    val total = weights.sum()
    val edges = weights.runningFold(0f) { sum, width -> sum + width / total }
    val amplitude = minOf(1f, 4f * minOf(weights.first(), weights.last()) / total)
    val paints = flag.fields.map { region ->
        Paint().apply {
            isAntiAlias = false
            shader = LinearGradientShader(
                from = Offset.Zero,
                to = Offset(1f, 0f),
                colors = irideFadeStops(region.color, if (region.color == ice) 0.82f else 0.98f).asReversed(),
            )
        }
    }
    val unit = Rect(0f, 0f, 1f, 1f)
    rotate(if (flag.horizontal) 90f else 0f) {
        drawIntoCanvas { canvas ->
            repeat(side) { row ->
                val t = (row + 0.5) / side
                val wave = amplitude * when (fold) {
                    0 -> 0.105 * sin(PI * (1.45 * t + 0.35)) + 0.05 * (0.5 - t)
                    1 -> 0.115 * cos(PI * (t + 0.1)) + 0.025 * sin(2 * PI * t)
                    2 -> 0.11 * sin(PI * (1.24 * t - 0.05)) - 0.04
                    else -> -0.115 * cos(PI * (t + 0.1)) - 0.025 * sin(2 * PI * t)
                }.toFloat()
                val swell = if (flag.lens) (0.095 * cos(2 * PI * t)).toFloat() else 0f
                var left = 0f
                for (i in paints.indices) {
                    val edge = edges[i + 1]
                    val right = when {
                        i == paints.lastIndex -> side.toFloat()
                        flag.lens -> (edge + wave * 0.4f + if (i == 0) swell else -swell) * side
                        else -> (edge + wave) * side
                    }
                    canvas.save()
                    canvas.translate(left, row.toFloat())
                    canvas.scale(right - left, 1f)
                    canvas.drawRect(unit, paints[i])
                    canvas.restore()
                    left = right
                }
            }
        }
    }
}
