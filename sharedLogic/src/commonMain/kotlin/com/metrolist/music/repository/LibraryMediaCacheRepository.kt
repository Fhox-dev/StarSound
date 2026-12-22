package com.metrolist.music.repository

import com.metrolist.music.db.InternalDatabase
import com.metrolist.music.db.daos.MediaCacheDao
import com.metrolist.music.db.daos.SetVideoIdDao

/** Platform-neutral access to cached playback formats, lyrics and video identifiers. */
class LibraryMediaCacheRepository(database: InternalDatabase) :
    MediaCacheDao by database.mediaCacheDao,
    SetVideoIdDao by database.setVideoIdDao {
    suspend fun getSetVideoId(videoId: String) = get(videoId)

    suspend fun trimSetVideoIdCache(limit: Int) = trim(limit)

    suspend fun clearSetVideoIdCache() = clear()

    suspend fun getSetVideoIdCount() = count()
}
