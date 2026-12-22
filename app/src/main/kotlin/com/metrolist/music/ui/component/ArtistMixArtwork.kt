package com.metrolist.music.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.painterResource
import com.metrolist.music.R
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.compositeOver
import com.metrolist.music.discovery.artistMixAccent
import com.metrolist.music.discovery.cachedArtistMixAccent
import com.metrolist.music.discovery.HomeMixStore
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import com.metrolist.music.discovery.HomeArtistMix
import com.metrolist.music.discovery.MixPortrait
import com.metrolist.music.ui.theme.CollectionArtworkShape
import com.metrolist.music.ui.theme.strokeCard
import com.metrolist.music.ui.utils.irideArtworkOverlayBorder
import com.metrolist.music.ui.utils.resize

/** The wordmark and playlist glyph are drawn separately during expansion. */
@Composable
internal fun ArtistMixArtwork(
    mix: HomeArtistMix,
    modifier: Modifier,
    homeShelf: Boolean = false,
) {
    val context = LocalContext.current
    val portrait = mix.artist.url
    var leadPortraitLoaded by remember(portrait) { mutableStateOf(false) }
    // Only the lead portrait may supply the gradient, including for previously cached mixes.
    val accent by produceState(cachedArtistMixAccent(portrait), portrait) {
        value = cachedArtistMixAccent(portrait) ?: artistMixAccent(context, portrait)
    }
    val base = IrideArtworkPlaceholderColor
    val pigment = if (leadPortraitLoaded) accent?.let { Color(it) } ?: base else base
    val background = if (leadPortraitLoaded) {
        Modifier.background(base).irideBackgroundGrain()
            .irideArtworkGradient(pigment, mix.artist.name.sumOf { it.code } % 3)
    } else Modifier.background(base)
    val shape = CollectionArtworkShape
    BoxWithConstraints(modifier.clip(shape).starSoundFolioArtworkBorder(shape)) {
        Box(Modifier.matchParentSize().then(background))
        val side = maxWidth
        val stroke = MaterialTheme.colorScheme.strokeCard
        val width = maxOf(StarSoundFolio.PanelBorderWidth, side * 0.0065f)
        fun circle(x: Float, y: Float, diameter: Float, bordered: Boolean = true) =
            Modifier.offset(side * x, side * y).size(side * diameter)
                .then(
                    if (bordered) Modifier.irideArtworkOverlayBorder(
                        width,
                        stroke.copy(alpha = maxOf(stroke.alpha, 0.28f)),
                        CircleShape,
                    ) else Modifier,
                )
                .clip(CircleShape)

        @Composable
        fun portrait(artist: MixPortrait, x: Float, y: Float, diameter: Float, isLead: Boolean = false) {
            var imageLoaded by remember(artist.url) { mutableStateOf(false) }
            AsyncImage(
                model = artist.url.resize(320, 320), contentDescription = null, contentScale = ContentScale.Crop,
                modifier = circle(x, y, diameter, bordered = imageLoaded).background(IrideArtworkPlaceholderColor),
                onSuccess = {
                    imageLoaded = true
                    if (isLead) leadPortraitLoaded = true
                },
            )
        }

        @Composable
        fun symbol(icon: Int, x: Float, y: Float, diameter: Float, tilt: Float = 0f) {
            Box(
                modifier = circle(x, y, diameter).background(pigment.copy(alpha = 0.50f).compositeOver(base)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painterResource(icon), contentDescription = null, tint = OfficialPlaylistIconTint,
                    modifier = Modifier.size(side * diameter * 0.63f).rotate(tilt),
                )
            }
        }

        if (mix.radio) {
            val profileInset = if (homeShelf) 0.075f else 0.055f
            val leadDiameter = if (homeShelf) 0.64f else 0.66f
            val guestDiameter = if (homeShelf) 0.28f else 0.30f
            val guestX = 1f - profileInset - guestDiameter
            if (leadPortraitLoaded) {
                symbol(
                    R.drawable.radio,
                    if (homeShelf) 0.60f else 0.59f,
                    if (homeShelf) 0.53f else 0.52f,
                    if (homeShelf) 0.30f else 0.32f,
                    tilt = -12f,
                )
                mix.guests.firstOrNull()?.let { portrait(it, guestX, 0.225f, guestDiameter) }
            }
            portrait(mix.artist, profileInset, if (homeShelf) 0.19f else 0.18f, leadDiameter, isLead = true)
        } else {
            portrait(mix.artist, 0.155f, 0.18f, 0.69f, isLead = true)
            if (leadPortraitLoaded) symbol(R.drawable.trending_up, 0.65f, 0.595f, 0.245f)
        }
    }
}

@Composable
internal fun rememberHomeArtistMix(id: String): HomeArtistMix? {
    if (!id.startsWith("radio_UC") && !id.startsWith("top_UC")) return null
    val context = LocalContext.current
    val mix by produceState<HomeArtistMix?>(initialValue = null, context, id) {
        value = HomeMixStore.find(context, id)
    }
    return mix
}
