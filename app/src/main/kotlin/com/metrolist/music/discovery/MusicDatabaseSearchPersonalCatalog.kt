package com.metrolist.music.discovery

import com.metrolist.innertube.models.YTItem
import com.metrolist.music.db.MusicDatabase
import kotlinx.coroutines.flow.Flow

/** Android Room adapter for the shared personal-search candidate projection. */
internal fun MusicDatabase.searchPersonalCatalog(): Flow<List<YTItem>> = searchPersonalCatalog(
    playlistDraftSongs(limit = 240),
    quickPicks(),
    artistsBookmarkedByCreateDateAsc(),
)