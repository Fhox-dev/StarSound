/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.db.entities

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import com.metrolist.music.db.currentLocalDateTime
import kotlinx.datetime.LocalDateTime

@Entity(tableName = "album")
data class AlbumEntity(
    @PrimaryKey val id: String,
    val playlistId: String? = null,
    val title: String,
    val year: Int? = null,
    @ColumnInfo(defaultValue = "NULL") val albumType: String? = null,
    @ColumnInfo(defaultValue = "NULL") val releaseDate: String? = null,
    @ColumnInfo(defaultValue = "NULL") val releaseDateSource: String? = null,
    val thumbnailUrl: String? = null,
    val themeColor: Int? = null,
    val songCount: Int,
    val duration: Int,
    @ColumnInfo(defaultValue = "0")
    val explicit: Boolean = false,
    val lastUpdateTime: LocalDateTime = currentLocalDateTime(),
    val bookmarkedAt: LocalDateTime? = null,
    val likedDate: LocalDateTime? = null,
    val inLibrary: LocalDateTime? = null,
    @ColumnInfo(name = "isLocal", defaultValue = false.toString())
    val isLocal: Boolean = false,
    @ColumnInfo(name = "isUploaded", defaultValue = false.toString())
    val isUploaded: Boolean = false,
    @ColumnInfo(name = "noteTitle", defaultValue = "NULL")
    val noteTitle: String? = null,
    @ColumnInfo(name = "noteRating", defaultValue = "NULL")
    val noteRating: Float? = null,
    @ColumnInfo(name = "noteText", defaultValue = "NULL")
    val noteText: String? = null,
) {
    fun localToggleLike() = copy(
        bookmarkedAt = if (bookmarkedAt != null) null else currentLocalDateTime(),
    )

    fun toggleUploaded() = copy(
        isUploaded = !isUploaded,
    )

    fun toggleLibrary() = copy(
        inLibrary = if (inLibrary != null) null else currentLocalDateTime(),
    )
}
