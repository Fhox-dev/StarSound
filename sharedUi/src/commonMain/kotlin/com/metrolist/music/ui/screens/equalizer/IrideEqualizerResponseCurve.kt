package com.metrolist.music.ui.screens.equalizer

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.music.eq.data.ParametricEQBand

/** Shared Canvas renderer for the EQ editor's live frequency response preview. */
@Composable
fun IrideEqualizerResponseCurve(
    bands: List<ParametricEQBand>,
    bassBoostDb: Double,
    preampDb: Double,
    selectedIndex: Int,
    lineColor: Color,
    modifier: Modifier = Modifier,
    height: Dp = 128.dp,
) {
    val textMeasurer = rememberTextMeasurer()
    val labelFontSize = with(LocalDensity.current) { 10.dp.toSp() }
    val labelStyle = TextStyle(
        color = lineColor.copy(alpha = 0.55f),
        fontFamily = FontFamily.Monospace,
        fontSize = labelFontSize,
        textAlign = TextAlign.Center,
    )
    val labels = remember(textMeasurer, labelStyle) {
        EqCurveMath.GRID_LINES.map { (_, label) -> textMeasurer.measure(label, labelStyle) }
    }

    Canvas(modifier = modifier.fillMaxWidth().height(height)) {
        val width = size.width
        val heightPx = size.height
        val labelPx = 10.dp.toPx()
        val hPad = HPad.toPx()
        val bottomPad = labelPx + BottomGap.toPx()
        val topPad = TopPad.toPx()
        val usableWidth = width - 2 * hPad
        val usableHeight = heightPx - topPad - bottomPad

        fun xFor(fraction: Float): Float = hPad + fraction * usableWidth

        fun yFor(db: Double): Float {
            val clamped = db.coerceIn(-EqDbRange, EqDbRange)
            return (topPad + usableHeight * (1.0 - (clamped / EqDbRange + 1.0) / 2.0)).toFloat()
        }

        fun xForFrequency(frequency: Double): Float = xFor(EqCurveMath.logFraction(frequency))

        val hairline = lineColor.copy(alpha = 0.16f)
        EqCurveMath.GRID_LINES.forEach { (frequency, _) ->
            drawLine(
                color = hairline,
                start = Offset(xForFrequency(frequency.toDouble()), topPad),
                end = Offset(xForFrequency(frequency.toDouble()), heightPx - bottomPad),
                strokeWidth = 1.dp.toPx(),
            )
        }
        drawLine(
            color = lineColor.copy(alpha = 0.28f),
            start = Offset(hPad, yFor(0.0)),
            end = Offset(hPad + usableWidth, yFor(0.0)),
            strokeWidth = 1.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx())),
        )

        val curve = Path()
        val samples = 128
        for (index in 0 until samples) {
            val fraction = index.toFloat() / (samples - 1)
            val gain = EqCurveMath.responseDb(
                bands,
                bassBoostDb,
                preampDb,
                EqCurveMath.frequencyAt(fraction),
            )
            val x = xFor(fraction)
            val y = yFor(gain)
            if (index == 0) curve.moveTo(x, y) else curve.lineTo(x, y)
        }
        drawPath(curve, color = lineColor, style = Stroke(width = 1.8.dp.toPx()))

        bands.forEachIndexed { index, band ->
            val center = Offset(
                xForFrequency(band.frequency),
                yFor(band.gain.coerceIn(-EqDbRange, EqDbRange)),
            )
            val active = index == selectedIndex
            if (active) {
                drawRect(
                    color = lineColor.copy(alpha = 0.05f),
                    topLeft = Offset(center.x - 9.dp.toPx(), topPad),
                    size = Size(18.dp.toPx(), heightPx - topPad - bottomPad),
                )
            }
            drawLine(
                color = lineColor.copy(alpha = if (active) 0.35f else 0.12f),
                start = Offset(center.x, yFor(0.0)),
                end = center,
                strokeWidth = 1.dp.toPx(),
            )
            drawCircle(
                color = lineColor.copy(alpha = if (active) 1f else 0.7f),
                radius = if (active) 3.5.dp.toPx() else 2.5.dp.toPx(),
                center = center,
            )
            if (active) {
                drawCircle(
                    color = lineColor,
                    radius = 6.dp.toPx(),
                    center = center,
                    style = Stroke(width = 1.dp.toPx()),
                )
            }
        }

        EqCurveMath.GRID_LINES.forEachIndexed { index, (frequency, _) ->
            val label = labels[index]
            val x = xForFrequency(frequency.toDouble())
            drawText(
                textLayoutResult = label,
                topLeft = Offset(
                    x = x - label.size.width / 2f,
                    y = heightPx - 3.dp.toPx() - label.firstBaseline,
                ),
            )
        }
    }
}

private const val EqDbRange = 15.0
private val TopPad = 10.dp
private val BottomGap = 8.dp
private val HPad = 18.dp
