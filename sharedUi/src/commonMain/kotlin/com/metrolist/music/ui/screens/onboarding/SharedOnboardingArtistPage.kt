package com.metrolist.music.ui.screens.onboarding

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.metrolist.music.ui.utils.pressScale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.music.ui.component.iridePageTitleTextStyle
import com.metrolist.music.ui.component.rubberBandOverscroll
import com.metrolist.music.ui.theme.textPrimary

@Composable
fun SharedOnboardingArtistPage(
    title: String,
    artists: List<ArtistItem>,
    artistTitle: (ArtistItem) -> String,
    selectedArtistIds: Set<String>,
    loading: Boolean,
    enabled: Boolean,
    gridState: LazyGridState,
    searchBox: @Composable (Modifier) -> Unit,
    artwork: @Composable (ArtistItem, Modifier) -> Unit,
    selectedIndicator: @Composable (Modifier) -> Unit,
    onArtistClick: (ArtistItem) -> Unit,
    actions: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = 520.dp).fillMaxSize().padding(horizontal = 28.dp, vertical = 24.dp)) {
            Text(
                title,
                style = iridePageTitleTextStyle().copy(fontSize = 46.sp, lineHeight = 48.sp, letterSpacing = (-1.4).sp),
                color = MaterialTheme.colorScheme.textPrimary,
                modifier = Modifier.padding(top = 12.dp, bottom = 16.dp).semantics { heading() },
            )
            searchBox(Modifier.padding(bottom = 8.dp))
            Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(88.dp),
                    modifier = Modifier.fillMaxSize().rubberBandOverscroll(Orientation.Vertical, gridState),
                    state = gridState,
                    overscrollEffect = null,
                    contentPadding = PaddingValues(vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(artists, key = { it.id }) { artist ->
                        val checked = artist.id in selectedArtistIds
                        val presses = androidx.compose.runtime.remember { MutableInteractionSource() }
                        Column(
                            Modifier.fillMaxWidth().pressScale(presses).toggleable(
                                value = checked, interactionSource = presses, indication = null,
                                enabled = enabled, role = Role.Checkbox,
                            ) {
                                onArtistClick(artist)
                            },
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                artwork(artist, Modifier.size(72.dp))
                                androidx.compose.animation.AnimatedVisibility(
                                    visible = checked,
                                    modifier = Modifier.matchParentSize(),
                                    enter = scaleIn(initialScale = 0.84f) + fadeIn(),
                                    exit = scaleOut(targetScale = 0.92f) + fadeOut(),
                                ) {
                                    Box(
                                        Modifier.fillMaxSize()
                                            .background(Color.Black.copy(alpha = 0.32f), CircleShape)
                                            .border(2.dp, Color.White, CircleShape),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        selectedIndicator(Modifier.size(32.dp))
                                    }
                                }
                            }
                            Text(
                                artistTitle(artist),
                                modifier = Modifier.padding(top = 6.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.textPrimary,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
                if (loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center).size(28.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.textPrimary,
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            actions()
        }
    }
}
