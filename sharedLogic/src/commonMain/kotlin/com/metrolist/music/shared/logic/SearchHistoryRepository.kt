/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.shared.logic

import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.innertube.models.EpisodeItem
import com.metrolist.innertube.models.PlaylistItem
import com.metrolist.innertube.models.PodcastItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.YTItem
import com.metrolist.music.db.daos.SearchHistoryDao
import com.metrolist.music.db.entities.SearchHistory
import kotlinx.coroutines.flow.Flow

class SearchHistoryRepository(
    private val dao: SearchHistoryDao,
) {
    fun observe(query: String = ""): Flow<List<SearchHistory>> = dao.searchHistory(query)

    suspend fun deleteForItem(itemId: String, itemType: String) =
        dao.deleteSearchHistoryForItem(itemId, itemType)

    suspend fun clear() = dao.clearSearchHistory()

    suspend fun delete(item: SearchHistory) = dao.delete(item)

    suspend fun recordSearchOpen(searchQuery: String, item: YTItem) {
        if (item is ArtistItem) {
            recordArtistOpen(item.id, item.title, item.thumbnail)
            return
        }
        if (searchQuery.isBlank()) return

        val type =
            when (item) {
                is SongItem, is EpisodeItem -> "song"
                is AlbumItem -> "album"
                is ArtistItem -> "artist"
                is PlaylistItem, is PodcastItem -> "playlist"
            }
        dao.insert(
            SearchHistory(
                query = searchQuery,
                itemId = item.id,
                itemType = type,
                title = item.title,
                thumbnailUrl = item.thumbnail,
            ),
        )
    }

    suspend fun recordArtistOpen(artistId: String, artistName: String, thumbnailUrl: String?) {
        val canonicalName = artistName.trim()
        if (canonicalName.isBlank()) return
        dao.deleteSearchHistoryForItem(artistId, "artist")
        dao.insert(
            SearchHistory(
                query = canonicalName,
                itemId = artistId,
                itemType = "artist",
                title = canonicalName,
                thumbnailUrl = thumbnailUrl,
            ),
        )
    }
}
