package com.metrolist.music.ui.screens.search

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.metrolist.music.R
import com.metrolist.music.discovery.HomeArtistMix
import com.metrolist.music.discovery.RapDiscovery
import com.metrolist.music.navigation.AppRoutes
import com.metrolist.music.ui.component.ArtistMixArtwork
import com.metrolist.music.ui.component.StarSoundFolio
import com.metrolist.music.ui.component.rememberStarSoundFolioFlingBehavior
import java.time.LocalDate

@Composable
internal fun RapDiscoveryRows(navController: NavController, useIrideStyle: Boolean) {
    val day = LocalDate.now()
    var retry by remember(day) { mutableIntStateOf(0) }
    val artists by produceState<List<RapDiscovery.Card>?>(null, day, retry) {
        value = null
        value = RapDiscovery.artists(day)
    }
    Column(Modifier.fillMaxWidth().padding(bottom = 20.dp)) {
        SearchSectionTitle("In primo piano", useIrideStyle)
        DiscoveryRow(navController, RapDiscovery.featured(day), featured = true)
        SearchSectionTitle("Viaggia nel tempo", useIrideStyle)
        DiscoveryRow(navController, RapDiscovery.years(day))
        SearchSectionTitle("Dentro gli artisti", useIrideStyle)
        if (artists == null) {
            Text("Selezione degli artisti…", Modifier.padding(horizontal = 20.dp))
        } else {
            DiscoveryRow(navController, artists.orEmpty())
            if (artists.orEmpty().size < 4) {
                TextButton(onClick = { retry++ }, modifier = Modifier.padding(horizontal = 12.dp)) {
                    Text("Dati insufficienti per quattro artisti · Riprova")
                }
            }
        }
    }
}

@Composable
private fun DiscoveryRow(navController: NavController, cards: List<RapDiscovery.Card>, featured: Boolean = false) {
    LazyRow(
        modifier = searchResultBackPullModifier(),
        contentPadding = PaddingValues(horizontal = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        flingBehavior = rememberStarSoundFolioFlingBehavior(),
    ) {
        items(cards, key = { it.id }) { card ->
            val artist = card.artist
            val side = if (featured) 164.dp else 144.dp
            val shape = StarSoundFolio.ControlsShape
            val modifier = Modifier.width(side).clip(shape).clickable {
                navController.navigate(AppRoutes.localPlaylist(card.id))
            }
            if (artist != null) {
                Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ArtistMixArtwork(HomeArtistMix(artist, emptyList()), Modifier.size(side), homeShelf = true)
                    Text(stringResource(R.string.artist_best_tracks_title, artist.name), style = MaterialTheme.typography.titleSmall)
                }
            } else {
                Column(
                    modifier.border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f), shape)
                        .heightIn(min = if (featured) 112.dp else 84.dp).padding(14.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(card.title, style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}
