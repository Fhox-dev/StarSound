/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db.daos

import androidx.room3.Dao
import androidx.room3.Query
import androidx.room3.Transaction
import com.metrolist.music.db.entities.PlaylistSong
import com.metrolist.music.db.entities.Song
import kotlinx.coroutines.flow.Flow

data class SavedSingleTrack(val id: String, val savedAt: kotlinx.datetime.LocalDateTime)

@Dao
interface SongLibraryDao {
    @Transaction
    @Query("SELECT * FROM song WHERE id = :songId")
    fun song(songId: String?): Flow<Song?>

    @Transaction
    @Query("SELECT * FROM song WHERE id = :songId LIMIT 1")
    suspend fun getSongById(songId: String): Song?

    @Transaction
    @Query("SELECT * FROM song WHERE id IN (:songIds)")
    suspend fun getSongsByIds(songIds: List<String>): List<Song>

    @Transaction
    @Query("SELECT * FROM song WHERE title IN (:titles) AND isLocal = 0 AND isUploaded = 0 AND isVideo = 0 AND isEpisode = 0")
    suspend fun catalogSongsByTitle(titles: List<String>): List<Song>

    @Transaction
    @Query("SELECT * FROM song")
    fun allSongs(): Flow<List<Song>>

    @Query("SELECT COUNT(*) FROM song")
    fun allSongsCount(): Flow<Int>

    @Query("SELECT thumbnailUrl FROM song WHERE thumbnailUrl IS NOT NULL ORDER BY rowId DESC LIMIT :limit")
    fun allSongsThumbnailUrls(limit: Int = 4): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM song WHERE isDownloaded = 1 AND (isEpisode = 0 OR isEpisode IS NULL)")
    fun downloadedSongsCount(): Flow<Int>

    @Query("SELECT thumbnailUrl FROM song WHERE isDownloaded = 1 AND thumbnailUrl IS NOT NULL AND (isEpisode = 0 OR isEpisode IS NULL) ORDER BY dateDownload DESC, rowId DESC LIMIT :limit")
    fun downloadedSongThumbnailUrls(limit: Int = 4): Flow<List<String>>

    @Query("SELECT COUNT(*) FROM song WHERE isDownloaded = 1 OR isLocal = 1")
    fun offlineSongsCount(): Flow<Int>

    @Query("SELECT thumbnailUrl FROM song WHERE (isDownloaded = 1 OR isLocal = 1) AND thumbnailUrl IS NOT NULL ORDER BY COALESCE(dateDownload, inLibrary) DESC, rowId DESC LIMIT :limit")
    fun offlineSongThumbnailUrls(limit: Int = 4): Flow<List<String>>

    @Transaction
    @Query("SELECT * FROM song WHERE isLocal = 1")
    fun localSongs(): Flow<List<Song>>

    @Query("UPDATE song SET playbackPosition = :position WHERE id = :songId")
    suspend fun updatePlaybackPosition(songId: String, position: Long?)

    @Query("SELECT playbackPosition FROM song WHERE id = :songId")
    suspend fun getPlaybackPosition(songId: String): Long?

    @Query("SELECT playbackPosition FROM song WHERE id = :songId")
    fun playbackPositionFlow(songId: String): Flow<Long?>

    @Query("UPDATE song SET libraryAddToken = :libraryAddToken, libraryRemoveToken = :libraryRemoveToken WHERE id = :songId")
    suspend fun addLibraryTokens(songId: String, libraryAddToken: String?, libraryRemoveToken: String?)

    @Transaction
    @Query("SELECT COUNT(1) FROM related_song_map WHERE songId = :songId LIMIT 1")
    suspend fun hasRelatedSongs(songId: String): Boolean

    @Transaction
    @Query("SELECT song.* FROM song WHERE id IN (SELECT relatedSongId FROM related_song_map WHERE songId = :songId)")
    fun getRelatedSongs(songId: String): Flow<List<Song>>

    @Transaction
    @Query(
        """
        SELECT song.*
        FROM (SELECT * FROM related_song_map GROUP BY relatedSongId) map
        JOIN song ON song.id = map.relatedSongId
        WHERE songId = :songId
        """,
    )
    suspend fun relatedSongs(songId: String): List<Song>

    @Transaction
    @Query("SELECT * FROM song WHERE isDownloaded = 1 AND (isEpisode = 0 OR isEpisode IS NULL) ORDER BY dateDownload")
    fun downloadedSongsByCreateDateAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE isDownloaded = 1 AND (isEpisode = 0 OR isEpisode IS NULL) ORDER BY title")
    fun downloadedSongsByNameAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE isDownloaded = 1 AND (isEpisode = 0 OR isEpisode IS NULL) ORDER BY totalPlayTime")
    fun downloadedSongsByPlayTimeAsc(): Flow<List<Song>>

    @Query("SELECT DISTINCT playlist_song_map.playlistId FROM playlist_song_map JOIN song ON song.id = playlist_song_map.songId WHERE song.isDownloaded = 1")
    fun playlistIdsWithDownloadedSongs(): Flow<List<String>>

    @Transaction
    @Query("SELECT * FROM song WHERE isUploaded = 1 ORDER BY dateDownload")
    fun uploadedSongsByCreateDateAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE isUploaded = 1 ORDER BY title")
    fun uploadedSongsByNameAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE isUploaded = 1 ORDER BY totalPlayTime")
    fun uploadedSongsByPlayTimeAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE isUploaded = 1 ORDER BY rowId")
    fun uploadedSongsByRowIdAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE isEpisode = 1 ORDER BY inLibrary")
    fun podcastEpisodesByCreateDateAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE isEpisode = 1 ORDER BY title")
    fun podcastEpisodesByNameAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE isEpisode = 1 ORDER BY totalPlayTime")
    fun podcastEpisodesByPlayTimeAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE isEpisode = 1 ORDER BY rowId")
    fun podcastEpisodesByRowIdAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE isEpisode = 1 AND isDownloaded = 1 ORDER BY dateDownload")
    fun downloadedPodcastEpisodesByCreateDateAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE isEpisode = 1 AND isDownloaded = 1 ORDER BY title")
    fun downloadedPodcastEpisodesByNameAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE isEpisode = 1 AND isDownloaded = 1 ORDER BY totalPlayTime")
    fun downloadedPodcastEpisodesByPlayTimeAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE isEpisode = 1 AND inLibrary IS NOT NULL ORDER BY inLibrary DESC")
    fun savedPodcastEpisodesByCreateDateAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE isEpisode = 1 AND inLibrary IS NOT NULL ORDER BY title")
    fun savedPodcastEpisodesByNameAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE isEpisode = 1 AND inLibrary IS NOT NULL ORDER BY totalPlayTime")
    fun savedPodcastEpisodesByPlayTimeAsc(): Flow<List<Song>>

    @Transaction
    @Query(
        """
        SELECT DISTINCT song.*
        FROM song
        JOIN playlist_song_map ON playlist_song_map.songId = song.id
        JOIN playlist ON playlist.id = playlist_song_map.playlistId
        WHERE playlist.bookmarkedAt IS NOT NULL
        """,
    )
    fun songsInBookmarkedPlaylists(): Flow<List<Song>>

    @Transaction
    @Query(
        """
        SELECT DISTINCT song.*
        FROM song
        JOIN song_album_map ON song_album_map.songId = song.id
        JOIN album ON album.id = song_album_map.albumId
        WHERE album.bookmarkedAt IS NOT NULL
        """,
    )
    fun songsInBookmarkedAlbums(): Flow<List<Song>>

    @Transaction
    @Query(
        """
        SELECT * FROM song
        WHERE isEpisode = 0 AND (inLibrary IS NOT NULL OR liked = 1 OR totalPlayTime > 0)
          AND (:query = '' OR title LIKE '%' || :query || '%' OR EXISTS (
              SELECT 1 FROM song_artist_map JOIN artist ON artist.id = song_artist_map.artistId
              WHERE song_artist_map.songId = song.id AND artist.name LIKE '%' || :query || '%'
          ))
        ORDER BY liked DESC, totalPlayTime DESC, rowId DESC
        LIMIT :limit
        """,
    )
    fun playlistDraftSongs(query: String = "", limit: Int = 120): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE inLibrary IS NOT NULL ORDER BY rowId")
    fun songsByRowIdAsc(): Flow<List<Song>>

    @Transaction
    @Query(
        """
        SELECT * FROM song
        WHERE (song.inLibrary IS NOT NULL OR EXISTS (
            SELECT 1 FROM song_album_map
            JOIN album ON album.id = song_album_map.albumId
            WHERE song_album_map.songId = song.id
                AND (album.bookmarkedAt IS NOT NULL OR album.inLibrary IS NOT NULL)
        ))
            AND (song.isEpisode = 0 OR song.isEpisode IS NULL)
        ORDER BY rowId
        """,
    )
    fun savedLibraryTracksByRowIdAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE inLibrary IS NOT NULL ORDER BY inLibrary")
    fun songsByCreateDateAsc(): Flow<List<Song>>

    @Transaction
    @Query(
        """
        SELECT * FROM song
        WHERE (song.inLibrary IS NOT NULL OR EXISTS (
            SELECT 1 FROM song_album_map
            JOIN album ON album.id = song_album_map.albumId
            WHERE song_album_map.songId = song.id
                AND (album.bookmarkedAt IS NOT NULL OR album.inLibrary IS NOT NULL)
        ))
            AND (song.isEpisode = 0 OR song.isEpisode IS NULL)
        ORDER BY COALESCE(
            song.inLibrary,
            (
                SELECT MAX(COALESCE(album.bookmarkedAt, album.inLibrary))
                FROM song_album_map
                JOIN album ON album.id = song_album_map.albumId
                WHERE song_album_map.songId = song.id
                    AND (album.bookmarkedAt IS NOT NULL OR album.inLibrary IS NOT NULL)
            )
        )
        """,
    )
    fun savedLibraryTracksByCreateDateAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE inLibrary IS NOT NULL ORDER BY title")
    fun songsByNameAsc(): Flow<List<Song>>

    @Transaction
    @Query(
        """
        SELECT * FROM song
        WHERE (song.inLibrary IS NOT NULL OR EXISTS (
            SELECT 1 FROM song_album_map
            JOIN album ON album.id = song_album_map.albumId
            WHERE song_album_map.songId = song.id
                AND (album.bookmarkedAt IS NOT NULL OR album.inLibrary IS NOT NULL)
        ))
            AND (song.isEpisode = 0 OR song.isEpisode IS NULL)
        ORDER BY song.title
        """,
    )
    fun savedLibraryTracksByNameAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE inLibrary IS NOT NULL ORDER BY totalPlayTime")
    fun songsByPlayTimeAsc(): Flow<List<Song>>

    @Transaction
    @Query(
        """
        SELECT * FROM song
        WHERE (song.inLibrary IS NOT NULL OR EXISTS (
            SELECT 1 FROM song_album_map
            JOIN album ON album.id = song_album_map.albumId
            WHERE song_album_map.songId = song.id
                AND (album.bookmarkedAt IS NOT NULL OR album.inLibrary IS NOT NULL)
        ))
            AND (song.isEpisode = 0 OR song.isEpisode IS NULL)
        ORDER BY song.totalPlayTime
        """,
    )
    fun savedLibraryTracksByPlayTimeAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE noteTitle IS NOT NULL OR noteRating IS NOT NULL OR noteText IS NOT NULL ORDER BY rowId DESC")
    fun songsWithNotes(): Flow<List<Song>>

    @Query("SELECT id FROM song WHERE (liked OR starred) AND (isEpisode = 0 OR isEpisode IS NULL) ORDER BY likedDate DESC, rowId DESC")
    fun favoriteIdsByDate(): Flow<List<String>>

    // Read-only projection. A saved release must never enqueue a track like.
    @Query("""
        SELECT s.id, MAX(a.bookmarkedAt) AS savedAt
        FROM album a
        JOIN song s ON s.id IN (SELECT songId FROM song_album_map WHERE albumId = a.id)
            OR (s.albumId = a.id AND NOT EXISTS (SELECT 1 FROM song_album_map WHERE albumId = a.id))
        WHERE a.bookmarkedAt IS NOT NULL AND s.isEpisode = 0
            AND LOWER(TRIM(COALESCE(a.albumType, ''))) != 'ep'
            AND LOWER(TRIM(COALESCE(a.albumType, ''))) NOT LIKE 'ep %'
            AND LOWER(COALESCE(a.albumType, '')) NOT LIKE '%extended play%'
            AND (a.songCount = 1 OR LOWER(a.albumType) LIKE '%single%' OR LOWER(a.albumType) LIKE '%singol%')
        GROUP BY s.id ORDER BY savedAt DESC, s.id
    """)
    fun savedSingleTracks(): Flow<List<SavedSingleTrack>>

    @Transaction
    @Query("SELECT * FROM song WHERE liked ORDER BY rowId")
    fun likedSongsByRowIdAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE liked ORDER BY likedDate")
    fun likedSongsByCreateDateAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE liked ORDER BY title")
    fun likedSongsByNameAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE liked ORDER BY totalPlayTime")
    fun likedSongsByPlayTimeAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT COUNT(1) FROM song WHERE liked")
    fun likedSongsCount(): Flow<Int>

    @Transaction
    @Query("SELECT COUNT(1) FROM song WHERE starred")
    fun starredSongsCount(): Flow<Int>

    @Query("SELECT thumbnailUrl FROM song WHERE liked = 1 AND thumbnailUrl IS NOT NULL ORDER BY likedDate DESC LIMIT :limit")
    fun lastLikedSongThumbnails(limit: Int = 4): Flow<List<String>>

    @Query("SELECT thumbnailUrl FROM song WHERE starred = 1 AND thumbnailUrl IS NOT NULL ORDER BY rowId DESC LIMIT :limit")
    fun starredSongThumbnails(limit: Int = 4): Flow<List<String>>

    @Transaction
    @Query("SELECT * FROM song WHERE starred ORDER BY rowId")
    fun starredSongsByRowIdAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE starred ORDER BY rowId")
    fun starredSongsByCreateDateAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE starred ORDER BY title")
    fun starredSongsByNameAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM song WHERE starred ORDER BY totalPlayTime")
    fun starredSongsByPlayTimeAsc(): Flow<List<Song>>

    @Transaction
    @Query("SELECT song.* FROM song JOIN song_album_map ON song.id = song_album_map.songId WHERE song_album_map.albumId = :albumId")
    fun albumSongs(albumId: String): Flow<List<Song>>

    @Transaction
    @Query("SELECT * FROM playlist_song_map WHERE playlistId = :playlistId ORDER BY position")
    fun playlistSongs(playlistId: String): Flow<List<PlaylistSong>>
}
