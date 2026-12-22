package com.metrolist.music.db

import com.metrolist.music.constants.AlbumSortType
import com.metrolist.music.constants.ArtistSortType
import com.metrolist.music.constants.ArtistSongSortType
import com.metrolist.music.constants.PlaylistSortType
import com.metrolist.music.constants.SongSortType
import com.metrolist.music.db.daos.AlbumCatalogDao
import com.metrolist.music.db.daos.ArtistCatalogDao
import com.metrolist.music.db.daos.CoreLibraryDao
import com.metrolist.music.db.daos.EventDao
import com.metrolist.music.db.daos.PlaylistCatalogDao
import com.metrolist.music.db.daos.SongLibraryDao
import com.metrolist.music.db.entities.Album
import com.metrolist.music.db.entities.isSingleRelease
import com.metrolist.music.db.entities.Artist
import com.metrolist.music.db.entities.Playlist
import com.metrolist.music.db.entities.Song
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Platform-neutral library views; persistence remains in the shared Room DAOs. */
class LibrarySortRepository(database: InternalDatabase) :
    AlbumCatalogDao by database.albumCatalogDao,
    ArtistCatalogDao by database.artistCatalogDao,
    CoreLibraryDao by database.coreLibraryDao,
    EventDao by database.eventDao,
    PlaylistCatalogDao by database.playlistCatalogDao,
    SongLibraryDao by database.songLibraryDao {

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
                    artistSongsByNameAsc(artistId).map { songs ->
                        val comparator = platformLocalePrimaryComparator()
                        songs.sortedWith(compareBy(comparator) { it.song.title })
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
            limitedSongs.reverseIf(descending)
        }
    }

    fun artistCreditedAlbumsPreview(artistId: String, previewSize: Int = 20): Flow<List<Album>> =
        artistCreditedAlbums(artistId).map { sortAlbumsByReleaseDate(it, descending = true).take(previewSize) }

    fun artists(sortType: ArtistSortType, descending: Boolean): Flow<List<Artist>> =
        when (sortType) {
            ArtistSortType.CREATE_DATE -> artistsByCreateDateAsc()
            ArtistSortType.NAME -> artistsByNameAsc()
            ArtistSortType.SONG_COUNT -> artistsBySongCountAsc()
            ArtistSortType.PLAY_TIME -> artistsByPlayTimeAsc()
            ArtistSortType.RECENTLY_PLAYED -> artistsByPlayTimeAsc()
        }.map { artists ->
            artists
                .filter { it.artist.isYouTubeArtist || it.artist.isLocal }
                .reverseIf(descending)
        }

    fun artistsBookmarked(sortType: ArtistSortType, descending: Boolean): Flow<List<Artist>> =
        when (sortType) {
            ArtistSortType.CREATE_DATE -> artistsBookmarkedByCreateDateAsc()
            ArtistSortType.NAME -> artistsBookmarkedByNameAsc()
            ArtistSortType.SONG_COUNT -> artistsBookmarkedBySongCountAsc()
            ArtistSortType.PLAY_TIME -> artistsBookmarkedByPlayTimeAsc()
            ArtistSortType.RECENTLY_PLAYED -> artistsBookmarkedByPlayTimeAsc()
        }.map { artists ->
            artists
                .filter { it.artist.isYouTubeArtist || it.artist.isLocal }
                .reverseIf(descending)
        }

    fun albums(sortType: AlbumSortType, descending: Boolean): Flow<List<Album>> =
        when (sortType) {
            AlbumSortType.CREATE_DATE -> albumsByCreateDateAsc()
            AlbumSortType.NAME ->
                albumsByNameAsc().map { albums ->
                    val comparator = platformLocalePrimaryComparator()
                    albums.sortedWith(compareBy(comparator) { it.album.title })
                }

            AlbumSortType.ARTIST ->
                albumsByCreateDateAsc().map { albums ->
                    val comparator = platformLocalePrimaryComparator()
                    albums.sortedWith(compareBy(comparator) { album -> album.artists.joinToString("") { it.name } })
                }

            AlbumSortType.YEAR -> albumsByYearAsc()
            AlbumSortType.SONG_COUNT -> albumsBySongCountAsc()
            AlbumSortType.LENGTH -> albumsByLengthAsc()
            AlbumSortType.PLAY_TIME -> albumsByPlayTimeAsc()
            AlbumSortType.RECENTLY_PLAYED -> albumsByPlayTimeAsc()
        }.map { albums ->
            if (sortType == AlbumSortType.YEAR) sortAlbumsByReleaseDate(albums, descending)
            else albums.reverseIf(descending)
        }

    fun albumsLiked(sortType: AlbumSortType, descending: Boolean): Flow<List<Album>> =
        when (sortType) {
            AlbumSortType.CREATE_DATE -> albumsLikedByCreateDateAsc()
            AlbumSortType.NAME ->
                albumsLikedByNameAsc().map { albums ->
                    val comparator = platformLocalePrimaryComparator()
                    albums.sortedWith(compareBy(comparator) { it.album.title })
                }

            AlbumSortType.ARTIST ->
                albumsLikedByCreateDateAsc().map { albums ->
                    val comparator = platformLocalePrimaryComparator()
                    albums.sortedWith(compareBy(comparator) { album -> album.artists.joinToString("") { it.name } })
                }

            AlbumSortType.YEAR -> albumsLikedByYearAsc()
            AlbumSortType.SONG_COUNT -> albumsLikedBySongCountAsc()
            AlbumSortType.LENGTH -> albumsLikedByLengthAsc()
            AlbumSortType.PLAY_TIME -> albumsLikedByPlayTimeAsc()
            AlbumSortType.RECENTLY_PLAYED -> albumsLikedByPlayTimeAsc()
        }.map { rows ->
            val albums = rows.filterNot { it.album.isSingleRelease() }
            if (sortType == AlbumSortType.YEAR) sortAlbumsByReleaseDate(albums, descending)
            else albums.reverseIf(descending)
        }

    fun albumsUploaded(sortType: AlbumSortType, descending: Boolean): Flow<List<Album>> =
        when (sortType) {
            AlbumSortType.CREATE_DATE -> albumsUploadedByCreateDateAsc()
            AlbumSortType.NAME ->
                albumsUploadedByNameAsc().map { albums ->
                    val comparator = platformLocalePrimaryComparator()
                    albums.sortedWith(compareBy(comparator) { it.album.title })
                }

            AlbumSortType.ARTIST ->
                albumsUploadedByCreateDateAsc().map { albums ->
                    val comparator = platformLocalePrimaryComparator()
                    albums.sortedWith(compareBy(comparator) { album -> album.artists.joinToString("") { it.name } })
                }

            AlbumSortType.YEAR -> albumsUploadedByYearAsc()
            AlbumSortType.SONG_COUNT -> albumsUploadedBySongCountAsc()
            AlbumSortType.LENGTH -> albumsUploadedByLengthAsc()
            AlbumSortType.PLAY_TIME -> albumsUploadedByPlayTimeAsc()
            AlbumSortType.RECENTLY_PLAYED -> albumsUploadedByPlayTimeAsc()
        }.map { albums ->
            if (sortType == AlbumSortType.YEAR) sortAlbumsByReleaseDate(albums, descending)
            else albums.reverseIf(descending)
        }

    fun downloadedSongs(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        when (sortType) {
            SongSortType.CREATE_DATE -> downloadedSongsByCreateDateAsc()
            SongSortType.NAME ->
                downloadedSongsByNameAsc().map { songs ->
                    val comparator = platformLocalePrimaryComparator()
                    songs.sortedWith(compareBy(comparator) { it.song.title })
                }

            SongSortType.ARTIST ->
                downloadedSongsByNameAsc().map { songs ->
                    val comparator = platformLocalePrimaryComparator()
                    songs.sortedWith(compareBy(comparator) { song -> song.orderedArtists.joinToString("") { it.name } })
                }

            SongSortType.PLAY_TIME -> downloadedSongsByPlayTimeAsc()
            SongSortType.RECENTLY_PLAYED -> downloadedSongsByPlayTimeAsc()
        }.map { it.reverseIf(descending) }

    fun albumsDownloaded(sortType: AlbumSortType, descending: Boolean): Flow<List<Album>> =
        albumsDownloadedByDateDesc().map { albums ->
            val comparator = platformLocalePrimaryComparator()
            val sorted =
                when (sortType) {
                    AlbumSortType.CREATE_DATE -> albums.asReversed()
                    AlbumSortType.NAME -> albums.sortedWith(compareBy(comparator) { it.album.title })
                    AlbumSortType.ARTIST -> albums.sortedWith(compareBy(comparator) { album -> album.artists.joinToString("") { it.name } })
                    AlbumSortType.SONG_COUNT -> albums.sortedBy { it.album.songCount }
                    AlbumSortType.LENGTH -> albums.sortedBy { it.album.duration }
                    AlbumSortType.PLAY_TIME -> albums.sortedBy { it.timeListened ?: 0L }
                    AlbumSortType.RECENTLY_PLAYED -> albums.sortedBy { it.timeListened ?: 0L }
                    AlbumSortType.YEAR -> sortAlbumsByReleaseDate(albums, descending)
                }
            if (sortType == AlbumSortType.YEAR) sorted else sorted.reverseIf(descending)
        }

    fun uploadedSongs(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        when (sortType) {
            SongSortType.CREATE_DATE -> uploadedSongsByCreateDateAsc()
            SongSortType.NAME ->
                uploadedSongsByNameAsc().map { songs ->
                    val comparator = platformLocalePrimaryComparator()
                    songs.sortedWith(compareBy(comparator) { it.song.title })
                }

            SongSortType.ARTIST ->
                uploadedSongsByRowIdAsc().map { songs ->
                    val comparator = platformLocalePrimaryComparator()
                    songs
                        .sortedWith(compareBy(comparator) { song -> song.orderedArtists.joinToString("") { it.name } })
                        .groupBy { it.album?.title }
                        .flatMap { (_, songsByAlbum) ->
                            songsByAlbum.sortedBy { song -> song.orderedArtists.joinToString("") { it.name } }
                        }
                }

            SongSortType.PLAY_TIME -> uploadedSongsByPlayTimeAsc()
            SongSortType.RECENTLY_PLAYED -> uploadedSongsByPlayTimeAsc()
        }.map { it.reverseIf(descending) }

    fun podcastEpisodes(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        when (sortType) {
            SongSortType.CREATE_DATE -> podcastEpisodesByCreateDateAsc()
            SongSortType.NAME ->
                podcastEpisodesByNameAsc().map { songs ->
                    val comparator = platformLocalePrimaryComparator()
                    songs.sortedWith(compareBy(comparator) { it.song.title })
                }

            SongSortType.ARTIST ->
                podcastEpisodesByRowIdAsc().map { songs ->
                    val comparator = platformLocalePrimaryComparator()
                    songs
                        .sortedWith(compareBy(comparator) { song -> song.orderedArtists.joinToString("") { it.name } })
                        .groupBy { it.album?.title }
                        .flatMap { (_, songsByAlbum) ->
                            songsByAlbum.sortedBy { song -> song.orderedArtists.joinToString("") { it.name } }
                        }
                }

            SongSortType.PLAY_TIME -> podcastEpisodesByPlayTimeAsc()
            SongSortType.RECENTLY_PLAYED -> podcastEpisodesByPlayTimeAsc()
        }.map { it.reverseIf(descending) }

    fun savedPodcastEpisodes(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        when (sortType) {
            SongSortType.CREATE_DATE -> savedPodcastEpisodesByCreateDateAsc()
            SongSortType.NAME ->
                savedPodcastEpisodesByNameAsc().map { songs ->
                    val comparator = platformLocalePrimaryComparator()
                    songs.sortedWith(compareBy(comparator) { it.song.title })
                }

            SongSortType.ARTIST ->
                savedPodcastEpisodesByNameAsc().map { songs ->
                    val comparator = platformLocalePrimaryComparator()
                    songs.sortedWith(compareBy(comparator) { song -> song.orderedArtists.joinToString("") { it.name } })
                }

            SongSortType.PLAY_TIME -> savedPodcastEpisodesByPlayTimeAsc()
            SongSortType.RECENTLY_PLAYED -> savedPodcastEpisodesByPlayTimeAsc()
        }.map { it.reverseIf(descending) }

    fun downloadedPodcastEpisodes(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        when (sortType) {
            SongSortType.CREATE_DATE -> downloadedPodcastEpisodesByCreateDateAsc()
            SongSortType.NAME ->
                downloadedPodcastEpisodesByNameAsc().map { songs ->
                    val comparator = platformLocalePrimaryComparator()
                    songs.sortedWith(compareBy(comparator) { it.song.title })
                }

            SongSortType.ARTIST ->
                downloadedPodcastEpisodesByNameAsc().map { songs ->
                    val comparator = platformLocalePrimaryComparator()
                    songs.sortedWith(compareBy(comparator) { song -> song.orderedArtists.joinToString("") { it.name } })
                }

            SongSortType.PLAY_TIME -> downloadedPodcastEpisodesByPlayTimeAsc()
            SongSortType.RECENTLY_PLAYED -> downloadedPodcastEpisodesByPlayTimeAsc()
        }.map { it.reverseIf(descending) }

    fun playlists(sortType: PlaylistSortType, descending: Boolean): Flow<List<Playlist>> =
        when (sortType) {
            PlaylistSortType.CREATE_DATE -> playlistsByCreateDateAsc()
            PlaylistSortType.RECENTLY_PLAYED -> playlistsByCreateDateAsc()
            PlaylistSortType.NAME ->
                playlistsByNameAsc().map { playlists ->
                    val comparator = platformLocalePrimaryComparator()
                    playlists.sortedWith(compareBy(comparator) { it.playlist.name })
                }

            PlaylistSortType.SONG_COUNT -> playlistsBySongCountAsc()
            PlaylistSortType.LAST_UPDATED -> playlistsByCreateDateAsc().map { playlists ->
                playlists.sortedBy { it.playlist.libraryUpdateTime }
            }
        }.map { it.reverseIf(descending) }

    fun songs(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        when (sortType) {
            SongSortType.CREATE_DATE -> savedLibraryTracksByCreateDateAsc()
            SongSortType.NAME ->
                savedLibraryTracksByNameAsc().map { songs ->
                    val comparator = platformLocalePrimaryComparator()
                    songs.sortedWith(compareBy(comparator) { it.song.title })
                }

            SongSortType.ARTIST ->
                savedLibraryTracksByRowIdAsc().map { songs ->
                    val comparator = platformLocalePrimaryComparator()
                    songs
                        .sortedWith(compareBy(comparator) { song -> song.orderedArtists.joinToString("") { it.name } })
                        .groupBy { it.album?.title }
                        .flatMap { (_, songsByAlbum) ->
                            songsByAlbum.sortedBy { song -> song.orderedArtists.joinToString("") { it.name } }
                        }
                }

            SongSortType.PLAY_TIME -> savedLibraryTracksByPlayTimeAsc()
            SongSortType.RECENTLY_PLAYED -> savedLibraryTracksByPlayTimeAsc()
        }.map { it.reverseIf(descending) }

    fun likedSongs(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        when (sortType) {
            SongSortType.CREATE_DATE -> likedSongsByCreateDateAsc()
            SongSortType.NAME ->
                likedSongsByNameAsc().map { songs ->
                    val comparator = platformLocalePrimaryComparator()
                    songs.sortedWith(compareBy(comparator) { it.song.title })
                }

            SongSortType.ARTIST ->
                likedSongsByRowIdAsc().map { songs ->
                    val comparator = platformLocalePrimaryComparator()
                    songs
                        .sortedWith(compareBy(comparator) { song -> song.orderedArtists.joinToString("") { it.name } })
                        .groupBy { it.album?.title }
                        .flatMap { (_, songsByAlbum) ->
                            songsByAlbum.sortedBy { song -> song.orderedArtists.joinToString("") { it.name } }
                        }
                }

            SongSortType.PLAY_TIME -> likedSongsByPlayTimeAsc()
            SongSortType.RECENTLY_PLAYED -> likedSongsByPlayTimeAsc()
        }.map { it.reverseIf(descending) }

    fun starredSongs(sortType: SongSortType, descending: Boolean): Flow<List<Song>> =
        when (sortType) {
            SongSortType.CREATE_DATE -> starredSongsByCreateDateAsc()
            SongSortType.NAME ->
                starredSongsByNameAsc().map { songs ->
                    val comparator = platformLocalePrimaryComparator()
                    songs.sortedWith(compareBy(comparator) { it.song.title })
                }

            SongSortType.ARTIST ->
                starredSongsByRowIdAsc().map { songs ->
                    val comparator = platformLocalePrimaryComparator()
                    songs
                        .sortedWith(compareBy(comparator) { song -> song.orderedArtists.joinToString("") { it.name } })
                        .groupBy { it.album?.title }
                        .flatMap { (_, songsByAlbum) ->
                            songsByAlbum.sortedBy { song -> song.orderedArtists.joinToString("") { it.name } }
                        }
                }

            SongSortType.PLAY_TIME -> starredSongsByPlayTimeAsc()
            SongSortType.RECENTLY_PLAYED -> starredSongsByPlayTimeAsc()
        }.map { it.reverseIf(descending) }

    private fun <T> List<T>.reverseIf(shouldReverse: Boolean): List<T> =
        if (shouldReverse) asReversed() else this
}
