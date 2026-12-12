/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db

import android.annotation.SuppressLint
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.core.content.contentValuesOf
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.DeleteColumn
import androidx.room.DeleteTable
import androidx.room.RenameColumn
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.AutoMigrationSpec
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import com.metrolist.innertube.models.PlaylistItem
import com.metrolist.innertube.pages.AlbumPage
import com.metrolist.innertube.pages.ArtistPage
import com.metrolist.music.db.daos.MediaCacheDao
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
import com.metrolist.music.db.daos.SearchHistoryDao
import com.metrolist.music.db.daos.SetVideoIdDao
import com.metrolist.music.db.daos.SongLibraryDao
import com.metrolist.music.db.daos.SpeedDialDao
import com.metrolist.music.constants.SongSortType
import com.metrolist.music.constants.AlbumSortType
import com.metrolist.music.constants.ArtistSongSortType
import com.metrolist.music.constants.ArtistSortType
import com.metrolist.music.constants.PlaylistSortType
import com.metrolist.music.db.entities.Album
import com.metrolist.music.db.entities.Artist
import com.metrolist.music.db.entities.AlbumArtistMap
import com.metrolist.music.db.entities.AlbumEntity
import com.metrolist.music.db.entities.ArtistEntity
import com.metrolist.music.db.entities.Event
import com.metrolist.music.db.entities.FormatEntity
import com.metrolist.music.db.entities.LyricsEntity
import com.metrolist.music.db.entities.PlayCountEntity
import com.metrolist.music.db.entities.PlaylistCategoryEntity
import com.metrolist.music.db.entities.PlaylistCategorySongMap
import com.metrolist.music.db.entities.Playlist
import com.metrolist.music.db.entities.PlaylistEntity
import com.metrolist.music.db.entities.PlaylistSongMap
import com.metrolist.music.db.entities.PlaylistSongMapPreview
import com.metrolist.music.db.entities.PodcastEntity
import com.metrolist.music.db.entities.RecognitionHistory
import com.metrolist.music.db.toJavaLocalDateTime
import com.metrolist.music.db.toKotlinxLocalDateTime
import com.metrolist.music.db.entities.RelatedSongMap
import com.metrolist.music.db.entities.SearchHistory
import com.metrolist.music.db.entities.Song
import com.metrolist.music.db.entities.SetVideoIdEntity
import com.metrolist.music.db.entities.SongAlbumMap
import com.metrolist.music.db.entities.SongArtistMap
import com.metrolist.music.db.entities.SongEntity
import com.metrolist.music.db.entities.toggleLike
import com.metrolist.music.db.entities.SortedSongAlbumMap
import com.metrolist.music.db.entities.SortedSongArtistMap
import com.metrolist.music.db.entities.SpeedDialItem
import com.metrolist.music.shared.logic.SearchHistoryRepository
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.utils.TitleFeaturingParser
import com.metrolist.music.extensions.reversed
import com.metrolist.music.extensions.sortedByReleaseDate
import com.metrolist.music.extensions.toSQLiteQuery
import com.metrolist.music.ui.utils.resize
import timber.log.Timber
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.text.Collator
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.Date
import java.util.Locale

class MusicDatabase(
    private val delegate: InternalDatabase,
) :
    DatabaseDao by delegate.dao,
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
    val searchHistoryRepository = SearchHistoryRepository(delegate.searchHistoryDao)

    private val mediaCacheDao: MediaCacheDao
        get() = delegate.mediaCacheDao

    private val setVideoIdDao: SetVideoIdDao
        get() = delegate.setVideoIdDao

    override fun lastLikedSongDate(): Flow<LocalDateTime?> =
        delegate.coreLibraryDao.lastLikedSongDateShared().map { it.toJavaLocalDateTime() }

    override fun updateDownloadedInfo(songId: String, downloaded: Boolean, date: LocalDateTime?) {
        delegate.coreLibraryDao.updateDownloadedInfoShared(songId, downloaded, date?.toKotlinxLocalDateTime())
    }

    override fun inLibrary(songId: String, inLibrary: LocalDateTime?) {
        delegate.coreLibraryDao.inLibraryShared(songId, inLibrary?.toKotlinxLocalDateTime())
    }

    fun artistSongs(
        artistId: String,
        sortType: ArtistSongSortType,
        descending: Boolean,
        fromTimeStamp: Long? = null,
        toTimeStamp: Long? = null,
        limit: Int = -1,
    ): Flow<List<Song>> {
        val songsFlow =
            when (sortType) {
                ArtistSongSortType.CREATE_DATE -> artistSongsByCreateDateAsc(artistId)
                ArtistSongSortType.NAME ->
                    artistSongsByNameAsc(artistId).map { artistSongs ->
                        val collator = Collator.getInstance(Locale.getDefault())
                        collator.strength = Collator.PRIMARY
                        artistSongs.sortedWith(compareBy(collator) { it.song.title })
                    }

                ArtistSongSortType.PLAY_TIME ->
                    if (fromTimeStamp != null && toTimeStamp != null) {
                        mostPlayedSongsByArtist(artistId, fromTimeStamp, toTimeStamp)
                    } else {
                        artistSongsByPlayTimeAsc(artistId)
                    }
            }

        return songsFlow.map { songs ->
            val limitedSongs = if (limit > 0) songs.take(limit) else songs
            limitedSongs.reversed(descending)
        }
    }

    fun artistCreditedAlbumsPreview(artistId: String, previewSize: Int = 20): Flow<List<Album>> =
        artistCreditedAlbums(artistId).map { it.sortedByReleaseDate(descending = true).take(previewSize) }

    fun artists(sortType: ArtistSortType, descending: Boolean): Flow<List<Artist>> =
        when (sortType) {
            ArtistSortType.CREATE_DATE -> artistsByCreateDateAsc()
            ArtistSortType.NAME -> artistsByNameAsc()
            ArtistSortType.SONG_COUNT -> artistsBySongCountAsc()
            ArtistSortType.PLAY_TIME -> artistsByPlayTimeAsc()
        }.map { artists ->
            artists
                .filter { it.artist.isYouTubeArtist || it.artist.isLocal }
                .reversed(descending)
        }

    fun artistsBookmarked(sortType: ArtistSortType, descending: Boolean): Flow<List<Artist>> =
        when (sortType) {
            ArtistSortType.CREATE_DATE -> artistsBookmarkedByCreateDateAsc()
            ArtistSortType.NAME -> artistsBookmarkedByNameAsc()
            ArtistSortType.SONG_COUNT -> artistsBookmarkedBySongCountAsc()
            ArtistSortType.PLAY_TIME -> artistsBookmarkedByPlayTimeAsc()
        }.map { artists ->
            artists
                .filter { it.artist.isYouTubeArtist || it.artist.isLocal }
                .reversed(descending)
        }

    fun albums(sortType: AlbumSortType, descending: Boolean): Flow<List<Album>> =
        when (sortType) {
            AlbumSortType.CREATE_DATE -> albumsByCreateDateAsc()
            AlbumSortType.NAME ->
                albumsByNameAsc().map { albums ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    albums.sortedWith(compareBy(collator) { it.album.title })
                }

            AlbumSortType.ARTIST ->
                albumsByCreateDateAsc().map { albums ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    albums.sortedWith(compareBy(collator) { album -> album.artists.joinToString("") { it.name } })
                }

            AlbumSortType.YEAR -> albumsByYearAsc()
            AlbumSortType.SONG_COUNT -> albumsBySongCountAsc()
            AlbumSortType.LENGTH -> albumsByLengthAsc()
            AlbumSortType.PLAY_TIME -> albumsByPlayTimeAsc()
        }.map { albums ->
            if (sortType == AlbumSortType.YEAR) albums.sortedByReleaseDate(descending) else albums.reversed(descending)
        }

    fun albumsLiked(sortType: AlbumSortType, descending: Boolean): Flow<List<Album>> =
        when (sortType) {
            AlbumSortType.CREATE_DATE -> albumsLikedByCreateDateAsc()
            AlbumSortType.NAME ->
                albumsLikedByNameAsc().map { albums ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    albums.sortedWith(compareBy(collator) { it.album.title })
                }

            AlbumSortType.ARTIST ->
                albumsLikedByCreateDateAsc().map { albums ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    albums.sortedWith(compareBy(collator) { album -> album.artists.joinToString("") { it.name } })
                }

            AlbumSortType.YEAR -> albumsLikedByYearAsc()
            AlbumSortType.SONG_COUNT -> albumsLikedBySongCountAsc()
            AlbumSortType.LENGTH -> albumsLikedByLengthAsc()
            AlbumSortType.PLAY_TIME -> albumsLikedByPlayTimeAsc()
        }.map { albums ->
            if (sortType == AlbumSortType.YEAR) albums.sortedByReleaseDate(descending) else albums.reversed(descending)
        }

    fun albumsUploaded(sortType: AlbumSortType, descending: Boolean): Flow<List<Album>> =
        when (sortType) {
            AlbumSortType.CREATE_DATE -> albumsUploadedByCreateDateAsc()
            AlbumSortType.NAME ->
                albumsUploadedByNameAsc().map { albums ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    albums.sortedWith(compareBy(collator) { it.album.title })
                }

            AlbumSortType.ARTIST ->
                albumsUploadedByCreateDateAsc().map { albums ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    albums.sortedWith(compareBy(collator) { album -> album.artists.joinToString("") { it.name } })
                }

            AlbumSortType.YEAR -> albumsUploadedByYearAsc()
            AlbumSortType.SONG_COUNT -> albumsUploadedBySongCountAsc()
            AlbumSortType.LENGTH -> albumsUploadedByLengthAsc()
            AlbumSortType.PLAY_TIME -> albumsUploadedByPlayTimeAsc()
        }.map { albums ->
            if (sortType == AlbumSortType.YEAR) albums.sortedByReleaseDate(descending) else albums.reversed(descending)
        }

    fun downloadedSongs(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        when (sortType) {
            SongSortType.CREATE_DATE -> downloadedSongsByCreateDateAsc()
            SongSortType.NAME ->
                downloadedSongsByNameAsc().map { songs ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    songs.sortedWith(compareBy(collator) { it.song.title })
                }

            SongSortType.ARTIST ->
                downloadedSongsByNameAsc().map { songs ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    songs.sortedWith(compareBy(collator) { song -> song.orderedArtists.joinToString("") { it.name } })
                }

            SongSortType.PLAY_TIME -> downloadedSongsByPlayTimeAsc()
        }.map { it.reversed(descending) }

    fun albumsDownloaded(sortType: AlbumSortType, descending: Boolean): Flow<List<Album>> =
        albumsDownloadedByDateDesc().map { albums ->
            val collator = Collator.getInstance(Locale.getDefault()).apply { strength = Collator.PRIMARY }
            val sorted =
                when (sortType) {
                    AlbumSortType.CREATE_DATE -> albums.asReversed()
                    AlbumSortType.NAME -> albums.sortedWith(compareBy(collator) { it.album.title })
                    AlbumSortType.ARTIST -> albums.sortedWith(compareBy(collator) { album -> album.artists.joinToString("") { it.name } })
                    AlbumSortType.SONG_COUNT -> albums.sortedBy { it.album.songCount }
                    AlbumSortType.LENGTH -> albums.sortedBy { it.album.duration }
                    AlbumSortType.PLAY_TIME -> albums.sortedBy { it.timeListened ?: 0L }
                    AlbumSortType.YEAR -> albums.sortedByReleaseDate(descending)
                }
            if (sortType == AlbumSortType.YEAR) sorted else sorted.reversed(descending)
        }

    fun uploadedSongs(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        when (sortType) {
            SongSortType.CREATE_DATE -> uploadedSongsByCreateDateAsc()
            SongSortType.NAME ->
                uploadedSongsByNameAsc().map { songs ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    songs.sortedWith(compareBy(collator) { it.song.title })
                }

            SongSortType.ARTIST ->
                uploadedSongsByRowIdAsc().map { songs ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    songs
                        .sortedWith(compareBy(collator) { song -> song.orderedArtists.joinToString("") { it.name } })
                        .groupBy { it.album?.title }
                        .flatMap { (_, songsByAlbum) ->
                            songsByAlbum.sortedBy { album -> album.orderedArtists.joinToString("") { it.name } }
                        }
                }

            SongSortType.PLAY_TIME -> uploadedSongsByPlayTimeAsc()
        }.map { it.reversed(descending) }

    fun podcastEpisodes(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        when (sortType) {
            SongSortType.CREATE_DATE -> podcastEpisodesByCreateDateAsc()
            SongSortType.NAME ->
                podcastEpisodesByNameAsc().map { songs ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    songs.sortedWith(compareBy(collator) { it.song.title })
                }

            SongSortType.ARTIST ->
                podcastEpisodesByRowIdAsc().map { songs ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    songs
                        .sortedWith(compareBy(collator) { song -> song.orderedArtists.joinToString("") { it.name } })
                        .groupBy { it.album?.title }
                        .flatMap { (_, songsByAlbum) ->
                            songsByAlbum.sortedBy { album -> album.orderedArtists.joinToString("") { it.name } }
                        }
                }

            SongSortType.PLAY_TIME -> podcastEpisodesByPlayTimeAsc()
        }.map { it.reversed(descending) }

    fun savedPodcastEpisodes(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        when (sortType) {
            SongSortType.CREATE_DATE -> savedPodcastEpisodesByCreateDateAsc()
            SongSortType.NAME ->
                savedPodcastEpisodesByNameAsc().map { songs ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    songs.sortedWith(compareBy(collator) { it.song.title })
                }

            SongSortType.ARTIST ->
                savedPodcastEpisodesByNameAsc().map { songs ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    songs.sortedWith(compareBy(collator) { song -> song.orderedArtists.joinToString("") { it.name } })
                }

            SongSortType.PLAY_TIME -> savedPodcastEpisodesByPlayTimeAsc()
        }.map { it.reversed(descending) }

    fun downloadedPodcastEpisodes(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        when (sortType) {
            SongSortType.CREATE_DATE -> downloadedPodcastEpisodesByCreateDateAsc()
            SongSortType.NAME ->
                downloadedPodcastEpisodesByNameAsc().map { songs ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    songs.sortedWith(compareBy(collator) { it.song.title })
                }

            SongSortType.ARTIST ->
                downloadedPodcastEpisodesByNameAsc().map { songs ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    songs.sortedWith(compareBy(collator) { song -> song.orderedArtists.joinToString("") { it.name } })
                }

            SongSortType.PLAY_TIME -> downloadedPodcastEpisodesByPlayTimeAsc()
        }.map { it.reversed(descending) }

    fun playlists(sortType: PlaylistSortType, descending: Boolean): Flow<List<Playlist>> =
        when (sortType) {
            PlaylistSortType.CREATE_DATE -> playlistsByCreateDateAsc()
            PlaylistSortType.NAME ->
                playlistsByNameAsc().map { playlists ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    playlists.sortedWith(compareBy(collator) { it.playlist.name })
                }

            PlaylistSortType.SONG_COUNT -> playlistsBySongCountAsc()
            PlaylistSortType.LAST_UPDATED -> playlistsByUpdatedDateAsc()
        }.map { it.reversed(descending) }

    fun addSongToPlaylist(playlist: Playlist, songIds: List<String>) {
        var position = playlist.songCount
        songIds.forEach { id ->
            val existingSong = getSongByIdBlocking(id)
            if (existingSong != null) {
                insert(
                    PlaylistSongMap(
                        songId = id,
                        playlistId = playlist.id,
                        position = position++,
                    ),
                )
            }
        }
        updatePlaylistLastUpdated(playlist.id)
    }

    fun insert(mediaMetadata: MediaMetadata, block: (SongEntity) -> SongEntity = { it }) {
        delegate.runInTransaction {
            if (insert(mediaMetadata.toSongEntity().let(block)) == -1L) {
                restoreMissingSongArtists(mediaMetadata)
            } else {
                insertSongArtists(mediaMetadata)
            }
        }
    }

    fun restoreMissingSongArtists(mediaMetadata: MediaMetadata) {
        delegate.runInTransaction {
            if (mediaMetadata.artists.none { it.name.isNotBlank() }) return@runInTransaction
            val song = getSongByIdBlocking(mediaMetadata.id) ?: return@runInTransaction
            if (song.artists.any { it.name.isNotBlank() }) return@runInTransaction

            song.artistMaps.forEach(::delete)
            insertSongArtists(mediaMetadata)
        }
    }

    fun toggleSongLike(song: SongEntity, mediaMetadata: MediaMetadata): SongEntity {
        var result: SongEntity? = null
        delegate.runInTransaction {
            val stored = getSongByIdBlocking(song.id)?.song
            val updated = (stored ?: song).toggleLike(syncToYouTube = false)
            if (stored == null) {
                insert(mediaMetadata) { updated }
            } else {
                restoreMissingSongArtists(mediaMetadata)
                update(updated)
            }
            result = updated
        }
        return checkNotNull(result)
    }

    private fun insertSongArtists(mediaMetadata: MediaMetadata) {
        mediaMetadata.artists.filter { it.name.isNotBlank() }.forEachIndexed { index, artist ->
            val artistId = artist.id ?: artistByName(artist.name)?.id ?: ArtistEntity.generateArtistId()
            insert(ArtistEntity(id = artistId, name = artist.name, channelId = artist.id))
            insert(SongArtistMap(songId = mediaMetadata.id, artistId = artistId, position = index))
        }
    }

    fun update(song: Song, mediaMetadata: MediaMetadata) {
        delegate.runInTransaction {
            update(
                song.song.copy(
                    title = mediaMetadata.title,
                    duration = mediaMetadata.duration,
                    thumbnailUrl = mediaMetadata.thumbnailUrl,
                    albumId = mediaMetadata.album?.id,
                    albumName = mediaMetadata.album?.title,
                    libraryAddToken = mediaMetadata.libraryAddToken,
                    libraryRemoveToken = mediaMetadata.libraryRemoveToken,
                ),
            )
            if (mediaMetadata.artists.any { it.name.isNotBlank() }) {
                songArtistMap(song.id).forEach(::delete)
                insertSongArtists(mediaMetadata)
            }
        }
    }

    fun update(artist: ArtistEntity, artistPage: ArtistPage) {
        delegate.runInTransaction {
            update(
                artist.copy(
                    name = artistPage.artist.title,
                    thumbnailUrl = artistPage.artist.thumbnail?.resize(544, 544),
                    lastUpdateTime = currentLocalDateTime(),
                ),
            )
        }
    }

    fun update(playlistEntity: PlaylistEntity, playlistItem: PlaylistItem) {
        update(
            playlistEntity.copy(
                name = playlistItem.title,
                browseId = playlistItem.id,
                thumbnailUrl = playlistItem.thumbnail,
                isEditable = playlistItem.isEditable,
                remoteSongCount = playlistItem.songCountText?.let { Regex("""\d+""").find(it)?.value?.toIntOrNull() },
                playEndpointParams = playlistItem.playEndpoint?.params,
                shuffleEndpointParams = playlistItem.shuffleEndpoint?.params,
                radioEndpointParams = playlistItem.radioEndpoint?.params,
            ),
        )
    }

    fun insert(albumPage: AlbumPage) {
        delegate.runInTransaction {
        val incomingAlbum = AlbumEntity(
            id = albumPage.album.browseId,
            playlistId = albumPage.album.playlistId.takeIf(String::isNotBlank),
            title = albumPage.album.title,
            year = albumPage.album.year,
            releaseDate = albumPage.releaseDate,
            albumType = albumPage.album.albumType,
            thumbnailUrl = albumPage.album.thumbnail,
            songCount = albumPage.songs.size,
            duration = albumPage.songs.sumOf { it.duration ?: 0 },
            explicit = albumPage.album.explicit || albumPage.songs.any { it.explicit },
        )
        if (insert(incomingAlbum) == -1L) {
            val existing = getAlbumEntity(incomingAlbum.id) ?: return@runInTransaction
            if (getAlbumSongMapCount(incomingAlbum.id) > 0) {
                incomingAlbum.albumType?.let { updateAlbumTypeIfMissing(incomingAlbum.id, it) }
                return@runInTransaction
            }
            update(
                incomingAlbum.copy(
                    bookmarkedAt = existing.bookmarkedAt,
                    likedDate = existing.likedDate,
                    inLibrary = existing.inLibrary,
                    isUploaded = existing.isUploaded,
                    isLocal = existing.isLocal,
                    themeColor = existing.themeColor,
                    noteTitle = existing.noteTitle,
                    noteRating = existing.noteRating,
                    noteText = existing.noteText,
                ),
            )
        }
        albumPage.toSongMediaMetadata()
            .onEach(::insert)
            .onEach {
                val existingSong = getSongByIdBlocking(it.id)
                if (existingSong != null) update(existingSong, it)
            }.mapIndexed { index, song ->
                SongAlbumMap(songId = song.id, albumId = albumPage.album.browseId, index = index)
            }.forEach(::upsert)
        albumPage.album.artists
            ?.map { artist ->
                ArtistEntity(
                    id = artist.id ?: artistByName(artist.name)?.id ?: ArtistEntity.generateArtistId(),
                    name = artist.name,
                )
            }?.onEach(::insert)
            ?.mapIndexed { index, artist ->
                AlbumArtistMap(albumId = albumPage.album.browseId, artistId = artist.id, order = index)
            }?.forEach(::insert)
        }
    }

    fun update(album: AlbumEntity, albumPage: AlbumPage) {
        delegate.runInTransaction {
        update(
            album.copy(
                id = albumPage.album.browseId,
                playlistId = albumPage.album.playlistId.takeIf(String::isNotBlank),
                title = albumPage.album.title,
                year = albumPage.album.year,
                releaseDate = albumPage.releaseDate ?: album.releaseDate,
                albumType = albumPage.album.albumType ?: album.albumType,
                thumbnailUrl = albumPage.album.thumbnail,
                songCount = albumPage.songs.size,
                duration = albumPage.songs.sumOf { it.duration ?: 0 },
                explicit = albumPage.album.explicit || albumPage.songs.any { it.explicit },
            ),
        )
        if (albumPage.songs.isNotEmpty()) clearAlbumSongs(albumPage.album.browseId)
        albumPage.toSongMediaMetadata()
            .onEach(::insert)
            .onEach {
                val existingSong = getSongByIdBlocking(it.id)
                if (existingSong != null) update(existingSong, it)
            }.mapIndexed { index, song ->
                SongAlbumMap(songId = song.id, albumId = albumPage.album.browseId, index = index)
            }.forEach(::upsert)

        albumPage.album.artists?.let { artists ->
            albumArtistMaps(album.id).forEach(::delete)
            artists
                .map { artist ->
                    ArtistEntity(
                        id = artist.id ?: artistByName(artist.name)?.id ?: ArtistEntity.generateArtistId(),
                        name = artist.name,
                    )
                }.onEach(::insert)
                .mapIndexed { index, artist ->
                    AlbumArtistMap(albumId = albumPage.album.browseId, artistId = artist.id, order = index)
                }.forEach(::insert)
        }
        }
    }

    fun linkFeaturedArtist(song: Song, resolvedArtists: Map<String, ArtistEntity?>): Boolean {
        var linked = false
        delegate.runInTransaction {
            val current = getSongByIdBlocking(song.id) ?: return@runInTransaction
            if (current.title != song.title) return@runInTransaction
            val extracted = TitleFeaturingParser.extract(current.title)
            if (extracted != null && extracted.second.all { it in resolvedArtists }) {
                update(current.song.copy(title = extracted.first))
            }

            val maps = songArtistMap(current.id).toMutableList()
            var nextPosition = (maps.maxOfOrNull { it.position } ?: -1) + 1
            for ((name, resolved) in resolvedArtists) {
                if (resolved != null && (!resolved.isYouTubeArtist || resolved.isPrivatelyOwnedArtist)) continue
                val placeholders = current.orderedArtists.drop(1).filter {
                    !it.isYouTubeArtist && !it.isLocal && it.name.equals(name, ignoreCase = true)
                }
                val replacedMaps = maps.filter { map -> placeholders.any { it.id == map.artistId } }
                replacedMaps.forEach { delete(it); maps.remove(it) }
                if (resolved == null || maps.any { it.artistId == resolved.id }) continue
                val existing = getArtistById(resolved.id)
                if (existing == null) {
                    insert(resolved)
                } else if (existing.thumbnailUrl.isNullOrBlank() && !resolved.thumbnailUrl.isNullOrBlank()) {
                    update(existing.copy(thumbnailUrl = resolved.thumbnailUrl, channelId = resolved.channelId ?: existing.channelId))
                }
                val position = replacedMaps.minOfOrNull { it.position } ?: nextPosition++
                val map = SongArtistMap(songId = current.id, artistId = resolved.id, position = position)
                insert(map)
                maps.add(map)
            }
            linked = true
        }
        return linked
    }

    fun insert(playCountEntity: PlayCountEntity): Long = delegate.playCountDao.insertPlayCount(playCountEntity)

    suspend fun incrementPlayCountSuspend(songId: String) {
        val time = LocalDateTime.now().atOffset(ZoneOffset.UTC)
        val oldCount = getPlayCountByMonth(songId, time.year, time.monthValue).first()
        if (oldCount <= 0) insert(PlayCountEntity(songId, time.year, time.monthValue, 0))
        incrementPlayCount(songId, time.year, time.monthValue)
    }

    fun incrementPlayCount(songId: String) {
        val time = LocalDateTime.now().atOffset(ZoneOffset.UTC)
        var oldCount: Int
        kotlinx.coroutines.runBlocking {
            oldCount = getPlayCountByMonth(songId, time.year, time.monthValue).first()
        }
        if (oldCount <= 0) insert(PlayCountEntity(songId, time.year, time.monthValue, 0))
        incrementPlayCount(songId, time.year, time.monthValue)
    }

    fun songs(
        sortType: SongSortType,
        descending: Boolean,
    ): Flow<List<Song>> =
        when (sortType) {
            SongSortType.CREATE_DATE -> savedLibraryTracksByCreateDateAsc()
            SongSortType.NAME ->
                savedLibraryTracksByNameAsc().map { songs ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    songs.sortedWith(compareBy(collator) { it.song.title })
                }

            SongSortType.ARTIST ->
                savedLibraryTracksByRowIdAsc().map { songs ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    songs
                        .sortedWith(
                            compareBy(collator) { song ->
                                song.orderedArtists.joinToString("") { it.name }
                            },
                        ).groupBy { it.album?.title }
                        .flatMap { (_, songsByAlbum) ->
                            songsByAlbum.sortedBy { album ->
                                album.orderedArtists.joinToString("") { it.name }
                            }
                        }
                }

            SongSortType.PLAY_TIME -> savedLibraryTracksByPlayTimeAsc()
        }.map { it.reversed(descending) }

    fun likedSongs(
        sortType: SongSortType,
        descending: Boolean,
    ): Flow<List<Song>> =
        when (sortType) {
            SongSortType.CREATE_DATE -> likedSongsByCreateDateAsc()
            SongSortType.NAME ->
                likedSongsByNameAsc().map { songs ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    songs.sortedWith(compareBy(collator) { it.song.title })
                }

            SongSortType.ARTIST ->
                likedSongsByRowIdAsc().map { songs ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    songs
                        .sortedWith(
                            compareBy(collator) { song ->
                                song.orderedArtists.joinToString("") { it.name }
                            },
                        ).groupBy { it.album?.title }
                        .flatMap { (_, songsByAlbum) ->
                            songsByAlbum.sortedBy { album ->
                                album.orderedArtists.joinToString("") { it.name }
                            }
                        }
                }

            SongSortType.PLAY_TIME -> likedSongsByPlayTimeAsc()
        }.map { it.reversed(descending) }

    fun starredSongs(
        sortType: SongSortType,
        descending: Boolean,
    ): Flow<List<Song>> =
        when (sortType) {
            SongSortType.CREATE_DATE -> starredSongsByCreateDateAsc()
            SongSortType.NAME ->
                starredSongsByNameAsc().map { songs ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    songs.sortedWith(compareBy(collator) { it.song.title })
                }

            SongSortType.ARTIST ->
                starredSongsByRowIdAsc().map { songs ->
                    val collator = Collator.getInstance(Locale.getDefault())
                    collator.strength = Collator.PRIMARY
                    songs
                        .sortedWith(
                            compareBy(collator) { song ->
                                song.orderedArtists.joinToString("") { it.name }
                            },
                        ).groupBy { it.album?.title }
                        .flatMap { (_, songsByAlbum) ->
                            songsByAlbum.sortedBy { album ->
                                album.orderedArtists.joinToString("") { it.name }
                            }
                        }
                }

            SongSortType.PLAY_TIME -> starredSongsByPlayTimeAsc()
        }.map { it.reversed(descending) }

    fun format(id: String?) = mediaCacheDao.format(id)

    fun lyrics(id: String?) = mediaCacheDao.lyrics(id)

    fun upsert(lyrics: LyricsEntity) = mediaCacheDao.upsert(lyrics)

    fun upsert(format: FormatEntity) = mediaCacheDao.upsert(format)

    fun delete(lyrics: LyricsEntity) = mediaCacheDao.delete(lyrics)

    suspend fun getSetVideoId(videoId: String) = setVideoIdDao.get(videoId)

    fun insert(setVideoIdEntity: SetVideoIdEntity) = setVideoIdDao.insert(setVideoIdEntity)

    fun trimSetVideoIdCache(limit: Int) = setVideoIdDao.trim(limit)

    fun clearSetVideoIdCache() = setVideoIdDao.clear()

    fun getSetVideoIdCount() = setVideoIdDao.count()

    val speedDialDao: SpeedDialDao
        get() = delegate.speedDialDao

    val openHelper: SupportSQLiteOpenHelper
        get() = delegate.openHelper

    fun query(block: MusicDatabase.() -> Unit) =
        with(delegate) {
            queryExecutor.execute {
                block(this@MusicDatabase)
            }
        }

    fun transaction(block: MusicDatabase.() -> Unit) =
        with(delegate) {
            transactionExecutor.execute {
                runInTransaction {
                    block(this@MusicDatabase)
                }
            }
        }

    suspend fun withTransaction(block: suspend MusicDatabase.() -> Unit) =
        with(delegate) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runInTransaction {
                    kotlinx.coroutines.runBlocking {
                        block(this@MusicDatabase)
                    }
                }
            }
        }

    fun close() = delegate.close()
}

@Database(
    entities = [
        SongEntity::class,
        ArtistEntity::class,
        AlbumEntity::class,
        PlaylistEntity::class,
        SongArtistMap::class,
        SongAlbumMap::class,
        AlbumArtistMap::class,
        PlaylistSongMap::class,
        SearchHistory::class,
        FormatEntity::class,
        LyricsEntity::class,
        Event::class,
        RelatedSongMap::class,
        SetVideoIdEntity::class,
        PlayCountEntity::class,
        RecognitionHistory::class,
        SpeedDialItem::class,
        PodcastEntity::class,
        PlaylistCategoryEntity::class,
        PlaylistCategorySongMap::class,
    ],
    views = [
        SortedSongArtistMap::class,
        SortedSongAlbumMap::class,
        PlaylistSongMapPreview::class,
    ],
    version = 51,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6, spec = Migration5To6::class),
        AutoMigration(from = 6, to = 7, spec = Migration6To7::class),
        AutoMigration(from = 7, to = 8, spec = Migration7To8::class),
        AutoMigration(from = 8, to = 9),
        AutoMigration(from = 9, to = 10, spec = Migration9To10::class),
        AutoMigration(from = 10, to = 11, spec = Migration10To11::class),
        AutoMigration(from = 11, to = 12, spec = Migration11To12::class),
        AutoMigration(from = 12, to = 13, spec = Migration12To13::class),
        AutoMigration(from = 13, to = 14, spec = Migration13To14::class),
        AutoMigration(from = 14, to = 15),
        AutoMigration(from = 15, to = 16),
        AutoMigration(from = 16, to = 17, spec = Migration16To17::class),
        AutoMigration(from = 17, to = 18),
        AutoMigration(from = 18, to = 19, spec = Migration18To19::class),
        AutoMigration(from = 19, to = 20, spec = Migration19To20::class),
        AutoMigration(from = 20, to = 21, spec = Migration20To21::class),
        AutoMigration(from = 21, to = 22, spec = Migration21To22::class),
        AutoMigration(from = 22, to = 23, spec = Migration22To23::class),
        AutoMigration(from = 23, to = 24, spec = Migration23To24::class),
        AutoMigration(from = 24, to = 25),
        AutoMigration(from = 25, to = 26),
        AutoMigration(from = 26, to = 27),
        AutoMigration(from = 27, to = 28),
        AutoMigration(from = 28, to = 29),
        AutoMigration(from = 29, to = 30, spec = Migration29To30::class),
        AutoMigration(from = 30, to = 31),
        AutoMigration(from = 31, to = 32),
        AutoMigration(from = 32, to = 33),
        AutoMigration(from = 33, to = 34),
        AutoMigration(from = 34, to = 35),
        AutoMigration(from = 35, to = 36, spec = Migration35To36::class),
        AutoMigration(from = 36, to = 37),
        AutoMigration(from = 37, to = 38),
        AutoMigration(from = 38, to = 39),
        AutoMigration(from = 39, to = 40),
        AutoMigration(from = 40, to = 41),
        AutoMigration(from = 41, to = 42, spec = Migration41To42::class),
        AutoMigration(from = 42, to = 43),
        AutoMigration(from = 44, to = 45),
        AutoMigration(from = 45, to = 46),
        AutoMigration(from = 46, to = 47),
        AutoMigration(from = 47, to = 48),
        AutoMigration(from = 49, to = 50),
    ],
)
@TypeConverters(Converters::class, SharedDateTimeConverters::class)
abstract class InternalDatabase : RoomDatabase() {
    abstract val dao: DatabaseDao
    abstract val albumCatalogDao: AlbumCatalogDao
    abstract val artistCatalogDao: ArtistCatalogDao
    abstract val playCountDao: PlayCountDao
    abstract val catalogSearchDao: CatalogSearchDao
    abstract val coreLibraryDao: CoreLibraryDao
    abstract val playlistCatalogDao: PlaylistCatalogDao
    abstract val eventDao: EventDao
    abstract val playlistCategoryDao: PlaylistCategoryDao
    abstract val podcastDao: PodcastDao
    abstract val recognitionHistoryDao: RecognitionHistoryDao
    abstract val songLibraryDao: SongLibraryDao
    abstract val speedDialDao: SpeedDialDao
    abstract val searchHistoryDao: SearchHistoryDao
    abstract val mediaCacheDao: MediaCacheDao
    abstract val setVideoIdDao: SetVideoIdDao

    companion object {
        const val DB_NAME = "song.db"

        fun buildInternal(context: Context): InternalDatabase =
            Room
                .databaseBuilder(context, InternalDatabase::class.java, DB_NAME)
                .addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_21_24,
                    MIGRATION_22_24,
                    MIGRATION_24_25,
                    MIGRATION_43_44,
                    MIGRATION_48_49,
                    MIGRATION_50_51,
                ).fallbackToDestructiveMigration()
                .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = false)
                .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
                .setTransactionExecutor(
                    java.util.concurrent.Executors
                        .newFixedThreadPool(4),
                ).setQueryExecutor(
                    java.util.concurrent.Executors
                        .newFixedThreadPool(4),
                ).addCallback(
                    object : RoomDatabase.Callback() {
                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            try {
                                db.query("PRAGMA busy_timeout = 60000").close()
                                db.query("PRAGMA cache_size = -16000").close()
                                db.query("PRAGMA wal_autocheckpoint = 1000").close()
                                db.query("PRAGMA synchronous = NORMAL").close()
                            } catch (e: Exception) {
                                Timber.tag("MusicDatabase").e(e, "Failed to set PRAGMA settings")
                            }
                        }
                    },
                ).build()

        fun newInstance(context: Context): MusicDatabase =
            MusicDatabase(delegate = buildInternal(context))
    }
}


val MIGRATION_1_2 =
    object : Migration(1, 2) {
        override fun migrate(db: SupportSQLiteDatabase) {
            data class OldSongEntity(
                val id: String,
                val title: String,
                val duration: Int = -1,
                val thumbnailUrl: String? = null,
                val albumId: String? = null,
                val albumName: String? = null,
                val liked: Boolean = false,
                val totalPlayTime: Long = 0,
                val downloadState: Int = 0,
                val createDate: LocalDateTime = LocalDateTime.now(),
                val modifyDate: LocalDateTime = LocalDateTime.now(),
            )

            val converters = Converters()
            val artistMap = mutableMapOf<Int, String>()
            val artists = mutableListOf<ArtistEntity>()
            db.query("SELECT * FROM artist".toSQLiteQuery()).use { cursor ->
                while (cursor.moveToNext()) {
                    val oldId = cursor.getInt(0)
                    val newId = ArtistEntity.generateArtistId()
                    artistMap[oldId] = newId
                    artists.add(
                        ArtistEntity(
                            id = newId,
                            name = cursor.getString(1),
                        ),
                    )
                }
            }

            val playlistMap = mutableMapOf<Int, String>()
            val playlists = mutableListOf<PlaylistEntity>()
            db.query("SELECT * FROM playlist".toSQLiteQuery()).use { cursor ->
                while (cursor.moveToNext()) {
                    val oldId = cursor.getInt(0)
                    val newId = PlaylistEntity.generatePlaylistId()
                    playlistMap[oldId] = newId
                    playlists.add(
                        PlaylistEntity(
                            id = newId,
                            name = cursor.getString(1),
                        ),
                    )
                }
            }
            val playlistSongMaps = mutableListOf<PlaylistSongMap>()
            db.query("SELECT * FROM playlist_song".toSQLiteQuery()).use { cursor ->
                while (cursor.moveToNext()) {
                    playlistSongMaps.add(
                        PlaylistSongMap(
                            playlistId = playlistMap[cursor.getInt(1)]!!,
                            songId = cursor.getString(2),
                            position = cursor.getInt(3),
                        ),
                    )
                }
            }
            playlistSongMaps.sortBy { it.position }
            val playlistSongCount = mutableMapOf<String, Int>()
            playlistSongMaps.map { map ->
                if (map.playlistId !in playlistSongCount) playlistSongCount[map.playlistId] = 0
                map.copy(position = playlistSongCount[map.playlistId]!!).also {
                    playlistSongCount[map.playlistId] = playlistSongCount[map.playlistId]!! + 1
                }
            }
            val songs = mutableListOf<OldSongEntity>()
            val songArtistMaps = mutableListOf<SongArtistMap>()
            db.query("SELECT * FROM song".toSQLiteQuery()).use { cursor ->
                while (cursor.moveToNext()) {
                    val songId = cursor.getString(0)
                    songs.add(
                        OldSongEntity(
                            id = songId,
                            title = cursor.getString(1),
                            duration = cursor.getInt(3),
                            liked = cursor.getInt(4) == 1,
                            createDate =
                                Instant
                                    .ofEpochMilli(Date(cursor.getLong(8)).time)
                                    .atZone(ZoneOffset.UTC)
                                    .toLocalDateTime(),
                            modifyDate =
                                Instant
                                    .ofEpochMilli(Date(cursor.getLong(9)).time)
                                    .atZone(ZoneOffset.UTC)
                                    .toLocalDateTime(),
                        ),
                    )
                    songArtistMaps.add(
                        SongArtistMap(
                            songId = songId,
                            artistId = artistMap[cursor.getInt(2)]!!,
                            position = 0,
                        ),
                    )
                }
            }
            db.execSQL("DROP TABLE IF EXISTS song")
            db.execSQL("DROP TABLE IF EXISTS artist")
            db.execSQL("DROP TABLE IF EXISTS playlist")
            db.execSQL("DROP TABLE IF EXISTS playlist_song")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `song` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `duration` INTEGER NOT NULL, `thumbnailUrl` TEXT, `albumId` TEXT, `albumName` TEXT, `liked` INTEGER NOT NULL, `totalPlayTime` INTEGER NOT NULL, `isTrash` INTEGER NOT NULL, `download_state` INTEGER NOT NULL, `create_date` INTEGER NOT NULL, `modify_date` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `artist` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `thumbnailUrl` TEXT, `bannerUrl` TEXT, `description` TEXT, `createDate` INTEGER NOT NULL, `lastUpdateTime` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `album` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `year` INTEGER, `thumbnailUrl` TEXT, `songCount` INTEGER NOT NULL, `duration` INTEGER NOT NULL, `createDate` INTEGER NOT NULL, `lastUpdateTime` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `playlist` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `author` TEXT, `authorId` TEXT, `year` INTEGER, `thumbnailUrl` TEXT, `createDate` INTEGER NOT NULL, `lastUpdateTime` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `song_artist_map` (`songId` TEXT NOT NULL, `artistId` TEXT NOT NULL, `position` INTEGER NOT NULL, PRIMARY KEY(`songId`, `artistId`), FOREIGN KEY(`songId`) REFERENCES `song`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`artistId`) REFERENCES `artist`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_song_artist_map_songId` ON `song_artist_map` (`songId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_song_artist_map_artistId` ON `song_artist_map` (`artistId`)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `song_album_map` (`songId` TEXT NOT NULL, `albumId` TEXT NOT NULL, `index` INTEGER, PRIMARY KEY(`songId`, `albumId`), FOREIGN KEY(`songId`) REFERENCES `song`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`albumId`) REFERENCES `album`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_song_album_map_songId` ON `song_album_map` (`songId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_song_album_map_albumId` ON `song_album_map` (`albumId`)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `album_artist_map` (`albumId` TEXT NOT NULL, `artistId` TEXT NOT NULL, `order` INTEGER NOT NULL, PRIMARY KEY(`albumId`, `artistId`), FOREIGN KEY(`albumId`) REFERENCES `album`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`artistId`) REFERENCES `artist`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_album_artist_map_albumId` ON `album_artist_map` (`albumId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_album_artist_map_artistId` ON `album_artist_map` (`artistId`)")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `playlist_song_map` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `playlistId` TEXT NOT NULL, `songId` TEXT NOT NULL, `position` INTEGER NOT NULL, FOREIGN KEY(`playlistId`) REFERENCES `playlist`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`songId`) REFERENCES `song`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            )
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_playlist_song_map_playlistId` ON `playlist_song_map` (`playlistId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_playlist_song_map_songId` ON `playlist_song_map` (`songId`)")
            db.execSQL("CREATE TABLE IF NOT EXISTS `download` (`id` INTEGER NOT NULL, `songId` TEXT NOT NULL, PRIMARY KEY(`id`))")
            db.execSQL(
                "CREATE TABLE IF NOT EXISTS `search_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `query` TEXT NOT NULL)",
            )
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_search_history_query` ON `search_history` (`query`)")
            db.execSQL("CREATE VIEW `sorted_song_artist_map` AS SELECT * FROM song_artist_map ORDER BY position")
            db.execSQL(
                "CREATE VIEW `playlist_song_map_preview` AS SELECT * FROM playlist_song_map WHERE position <= 3 ORDER BY position",
            )
            artists.forEach { artist ->
                db.insert(
                    "artist",
                    SQLiteDatabase.CONFLICT_ABORT,
                    contentValuesOf(
                        "id" to artist.id,
                        "name" to artist.name,
                        "createDate" to converters.dateToTimestamp(artist.lastUpdateTime.toJavaLocalDateTime()),
                        "lastUpdateTime" to converters.dateToTimestamp(artist.lastUpdateTime.toJavaLocalDateTime()),
                    ),
                )
            }
            songs.forEach { song ->
                db.insert(
                    "song",
                    SQLiteDatabase.CONFLICT_ABORT,
                    contentValuesOf(
                        "id" to song.id,
                        "title" to song.title,
                        "duration" to song.duration,
                        "liked" to song.liked,
                        "totalPlayTime" to song.totalPlayTime,
                        "isTrash" to false,
                        "download_state" to song.downloadState,
                        "create_date" to converters.dateToTimestamp(song.createDate),
                        "modify_date" to converters.dateToTimestamp(song.modifyDate),
                    ),
                )
            }
            songArtistMaps.forEach { songArtistMap ->
                db.insert(
                    "song_artist_map",
                    SQLiteDatabase.CONFLICT_ABORT,
                    contentValuesOf(
                        "songId" to songArtistMap.songId,
                        "artistId" to songArtistMap.artistId,
                        "position" to songArtistMap.position,
                    ),
                )
            }
            playlists.forEach { playlist ->
                db.insert(
                    "playlist",
                    SQLiteDatabase.CONFLICT_ABORT,
                    contentValuesOf(
                        "id" to playlist.id,
                        "name" to playlist.name,
                        "createDate" to converters.dateToTimestamp(LocalDateTime.now()),
                        "lastUpdateTime" to converters.dateToTimestamp(LocalDateTime.now()),
                    ),
                )
            }
            playlistSongMaps.forEach { playlistSongMap ->
                db.insert(
                    "playlist_song_map",
                    SQLiteDatabase.CONFLICT_ABORT,
                    contentValuesOf(
                        "playlistId" to playlistSongMap.playlistId,
                        "songId" to playlistSongMap.songId,
                        "position" to playlistSongMap.position,
                    ),
                )
            }
        }
    }

val MIGRATION_21_24 =
    object : Migration(21, 24) {
        override fun migrate(db: SupportSQLiteDatabase) {

            try {
                db.execSQL("ALTER TABLE song ADD COLUMN libraryAddToken TEXT DEFAULT ''")
            } catch (e: Exception) {
                Timber.tag("Migration").w("Column libraryAddToken may already exist")
            }
            try {
                db.execSQL("ALTER TABLE song ADD COLUMN libraryRemoveToken TEXT DEFAULT ''")
            } catch (e: Exception) {
                Timber.tag("Migration").w("Column libraryRemoveToken may already exist")
            }
            try {
                db.execSQL("ALTER TABLE song ADD COLUMN romanizeLyrics INTEGER NOT NULL DEFAULT 1")
            } catch (e: Exception) {
                Timber.tag("Migration").w("Column romanizeLyrics may already exist")
            }
            try {
                db.execSQL("ALTER TABLE song ADD COLUMN isDownloaded INTEGER NOT NULL DEFAULT 0")
            } catch (e: Exception) {
                Timber.tag("Migration").w("Column isDownloaded may already exist")
            }

            var hasIsUploaded = false
            db.query("PRAGMA table_info('song')").use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    val colName = if (nameIndex >= 0) cursor.getString(nameIndex) else null
                    if (colName == "isUploaded") {
                        hasIsUploaded = true
                        break
                    }
                }
            }

            if (!hasIsUploaded) {
                db.execSQL("ALTER TABLE `song` ADD COLUMN `isUploaded` INTEGER NOT NULL DEFAULT 0")
            }
        }
    }

val MIGRATION_22_24 =
    object : Migration(22, 24) {
        override fun migrate(db: SupportSQLiteDatabase) {
            var hasIsUploaded = false
            db.query("PRAGMA table_info('song')").use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    val colName = if (nameIndex >= 0) cursor.getString(nameIndex) else null
                    if (colName == "isUploaded") {
                        hasIsUploaded = true
                        break
                    }
                }
            }

            if (!hasIsUploaded) {
                db.execSQL("ALTER TABLE `song` ADD COLUMN `isUploaded` INTEGER NOT NULL DEFAULT 0")
            }
        }
    }


@DeleteColumn.Entries(
    DeleteColumn(tableName = "song", columnName = "isTrash"),
    DeleteColumn(tableName = "playlist", columnName = "author"),
    DeleteColumn(tableName = "playlist", columnName = "authorId"),
    DeleteColumn(tableName = "playlist", columnName = "year"),
    DeleteColumn(tableName = "playlist", columnName = "thumbnailUrl"),
    DeleteColumn(tableName = "playlist", columnName = "createDate"),
    DeleteColumn(tableName = "playlist", columnName = "lastUpdateTime"),
)
@RenameColumn.Entries(
    RenameColumn(
        tableName = "song",
        fromColumnName = "download_state",
        toColumnName = "downloadState",
    ),
    RenameColumn(tableName = "song", fromColumnName = "create_date", toColumnName = "createDate"),
    RenameColumn(tableName = "song", fromColumnName = "modify_date", toColumnName = "modifyDate"),
)
class Migration5To6 : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        db.query("SELECT id FROM playlist WHERE id NOT LIKE 'LP%'").use { cursor ->
            while (cursor.moveToNext()) {
                db.execSQL(
                    "UPDATE playlist SET browseId = '${cursor.getString(0)}' WHERE id = '${cursor.getString(0)}'",
                )
            }
        }
    }
}

class Migration6To7 : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        db.query("SELECT id, createDate FROM song").use { cursor ->
            while (cursor.moveToNext()) {
                db.execSQL(
                    "UPDATE song SET inLibrary = ${cursor.getLong(1)} WHERE id = '${cursor.getString(0)}'",
                )
            }
        }
    }
}

@DeleteColumn.Entries(
    DeleteColumn(tableName = "song", columnName = "createDate"),
    DeleteColumn(tableName = "song", columnName = "modifyDate"),
)
class Migration7To8 : AutoMigrationSpec

@DeleteTable.Entries(
    DeleteTable(tableName = "download"),
)
class Migration9To10 : AutoMigrationSpec

@DeleteColumn.Entries(
    DeleteColumn(tableName = "song", columnName = "downloadState"),
    DeleteColumn(tableName = "artist", columnName = "bannerUrl"),
    DeleteColumn(tableName = "artist", columnName = "description"),
    DeleteColumn(tableName = "artist", columnName = "createDate"),
)
class Migration10To11 : AutoMigrationSpec

@DeleteColumn.Entries(
    DeleteColumn(tableName = "album", columnName = "createDate"),
)
class Migration11To12 : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        db.execSQL("UPDATE album SET bookmarkedAt = lastUpdateTime")
        db.query("SELECT DISTINCT albumId, albumName FROM song").use { cursor ->
            while (cursor.moveToNext()) {
                val albumId = cursor.getString(0)
                val albumName = cursor.getString(1)
                db.insert(
                    table = "album",
                    conflictAlgorithm = SQLiteDatabase.CONFLICT_IGNORE,
                    values =
                        contentValuesOf(
                            "id" to albumId,
                            "title" to albumName,
                            "songCount" to 0,
                            "duration" to 0,
                            "lastUpdateTime" to 0,
                        ),
                )
            }
        }
        db.query("CREATE INDEX IF NOT EXISTS `index_song_albumId` ON `song` (`albumId`)")
    }
}

class Migration12To13 : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
    }
}

class Migration13To14 : AutoMigrationSpec {
    @SuppressLint("Range")
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        db.execSQL("UPDATE playlist SET createdAt = '${Converters().dateToTimestamp(LocalDateTime.now())}'")
        db.execSQL(
            "UPDATE playlist SET lastUpdateTime = '${Converters().dateToTimestamp(LocalDateTime.now())}'",
        )
    }
}

@DeleteColumn.Entries(
    DeleteColumn(tableName = "song", columnName = "isLocal"),
    DeleteColumn(tableName = "song", columnName = "localPath"),
    DeleteColumn(tableName = "artist", columnName = "isLocal"),
    DeleteColumn(tableName = "playlist", columnName = "isLocal"),
)
class Migration16To17 : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        db.execSQL("UPDATE playlist SET bookmarkedAt = lastUpdateTime")
        db.execSQL("UPDATE playlist SET isEditable = 1 WHERE browseId IS NOT NULL")
    }
}

class Migration18To19 : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        db.execSQL("UPDATE song SET explicit = 0 WHERE explicit IS NULL")
    }
}

class Migration19To20 : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        db.execSQL("UPDATE song SET explicit = 0 WHERE explicit IS NULL")
    }
}

@DeleteColumn.Entries(
    DeleteColumn(
        tableName = "song",
        columnName = "artistName",
    ),
)
class Migration20To21 : AutoMigrationSpec

class Migration21To22 : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        try {
            db.execSQL("ALTER TABLE song ADD COLUMN libraryAddToken TEXT DEFAULT ''")
        } catch (e: Exception) {
            Timber.tag("Migration21To22").w(e, "Column may already exist")
        }
        try {
            db.execSQL("ALTER TABLE song ADD COLUMN libraryRemoveToken TEXT DEFAULT ''")
        } catch (e: Exception) {
            Timber.tag("Migration21To22").w(e, "Column may already exist")
        }
        try {
            db.execSQL("ALTER TABLE song ADD COLUMN romanizeLyrics INTEGER NOT NULL DEFAULT 1")
        } catch (e: Exception) {
            Timber.tag("Migration21To22").w(e, "Column may already exist")
        }
        try {
            db.execSQL("ALTER TABLE song ADD COLUMN isDownloaded INTEGER NOT NULL DEFAULT 0")
        } catch (e: Exception) {
            Timber.tag("Migration21To22").w(e, "Column may already exist")
        }
    }
}

class Migration22To23 : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
    }
}

class Migration23To24 : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        var hasIsUploaded = false
        db.query("PRAGMA table_info('song')").use { cursor ->
            val nameIndex = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                val colName = if (nameIndex >= 0) cursor.getString(nameIndex) else null
                if (colName == "isUploaded") {
                    hasIsUploaded = true
                    break
                }
            }
        }

        if (!hasIsUploaded) {
            db.execSQL("ALTER TABLE `song` ADD COLUMN `isUploaded` INTEGER NOT NULL DEFAULT 0")
        }
    }
}

val MIGRATION_24_25 =
    object : Migration(24, 25) {
        override fun migrate(db: SupportSQLiteDatabase) {
            var columnExists = false
            db.query("PRAGMA table_info(format)").use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                while (cursor.moveToNext()) {
                    if (cursor.getString(nameIndex) == "perceptualLoudnessDb") {
                        columnExists = true
                        break
                    }
                }
            }

            if (!columnExists) {
                db.execSQL("ALTER TABLE format ADD COLUMN perceptualLoudnessDb REAL DEFAULT NULL")
            }
        }
    }

val MIGRATION_43_44 =
    object : Migration(43, 44) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS playlist_category_new (
                    id TEXT NOT NULL PRIMARY KEY,
                    playlistId TEXT NOT NULL,
                    name TEXT NOT NULL,
                    colorHex TEXT,
                    position INTEGER NOT NULL,
                    isAuto INTEGER NOT NULL,
                    createdAt INTEGER
                )
                """.trimIndent(),
            )
            db.execSQL(
                """
                INSERT INTO playlist_category_new (id, playlistId, name, colorHex, position, isAuto, createdAt)
                SELECT id, playlistId, name, colorHex, position, 0, createdAt FROM playlist_category
                """.trimIndent(),
            )
            db.execSQL("DROP TABLE playlist_category")
            db.execSQL("ALTER TABLE playlist_category_new RENAME TO playlist_category")
            db.execSQL("CREATE INDEX IF NOT EXISTS index_playlist_category_playlistId ON playlist_category (playlistId)")
        }
    }

class Migration29To30 : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        var hasIsVideo = false
        db.query("PRAGMA table_info('song')").use { cursor ->
            val nameIndex = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                val colName = if (nameIndex >= 0) cursor.getString(nameIndex) else null
                if (colName == "isVideo") {
                    hasIsVideo = true
                    break
                }
            }
        }
        if (!hasIsVideo) {
            db.execSQL("ALTER TABLE song ADD COLUMN isVideo INTEGER NOT NULL DEFAULT 0")
        }

        var hasProvider = false
        db.query("PRAGMA table_info('lyrics')").use { cursor ->
            val nameIndex = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                val colName = if (nameIndex >= 0) cursor.getString(nameIndex) else null
                if (colName == "provider") {
                    hasProvider = true
                    break
                }
            }
        }
        if (!hasProvider) {
            db.execSQL("ALTER TABLE lyrics ADD COLUMN provider TEXT NOT NULL DEFAULT 'Unknown'")
        }
    }
}

@DeleteTable.Entries(
    DeleteTable(tableName = "auto_playlist_song_order"),
)
class Migration41To42 : AutoMigrationSpec

class Migration35To36 : AutoMigrationSpec {
    override fun onPostMigrate(db: SupportSQLiteDatabase) {
        var hasIsCached = false
        db.query("PRAGMA table_info('song')").use { cursor ->
            val nameIndex = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                val colName = if (nameIndex >= 0) cursor.getString(nameIndex) else null
                if (colName == "isCached") {
                    hasIsCached = true
                    break
                }
            }
        }
        if (!hasIsCached) {
            db.execSQL("ALTER TABLE song ADD COLUMN isCached INTEGER NOT NULL DEFAULT 0")
        }
    }
}

val MIGRATION_48_49 =
    object : Migration(48, 49) {
        override fun migrate(db: SupportSQLiteDatabase) {
            // Fix for Pixel 9a crash: song + event tables missing indices after earlier autoMigrations.
            // Create them idempotently; Room will validate them at version 49.
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_song_inLibrary` ON `song` (`inLibrary`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_song_liked` ON `song` (`liked`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_song_isDownloaded` ON `song` (`isDownloaded`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_song_title` ON `song` (`title`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_song_albumId` ON `song` (`albumId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_event_songId` ON `event` (`songId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_event_timestamp` ON `event` (`timestamp`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_event_songId_timestamp` ON `event` (`songId`, `timestamp`)")
            // Defensive: ensure other tables' indices that Room expects also exist (idempotent)
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_search_history_query` ON `search_history` (`query`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_song_artist_map_songId` ON `song_artist_map` (`songId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_song_artist_map_artistId` ON `song_artist_map` (`artistId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_song_album_map_songId` ON `song_album_map` (`songId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_song_album_map_albumId` ON `song_album_map` (`albumId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_album_artist_map_albumId` ON `album_artist_map` (`albumId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_album_artist_map_artistId` ON `album_artist_map` (`artistId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_playlist_song_map_playlistId` ON `playlist_song_map` (`playlistId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_playlist_song_map_songId` ON `playlist_song_map` (`songId`)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_playlist_category_playlistId` ON `playlist_category` (`playlistId`)")
        }
    }

val MIGRATION_50_51 =
    object : Migration(50, 51) {
        override fun migrate(db: SupportSQLiteDatabase) {
            db.execSQL("DROP VIEW IF EXISTS `playlist_song_map_preview`")
            db.execSQL(
                "CREATE VIEW `playlist_song_map_preview` AS SELECT * FROM playlist_song_map WHERE position <= 4 ORDER BY position",
            )
        }
    }
