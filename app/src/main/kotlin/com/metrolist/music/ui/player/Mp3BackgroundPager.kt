package com.metrolist.music.ui.player

import androidx.compose.foundation.pager.PagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.metrolist.music.ui.component.GradientArtwork
import com.metrolist.music.ui.component.GradientArtworkFrame

@Stable
internal class Mp3BackgroundPager {
    var pages by mutableStateOf<Mp3BackgroundPages?>(null)
}

internal class Mp3BackgroundPages(
    val pager: PagerState,
    val rightToLeft: Boolean,
    val userScroll: () -> Boolean,
    val coverAt: (Int) -> Mp3BackgroundCover?,
)

internal data class Mp3BackgroundCover(val key: String, val url: String?, val originalUrl: String?)

@Composable
internal fun <T> rememberMp3PagerGradient(
    pages: Mp3BackgroundPages,
    transitionMillis: Int,
    artworkFor: @Composable (PlayerGradientArtwork) -> GradientArtwork<T>?,
): () -> GradientArtworkFrame<T>? {
    val pager = pages.pager
    val anchor by remember(pager) {
        derivedStateOf { pager.layoutInfo.visiblePagesInfo.firstOrNull()?.index ?: pager.settledPage }
    }
    val artwork = mutableMapOf<Any, GradientArtwork<T>>()
    // Prefetch around the first visible page, which stays fixed through the drag's midpoint.
    for (index in (anchor - 2)..(anchor + 2)) {
        val cover = pages.coverAt(index) ?: continue
        key(cover.key) {
            val page = rememberPlayerGradientArtwork(cover.url, cover.originalUrl, transitionMillis)
            artworkFor(page)?.let { artwork[cover.key] = it }
        }
    }
    val retained = remember(pager) { object { var frame: GradientArtworkFrame<T>? = null } }
    return readFrame@{
        val layout = pager.layoutInfo
        val start = layout.viewportStartOffset
        val end = layout.viewportEndOffset
        val width = layout.pageSize
        if (width <= 0) return@readFrame retained.frame
        val leading = layout.visiblePagesInfo.firstOrNull { it.offset + width > start }
            ?: return@readFrame retained.frame
        val trailing = layout.visiblePagesInfo.lastOrNull { it.offset < end } ?: leading
        // A zero-width neighbor at the edge cannot replace the last complete frame.
        if (leading.offset > start || trailing.offset + width < end) return@readFrame retained.frame
        val base = artwork[leading.key] ?: return@readFrame retained.frame
        val overlay = if (trailing.key == leading.key) null else {
            artwork[trailing.key] ?: return@readFrame retained.frame
        }
        val progress = if (overlay == null) 0f else (end - trailing.offset) / width.toFloat()
        GradientArtworkFrame(
            base = base,
            overlay = overlay,
            progress = progress.coerceIn(0f, 1f),
            revealFromLeft = pages.rightToLeft.takeIf { pages.userScroll() },
        ).also { retained.frame = it }
    }
}
