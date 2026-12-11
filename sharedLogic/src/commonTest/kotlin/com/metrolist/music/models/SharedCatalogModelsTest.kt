package com.metrolist.music.models

import com.metrolist.innertube.models.AlbumItem
import com.metrolist.music.db.entities.Album
import com.metrolist.music.db.entities.AlbumEntity
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SharedCatalogModelsTest {
    private val localAlbum = Album(
        album = AlbumEntity(
            id = "local-album",
            title = "Local album",
            thumbnailUrl = "local-cover",
            songCount = 1,
            duration = 180,
        ),
    )
    private val remoteAlbum = AlbumItem(
        browseId = "remote-album",
        playlistId = "",
        title = "Remote album",
        artists = null,
        thumbnail = "remote-cover",
    )

    @Test
    fun localAndRemoteAlbumModelsKeepTheirStableIds() {
        assertEquals("local-album", DischiPerTeItem.Local(localAlbum).id)
        assertEquals("remote-album", DischiPerTeItem.Remote(remoteAlbum).id)
        assertEquals("local-album", ForYouShelfTile.Local(localAlbum).id)
        assertEquals("remote-album", ForYouShelfTile.RecommendedAlbum(remoteAlbum).id)
    }

    @Test
    fun recommendationUsesLocalArtworkAsItsDefaultThumbnail() {
        val recommendation = SimilarRecommendation(
            title = localAlbum,
            items = emptyList(),
        )

        assertEquals("local-cover", recommendation.thumbnailUrl)
        assertEquals("remote-cover", remoteAlbum.thumbnail)
    }

    @Test
    fun catalogPageAndHeroKeysKeepTheirExistingDefaults() {
        assertNull(ItemsPage(items = emptyList(), continuation = null).continuation)
        assertEquals(
            "hero_new_remote-album",
            HeroCarouselItem.NewRelease("remote-album", "Remote", "Artist", null).stableKey(),
        )
        assertEquals(
            "hero_genre_remote-album",
            HeroCarouselItem.GenreNewRelease("remote-album", "Remote", "Artist", null, "Jazz").stableKey(),
        )
    }

    @Test
    fun cachedHomeItemsRestoreTheirExistingCatalogPayload() {
        val snapshot = HomeSnapshotItem(
            id = "album",
            title = "Saved album",
            subtitle = "Artist",
            thumbnailUrl = "cover",
            type = "album",
            browseId = "browse-album",
            playlistId = "playlist-album",
            explicit = true,
            year = 2025,
            albumType = "EP",
            releaseDate = "2025-03",
        )
        val restored = snapshot.toYTItem() as AlbumItem

        assertEquals("browse-album", restored.browseId)
        assertEquals("playlist-album", restored.playlistId)
        assertEquals("cover", restored.thumbnail)
        assertEquals("2025-03", restored.releaseDate)
        assertEquals(true, restored.explicit)

        val playlist = snapshot.copy(type = "playlist", browseId = null, playlistId = null)
            .toPlaylistItem()
        assertEquals("album", playlist?.id)
        assertNull(snapshot.toPlaylistItem())
    }
}
