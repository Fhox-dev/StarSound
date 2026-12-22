package com.metrolist.music.ui.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import android.content.Intent
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.metrolist.music.LocalDatabase
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.ui.component.LocalMenuState
import com.metrolist.music.ui.component.StarSoundFolioContextMenu
import com.metrolist.music.ui.component.folioMenuAction
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import com.metrolist.music.R
import com.metrolist.music.data.remote.HomeChart
import com.metrolist.music.discovery.HomeArtistMix
import com.metrolist.music.ui.component.ArtistMixArtwork
import com.metrolist.music.navigation.AppRoutes
import com.metrolist.music.repository.ChartPlaylistIdentity
import com.metrolist.music.ui.component.CollectionExpansionKind
import com.metrolist.music.ui.component.GridItem
import com.metrolist.music.ui.component.StarSoundFolio
import com.metrolist.music.ui.component.StarSoundFolioSection
import com.metrolist.music.ui.component.LocalItemHorizontalPadding
import com.metrolist.music.ui.component.PlaylistArtwork
import com.metrolist.music.ui.component.SharedHomeSectionTitle
import com.metrolist.music.ui.component.SharedYouTubePlaylistRow
import com.metrolist.music.ui.component.chartCountryName
import com.metrolist.music.ui.component.starSoundFolioCombinedClickable
import com.metrolist.music.ui.component.rememberCollectionExpansionTile
import com.metrolist.music.ui.screens.playlist.chartTitle
import com.metrolist.music.viewmodels.DailyChartsHomeViewModel

internal class HomeCategory(
    val key: String,
    val contentType: String,
    val artistShelf: Boolean = false,
    val content: @Composable LazyItemScope.() -> Unit,
)

// Keep keys only. Each pass binds fresh content without moving previously published rows.
internal class StableHomeShelves {
    private val featured = listOf("home_charts", "home_artist_radios", "home_artist_top_tracks")
    private val slots = linkedSetOf<String>()

    fun contains(key: String) = key in slots

    fun arrange(rows: List<HomeCategory>): List<HomeCategory> {
        val available = rows.associateBy { it.key }
        val pending = available.values.filter { it.key !in slots }
        val artists = pending.filter { it.artistShelf }.iterator()
        val squares = pending.filterNot { it.artistShelf }
            .sortedBy { featured.indexOf(it.key).takeIf { rank -> rank >= 0 } ?: Int.MAX_VALUE }
            .iterator()
        while (squares.hasNext() || artists.hasNext()) {
            if (squares.hasNext()) slots.add(squares.next().key)
            if (artists.hasNext()) slots.add(artists.next().key)
        }
        return slots.mapNotNull { available[it] }
    }
}

@Composable
internal fun homeChartCards(viewModel: DailyChartsHomeViewModel): State<List<HomeChart>> {
    val locale = LocalConfiguration.current.locales[0]
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(viewModel, lifecycle, locale) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.browse(locale) }
    }
    return viewModel.cards.collectAsStateWithLifecycle()
}

@Composable
internal fun HomeChartsShelf(
    charts: List<HomeChart>,
    navController: NavController,
    directory: DailyChartsHomeViewModel,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val global = stringResource(R.string.new_charts_global)
    HomePlaylistShelf("home_charts", R.string.home_charts_title, charts, { it.market.code }, modifier) { chart ->
        val market = chart.market
        val title = chartTitle(market)
        if (charts.size >= 8 && chart in charts.takeLast(4)) {
            LaunchedEffect(charts.size) { directory.requestMore(charts.size) }
        }
        val menu = LocalMenuState.current
        val database = LocalDatabase.current
        HomePlaylistCard(
            longPress = {
                menu.show(anchored = true) {
                    val saved = remember(market.code) { database.playlist(ChartPlaylistIdentity.id(market)) }
                        .collectAsStateWithLifecycle(initialValue = null).value?.playlist?.bookmarkedAt != null
                    StarSoundFolioContextMenu(
                        onDismiss = menu::dismiss,
                        useSongActionPolicy = false,
                        items = listOf(
                            folioMenuAction(
                                if (saved) R.string.iride_remove_star else R.string.iride_star,
                                if (saved) R.drawable.favorite else R.drawable.favorite_border,
                                { menu.dismiss(); directory.toggleBookmark(market.code) },
                            ),
                        ),
                    )
                }
            },
            id = market.code, title = title, chartCode = market.code,
            label = chartCountryName(market.code, locale, global), count = chart.trackCount,
            open = { navController.navigate(AppRoutes.dailyChart(market.code)) },
        ) { cover ->
            PlaylistArtwork(
                title = title, playlistId = ChartPlaylistIdentity.id(market),
                modifier = cover, showBadge = false,
            )
        }
    }
}

@Composable
internal fun HomeArtistMixShelf(
    key: String,
    title: Int,
    items: List<HomeArtistMix>,
    navController: NavController,
    modifier: Modifier,
) {
    HomePlaylistShelf(key, title, items, { it.id }, modifier) { mix ->
        val mixTitle = if (mix.radio) mix.title else stringResource(R.string.artist_best_tracks_title, mix.artist.name)
        HomePlaylistCard(
            id = mix.id, title = mixTitle, count = mix.tracks.size,
            label = mixTitle,
            longPress = artistMixLongPress(mix, mixTitle),
            open = { navController.navigate(AppRoutes.artistMix(mix.id)) },
        ) { cover -> ArtistMixArtwork(mix, cover, homeShelf = true) }
    }
}

@Composable
private fun <T> HomePlaylistShelf(
    key: String,
    title: Int,
    items: List<T>,
    itemKey: (T) -> Any,
    modifier: Modifier,
    card: @Composable (T) -> Unit,
) {
    StarSoundFolioSection(sectionKey = key, modifier = modifier) {
        SharedHomeSectionTitle(title = stringResource(title))
        CompositionLocalProvider(LocalItemHorizontalPadding provides false) {
            SharedYouTubePlaylistRow(
                items = items, key = itemKey, contentPadding = StarSoundFolio.HorizontalPadding, itemContent = card,
            )
        }
    }
}

@Composable
private fun HomePlaylistCard(
    id: String,
    title: String,
    label: String,
    count: Int,
    chartCode: String? = null,
    longPress: (() -> Unit)? = null,
    open: () -> Unit,
    artwork: @Composable (Modifier) -> Unit,
) {
    val (tap, cover) = rememberCollectionExpansionTile(
        CollectionExpansionKind.Playlist, id, title = title, chartCode = chartCode, branded = true,
    )
    GridItem(
        title = label,
        subtitle = pluralStringResource(R.plurals.n_song, count, count),
        modifier = tap.starSoundFolioCombinedClickable(onClick = open, onLongClick = longPress),
        thumbnailContent = { artwork(Modifier.fillMaxSize().then(cover)) },
    )
}

@Composable
internal fun artistMixLongPress(mix: HomeArtistMix, title: String): () -> Unit {
    val menu = LocalMenuState.current
    val database = LocalDatabase.current
    val context = LocalContext.current
    return {
        menu.show(anchored = true) {
            val saved = remember(mix.id) { database.playlist(mix.id) }
                .collectAsStateWithLifecycle(initialValue = null).value?.playlist?.bookmarkedAt != null
            StarSoundFolioContextMenu(
                onDismiss = menu::dismiss,
                useSongActionPolicy = false,
                items = listOf(
                    folioMenuAction(
                        if (saved) R.string.iride_remove_star else R.string.iride_star,
                        if (saved) R.drawable.favorite else R.drawable.favorite_border,
                        {
                            menu.dismiss()
                            database.query {
                                saveLivePlaylist(mix.id, title, mix.tracks.map { it.toMediaMetadata() }, mix.artist.url, toggle = true)
                            }
                        },
                    ),
                    folioMenuAction(R.string.share, R.drawable.share, {
                        menu.dismiss()
                        val text = mix.tracks.joinToString("\n", prefix = title + "\n") {
                            it.title + " https://music.youtube.com/watch?v=" + it.id
                        }
                        val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                        context.startActivity(Intent.createChooser(intent, title))
                    }),
                ),
            )
        }
    }
}
