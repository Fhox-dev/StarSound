/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.ui.screens.wrapped

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import com.metrolist.innertube.YouTube
import com.metrolist.music.constants.ArtistSongSortType
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.db.currentLocalDateTime
import com.metrolist.music.db.entities.PlaylistEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.util.Calendar
import java.util.UUID

class WrappedManager(
    private val database: MusicDatabase,
    private val context: Context
) {
    private val scope = CoroutineScope(Dispatchers.Main + SupervisorJob())

    private val _state = MutableStateFlow(WrappedState())
    val state = _state.asStateFlow()

    fun createPlaylist(imageResName: String) {
        if (_state.value.playlistCreationState != PlaylistCreationState.Idle) return

        _state.update { it.copy(playlistCreationState = PlaylistCreationState.Creating) }
        scope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val fromTimestamp = Calendar.getInstance().apply {
                        set(WrappedConstants.YEAR, Calendar.JANUARY, 1, 0, 0, 0)
                    }.timeInMillis
                    val toTimestamp = Calendar.getInstance().apply {
                        set(WrappedConstants.YEAR, Calendar.DECEMBER, 31, 23, 59, 59)
                    }.timeInMillis
                    val allSongs = database.mostPlayedSongsStats(fromTimestamp, toTimeStamp = toTimestamp, limit = -1).first()

                    val playlistId = UUID.randomUUID().toString()

                    val drawableId = context.resources.getIdentifier(imageResName, "drawable", context.packageName)
                    val bitmap = BitmapFactory.decodeResource(context.resources, drawableId)
                    val file = File(context.cacheDir, "$playlistId.png")
                    FileOutputStream(file).use {
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
                    }

                    val newPlaylist = PlaylistEntity(
                        id = playlistId,
                        name = WrappedConstants.PLAYLIST_NAME,
                        thumbnailUrl = file.toURI().toString(),
                        bookmarkedAt = currentLocalDateTime(),
                        isEditable = true
                    )
                    database.insert(newPlaylist)

                    val createdPlaylist = database.playlist(playlistId).first()
                    if (createdPlaylist != null) {
                        val songIds = allSongs.map { it.id }
                        database.addSongToPlaylist(createdPlaylist, songIds)
                    } else {
                        Timber.tag("WrappedManager")
                            .e("Failed to retrieve created playlist with id: $playlistId")
                    }
                }
                _state.update { it.copy(playlistCreationState = PlaylistCreationState.Success) }
            } catch (e: Exception) {
                Timber.tag("WrappedManager").e(e, "Error saving wrapped playlist")
                _state.update { it.copy(playlistCreationState = PlaylistCreationState.Idle) }
            }
        }
    }

    private suspend fun generatePlaylistMap() {
        val topSongs = _state.value.topSongs
        val topArtists = _state.value.topArtists
        if (topSongs.isEmpty()) {
            Timber.tag("WrappedManager").w("Cannot generate playlist map, top songs list is empty.")
            _state.update { it.copy(trackMap = emptyMap()) }
            return
        }

        withContext(Dispatchers.IO) {
            val topSongIds = topSongs.map { it.id }
            val introSong = WrappedTrackPolicy.selectIntroSong(topSongIds)
            val topSong = topSongs.first()

            val topAlbum = _state.value.topAlbum
            val albumSong = topAlbum?.let { album ->
                val albumSongs = database.albumSongs(album.id).first()
                WrappedTrackPolicy.selectAlbumSong(topSong.id, albumSongs.map { it.id })
            } ?: topSong.id

            val topArtist = topArtists.firstOrNull()
            val fromTimestamp = Calendar.getInstance().apply {
                set(WrappedConstants.YEAR, Calendar.JANUARY, 1, 0, 0, 0)
            }.timeInMillis
            val toTimestamp = Calendar.getInstance().apply {
                set(WrappedConstants.YEAR, Calendar.DECEMBER, 31, 23, 59, 59)
            }.timeInMillis

            val artistSong = topArtist?.let { artist ->
                val artistTopSongs = database.artistSongs(
                    artistId = artist.id,
                    sortType = ArtistSongSortType.PLAY_TIME,
                    descending = true,
                    fromTimeStamp = fromTimestamp,
                    toTimeStamp = toTimestamp
                ).first()
                WrappedTrackPolicy.selectArtistSong(topSong.id, artistTopSongs.map { it.id })
            } ?: topSong.id

            val endSong = WrappedTrackPolicy.selectEndSong(topSongIds)
            val playlistMap = WrappedTrackPolicy.createTrackMap(
                introSongId = introSong,
                topSongId = topSong.id,
                albumSongId = albumSong,
                artistSongId = artistSong,
                endSongId = endSong,
            )

            Timber.tag("WrappedManager").d("Generated Playlist Map: $playlistMap")
            _state.update { it.copy(trackMap = playlistMap) }
        }
    }

    suspend fun prepare() {
        if (_state.value.isDataReady) return
        Timber.tag("WrappedManager").d("Starting Wrapped data preparation")

        val fromTimestamp = Calendar.getInstance().apply {
            set(WrappedConstants.YEAR, Calendar.JANUARY, 1, 0, 0, 0)
        }.timeInMillis

        val toTimestamp = Calendar.getInstance().apply {
            set(WrappedConstants.YEAR, Calendar.DECEMBER, 31, 23, 59, 59)
        }.timeInMillis

        withContext(Dispatchers.IO) {
            val accountInfoDeferred = async { YouTube.accountInfo().getOrNull() }
            val topSongsDeferred = async { database.mostPlayedSongsStats(fromTimestamp, toTimeStamp = toTimestamp, limit = 30).first() }
            val topArtistsDeferred = async { database.mostPlayedArtists(fromTimestamp, toTimeStamp = toTimestamp, limit = 5).first() }
            val topAlbumsDeferred = async { database.mostPlayedAlbums(fromTimestamp, toTimeStamp = toTimestamp, limit = 5).first() }
            val uniqueSongCountDeferred = async { database.getUniqueSongCountInRange(fromTimestamp, toTimestamp).first() }
            val uniqueArtistCountDeferred = async { database.getUniqueArtistCountInRange(fromTimestamp, toTimestamp).first() }
            val uniqueAlbumCountDeferred = async { database.getUniqueAlbumCountInRange(fromTimestamp, toTimestamp).first() }
            val totalPlayTimeMsDeferred = async { database.getTotalPlayTimeInRange(fromTimestamp, toTimestamp).first() ?: 0L }

            val statsSnapshot = WrappedStatsSnapshot(
                accountInfo = accountInfoDeferred.await(),
                topSongs = topSongsDeferred.await(),
                topArtists = topArtistsDeferred.await(),
                topAlbums = topAlbumsDeferred.await(),
                uniqueSongCount = uniqueSongCountDeferred.await(),
                uniqueArtistCount = uniqueArtistCountDeferred.await(),
                totalAlbumCount = uniqueAlbumCountDeferred.await(),
                totalPlayTimeMs = totalPlayTimeMsDeferred.await(),
            )
            _state.update { it.withStats(statsSnapshot) }
        }

        generatePlaylistMap()
        _state.update { it.copy(isDataReady = true) }
        Timber.tag("WrappedManager").d("Wrapped data preparation finished")
    }
}
