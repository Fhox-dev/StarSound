package com.metrolist.music.ui.screens.playlist

import com.metrolist.music.navigation.AppRoutes
import java.text.Collator
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import com.metrolist.music.LocalPlayerAwareWindowInsets
import com.metrolist.music.R
import com.metrolist.music.constants.ContentCountryKey
import com.metrolist.music.constants.SYSTEM_DEFAULT
import com.metrolist.music.data.remote.ChartMarket
import com.metrolist.music.data.remote.DailyChart
import com.metrolist.music.data.remote.isCurrentFor
import com.metrolist.music.repository.ChartPlaylistIdentity
import com.metrolist.music.ui.component.PlaylistArtwork
import com.metrolist.music.ui.component.CollectionExpansionKind
import com.metrolist.music.ui.component.rememberCollectionExpansionTile
import com.metrolist.music.ui.component.StarSoundFolio
import com.metrolist.music.ui.component.StarSoundFolioCollectionSearchBox
import com.metrolist.music.ui.component.gestureNavigationEnabled
import com.metrolist.music.ui.component.IridePageBackButton
import com.metrolist.music.ui.component.IridePageLayout
import com.metrolist.music.ui.component.EntrancePart
import com.metrolist.music.ui.component.detailItemEntrance
import com.metrolist.music.ui.component.SharedHomeSectionTitle
import com.metrolist.music.ui.component.collectDeferredHomeState
import com.metrolist.music.ui.component.SharedYouTubePlaylistRow
import com.metrolist.music.ui.component.chartCountryName
import com.metrolist.music.ui.component.supportsChartMarket
import com.metrolist.music.ui.screens.charts.SharedChartMarketCard
import com.metrolist.music.ui.screens.charts.SharedChartMarketGridPolicy
import com.metrolist.music.ui.screens.charts.SharedChartSearchEmpty
import com.metrolist.music.ui.screens.charts.sharedChartMarketGrid
import com.metrolist.music.utils.rememberPreference
import com.metrolist.music.viewmodels.ChartDirectoryViewModel
import java.util.Locale
import kotlinx.coroutines.delay

internal fun isCurrentChart(chart: DailyChart): Boolean = runCatching {
    chart.isCurrentFor(ChartMarket(chart.marketCode))
}.getOrDefault(false)

@Composable
private fun homeChartMarkets(viewModel: ChartDirectoryViewModel): List<ChartMarket> {
    val catalog by viewModel.catalog.collectDeferredHomeState("chart_catalog") { it.markets.isNotEmpty() }
    val region = rememberChartRegion()
    return remember(catalog.markets, region) {
        listOf(region, "global", "us", "br", "gb", "de", "mx", "fr", "in", "jp")
            .distinct().mapNotNull { code -> catalog.markets.find { it.code == code && supportsChartMarket(code) } }
    }
}

@Composable
fun PreloadHomeCharts(viewModel: ChartDirectoryViewModel = hiltViewModel()) {
    val candidates = homeChartMarkets(viewModel)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, viewModel, candidates) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                viewModel.refresh()
                candidates.forEach { viewModel.checkMarket(it) }
                delay(60_000)
            }
        }
    }
}

@Composable
fun NewReleaseChartsShelf(
    navController: NavController,
    viewModel: ChartDirectoryViewModel = hiltViewModel(),
    preload: Boolean = true,
) {
    if (preload) PreloadHomeCharts(viewModel)
    val charts by viewModel.charts.collectDeferredHomeState("charts") { entries ->
        entries.values.any { !it.sourceMissing && it.chart?.let(::isCurrentChart) == true }
    }
    val candidates = homeChartMarkets(viewModel)
    val available = remember(candidates, charts) {
        candidates.filter { market ->
            charts[market.code]?.let { !it.sourceMissing && it.chart?.let(::isCurrentChart) == true } == true
        }
    }
    if (available.isNotEmpty()) {
        com.metrolist.music.ui.component.StarSoundFolioSection(sectionKey = "home_charts") {
            SharedHomeSectionTitle(stringResource(R.string.new_charts_title), showNavigationArrow = true,
                onClick = { navController.navigate(AppRoutes.AllCharts) })
            SharedYouTubePlaylistRow(available, key = { it.code }, contentPadding = StarSoundFolio.HorizontalPadding) { market ->
                ChartCard(market,
                    onClick = { navController.navigate(AppRoutes.newReleasesChart(market.code)) }, modifier = Modifier.width(172.dp))
            }
        }
    }
}

@Composable
fun AllChartsScreen(navController: NavController, viewModel: ChartDirectoryViewModel = hiltViewModel()) {
    val catalog by viewModel.catalog.collectAsStateWithLifecycle()
    val charts by viewModel.charts.collectAsStateWithLifecycle()
    val discovered by viewModel.discovered.collectAsStateWithLifecycle()
    val checking by viewModel.checking.collectAsStateWithLifecycle()
    val region = rememberChartRegion()
    var query by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(TextFieldValue()) }
    val focusRequester = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val locale = LocalConfiguration.current.locales[0]
    val globalLabel = stringResource(R.string.new_charts_global)
    val candidates = remember(catalog.markets, region, query.text, locale, globalLabel) {
        val collator = Collator.getInstance(locale)
        catalog.markets.filter { supportsChartMarket(it.code) }.sortedWith(compareBy<ChartMarket> {
            when (it.code) { region -> 0; "global" -> 1; else -> 2 }
        }.thenComparator { a, b ->
            collator.compare(chartCountryName(a.code, locale, globalLabel), chartCountryName(b.code, locale, globalLabel))
        }).filter {
            chartCountryName(it.code, locale, globalLabel).contains(query.text.trim(), ignoreCase = true) ||
                it.code.equals(query.text.trim(), ignoreCase = true)
        }
    }
    val available = candidates.filter { market ->
        charts[market.code]?.let { !it.sourceMissing && it.chart?.let(::isCurrentChart) == true } == true
    }
    val rows = SharedChartMarketGridPolicy.rows(available)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, viewModel, candidates, discovered) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                viewModel.refresh()
                candidates.filter { it.code in discovered }.filter { market ->
                    charts[market.code]?.let { !it.sourceMissing && it.chart?.let(::isCurrentChart) != true } == true
                }.forEach { viewModel.checkMarket(it) }
                delay(60_000)
            }
        }
    }
    LaunchedEffect(lifecycle, viewModel, rows) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val visible = listState.layoutInfo.visibleItemsInfo.map { it.key }.toSet()
                rows.filter { "charts_${it.first().code}" in visible }.flatten().forEach { viewModel.checkMarket(it) }
                delay(60_000)
            }
        }
    }
    IridePageLayout(
        title = stringResource(R.string.new_charts_all), state = listState, showTopBar = true,
        navigationIcon = if (gestureNavigationEnabled()) null else ({ IridePageBackButton(navController) }),
        bottomPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues().calculateBottomPadding() + 24.dp,
    ) {
        item(key = "chart_search") {
            StarSoundFolioCollectionSearchBox(query, onQueryChange = { query = it },
                placeholderText = stringResource(R.string.new_charts_search), focusRequester = focusRequester,
                onFocusChanged = {}, onSearch = { focusManager.clearFocus() }, onClear = { query = TextFieldValue() },
                modifier = Modifier.padding(horizontal = StarSoundFolio.HorizontalPadding, vertical = 8.dp))
        }
        sharedChartMarketGrid(rows) { market ->
            ChartCard(
                market,
                onClick = { navController.navigate(AppRoutes.newReleasesChart(market.code)) },
                modifier = Modifier.weight(1f).detailItemEntrance(EntrancePart.Card),
            )
        }
        if (candidates.any { it.code !in discovered }) {
            item(key = "chart_discovery") {
                LaunchedEffect(candidates, discovered, checking) {
                    if (checking.isEmpty()) viewModel.discoverNext(candidates)
                }
                Spacer(Modifier.height(24.dp))
            }
        }
        if (available.isEmpty() && candidates.all { it.code in discovered } && checking.isEmpty() && query.text.isNotBlank()) {
            item(key = "chart_search_empty") {
                SharedChartSearchEmpty(stringResource(R.string.new_charts_no_results))
            }
        }
    }
}

@Composable
private fun rememberChartRegion(): String {
    val country by rememberPreference(ContentCountryKey, SYSTEM_DEFAULT)
    return remember(country, Locale.getDefault()) {
        val preferred = country.takeUnless { it.equals("system", true) || it == SYSTEM_DEFAULT } ?: Locale.getDefault().country
        preferred.lowercase(Locale.ROOT).takeIf { it in Locale.getISOCountries().map { code -> code.lowercase(Locale.ROOT) } } ?: "us"
    }
}

@Composable
private fun ChartCard(market: ChartMarket, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val title = chartTitle(market)
    val (tap, cover) = rememberCollectionExpansionTile(
        CollectionExpansionKind.Playlist, market.code, title = title, chartCode = market.code,
    )
    SharedChartMarketCard(
        title = title,
        onClick = onClick,
        modifier = tap.then(modifier),
        coverModifier = cover,
    ) { artworkModifier ->
        PlaylistArtwork(
            title = title,
            playlistId = ChartPlaylistIdentity.id(market),
            modifier = artworkModifier,
            showBadge = false,
        )
    }
}
