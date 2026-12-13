package com.metrolist.music.ui.screens.charts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.metrolist.music.data.remote.ChartMarket
import com.metrolist.music.shared.ui.IrideDesignTokens

object SharedChartMarketGridPolicy {
    fun rows(markets: List<ChartMarket>): List<List<ChartMarket>> = markets.chunked(2)

    fun key(row: List<ChartMarket>): String = "charts_${row.first().code}"
}

/** Shared two-column chart catalog; localized search and chart loading remain platform adapters. */
fun LazyListScope.sharedChartMarketGrid(
    rows: List<List<ChartMarket>>,
    chartCard: @Composable RowScope.(ChartMarket) -> Unit,
) {
    items(
        items = rows,
        key = SharedChartMarketGridPolicy::key,
    ) { pair ->
        Row(
            Modifier.fillMaxWidth().padding(
                horizontal = IrideDesignTokens.FolioHorizontalPadding,
                vertical = 10.dp,
            ),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            pair.forEach { market -> chartCard(market) }
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
}

@Composable
fun SharedChartSearchEmpty(text: String) {
    Text(
        text,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = IrideDesignTokens.FolioHorizontalPadding),
    )
}
