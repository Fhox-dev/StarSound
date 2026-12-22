/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db

import androidx.room3.support.getSupportWrapper
import androidx.room3.immediateTransaction
import androidx.room3.useWriterConnection
import androidx.sqlite.db.SupportSQLiteDatabase
import com.metrolist.innertube.models.PlaylistItem
import com.metrolist.innertube.pages.AlbumPage
import com.metrolist.innertube.pages.ArtistPage
import com.metrolist.music.db.daos.DatabaseMaintenanceDao
import com.metrolist.music.db.daos.AlbumCatalogDao
import com.metrolist.music.db.daos.ArtistCatalogDao
import com.metrolist.music.db.daos.CatalogSearchDao
import com.metrolist.music.db.daos.CoreLibraryDao
import com.metrolist.music.db.daos.PlayCountDao
import com.metrolist.music.db.daos.PlaylistCatalogDao
import com.metrolist.music.db.daos.PodcastDao
import com.metrolist.music.db.daos.PlaylistCategoryDao
import com.metrolist.music.db.daos.RecognitionHistoryDao
import com.metrolist.music.db.daos.EventDao
import com.metrolist.music.db.daos.SongLibraryDao
import com.metrolist.music.constants.SongSortType
import com.metrolist.music.constants.AlbumSortType
import com.metrolist.music.constants.ArtistSongSortType
import com.metrolist.music.constants.ArtistSortType
import com.metrolist.music.constants.PlaylistSortType
import com.metrolist.music.db.entities.Album
import com.metrolist.music.db.entities.Artist
import com.metrolist.music.db.entities.AlbumEntity
import com.metrolist.music.db.entities.ArtistEntity
import com.metrolist.music.db.entities.FormatEntity
import com.metrolist.music.db.entities.LyricsEntity
import com.metrolist.music.db.entities.PlayCountEntity
import com.metrolist.music.db.entities.Playlist
import com.metrolist.music.db.entities.GeneratedPlaylist
import com.metrolist.music.db.entities.PlaylistEntity
import com.metrolist.music.db.entities.PlaylistSongMap
import com.metrolist.music.db.toJavaLocalDateTime
import com.metrolist.music.db.toKotlinxLocalDateTime
import com.metrolist.music.db.entities.Song
import com.metrolist.music.db.entities.SetVideoIdEntity
import com.metrolist.music.db.entities.SongEntity
import com.metrolist.music.shared.logic.SearchHistoryRepository
import com.metrolist.music.shared.logic.SpeedDialRepository
import com.metrolist.music.repository.LibraryWriteRepository
import com.metrolist.music.repository.LibraryMediaCacheRepository
import com.metrolist.music.repository.SavedChartPlaylistStore
import com.metrolist.music.repository.TrackArtistInput
import com.metrolist.music.models.MediaMetadata
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.time.LocalDateTime

class MusicDatabase(
    private val delegate: InternalDatabase,
) :
    DatabaseMaintenanceDao by delegate.dao,
    CoreLibraryDao by delegate.coreLibraryDao,
    AlbumCatalogDao by delegate.albumCatalogDao,
    ArtistCatalogDao by delegate.artistCatalogDao,
    PlayCountDao by delegate.playCountDao,
    PlaylistCatalogDao by delegate.playlistCatalogDao,
    CatalogSearchDao by delegate.catalogSearchDao,
    EventDao by delegate.eventDao,
    PlaylistCategoryDao by delegate.playlistCategoryDao,
    PodcastDao by delegate.podcastDao,
    RecognitionHistoryDao by delegate.recognitionHistoryDao,
    SongLibraryDao by delegate.songLibraryDao {
    private val operationScope =
        kotlinx.coroutines.CoroutineScope(
            kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO,
        )

    private val librarySortRepository = LibrarySortRepository(delegate)
    private val libraryWriteRepository = LibraryWriteRepository(delegate)
    val savedChartPlaylistStore = SavedChartPlaylistStore(delegate, libraryWriteRepository)

    val searchHistoryRepository = SearchHistoryRepository(delegate.searchHistoryDao)
    val speedDialRepository = SpeedDialRepository(delegate.speedDialDao)

    private val libraryMediaCacheRepository = LibraryMediaCacheRepository(delegate)

    fun lastLikedSongDate(): Flow<LocalDateTime?> =
        librarySortRepository.lastLikedSongDateShared().map { it.toJavaLocalDateTime() }

    suspend fun updateDownloadedInfo(songId: String, downloaded: Boolean, date: LocalDateTime?) {
        libraryWriteRepository.updateDownloadedInfo(songId, downloaded, date?.toKotlinxLocalDateTime())
    }

    suspend fun inLibrary(songId: String, inLibrary: LocalDateTime?) {
        libraryWriteRepository.inLibrary(songId, inLibrary?.toKotlinxLocalDateTime())
    }

    fun artistSongs(
        artistId: String,
        sortType: ArtistSongSortType,
        descending: Boolean,
        fromTimeStamp: Long? = null,
        toTimeStamp: Long? = null,
        limit: Int = -1,
    ): Flow<List<Song>> =
        librarySortRepository.artistSongs(artistId, sortType, descending, fromTimeStamp, toTimeStamp, limit)

    fun artistCreditedAlbumsPreview(artistId: String, previewSize: Int = 20): Flow<List<Album>> =
        librarySortRepository.artistCreditedAlbumsPreview(artistId, previewSize)

    fun artists(sortType: ArtistSortType, descending: Boolean): Flow<List<Artist>> =
        librarySortRepository.artists(sortType, descending)

    fun artistsBookmarked(sortType: ArtistSortType, descending: Boolean): Flow<List<Artist>> =
        librarySortRepository.artistsBookmarked(sortType, descending)

    fun albums(sortType: AlbumSortType, descending: Boolean): Flow<List<Album>> =
        librarySortRepository.albums(sortType, descending)

    fun albumsLiked(sortType: AlbumSortType, descending: Boolean): Flow<List<Album>> =
        librarySortRepository.albumsLiked(sortType, descending)

    fun albumsUploaded(sortType: AlbumSortType, descending: Boolean): Flow<List<Album>> =
        librarySortRepository.albumsUploaded(sortType, descending)

    fun downloadedSongs(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        librarySortRepository.downloadedSongs(sortType, descending)

    fun albumsDownloaded(sortType: AlbumSortType, descending: Boolean): Flow<List<Album>> =
        librarySortRepository.albumsDownloaded(sortType, descending)

    fun uploadedSongs(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        librarySortRepository.uploadedSongs(sortType, descending)

    fun podcastEpisodes(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        librarySortRepository.podcastEpisodes(sortType, descending)

    fun savedPodcastEpisodes(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        librarySortRepository.savedPodcastEpisodes(sortType, descending)

    fun downloadedPodcastEpisodes(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        librarySortRepository.downloadedPodcastEpisodes(sortType, descending)

    private fun Flow<List<Playlist>>.visiblePlaylists(): Flow<List<Playlist>> =
        map { rows -> rows.filter { GeneratedPlaylist.isVisible(it.id) } }

    override fun playlist(playlistId: String): Flow<Playlist?> =
        delegate.playlistCatalogDao.playlist(playlistId).map { playlist ->
            playlist?.takeIf { GeneratedPlaylist.isVisible(it.id) }
        }

    override fun playlistByBrowseId(browseId: String): Flow<Playlist?> =
        delegate.playlistCatalogDao.playlistByBrowseId(browseId).map { playlist ->
            playlist?.takeIf { GeneratedPlaylist.isVisible(it.id) }
        }

    fun playlists(sortType: PlaylistSortType, descending: Boolean): Flow<List<Playlist>> =
        librarySortRepository.playlists(sortType, descending).visiblePlaylists()

    override fun playlistsByNameAsc() = delegate.playlistCatalogDao.playlistsByNameAsc().visiblePlaylists()
    override fun playlistsByCreateDateAsc() = delegate.playlistCatalogDao.playlistsByCreateDateAsc().visiblePlaylists()
    override fun playlistsByUpdatedDateAsc() = delegate.playlistCatalogDao.playlistsByUpdatedDateAsc().visiblePlaylists()
    override fun playlistsBySongCountAsc() = delegate.playlistCatalogDao.playlistsBySongCountAsc().visiblePlaylists()
    override fun searchPlaylists(query: String, previewSize: Int) =
        delegate.catalogSearchDao.searchPlaylists(query, previewSize).visiblePlaylists()

    suspend fun addSongToPlaylist(playlist: Playlist, songIds: List<String>) =
        libraryWriteRepository.addSongToPlaylist(playlist, songIds)

    /** Publish the new list atomically. Only the initial generation creates a bookmark. */
    suspend fun refreshGeneratedPlaylist(
        playlistId: String,
        name: String,
        songIds: List<String>,
        updatedAt: kotlinx.datetime.LocalDateTime = currentLocalDateTime(),
    ) = withTransaction {
        if (playlistBlocking(playlistId) == null) {
            insert(PlaylistEntity(
                id = playlistId, name = name, bookmarkedAt = updatedAt, lastUpdateTime = updatedAt,
                isLocal = true, isEditable = false,
            ))
        } else {
            updatePlaylistLastUpdated(playlistId, updatedAt)
            clearPlaylist(playlistId)
        }
        songIds.forEachIndexed { position, songId ->
            insert(PlaylistSongMap(playlistId = playlistId, songId = songId, position = position))
        }
    }

    /** Keep a playable copy when a saved mix rotates out of Home or the device goes offline. */
    suspend fun saveLivePlaylist(
        id: String,
        name: String,
        tracks: List<MediaMetadata>,
        thumbnailUrl: String?,
        toggle: Boolean,
    ) = withTransaction {
        val type = requireNotNull(GeneratedPlaylist.fromId(id))
        require(type == GeneratedPlaylist.ARTIST_RADIO || type == GeneratedPlaylist.ARTIST_TOP_TRACKS ||
            type == GeneratedPlaylist.MY_TOP || type == GeneratedPlaylist.WELCOME ||
            type == GeneratedPlaylist.GENRE_DISCOVERY)
        val current = playlistBlocking(id)?.playlist
        if (toggle && current?.bookmarkedAt != null) {
            update(current.copy(bookmarkedAt = null))
            return@withTransaction
        }
        if (!toggle && current?.bookmarkedAt == null) return@withTransaction
        val songs = tracks.distinctBy { it.id }
        if (songs.isEmpty() && type != GeneratedPlaylist.MY_TOP) return@withTransaction
        if (!toggle && playlistSongMaps(id, 0).map { it.songId } == songs.map { it.id }) return@withTransaction
        val now = currentLocalDateTime()
        val saved = (current ?: PlaylistEntity(id = id, name = name)).copy(
            name = name, isLocal = true, isEditable = false, thumbnailUrl = thumbnailUrl,
            bookmarkedAt = current?.bookmarkedAt ?: now, lastUpdateTime = now,
        )
        if (current == null) insert(saved) else {
            update(saved)
            clearPlaylist(id)
        }
        songs.forEachIndexed { index, track ->
            if (type != GeneratedPlaylist.MY_TOP) insert(track)
            insert(PlaylistSongMap(playlistId = id, songId = track.id, position = index))
        }
    }

    suspend fun createDraftPlaylist(playlist: PlaylistEntity, tracks: List<com.metrolist.music.repository.TrackWriteInput>) =
        libraryWriteRepository.createPlaylistWithSongs(playlist, tracks)

    suspend fun appendDraftPlaylist(playlist: PlaylistEntity, tracks: List<com.metrolist.music.repository.TrackWriteInput>): List<String> =
        libraryWriteRepository.appendPlaylistTracks(playlist, tracks)

    suspend fun insert(mediaMetadata: MediaMetadata, block: (SongEntity) -> SongEntity = { it }) =
        libraryWriteRepository.insertSong(mediaMetadata.toSongEntity().let(block), mediaMetadata.toTrackArtists())

    suspend fun restoreMissingSongArtists(mediaMetadata: MediaMetadata) =
        libraryWriteRepository.restoreMissingSongArtists(mediaMetadata.id, mediaMetadata.toTrackArtists())

    suspend fun setSongLike(song: SongEntity, mediaMetadata: MediaMetadata, liked: Boolean): SongEntity =
        libraryWriteRepository.setSongLike(song, mediaMetadata.toTrackArtists(), liked)

    suspend fun update(song: Song, mediaMetadata: MediaMetadata) {
        val updatedSong = song.song.copy(
            title = mediaMetadata.title,
            duration = mediaMetadata.duration,
            thumbnailUrl = mediaMetadata.thumbnailUrl,
            albumId = mediaMetadata.album?.id,
            albumName = mediaMetadata.album?.title,
            libraryAddToken = mediaMetadata.libraryAddToken,
            libraryRemoveToken = mediaMetadata.libraryRemoveToken,
        )
        libraryWriteRepository.updateSong(song, updatedSong, mediaMetadata.toTrackArtists())
    }

    suspend fun update(artist: ArtistEntity, artistPage: ArtistPage) {
        libraryWriteRepository.updateArtist(artist, artistPage)
    }

    suspend fun update(playlistEntity: PlaylistEntity, playlistItem: PlaylistItem) =
        libraryWriteRepository.updatePlaylist(playlistEntity, playlistItem)

    suspend fun insert(albumPage: AlbumPage) =
        libraryWriteRepository.insertAlbum(albumPage.toLibraryWriteInput())

    suspend fun update(album: AlbumEntity, albumPage: AlbumPage) =
        libraryWriteRepository.updateAlbum(album, albumPage.toLibraryWriteInput())
    suspend fun linkFeaturedArtist(song: Song, resolvedArtists: Map<String, ArtistEntity?>): Boolean =
        libraryWriteRepository.linkFeaturedArtist(song, resolvedArtists)

    suspend fun insert(playCountEntity: PlayCountEntity): Long = libraryWriteRepository.insertPlayCount(playCountEntity)

    suspend fun incrementPlayCountSuspend(songId: String) {
        incrementPlayCount(songId)
    }

    suspend fun incrementPlayCount(songId: String) =
        libraryWriteRepository.incrementPlayCount(songId)

    fun songs(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        librarySortRepository.songs(sortType, descending)

    fun likedSongs(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        librarySortRepository.likedSongs(sortType, descending)

    fun starredSongs(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        librarySortRepository.starredSongs(sortType, descending)

    fun format(id: String?) = libraryMediaCacheRepository.format(id)

    fun lyrics(id: String?) = libraryMediaCacheRepository.lyrics(id)

    suspend fun upsert(lyrics: LyricsEntity) = libraryMediaCacheRepository.upsert(lyrics)

    suspend fun upsert(format: FormatEntity) = libraryMediaCacheRepository.upsert(format)

    suspend fun delete(lyrics: LyricsEntity) = libraryMediaCacheRepository.delete(lyrics)

    suspend fun getSetVideoId(videoId: String) = libraryMediaCacheRepository.getSetVideoId(videoId)

    suspend fun insert(setVideoIdEntity: SetVideoIdEntity) = libraryMediaCacheRepository.insert(setVideoIdEntity)

    suspend fun trimSetVideoIdCache(limit: Int) = libraryMediaCacheRepository.trimSetVideoIdCache(limit)

    suspend fun clearSetVideoIdCache() = libraryMediaCacheRepository.clearSetVideoIdCache()

    suspend fun getSetVideoIdCount() = libraryMediaCacheRepository.getSetVideoIdCount()

    val supportDatabase: SupportSQLiteDatabase
        get() = delegate.getSupportWrapper()

    fun query(block: suspend MusicDatabase.() -> Unit) =
        operationScope.launch {
            block(this@MusicDatabase)
        }

    fun transaction(block: suspend MusicDatabase.() -> Unit) =
        operationScope.launch {
            this@MusicDatabase.withTransaction(block)
        }

    suspend fun <T> withTransaction(block: suspend MusicDatabase.() -> T): T =
        delegate.useWriterConnection { transactor ->
            transactor.immediateTransaction { block(this@MusicDatabase) }
        }

    fun close() {
        operationScope.cancel()
        delegate.close()
    }
}



private fun MediaMetadata.toTrackArtists(): List<TrackArtistInput> =
    artists.map { artist -> TrackArtistInput(id = artist.id, name = artist.name) }
