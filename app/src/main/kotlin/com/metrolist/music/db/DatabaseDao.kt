/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db

import androidx.room.Dao
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.Transaction
import androidx.sqlite.db.SupportSQLiteQuery
import com.metrolist.innertube.pages.AlbumPage
import kotlinx.coroutines.flow.Flow
import com.metrolist.music.extensions.toSQLiteQuery
import com.metrolist.music.models.MediaMetadata
import com.metrolist.music.models.toMediaMetadata
import com.metrolist.music.ui.utils.resize
import java.time.LocalDateTime

/**
 * Helloo! Note from a dev:
 * SQL Injection Prevention:
 * - All queries use Room's parameterized query syntax with :paramName placeholders
 * - Query parameters are automatically sanitized by Room's SQLite implementation
 * - NEVER concatenate user input directly into queries (e.g., "WHERE id = " + userInput)
 * - Room automatically handles escaping and prevents SQL injection attacks
 *
 * Safe pattern: @Query("SELECT * FROM song WHERE id = :songId")
 * Unsafe pattern: @Query("SELECT * FROM song WHERE id = " + userInput) // DO NOT USE
 */
@Dao
interface DatabaseDao {
    @Query("SELECT likedDate FROM song WHERE liked = 1 ORDER BY likedDate DESC LIMIT 1")
    fun lastLikedSongDate(): Flow<LocalDateTime?>

    @Query("UPDATE song SET isDownloaded = :downloaded, dateDownload = :date WHERE id = :songId")
    fun updateDownloadedInfo(songId: String, downloaded: Boolean, date: LocalDateTime?)

    @Query("UPDATE song SET inLibrary = :inLibrary WHERE id = :songId")
    @Transaction
    fun inLibrary(songId: String, inLibrary: LocalDateTime?)

    @RawQuery
    fun raw(supportSQLiteQuery: SupportSQLiteQuery): Int

    fun checkpoint() {
        raw("PRAGMA wal_checkpoint(FULL)".toSQLiteQuery())
    }


}

internal fun AlbumPage.toSongMediaMetadata(): List<MediaMetadata> = songs.map { song ->
    val metadata = song.toMediaMetadata()
    if (album.browseId.startsWith("itunes:")) {
        metadata.copy(
            thumbnailUrl = album.thumbnail,
            album = MediaMetadata.Album(id = album.browseId, title = album.title),
        )
    } else metadata
}
