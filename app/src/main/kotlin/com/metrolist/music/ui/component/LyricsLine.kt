/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import com.metrolist.music.ui.component.starSoundFolioCombinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import com.metrolist.music.ui.theme.FolioShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas as GraphicsCanvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.ResolvedTextDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.lyrics.LyricsEntry
import com.metrolist.music.lyrics.WordTimestamp
import com.metrolist.music.ui.screens.settings.LyricsPosition
import com.metrolist.music.ui.theme.SatoshiFontFamily
import kotlinx.coroutines.isActive
import kotlin.math.abs
import kotlin.math.ceil

private const val SUSTAIN_MIN_MS = 900f
private const val SUSTAIN_FULL_MS = 1_900f
private const val SUSTAIN_ATTACK_MS = 1_450f
private const val SUSTAIN_LIFT_DP = 3.4f
private const val SUSTAIN_SCALE = 0.12f
private const val WORD_RELEASE_MS = 260L
private const val SUSTAIN_GLOW_ALPHA = 0.56f
private const val GLOW_MIN_DEPTH = 0.18f
private const val WORD_ACCENT_DEPTH = 0.30f
private const val WORD_ACCENT_ATTACK_MS = 150f
private const val WORD_ACCENT_RELEASE_MS = 140f
private const val WORD_ACCENT_MIN_MS = 600f
private const val WORD_ACCENT_MAX_THRESHOLD_MS = 1_050f
private const val WORD_ACCENT_RAMP_MS = 260f

private fun easeOutCubic(t: Float): Float {
    val inv = 1f - t
    return 1f - inv * inv * inv
}

private fun smoothstep(t: Float): Float = t * t * (3f - 2f * t)

internal fun lyricsAccentThreshold(durationsMs: List<Long>): Float {
    val sungDurations = durationsMs.filter { it > 0L }.sorted()
    if (sungDurations.size < 2) return WORD_ACCENT_MIN_MS
    val typicalDuration = sungDurations[(sungDurations.size - 1) / 2]
    return (typicalDuration * 1.3f).coerceIn(WORD_ACCENT_MIN_MS, WORD_ACCENT_MAX_THRESHOLD_MS)
}

internal fun lyricsWordDepth(
    positionMs: Long,
    startMs: Long,
    endMs: Long,
    sungDurationMs: Long,
    accentThresholdMs: Float = WORD_ACCENT_MIN_MS,
): Float {
    if (sungDurationMs <= accentThresholdMs || positionMs <= startMs || positionMs >= endMs + WORD_RELEASE_MS) return 0f

    val prominence = smoothstep(((sungDurationMs - accentThresholdMs) / WORD_ACCENT_RAMP_MS).coerceIn(0f, 1f))
    val elapsed = (minOf(positionMs, endMs) - startMs).toFloat()
    val strength = smoothstep(((sungDurationMs - SUSTAIN_MIN_MS) / (SUSTAIN_FULL_MS - SUSTAIN_MIN_MS)).coerceIn(0f, 1f))
    val accentAttackMs = (sungDurationMs * 0.65f).coerceIn(1f, WORD_ACCENT_ATTACK_MS)
    val accent = (WORD_ACCENT_DEPTH - strength).coerceAtLeast(0f) *
        smoothstep((elapsed / accentAttackMs).coerceIn(0f, 1f))
    val sustain = strength * smoothstep((elapsed / SUSTAIN_ATTACK_MS).coerceIn(0f, 1f))
    val releaseMs = WORD_ACCENT_RELEASE_MS +
        (WORD_RELEASE_MS - WORD_ACCENT_RELEASE_MS) * (strength / WORD_ACCENT_DEPTH).coerceAtMost(1f)
    val release = 1f - smoothstep(((positionMs - endMs) / releaseMs).coerceIn(0f, 1f))
    return (accent + sustain) * prominence * release
}

internal fun lyricsLetterWave(wordProgress: Float, letterPosition: Float): Float {
    val front = wordProgress * 1.24f - letterPosition * 0.64f
    val rise = smoothstep((front / 0.52f).coerceIn(0f, 1f))
    val settle = smoothstep(((front - 0.78f) / 0.46f).coerceIn(0f, 1f))
    return rise * (1f - 0.30f * settle)
}

private data class LyricsWordFragment(val left: Float, val width: Float, val offset: Float)
private data class LyricsWordGeometry(val fragments: Map<Int, LyricsWordFragment>, val width: Float)

private fun lyricsWordGeometry(bounds: Map<Int, Pair<Float, Float>>): LyricsWordGeometry {
    var offset = 0f
    val fragments = bounds.toSortedMap().mapValues { (_, edges) ->
        val width = (edges.second - edges.first).coerceAtLeast(1f)
        LyricsWordFragment(edges.first, width, offset).also { offset += width }
    }
    return LyricsWordGeometry(fragments, offset.coerceAtLeast(1f))
}

private data class LyricsSustainSpan(
    val firstWordIndex: Int,
    val startMs: Long,
    val endMs: Long,
    val sungDurationMs: Long,
)

private data class LyricsGlyphRun(
    val row: Int,
    val wordIndex: Int,
    val glyphs: List<LyricsGlyphCell>,
)

private data class LyricsVisualLine(
    val glyphMask: ImageBitmap,
    val offset: Offset,
    val layerPaint: Paint = Paint(),
) {
    val size: Size = Size(glyphMask.width.toFloat(), glyphMask.height.toFloat())
    val top: Float get() = offset.y
    val bottom: Float get() = offset.y + glyphMask.height
}

private fun DrawScope.drawLyricsGlyphs(
    line: LyricsVisualLine,
    color: Color,
    topLeft: Offset = line.offset,
    brush: Brush? = null,
) {
    if (brush == null) {
        drawImage(line.glyphMask, topLeft = topLeft, colorFilter = ColorFilter.tint(color))
    } else {
        val canvas = drawContext.canvas
        canvas.saveLayer(Rect(topLeft, line.size), line.layerPaint)
        try {
            drawImage(line.glyphMask, topLeft = topLeft)
            drawRect(brush = brush, topLeft = topLeft, size = line.size, blendMode = BlendMode.SrcIn)
        } finally {
            canvas.restore()
        }
    }
}

private fun String.containsRtl(): Boolean {
    for (c in this) {
        val directionality = Character.getDirectionality(c).toInt()
        if (directionality == Character.DIRECTIONALITY_RIGHT_TO_LEFT.toInt() ||
            directionality == Character.DIRECTIONALITY_RIGHT_TO_LEFT_ARABIC.toInt()
        ) {
            return true
        }
    }
    return false
}

private fun String.toGraphemeClusters(): List<String> {
    if (isEmpty()) return emptyList()
    val result = mutableListOf<String>()
    val it = java.text.BreakIterator.getCharacterInstance()
    it.setText(this)
    var start = it.first()
    var end = it.next()
    while (end != java.text.BreakIterator.DONE) {
        result.add(substring(start, end))
        start = end
        end = it.next()
    }
    return result
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LyricsLine(
    index: Int,
    item: LyricsEntry,
    isSynced: Boolean,
    isActiveLine: Boolean,
    bgVisible: Boolean,
    isSelected: Boolean,
    isSelectionModeActive: Boolean,
    playbackPosition: () -> Long,
    lyricsTextSize: Float,
    lyricsLineSpacing: Float,
    expressiveAccent: Color,
    lyricsTextPosition: LyricsPosition,
    respectAgentPositioning: Boolean,
    isAutoScrollEnabled: Boolean,
    displayedCurrentLineIndex: Int,
    romanizeAsMain: Boolean,
    enabledLanguages: List<String>,
    romanizeLyrics: Boolean,
    onSizeChanged: (Int) -> Unit,
    onClick: (() -> Unit)?,
    onLongClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    lyricsBlurEnabled: Boolean = true,
    inactiveLyricsAlphaMultiplier: Float = 1f,
    providerText: String? = null,
    simplifiedMotion: Boolean = false,
) {
    val hiddenBackingVocal = isSynced && item.isBackground && !bgVisible
    val itemModifier = modifier
        .fillMaxWidth()
        .onSizeChanged { onSizeChanged(it.height) }
        .clip(FolioShape(8.dp))
        .then(
            when {
                hiddenBackingVocal -> Modifier.clearAndSetSemantics {}
                onClick != null -> Modifier.starSoundFolioCombinedClickable(onClick = onClick, onLongClick = onLongClick)
                else -> Modifier
            }
        )
        .background(
            color = if (isSelected && isSelectionModeActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else Color.Transparent,
            shape = FolioShape(8.dp)
        )
        .padding(
            top = if (item.isBackground) 0.dp else 6.dp,
            bottom = if (item.isBackground) 2.dp else 6.dp
        )

    val blurRadius by animateFloatAsState(
        targetValue = if (item.isBackground || (!lyricsBlurEnabled && index > displayedCurrentLineIndex) || !isSynced || isActiveLine || !isAutoScrollEnabled || displayedCurrentLineIndex < 0) {
            0f
        } else {
            val distance = abs(index - displayedCurrentLineIndex)
            val baseRadius = when (distance) {
                0 -> 0f
                1 -> 3f
                2 -> 4.5f
                else -> 7f
            }
            baseRadius
        },
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 400f
        ),
        label = "lyricsBlurRadius"
    )

    val agentAlignment = when {
        respectAgentPositioning && item.agent == "v1" -> Alignment.Start
        respectAgentPositioning && item.agent == "v2" -> Alignment.End
        respectAgentPositioning && item.agent == "v1000" -> Alignment.CenterHorizontally
        else -> when (lyricsTextPosition) {
            LyricsPosition.LEFT -> Alignment.Start
            LyricsPosition.CENTER -> Alignment.CenterHorizontally
            LyricsPosition.RIGHT -> Alignment.End
        }
    }

    val agentTextAlign = when {
        respectAgentPositioning && item.agent == "v1" -> TextAlign.Left
        respectAgentPositioning && item.agent == "v2" -> TextAlign.Right
        respectAgentPositioning && item.agent == "v1000" -> TextAlign.Center
        else -> when (lyricsTextPosition) {
            LyricsPosition.LEFT -> TextAlign.Left
            LyricsPosition.CENTER -> TextAlign.Center
            LyricsPosition.RIGHT -> TextAlign.Right
        }
    }

    val backingVisibility by animateFloatAsState(
        targetValue = if (hiddenBackingVocal) 0f else 1f,
        animationSpec = if (simplifiedMotion) snap() else tween(200, easing = FastOutSlowInEasing),
        label = "backingVocalVisibility",
    )
    Box(modifier = itemModifier
        .then(
            if (item.isBackground) Modifier.graphicsLayer {
                alpha = backingVisibility
                translationY = 3.dp.toPx() * (1f - backingVisibility)
            } else Modifier
        )
        .then(if (blurRadius > 0.5f) Modifier.blur(blurRadius.dp, BlurredEdgeTreatment.Unbounded) else Modifier)
        .padding(
            start = when (agentAlignment) {
                Alignment.End -> 32.dp
                Alignment.CenterHorizontally -> 20.dp
                else -> 8.dp
            },
            end = when (agentAlignment) {
                Alignment.End -> 8.dp
                Alignment.CenterHorizontally -> 20.dp
                else -> 32.dp
            }
        ),
        contentAlignment = Alignment.Center,
    ) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = agentAlignment) {
            val romanizedTextState by item.romanizedTextFlow.collectAsState()
            val isRomanizedAvailable = romanizedTextState != null
            val mainTextRaw = if (romanizeAsMain && isRomanizedAvailable) romanizedTextState else item.text
            val subTextRaw = if (romanizeAsMain && isRomanizedAvailable) item.text else romanizedTextState
            val mainText = if (item.isBackground) mainTextRaw?.removePrefix("(")?.removeSuffix(")") else mainTextRaw
            val subText = if (item.isBackground) subTextRaw?.removePrefix("(")?.removeSuffix(")") else subTextRaw
            val effectiveWords = item.words?.takeIf { it.isNotEmpty() && mainTextRaw == item.text }
            val wordSynced = isSynced && effectiveWords != null
            val focusedAlpha = if (item.isBackground) 0.30f else 0.30f * inactiveLyricsAlphaMultiplier
            val sungColor = if (item.isBackground) expressiveAccent.copy(alpha = 0.76f) else expressiveAccent
            val distance = abs(index - displayedCurrentLineIndex)
            val targetAlpha = when {
                !isSynced -> sungColor.alpha
                isActiveLine && !wordSynced -> sungColor.alpha
                item.isBackground || isActiveLine -> focusedAlpha
                !isAutoScrollEnabled || displayedCurrentLineIndex < 0 -> 0.50f * inactiveLyricsAlphaMultiplier
                distance <= 1 -> focusedAlpha
                distance == 2 -> 0.28f * inactiveLyricsAlphaMultiplier
                distance == 3 -> 0.22f * inactiveLyricsAlphaMultiplier
                distance == 4 -> 0.16f * inactiveLyricsAlphaMultiplier
                else -> 0.12f * inactiveLyricsAlphaMultiplier
            }
            val animatedAlpha by animateFloatAsState(targetAlpha, tween(500, easing = FastOutSlowInEasing), label = "lyricsLineAlpha")
            val lineColor = expressiveAccent.copy(alpha = animatedAlpha)

            val textSize = if (item.isBackground) lyricsTextSize * 0.58f else lyricsTextSize
            val lyricStyle = TextStyle(
                fontFamily = SatoshiFontFamily,
                fontSize = textSize.sp,
                fontWeight = if (item.isBackground) FontWeight.SemiBold else FontWeight.Bold,
                lineHeight = (textSize * lyricsLineSpacing).sp,
                letterSpacing = TextUnit.Unspecified,
                textAlign = agentTextAlign,
                platformStyle = PlatformTextStyle(includeFontPadding = false),
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.None
                )
            )

            if (isSynced && effectiveWords != null && (isActiveLine || distance <= 3) && mainText != null) {
                WordLevelLyrics(
                    mainText = mainText,
                    words = effectiveWords,
                    isActiveLine = isActiveLine,
                    playbackPosition = playbackPosition,
                    lyricStyle = lyricStyle,
                    lineColor = lineColor,
                    sungColor = sungColor,
                    isBackground = item.isBackground,
                    simplifiedMotion = simplifiedMotion,
                )
            } else if (isSynced && effectiveWords == null && (isActiveLine || distance <= 3) && mainText != null) {
                LineFadeAnimation(
                    mainText = mainText,
                    isActiveLine = isActiveLine,
                    lyricStyle = lyricStyle,
                    lineColor = lineColor,
                    expressiveAccent = sungColor,
                    focusedAlpha = focusedAlpha,
                )
            } else {
                Text(
                    text = mainText ?: "",
                    style = lyricStyle.copy(color = if (isActiveLine) sungColor else lineColor),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (romanizeLyrics && enabledLanguages.isNotEmpty()) {
                subText?.let {
                    Text(
                        text = it,
                        fontFamily = lyricStyle.fontFamily,
                        fontSize = 18.sp,
                        color = expressiveAccent.copy(alpha = 0.6f),
                        textAlign = agentTextAlign,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            val transText by item.translatedTextFlow.collectAsState()
            transText?.let {
                Text(
                    text = it,
                    fontFamily = lyricStyle.fontFamily,
                    fontSize = 16.sp,
                    color = expressiveAccent.copy(alpha = 0.5f),
                    textAlign = agentTextAlign,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            providerText?.let {
                Text(
                    text = it,
                    fontFamily = lyricStyle.fontFamily,
                    fontSize = 12.sp,
                    color = expressiveAccent.copy(alpha = animatedAlpha * 0.45f),
                    textAlign = TextAlign.Left,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                )
            }
        }
    }
}

@Composable
private fun WordLevelLyrics(
    mainText: String,
    words: List<WordTimestamp>,
    isActiveLine: Boolean,
    playbackPosition: () -> Long,
    lyricStyle: TextStyle,
    lineColor: Color,
    sungColor: Color,
    isBackground: Boolean,
    simplifiedMotion: Boolean,
) {
    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    val textMeasurer = rememberTextMeasurer()
    val lineEndMs = remember(words) { words.maxOf { it.endMs } }
    val releasing by remember(lineEndMs, playbackPosition) {
        derivedStateOf { playbackPosition() in (lineEndMs + 1)..(lineEndMs + WORD_RELEASE_MS) }
    }
    val renderTiming = isActiveLine || releasing

    val graphemeClusters = remember(mainText) { mainText.toGraphemeClusters() }
    val clusterCharOffsets = remember(graphemeClusters) {
        var offset = 0
        IntArray(graphemeClusters.size) { index ->
            val start = offset
            offset += graphemeClusters[index].length
            start
        }
    }
    val (clusterWords, startsAfterSpace) = remember(mainText, words, isBackground, clusterCharOffsets) {
        val mapping = IntArray(graphemeClusters.size) { -1 }
        val startsAfterSpace = BooleanArray(words.size)
        var textCursor = 0
        var clusterCursor = 0
        words.forEachIndexed { index, word ->
            val text = word.text
                .let { if (isBackground && index == 0) it.removePrefix("(") else it }
                .let { if (isBackground && index == words.lastIndex) it.removeSuffix(")") else it }
            val start = mainText.indexOf(text, textCursor)
            if (start >= 0 && text.isNotEmpty()) {
                startsAfterSpace[index] = (textCursor until start).any { mainText[it].isWhitespace() }
                val end = start + text.length
                while (clusterCursor < mapping.size && clusterCharOffsets[clusterCursor] < end) {
                    if (clusterCharOffsets[clusterCursor] >= start) mapping[clusterCursor] = index
                    clusterCursor++
                }
                textCursor = end
            }
        }
        mapping to startsAfterSpace
    }

    val sustainSpans = remember(words, startsAfterSpace) {
        buildList {
            var first = 0
            words.forEachIndexed { index, word ->
                if (word.hasTrailingSpace || index == words.lastIndex || startsAfterSpace[index + 1]) {
                    val start = words[first].startMs
                    var end = start
                    var sungDuration = 0L
                    for (wordIndex in first..index) {
                        val part = words[wordIndex]
                        sungDuration += (part.endMs - maxOf(end, part.startMs)).coerceAtLeast(0L)
                        end = maxOf(end, part.endMs)
                    }
                    val span = LyricsSustainSpan(first, start, end, sungDuration)
                    repeat(index - first + 1) { add(span) }
                    first = index + 1
                }
            }
        }
    }
    val accentThresholdMs = remember(sustainSpans) {
        lyricsAccentThreshold(sustainSpans.distinctBy { it.firstWordIndex }.map { it.sungDurationMs })
    }
    val hasAccentedWord = remember(sustainSpans, accentThresholdMs) {
        sustainSpans.any { it.sungDurationMs > accentThresholdMs }
    }
    val liftPx = with(density) { SUSTAIN_LIFT_DP.dp.toPx() }
    val maxFeatherPx = with(density) { 10.dp.toPx() }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val maxWidthPx = constraints.maxWidth
        val layoutResult = remember(mainText, maxWidthPx, lyricStyle, textMeasurer) {
            textMeasurer.measure(
                text = mainText,
                style = lyricStyle,
                constraints = Constraints.fixedWidth(maxWidthPx),
                softWrap = true
            )
        }

        val isRtlText = remember(mainText) { mainText.containsRtl() }

        val visualLines = remember(layoutResult, textMeasurer, density, layoutDirection) {
            val paintPadding = ceil(with(density) { lyricStyle.fontSize.toPx() }).toInt().coerceAtLeast(1)
            List(layoutResult.lineCount) { lineIndex ->
                val start = layoutResult.getLineStart(lineIndex)
                val end = layoutResult.getLineEnd(lineIndex, visibleEnd = true)
                val lineLayout = textMeasurer.measure(
                    text = mainText.substring(start, end),
                    style = lyricStyle.copy(
                        textDirection = if (layoutResult.getParagraphDirection(start) == ResolvedTextDirection.Rtl) {
                            TextDirection.Rtl
                        } else {
                            TextDirection.Ltr
                        },
                    ),
                    constraints = Constraints.fixedWidth(layoutResult.size.width),
                    softWrap = false,
                    overflow = TextOverflow.Visible,
                )
                val mask = ImageBitmap(
                    width = lineLayout.size.width + paintPadding * 2,
                    height = lineLayout.size.height + paintPadding * 2,
                )
                // Paint overflow belongs to the glyph mask, never to the chosen line height.
                CanvasDrawScope().draw(
                    density = density,
                    layoutDirection = layoutDirection,
                    canvas = GraphicsCanvas(mask),
                    size = Size(mask.width.toFloat(), mask.height.toFloat()),
                ) {
                    drawText(lineLayout, topLeft = Offset(paintPadding.toFloat(), paintPadding.toFloat()), color = Color.White)
                }
                LyricsVisualLine(
                    glyphMask = mask,
                    offset = Offset(
                        x = layoutResult.getLineLeft(lineIndex) - lineLayout.getLineLeft(0) - paintPadding,
                        y = layoutResult.getLineBaseline(lineIndex) - lineLayout.getLineBaseline(0) - paintPadding,
                    ),
                )
            }
        }

        val clusterLineIndices = remember(layoutResult, clusterCharOffsets) {
            IntArray(graphemeClusters.size) { layoutResult.getLineForOffset(clusterCharOffsets[it]) }
        }
        val clusterBounds = remember(layoutResult, clusterCharOffsets) {
            Array(graphemeClusters.size) { layoutResult.getBoundingBox(clusterCharOffsets[it]) }
        }

        val glyphRuns = remember(visualLines, clusterLineIndices, clusterBounds, graphemeClusters, clusterWords) {
            val cellsByLine = Array(visualLines.size) { mutableListOf<LyricsGlyphCell>() }
            clusterBounds.forEachIndexed { clusterIndex, bounds ->
                cellsByLine[clusterLineIndices[clusterIndex]].add(
                    LyricsGlyphCell(
                        clusterIndex = clusterIndex,
                        left = minOf(bounds.left, bounds.right),
                        right = maxOf(bounds.left, bounds.right),
                        isWhitespace = graphemeClusters[clusterIndex].all { it.isWhitespace() },
                    )
                )
            }
            buildList<LyricsGlyphRun> {
                cellsByLine.forEachIndexed { row, cells ->
                    val line = visualLines[row]
                    val clips = lyricsGlyphClips(cells, line.offset.x, line.offset.x + line.size.width)
                    var start = 0
                    while (start < clips.size) {
                        val wordIndex = clusterWords[clips[start].clusterIndex]
                        var end = start + 1
                        while (end < clips.size && clusterWords[clips[end].clusterIndex] == wordIndex) end++
                        add(LyricsGlyphRun(row, wordIndex, clips.subList(start, end)))
                        start = end
                    }
                }
            }
        }

        val wordGeometry = remember(clusterWords, clusterBounds, clusterLineIndices, words.size) {
            val boundsByWord = List(words.size) { mutableMapOf<Int, Pair<Float, Float>>() }
            for (clusterIndex in clusterWords.indices) {
                val wordIndex = clusterWords[clusterIndex]
                if (wordIndex < 0) continue
                val row = clusterLineIndices[clusterIndex]
                val bounds = clusterBounds[clusterIndex]
                val fragments = boundsByWord[wordIndex]
                val previous = fragments[row]
                fragments[row] = minOf(bounds.left, bounds.right, previous?.first ?: bounds.left) to
                    maxOf(bounds.left, bounds.right, previous?.second ?: bounds.right)
            }
            boundsByWord.map(::lyricsWordGeometry)
        }

        val useDepth = !simplifiedMotion && hasAccentedWord
        // The highlight follows syllable timing, while depth travels across the written word.
        val waveGeometry = remember(wordGeometry, sustainSpans) {
            wordGeometry.indices
                .groupBy { sustainSpans[it].firstWordIndex }
                .mapValues { (_, indices) ->
                    val bounds = indices.flatMap { wordGeometry[it].fragments.entries }
                        .groupBy({ it.key }, { it.value })
                        .mapValues { (_, fragments) ->
                            fragments.minOf { it.left } to fragments.maxOf { it.left + it.width }
                        }
                    lyricsWordGeometry(bounds)
                }
        }
        val wavePositions = remember(waveGeometry, clusterWords, layoutResult, sustainSpans) {
            FloatArray(clusterWords.size) { index ->
                val wordIndex = clusterWords[index]
                if (wordIndex < 0) return@FloatArray 0f
                val wave = waveGeometry.getValue(sustainSpans[wordIndex].firstWordIndex)
                val fragment = wave.fragments.getValue(clusterLineIndices[index])
                val center = clusterBounds[index].center.x
                val distance = if (layoutResult.getBidiRunDirection(clusterCharOffsets[index]) ==
                    ResolvedTextDirection.Rtl
                ) {
                    fragment.left + fragment.width - center
                } else center - fragment.left
                ((fragment.offset + distance) / wave.width).coerceIn(0f, 1f)
            }
        }

        fun DrawScope.drawKaraokeGlyphs(glowOnly: Boolean = false) {
            if (mainText.isEmpty()) return
            if (!renderTiming) {
                if (!glowOnly) drawText(layoutResult, color = lineColor)
                return
            }

            val position = playbackPosition()
            val afterLine = ((position - lineEndMs).toFloat() / WORD_RELEASE_MS).coerceIn(0f, 1f)
            val brightColor = if (isActiveLine) sungColor else lerp(sungColor, lineColor, smoothstep(afterLine))
            val progressByWord = FloatArray(words.size) { index ->
                val word = words[index]
                ((position - word.startMs).toFloat() /
                    (word.endMs - word.startMs).coerceAtLeast(1L)).coerceIn(0f, 1f)
            }
            val depthBySpan = FloatArray(words.size)
            if (useDepth) sustainSpans.forEachIndexed { index, span ->
                if (index == span.firstWordIndex) {
                    depthBySpan[index] = lyricsWordDepth(
                        position, span.startMs, span.endMs, span.sungDurationMs, accentThresholdMs,
                    )
                }
            }

            for ((row, wordIndex, glyphs) in glyphRuns) {
                val line = visualLines[row]
                val left = glyphs.first().left
                val right = glyphs.last().right
                if (wordIndex < 0) {
                    if (!glowOnly) {
                        clipRect(left, line.top, right, line.bottom) {
                            drawLyricsGlyphs(line, color = lineColor)
                        }
                    }
                    continue
                }

                val span = sustainSpans[wordIndex]
                val wordDepth = depthBySpan[span.firstWordIndex]
                val progress = progressByWord[wordIndex]
                if (glowOnly && (wordDepth <= GLOW_MIN_DEPTH || progress <= 0f)) continue
                val geometry = wordGeometry[wordIndex]
                val fragment = geometry.fragments.getValue(row)

                val dim = if (glowOnly) Color.Transparent else lineColor
                val feather = (geometry.width * .22f).coerceIn(1f, maxFeatherPx)
                val front = fragment.left - fragment.offset - feather / 2f +
                    progress * (geometry.width + feather)
                val startX = front - feather / 2f
                val endX = front + feather / 2f
                fun drawSlice(sliceLeft: Float, sliceRight: Float, center: Float, depth: Float) {
                    if (glowOnly && depth <= GLOW_MIN_DEPTH) return
                    val bright = if (glowOnly) {
                        val intensity = (depth - GLOW_MIN_DEPTH) / (1f - GLOW_MIN_DEPTH)
                        sungColor.copy(alpha = intensity * SUSTAIN_GLOW_ALPHA * sungColor.alpha)
                    } else brightColor
                    val color = when {
                        progress <= 0f -> dim
                        progress >= 1f -> bright
                        isRtlText -> lerp(dim, bright, progress)
                        sliceRight <= startX -> bright
                        sliceLeft >= endX -> dim
                        else -> null
                    }
                    if (color?.alpha == 0f) return
                    withTransform({
                        if (depth > 0f) {
                            translate(top = -liftPx * depth)
                            val scale = 1f + SUSTAIN_SCALE * depth
                            scale(scale, scale, Offset(center, layoutResult.getLineBaseline(row)))
                        }
                        clipRect(sliceLeft, line.top, sliceRight, line.bottom)
                    }) {
                        drawLyricsGlyphs(
                            line = line,
                            color = color ?: bright,
                            brush = if (color == null) Brush.horizontalGradient(listOf(bright, dim), startX, endX) else null,
                        )
                    }
                }

                if (wordDepth <= 0f) {
                    drawSlice(left, right, 0f, 0f)
                } else {
                    val wordProgress = ((position - span.startMs).toFloat() /
                        (span.endMs - span.startMs).coerceAtLeast(1L)).coerceIn(0f, 1f)
                    for (glyph in glyphs) {
                        val center = clusterBounds[glyph.clusterIndex].center.x
                        val depth = wordDepth * lyricsLetterWave(wordProgress, wavePositions[glyph.clusterIndex])
                        drawSlice(glyph.left, glyph.right, center, depth)
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(with(density) { layoutResult.size.height.toDp() })
        ) {
            if (renderTiming && useDepth &&
                android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S
            ) {
                val glowRadius = with(density) { 7.dp.toPx() }
                val glowBlur = remember(glowRadius) {
                    android.graphics.RenderEffect.createBlurEffect(
                        glowRadius, glowRadius, android.graphics.Shader.TileMode.DECAL,
                    ).asComposeRenderEffect()
                }
                Canvas(
                    modifier = Modifier.matchParentSize().graphicsLayer { renderEffect = glowBlur },
                ) { drawKaraokeGlyphs(glowOnly = true) }
            }
            Canvas(modifier = Modifier.matchParentSize().graphicsLayer(clip = false)) {
                drawKaraokeGlyphs()
            }
        }
    }
}

@Composable
private fun LineFadeAnimation(
    mainText: String,
    isActiveLine: Boolean,
    lyricStyle: TextStyle,
    lineColor: Color,
    expressiveAccent: Color,
    focusedAlpha: Float,
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()

    var elapsedMs by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isActiveLine, mainText) {
        if (isActiveLine) {
            val startTime = System.currentTimeMillis()
            while (isActive) {
                withFrameMillis {
                    elapsedMs = System.currentTimeMillis() - startTime
                }
                if (elapsedMs >= 350L) break
            }
        } else {
            elapsedMs = 0L
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val maxWidthPx = constraints.maxWidth
        val layoutResult = remember(mainText, maxWidthPx, lyricStyle, textMeasurer) {
            textMeasurer.measure(
                text = mainText,
                style = lyricStyle,
                constraints = Constraints(minWidth = maxWidthPx, maxWidth = maxWidthPx),
                softWrap = true
            )
        }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(with(density) { layoutResult.size.height.toDp() })
                .graphicsLayer(clip = false)
        ) {
            if (!isActiveLine || elapsedMs == 0L) {
                drawText(layoutResult, color = lineColor)
                return@Canvas
            }

            val progress = easeOutCubic((elapsedMs / 350f).coerceIn(0f, 1f))
            val alpha = focusedAlpha + (expressiveAccent.alpha - focusedAlpha) * progress
            drawText(layoutResult, color = expressiveAccent.copy(alpha = alpha))
        }
    }
}
