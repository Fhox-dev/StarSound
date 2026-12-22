/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.component

import android.icu.text.BreakIterator
import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material3.Text
import com.metrolist.music.ui.utils.rememberReducedMotion
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

internal fun irideTypewriterStepMillis(characterCount: Int): Long =
    minOf(26L, 700L / characterCount.coerceAtLeast(1)).coerceAtLeast(1L)
private const val CURSOR_BLINKS_AT_END = 2

/** [ends] contains UTF-16 offsets after each complete grapheme. */
internal suspend fun typeArtistName(ends: List<Int>, reveal: (Int) -> Unit) {
    if (ends.isEmpty()) return
    val duration = (ends.size * 28L).coerceIn(145L, 325L)
    val start = withFrameMillis { it }
    var count = 0
    while (count < ends.size) {
        val elapsed = withFrameMillis { it } - start
        // Even a slow first frame should show a partial name before the final line.
        val limit = if (count == 0 && ends.size > 1) ends.size - 1 else ends.size
        count = (elapsed * ends.size / duration).toInt().coerceIn(0, limit)
        if (count > 0) reveal(ends[count - 1])
    }
}

/**
 * Types [text] out one character at a time, with a block cursor riding the last character.
 *
 * The hero moment of a screen, so at most one per screen — everything else in the Iride motion
 * vocabulary reveals with [com.metrolist.music.ui.utils.revealMask] instead. IBM Plex Mono makes this
 * work: a monospace face means no character is wider than another, so nothing shuffles as the line
 * grows.
 *
 * **No reflow, ever.** The full string is always laid out; the untyped tail is simply drawn
 * transparent. So the block occupies its final size from the first frame — critical here, because
 * the artist header is bottom-anchored and a line-count change mid-animation would shove the whole
 * page. It also means the cursor sits at exactly the right glyph boundary.
 *
 * With [onTyped], the artist title waits for the page to become visible and briefly holds the
 * completed name before allowing the logo to appear. Other titles end with a blinking cursor.
 *
 * @param resetKey retypes when it changes. Defaults to [text]; pass a stable id (an artist id) to
 *   keep the animation from replaying when the same screen recomposes with equal text.
 * @param animate false draws the finished line immediately. Deliberately **not** a key of the
 *   typing effect: a caller flipping it to false the moment the line is done (because the screen has
 *   already landed and must not retype when this composable is disposed and brought back) must not
 *   cut the animation short while it is still running.
 */
@Composable
fun TypewriterText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    resetKey: Any? = text,
    animate: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    textAlign: TextAlign = TextAlign.Start,
    onTyped: (() -> Unit)? = null,
) {
    val reducedMotion = rememberReducedMotion()
    val transition = LocalAnimatedVisibilityScope.current?.transition
    var typed by remember(resetKey, text) { mutableIntStateOf(if (animate && !reducedMotion) 0 else text.length) }
    var cursorVisible by remember(resetKey, text) { mutableStateOf(false) }
    var layout by remember(text) { mutableStateOf<TextLayoutResult?>(null) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(resetKey, reducedMotion, text) {
        if (reducedMotion || !animate || text.isBlank()) {
            typed = text.length
            cursorVisible = false
            if (reducedMotion && text.isNotBlank()) onTyped?.invoke()
            return@LaunchedEffect
        }
        typed = 0
        if (onTyped != null) {
            // A cached name can be ready before the portrait has expanded into the page.
            snapshotFlow {
                visible && layout != null &&
                    (transition == null || transition.currentState == EnterExitState.Visible)
            }.first { it }
            val breaks = BreakIterator.getCharacterInstance().apply { setText(text) }
            val ends = buildList {
                var end = breaks.next()
                while (end != BreakIterator.DONE) {
                    add(end)
                    end = breaks.next()
                }
            }
            cursorVisible = true
            typeArtistName(ends) { typed = it }
            delay(110)
            cursorVisible = false
            onTyped()
            return@LaunchedEffect
        }
        cursorVisible = true
        val step = irideTypewriterStepMillis(text.length)
        repeat(text.length) {
            delay(step)
            typed++
        }
        repeat(CURSOR_BLINKS_AT_END) {
            delay(IrideTypewriterCursorBlinkMillis)
            cursorVisible = false
            delay(IrideTypewriterCursorBlinkMillis)
            cursorVisible = true
        }
        delay(IrideTypewriterCursorBlinkMillis)
        cursorVisible = false
    }

    val annotated = remember(text, typed, color) {
        buildAnnotatedString {
            withStyle(SpanStyle(color = color)) { append(text.take(typed)) }
            withStyle(SpanStyle(color = Color.Transparent)) { append(text.drop(typed)) }
        }
    }

    val visibility = if (onTyped == null || !animate || reducedMotion) Modifier else {
        Modifier.onGloballyPositioned { visible = !it.boundsInWindow().isEmpty }
    }
    Box(modifier = modifier.then(visibility)) {
        Text(
            text = annotated,
            style = style,
            maxLines = maxLines,
            overflow = overflow,
            textAlign = textAlign,
            onTextLayout = { layout = it },
            modifier = Modifier.fillMaxWidth().drawWithContent {
                drawContent()
                val result = layout
                if (!cursorVisible || result == null) return@drawWithContent
                val caret = runCatching { result.getCursorRect(typed) }.getOrNull()
                    ?: return@drawWithContent
                drawRect(
                    color = color,
                    topLeft = caret.topLeft,
                    size = Size(caret.height * 0.5f, caret.height),
                )
            },
        )
    }
}
