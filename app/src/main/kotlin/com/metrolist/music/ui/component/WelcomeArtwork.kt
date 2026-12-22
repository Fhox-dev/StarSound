package com.metrolist.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import com.metrolist.music.discovery.artistMixAccent
import com.metrolist.music.discovery.cachedArtistMixAccent
import com.metrolist.music.discovery.rememberWelcomePlaylist
import com.metrolist.music.ui.theme.CollectionArtworkShape
import com.metrolist.music.ui.utils.irideArtworkOverlayBorder
import com.metrolist.music.ui.utils.resize

/** The same portrait as Search, framed by four other artists and four album covers. */
@Composable
internal fun WelcomeArtwork(id: String, modifier: Modifier) {
    val playlist = rememberWelcomePlaylist(id)
    val context = LocalContext.current
    var portraitLoaded by remember(playlist?.portrait) { mutableStateOf(false) }
    BoxWithConstraints(modifier.background(IrideArtworkPlaceholderColor).starSoundFolioArtworkBorder(CollectionArtworkShape)) {
        if (playlist == null) return@BoxWithConstraints
        val portraitSource = playlist.portrait
        val portrait = portraitSource.resize(256, 256)
        val accent by produceState(cachedArtistMixAccent(portraitSource), portraitSource) {
            value = artistMixAccent(context, portraitSource)
        }
        val tint = if (portraitLoaded) accent?.let { Color(it) } ?: IrideArtworkPlaceholderColor else IrideArtworkPlaceholderColor
        val side = maxWidth
        val images = remember(playlist) {
            val sleeves = playlist.tracks.filter { it.album != null }.distinctBy { it.thumbnail }.take(4)
            playlist.guests.map { it.resize(256, 256) } + sleeves.map { it.thumbnail.resize(256, 256) }
        }
        @Composable
        fun disc(url: String, x: Float, y: Float, diameter: Float, isLead: Boolean = false) {
            var imageLoaded by remember(url) { mutableStateOf(false) }
            AsyncImage(
                model = url.resize(256, 256), contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.offset(side * (x - diameter / 2), side * (y - diameter / 2))
                    .size(side * diameter).clip(CircleShape).background(IrideArtworkPlaceholderColor)
                    .then(
                        if (imageLoaded) Modifier.irideArtworkOverlayBorder(
                            side * 0.006f,
                            Color.White.copy(alpha = 0.33f),
                            CircleShape,
                        ) else Modifier,
                    ),
                onSuccess = {
                    imageLoaded = true
                    if (isLead) portraitLoaded = true
                },
            )
        }
        val positions = listOf(
            0.13f to 0.13f, 0.87f to 0.13f, 0.13f to 0.87f, 0.87f to 0.87f,
            0.50f to 0.105f, 0.50f to 0.895f, 0.105f to 0.50f, 0.895f to 0.50f,
        )
        Box(Modifier.matchParentSize()) {
            if (portraitLoaded) {
                images.forEachIndexed { index, url ->
                    val (x, y) = positions[index]
                    disc(url, x, y, if (index < 4) 0.56f else 0.44f)
                }
            }
            if (portraitLoaded) {
                Box(Modifier.matchParentSize().background(Brush.horizontalGradient(
                    listOf(tint.copy(alpha = 0.76f), Color.Black.copy(alpha = 0.24f), Color.Black.copy(alpha = 0.48f)),
                )))
            }
        }
        disc(portrait, 0.50f, 0.485f, 0.74f, isLead = true)
    }
}
