/**
 * Iride Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.discovery

import android.content.Context
import androidx.datastore.preferences.core.edit
import kotlinx.coroutines.CancellationException
import com.metrolist.music.R
import com.metrolist.music.constants.HideExplicitKey
import com.metrolist.music.constants.HideVideoSongsKey
import com.metrolist.music.constants.LastDiscoveryWeeklySyncKey
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.db.entities.GeneratedPlaylist
import com.metrolist.music.db.entities.PlaylistEntity
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.utils.dataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import timber.log.Timber
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DiscoveryWeeklySync @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: MusicDatabase,
) {
    private val generator = DiscoveryWeeklyGenerator(database)
    private val syncMutex = Mutex()

    suspend fun syncIfNeeded(force: Boolean = false) {
        if (!GeneratedPlaylist.AUTO_BOOKMARKED_PLAYLISTS_ENABLED) return
        syncMutex.lock()
        try {
            val now = System.currentTimeMillis()
            val preferences = context.dataStore.data.first()
            val lastSyncMillis = preferences[LastDiscoveryWeeklySyncKey]
            val playlistId = PlaylistEntity.DISCOVER_WEEKLY_PLAYLIST_ID
            val existingRow = database.playlist(playlistId).first()
            val playlistReady = existingRow != null && existingRow.songCount > 0
            val due = lastSyncMillis == null ||
                Instant.ofEpochMilli(lastSyncMillis).plus(Duration.ofDays(7)).isBefore(Instant.ofEpochMilli(now))
            if (!force && !due && playlistReady) return

            val previouslyGeneratedIds = database.playlistSongs(playlistId).first().map { it.map.songId }.toSet()
            val songs = generator.generate(
                hideExplicit = preferences[HideExplicitKey] ?: false,
                hideVideoSongs = preferences[HideVideoSongsKey] ?: false,
                seed = if (force) now else LocalDate.now().toEpochDay() / 7,
                previouslyGeneratedIds = previouslyGeneratedIds,
            )
            if (songs.isEmpty()) {
                Timber.tag("DiscoveryWeekly").w("generate() returned 0 new songs")
                if (!force) context.dataStore.edit { it[LastDiscoveryWeeklySyncKey] = now }
                return
            }

            songs.forEach { database.insert(it.toMediaMetadata()) }
            database.refreshGeneratedPlaylist(
                playlistId = playlistId,
                name = context.getString(R.string.discovery_weekly),
                songIds = songs.map { it.id },
            )
            context.dataStore.edit { it[LastDiscoveryWeeklySyncKey] = System.currentTimeMillis() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Timber.tag("DiscoveryWeekly").e(error, "Could not refresh Discovery Weekly")
        } finally {
            syncMutex.unlock()
        }
    }
}
