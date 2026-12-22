package com.metrolist.music.ui.screens.releases

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.metrolist.innertube.models.YTItem
import com.metrolist.music.discovery.NewRelease
import com.metrolist.music.discovery.NewReleasePage
import com.metrolist.music.discovery.NewReleaseSection
import com.metrolist.music.shared.ui.IrideDesignTokens
import com.metrolist.music.ui.component.IrideArtworkPlaceholderColor
import sv.lib.squircleshape.SquircleShape

enum class SharedReleaseFeedHeading {
    FOLLOWED_ALBUMS,
    FOLLOWED_SINGLES,
    FOR_YOU,
    YOUTUBE_ALBUMS,
    PLAYLISTS,
    MAKING_WAVES,
    ARTISTS,
    CHARTS,
    SECTION,
}

sealed interface SharedReleaseFeedContent {
    data class Spotlight(val releases: List<NewRelease>) : SharedReleaseFeedContent
    data object SpotlightPlaceholder : SharedReleaseFeedContent
    data class ReleaseShelf(val releases: List<NewRelease>) : SharedReleaseFeedContent
    data class DiscoveryShelf(val items: List<YTItem>) : SharedReleaseFeedContent
    data object Charts : SharedReleaseFeedContent
}

data class SharedReleaseFeedRow(
    val key: String,
    val heading: SharedReleaseFeedHeading? = null,
    val section: NewReleaseSection? = null,
    val content: SharedReleaseFeedContent,
)

/** Preserves the Android release-feed ordering and stable lazy keys in shared presentation code. */
object SharedReleaseFeedPlan {
    fun rows(page: NewReleasePage, loading: Boolean): List<SharedReleaseFeedRow> = buildList {
        if (page.hero.isNotEmpty()) {
            add(SharedReleaseFeedRow("release_spotlight", content = SharedReleaseFeedContent.Spotlight(page.hero)))
        } else if (loading) {
            add(SharedReleaseFeedRow("release_hero_placeholder", content = SharedReleaseFeedContent.SpotlightPlaceholder))
        }

        fun releaseShelf(key: String, heading: SharedReleaseFeedHeading, releases: List<NewRelease>) {
            if (releases.isNotEmpty()) {
                add(SharedReleaseFeedRow(key, heading, content = SharedReleaseFeedContent.ReleaseShelf(releases)))
            }
        }

        fun discoveryShelf(key: String, heading: SharedReleaseFeedHeading, items: List<YTItem>) {
            if (items.isNotEmpty()) {
                add(SharedReleaseFeedRow(key, heading, content = SharedReleaseFeedContent.DiscoveryShelf(items)))
            }
        }

        releaseShelf("followed_albums", SharedReleaseFeedHeading.FOLLOWED_ALBUMS, page.followedAlbums)
        releaseShelf("followed_songs", SharedReleaseFeedHeading.FOLLOWED_SINGLES, page.followedSingles)
        releaseShelf("release_albums", SharedReleaseFeedHeading.FOR_YOU, page.albums)
        discoveryShelf("release_youtube_albums", SharedReleaseFeedHeading.YOUTUBE_ALBUMS, page.newAlbums)
        discoveryShelf("release_playlists", SharedReleaseFeedHeading.PLAYLISTS, page.playlists)
        releaseShelf("release_songs", SharedReleaseFeedHeading.MAKING_WAVES, page.songs)
        discoveryShelf("release_artists", SharedReleaseFeedHeading.ARTISTS, page.artists)
        add(SharedReleaseFeedRow("release_charts", SharedReleaseFeedHeading.CHARTS, content = SharedReleaseFeedContent.Charts))
        page.sections.take(8).filter { it.releases.isNotEmpty() }.forEach { section ->
            add(
                SharedReleaseFeedRow(
                    key = "release_section_${section.id}",
                    heading = SharedReleaseFeedHeading.SECTION,
                    section = section,
                    content = SharedReleaseFeedContent.ReleaseShelf(section.releases),
                ),
            )
        }
    }
}

/** Composes feed rows while adapters provide localized labels, navigation, artwork, and menus. */
fun LazyListScope.sharedReleaseFeed(
    rows: List<SharedReleaseFeedRow>,
    heading: @Composable (SharedReleaseFeedHeading, NewReleaseSection?) -> String,
    spotlight: @Composable LazyItemScope.(List<NewRelease>) -> Unit,
    releaseShelf: @Composable LazyItemScope.(title: String, releases: List<NewRelease>) -> Unit,
    discoveryShelf: @Composable LazyItemScope.(title: String, items: List<YTItem>) -> Unit,
    charts: @Composable LazyItemScope.() -> Unit,
) {
    rows.forEach { row ->
        item(key = row.key) {
            when (val content = row.content) {
                is SharedReleaseFeedContent.Spotlight -> spotlight(content.releases)
                SharedReleaseFeedContent.SpotlightPlaceholder -> SharedReleaseSpotlightPlaceholder()
                is SharedReleaseFeedContent.ReleaseShelf ->
                    releaseShelf(heading(checkNotNull(row.heading), row.section), content.releases)
                is SharedReleaseFeedContent.DiscoveryShelf ->
                    discoveryShelf(heading(checkNotNull(row.heading), row.section), content.items)
                SharedReleaseFeedContent.Charts -> charts()
            }
        }
    }
}

@Composable
private fun SharedReleaseSpotlightPlaceholder() {
    Box(
        Modifier.fillMaxWidth()
            .padding(IrideDesignTokens.FolioHorizontalPadding)
            .height(ReleaseSpotlightMetrics.Height)
            .clip(SquircleShape(ReleaseSpotlightMetrics.CornerRadius))
            .background(IrideArtworkPlaceholderColor),
    )
}
