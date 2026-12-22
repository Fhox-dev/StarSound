package com.metrolist.music.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.metrolist.music.R
import com.metrolist.music.data.remote.ChartRankMovement

/** Android adapter for localized rank-change announcements and drawable resources. */
@Composable
fun StarSoundFolioRankedSongRow(
    rank: Int,
    maxRank: Int = 100,
    modifier: Modifier = Modifier,
    movement: ChartRankMovement? = null,
    content: @Composable () -> Unit,
) {
    val movementDescription = when (movement) {
        ChartRankMovement.UP -> stringResource(R.string.new_charts_rank_up)
        ChartRankMovement.DOWN -> stringResource(R.string.new_charts_rank_down)
        ChartRankMovement.NEW -> stringResource(R.string.new_charts_rank_new)
        null -> null
    }
    SharedRankedSongRow(
        rank = rank,
        maxRank = maxRank,
        modifier = modifier,
        movement = movement,
        movementDescription = movementDescription,
        upIcon = if (movement == ChartRankMovement.UP) painterResource(R.drawable.expand_less) else null,
        downIcon = if (movement == ChartRankMovement.DOWN) painterResource(R.drawable.expand_more) else null,
    ) {
        CompositionLocalProvider(LocalItemHorizontalPadding provides false, content = content)
    }
}
