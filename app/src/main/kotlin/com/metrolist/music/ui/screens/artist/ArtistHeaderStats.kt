package com.metrolist.music.ui.screens.artist

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.music.ui.component.collectionStatBadge
import com.metrolist.music.ui.component.EntrancePart
import com.metrolist.music.ui.component.LocalAnimatedVisibilityScope
import com.metrolist.music.ui.component.detailItemEntrance
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.utils.IrideMotion
import java.util.Locale

private val audience = Regex(
    """(\d+(?:[.,\s\u00a0\u202f]\d+)*)[\s\u00a0\u202f]*(mila|mln|mld|milion[ei]|million|billion|thousand|[kmb])?\b""",
    RegexOption.IGNORE_CASE,
)

internal fun monthlyAudience(raw: String): String? {
    val (digits, suffix) = audience.find(raw)?.destructured ?: return null
    val scale = when (suffix.lowercase()) {
        "k", "mila", "thousand" -> 1_000
        "m", "mln", "milione", "milioni", "million" -> 1_000_000
        "b", "mld", "billion" -> 1_000_000_000
        else -> 1
    }
    val count = if (scale == 1) digits.filter(Char::isDigit).toDoubleOrNull()
        else digits.replace(',', '.').toDoubleOrNull()?.times(scale)
    if (count == null || !count.isFinite()) return null
    val unit = when {
        count >= 1e9 -> 1e9 to "B"
        count >= 1e6 -> 1e6 to "M"
        count >= 1e3 -> 1e3 to "K"
        else -> return count.toLong().toString()
    }
    return String.format(Locale.US, "%.1f", count / unit.first).removeSuffix(".0") + unit.second
}

@Composable
internal fun ArtistHeaderStats(listeners: String?, genres: List<String>, reducedMotion: Boolean) {
    val count = remember(listeners) { listeners?.let(::monthlyAudience) }
    ArtistStatLine(count?.let { "$it monthly listeners" }, badge = true, reducedMotion = reducedMotion)
    ArtistStatLine(genres.joinToString(" • ").ifBlank { null }, badge = false, reducedMotion = reducedMotion)
}

@Composable
private fun ArtistStatLine(value: String?, badge: Boolean, reducedMotion: Boolean) {
    // Measure warm data at full size on the first frame. Only late data needs to make space.
    val navigation = LocalAnimatedVisibilityScope.current?.transition
    val readyOnEntry = remember { value != null }
    val opening = remember(value != null) {
        readyOnEntry || navigation?.currentState == EnterExitState.PreEnter
    }
    val ease = IrideMotion.EaseOutQuart
    AnimatedContent(
        targetState = value,
        modifier = if (opening && !reducedMotion) {
            Modifier.detailItemEntrance(if (badge) EntrancePart.Controls else EntrancePart.Heading)
        } else Modifier,
        contentAlignment = Alignment.TopCenter,
        transitionSpec = {
            when {
                reducedMotion -> (EnterTransition.None togetherWith ExitTransition.None).using(null)
                initialState != null -> fadeIn(tween(160)) togetherWith fadeOut(tween(100))
                else -> {
                    val entrance = if (opening) {
                        EnterTransition.None
                    } else if (badge) {
                        scaleIn(tween(300, easing = ease), initialScale = 0.91f)
                    } else {
                        slideInVertically(tween(320, easing = ease)) { it / 2 }
                    }
                    val reveal = if (opening) entrance else fadeIn(tween(210)) + entrance
                    (reveal togetherWith ExitTransition.None)
                        .using(SizeTransform { _, _ -> tween(280, easing = ease) })
                }
            }
        },
        label = if (badge) "artistAudience" else "artistTrackGenres",
    ) { text ->
        if (text != null) {
            Text(
                text = text,
                modifier = Modifier.padding(top = 3.dp).then(if (badge) Modifier.collectionStatBadge() else Modifier),
                fontFamily = IBMPlexMonoFontFamily,
                fontWeight = if (badge) FontWeight.Bold else FontWeight.SemiBold,
                fontSize = if (badge) 15.sp else 12.sp,
                lineHeight = if (badge) 20.sp else 16.sp,
                color = Color.White.copy(alpha = if (badge) 0.88f else 0.62f),
                textAlign = TextAlign.Center,
            )
        }
    }
}
