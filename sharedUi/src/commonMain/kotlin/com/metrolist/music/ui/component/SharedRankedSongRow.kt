package com.metrolist.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.metrolist.music.data.remote.ChartRankMovement
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.theme.IBMPlexMonoFontFamily
import com.metrolist.music.ui.theme.textSecondary

/** Platform-neutral rank rail; platform adapters supply localized movement labels and icons. */
@Composable
fun SharedRankedSongRow(
    rank: Int,
    maxRank: Int = 100,
    modifier: Modifier = Modifier,
    movement: ChartRankMovement? = null,
    movementDescription: String? = null,
    upIcon: Painter? = null,
    downIcon: Painter? = null,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val style = TextStyle(
        fontFamily = IBMPlexMonoFontFamily,
        fontSize = IrideDesignTokens.ChartRankFontSize,
        lineHeight = IrideDesignTokens.ChartRankLineHeight,
        textAlign = TextAlign.End,
    )
    val textMeasurer = rememberTextMeasurer()
    val labelWidth = textMeasurer.measure(AnnotatedString(maxRank.toString()), style).size.width
    val rankWidth = textMeasurer.measure(AnnotatedString(rank.toString()), style).size.width
    val labelWidthDp = with(density) { labelWidth.toDp() }
    val rankWidthDp = with(density) { rankWidth.toDp() }
    val gutter = maxOf(IrideDesignTokens.ChartRankMinimumGutter, labelWidthDp + IrideDesignTokens.ChartRankGap)

    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(gutter).padding(end = IrideDesignTokens.ChartRankGap)) {
            Box(
                Modifier.align(Alignment.CenterEnd).width(rankWidthDp)
                    .height(with(density) { IrideDesignTokens.ChartRankLineHeight.toDp() } + IrideDesignTokens.ChartRankIndicatorSize * 2)
                    .semantics(mergeDescendants = true) {
                        if (movementDescription != null) stateDescription = movementDescription
                    },
            ) {
                Text(
                    text = rank.toString(),
                    style = style,
                    color = MaterialTheme.colorScheme.textSecondary,
                    maxLines = 1,
                    modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
                )
                when (movement) {
                    ChartRankMovement.UP -> upIcon?.let { painter ->
                        Icon(
                            painter = painter,
                            contentDescription = null,
                            tint = if (rank <= IrideDesignTokens.ChartRankHighlightedCount) {
                                IrideDesignTokens.ChartRankUpColor
                            } else IrideDesignTokens.ChartRankMutedColor,
                            modifier = Modifier.align(Alignment.TopCenter)
                                .requiredSize(IrideDesignTokens.ChartRankIndicatorSize),
                        )
                    }
                    ChartRankMovement.DOWN -> downIcon?.let { painter ->
                        Icon(
                            painter = painter,
                            contentDescription = null,
                            tint = IrideDesignTokens.ChartRankMutedColor,
                            modifier = Modifier.align(Alignment.BottomCenter)
                                .requiredSize(IrideDesignTokens.ChartRankIndicatorSize),
                        )
                    }
                    ChartRankMovement.NEW -> Box(
                        Modifier.align(Alignment.BottomCenter).width(rankWidthDp)
                            .height(IrideDesignTokens.ChartRankIndicatorSize),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier.size(IrideDesignTokens.ChartRankNewEntryDotSize)
                                .background(Color.White, CircleShape),
                        )
                    }
                    null -> Unit
                }
            }
        }
        Box(modifier = Modifier.weight(1f).padding(end = IrideDesignTokens.SongRowHorizontalPadding)) {
            content()
        }
    }
}
