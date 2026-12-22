/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db.entities

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.Index
import androidx.room3.PrimaryKey
import com.metrolist.music.db.currentLocalDateTime
import kotlinx.datetime.LocalDateTime

/** Hidden bias compensating for early word-timing animation. */
const val LYRICS_OFFSET_BIAS_MS = 250L

@Entity(
    tableName = "song",
    indices = [
        Index(value = ["albumId"]),
        Index(value = ["inLibrary"]),
        Index(value = ["liked"]),
        Index(value = ["isDownloaded"]),
        Index(value = ["title"]),
    ],
)
data class SongEntity(
    @PrimaryKey val id: String,
    val title: String,
    val duration: Int = -1,
    val thumbnailUrl: String? = null,
    val albumId: String? = null,
    val albumName: String? = null,
    @ColumnInfo(defaultValue = "0")
    val explicit: Boolean = false,
    val year: Int? = null,
    val date: LocalDateTime? = null,
    val dateModified: LocalDateTime? = null,
    val liked: Boolean = false,
    val likedDate: LocalDateTime? = null,
    val totalPlayTime: Long = 0,
    val inLibrary: LocalDateTime? = null,
    val dateDownload: LocalDateTime? = null,
    @ColumnInfo(name = "isLocal", defaultValue = false.toString())
    val isLocal: Boolean = false,
    val libraryAddToken: String? = null,
    val libraryRemoveToken: String? = null,
    @ColumnInfo(defaultValue = "0")
    val lyricsOffset: Int = 0,
    @ColumnInfo(defaultValue = true.toString())
    val romanizeLyrics: Boolean = true,
    @ColumnInfo(defaultValue = "0")
    val isDownloaded: Boolean = false,
    @ColumnInfo(name = "isUploaded", defaultValue = false.toString())
    val isUploaded: Boolean = false,
    @ColumnInfo(name = "isVideo", defaultValue = false.toString())
    val isVideo: Boolean = false,
    @ColumnInfo(name = "isEpisode", defaultValue = false.toString())
    val isEpisode: Boolean = false,
    @ColumnInfo(name = "playbackPosition", defaultValue = "NULL")
    val playbackPosition: Long? = null,
    @ColumnInfo(name = "uploadEntityId", defaultValue = "NULL")
    val uploadEntityId: String? = null,
    @ColumnInfo(name = "isCached", defaultValue = "0")
    val isCached: Boolean = false,
    @ColumnInfo(name = "starred", defaultValue = "0")
    val starred: Boolean = false,
    @ColumnInfo(name = "noteTitle", defaultValue = "NULL")
    val noteTitle: String? = null,
    @ColumnInfo(name = "noteRating", defaultValue = "NULL")
    val noteRating: Float? = null,
    @ColumnInfo(name = "noteText", defaultValue = "NULL")
    val noteText: String? = null,
) {
    fun localToggleLike() =
        if (liked) clearLike() else copy(liked = true, likedDate = currentLocalDateTime())

    fun withLikeStatus(isLiked: Boolean): SongEntity {
        if (!isLiked) return clearLike()

        val timestamp = if (liked) likedDate ?: currentLocalDateTime() else currentLocalDateTime()
        return copy(
            liked = true,
            likedDate = timestamp,
            inLibrary = inLibrary ?: timestamp,
        )
    }

    fun clearLike(): SongEntity =
        copy(
            liked = false,
            starred = false,
            likedDate = null,
            inLibrary = if (wasAddedToLibraryByLike()) null else inLibrary,
        )

    /** Like-created library timestamps follow likedDate; older timestamps mean an independent save. */
    private fun wasAddedToLibraryByLike(): Boolean =
        likedDate != null && inLibrary != null && inLibrary >= likedDate

    fun localToggleLibrary() =
        copy(
            liked = if (inLibrary == null) liked else false,
            inLibrary = if (inLibrary == null) currentLocalDateTime() else null,
            likedDate = if (inLibrary == null) likedDate else null,
        )

    fun toggleUploaded() = copy(isUploaded = !isUploaded)

    fun toggleStarred() = copy(starred = !starred)

    val effectiveLyricsOffset: Long
        get() = lyricsOffset + LYRICS_OFFSET_BIAS_MS
}
