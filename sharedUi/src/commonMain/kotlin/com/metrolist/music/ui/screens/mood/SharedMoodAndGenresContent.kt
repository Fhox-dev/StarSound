package com.metrolist.music.ui.screens.mood

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import com.metrolist.innertube.pages.MoodAndGenres
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.component.IrideSubtitlePlaceholderColor
import com.metrolist.music.ui.theme.FolioShape

/** Platform data adapters supply navigation and the localized section title. */
@Composable
fun SharedMoodAndGenresButton(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        contentAlignment = Alignment.CenterStart,
        modifier = modifier
            .height(IrideDesignTokens.MoodGenreButtonHeight)
            .clip(FolioShape(IrideDesignTokens.MoodGenreButtonCorner))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = IrideDesignTokens.MoodGenreButtonHorizontalPadding),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun SharedMoodAndGenresPlaceholder(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(IrideDesignTokens.MoodGenreButtonHeight)
            .clip(FolioShape(IrideDesignTokens.MoodGenreButtonCorner))
            .background(IrideSubtitlePlaceholderColor),
    )
}

fun LazyListScope.sharedMoodAndGenresSections(
    sections: List<MoodAndGenres>?,
    itemsPerRow: Int,
    sectionTitle: @Composable (String) -> Unit,
    rowModifier: @Composable () -> Modifier = { Modifier },
    onItemClick: (MoodAndGenres.Item) -> Unit,
) {
    require(itemsPerRow > 0)
    if (sections == null) {
        item(key = "mood_and_genres_shimmer") {
            Column(
                modifier = Modifier
                    .animateItem()
                    .padding(horizontal = IrideDesignTokens.MoodGenreSectionHorizontalPadding)
                    .padding(top = IrideDesignTokens.MoodGenreSectionHorizontalPadding),
            ) {
                repeat(IrideDesignTokens.MoodGenreLoadingRows) {
                    Row(Modifier.fillMaxWidth()) {
                        repeat(itemsPerRow) {
                            SharedMoodAndGenresPlaceholder(
                                Modifier.weight(1f).padding(IrideDesignTokens.MoodGenreButtonRowPadding),
                            )
                        }
                    }
                }
            }
        }
    }

    sections?.forEachIndexed { index, section ->
        item(key = "mood_and_genres_section_$index") {
            Column(
                modifier = Modifier
                    .animateItem()
                    .padding(horizontal = IrideDesignTokens.MoodGenreSectionHorizontalPadding),
            ) {
                sectionTitle(section.title)
                section.items.chunked(itemsPerRow).forEach { rowItems ->
                    Row(modifier = rowModifier()) {
                        rowItems.forEach { item ->
                            SharedMoodAndGenresButton(
                                title = item.title,
                                onClick = { onItemClick(item) },
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(IrideDesignTokens.MoodGenreButtonRowPadding),
                            )
                        }
                        repeat(itemsPerRow - rowItems.size) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
