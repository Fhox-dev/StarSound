/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.utils.spotify.account

import com.metrolist.music.constants.FavoriteSource
import com.metrolist.music.constants.FavoriteSourcePriority
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

data class LibraryImportOrder(
    val priority: FavoriteSourcePriority = FavoriteSourcePriority.AUTOMATIC,
    val startedAt: Long? = null,
) {
    // January and February 2000 are the legacy import slots, never release years.
    fun source(date: LocalDateTime): FavoriteSource? = when {
        date.year == 2000 && date.month.ordinal == 0 -> FavoriteSource.YOUTUBE_MUSIC
        date.year == 2000 && date.month.ordinal == 1 -> FavoriteSource.SPOTIFY
        startedAt != null && date.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds() < startedAt ->
            FavoriteSource.STARSOUND
        else -> null
    }

    fun <T> sort(rows: List<T>, descending: Boolean, date: (T) -> LocalDateTime?): List<T> {
        val groups = rows.groupBy { date(it)?.let(::source) }
        val ordered = (listOf(null) + priority.sources).flatMap { group ->
            groups[group].orEmpty().sortedByDescending(date)
        }
        return if (descending) ordered else ordered.asReversed()
    }
}

object FavoriteOrderPolicy {
    fun beginImport(state: FavoriteSnapshot, source: FavoriteSource, requested: FavoriteSourcePriority, now: Long): FavoriteSnapshot {
        if (source.name in state.importedSources) return state
        val order = state.importPriority?.let { FavoriteSourcePriority.valueOf(it).sources.toMutableList() }
        val priority = if (order == null) requested else {
            order.remove(source)
            order.add(requested.sources.indexOf(source), source)
            FavoriteSourcePriority.fromOrder(order)
        }
        return state.copy(importPriority = priority.name, importedSources = state.importedSources + source.name,
            firstImportAt = state.firstImportAt ?: now)
    }

    fun mergeOrders(
        youtube: List<String>,
        spotify: List<String>,
        priority: FavoriteSourcePriority,
        local: List<String> = emptyList(),
        recent: List<String> = emptyList(),
    ): List<String> = orderedGroups(youtube, spotify, priority, local, recent).flatten()

    /** Keeps the newest activity first, then preserves one group per configured source. */
    fun orderedGroups(
        youtube: List<String>,
        spotify: List<String>,
        priority: FavoriteSourcePriority,
        local: List<String> = emptyList(),
        recent: List<String> = emptyList(),
    ): List<List<String>> {
        val seen = hashSetOf<String>()
        fun firstOccurrences(ids: List<String>): List<String> = ids.filter(seen::add)

        val groups = mutableListOf(firstOccurrences(recent))
        for (source in priority.sources) {
            val ids = when (source) {
                FavoriteSource.STARSOUND -> local
                FavoriteSource.YOUTUBE_MUSIC -> youtube
                FavoriteSource.SPOTIFY -> spotify
            }
            groups += firstOccurrences(ids)
        }
        return groups
    }

    /** Unmatched Spotify URIs keep their place until a playable song ID is available. */
    fun orderedKeys(
        snapshot: FavoriteSnapshot,
        youtubeOwner: String?,
        priority: FavoriteSourcePriority,
        databaseIds: List<String>,
    ): List<String> = orderedGroups(snapshot, youtubeOwner, priority, databaseIds).flatten()

    fun orderedGroups(
        snapshot: FavoriteSnapshot,
        youtubeOwner: String?,
        priority: FavoriteSourcePriority,
        databaseIds: List<String>,
        singleDates: Map<String, LocalDateTime> = emptyMap(),
    ): List<List<String>> {
        val order = LibraryImportOrder(snapshot.importPriority?.let { FavoriteSourcePriority.valueOf(it) } ?: priority, snapshot.firstImportAt)
        val sameOwner = youtubeOwner == null || snapshot.youtubeOwner == youtubeOwner
        val writes = snapshot.pendingYouTube.takeIf { sameOwner }.orEmpty()
        val localLikes = snapshot.localLikes
        fun visible(id: String) = localLikes[id]?.liked != false &&
            writes[id]?.liked != false && snapshot.pendingSpotify[id]?.liked != false
        val singles = singleDates.filterKeys(::visible).entries.groupBy { order.source(it.value) }
        fun singleIds(source: FavoriteSource) = singles[source].orEmpty().map { it.key }
        val youtube = snapshot.youtubeOrder.takeIf { sameOwner && snapshot.hasYouTubeSnapshot }
            .orEmpty().filter(::visible) + singleIds(FavoriteSource.YOUTUBE_MUSIC)
        val spotify = snapshot.spotifyTracks.entries.sortedByDescending { it.value.addedAt }
            .map { snapshot.spotifyMatches[it.key] ?: it.key }.filter(::visible) + singleIds(FavoriteSource.SPOTIFY)
        val remote = youtube.toHashSet().apply { addAll(spotify) }
        val recentActivity = linkedMapOf<String, Long>()
        fun recordActivity(id: String, at: Long) {
            if (!visible(id)) return
            recentActivity[id] = maxOf(at, recentActivity[id] ?: Long.MIN_VALUE)
        }
        singles[null].orEmpty().forEach { (id, date) ->
            recordActivity(id, date.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds())
        }
        youtube.forEach { id -> snapshot.youtubeTrackAddedAt[id]?.let { recordActivity(id, it) } }
        snapshot.spotifyTracks.forEach { (uri, like) ->
            val id = snapshot.spotifyMatches[uri] ?: uri
            val addedAt = like.addedAt
            if (addedAt != null && addedAt > (snapshot.spotifyTrackBaseline ?: Long.MAX_VALUE)) {
                recordActivity(id, addedAt)
            }
        }
        // App actions move items by timestamp; a later service addition can move ahead.
        snapshot.localLikes.forEach { (id, like) ->
            if (like.liked && like.at >= (snapshot.firstImportAt ?: Long.MIN_VALUE)) recordActivity(id, like.at)
        }
        writes.filterValues { it.liked }.forEach { (id, like) -> recordActivity(id, like.at) }
        snapshot.pendingSpotify.filterValues { it.liked }.forEach { (id, like) ->
            recordActivity(id, like.at)
        }
        val local = singleIds(FavoriteSource.STARSOUND).toCollection(linkedSetOf())
        localLikes.entries.sortedByDescending { it.value.at }.forEach { (id, like) ->
            if (!like.liked || writes[id]?.liked == false || snapshot.pendingSpotify[id]?.liked == false) return@forEach
            if (id !in remote && id !in recentActivity) local.add(id)
        }
        // Older versions also kept stars only in Room. Never assign them to a linked service.
        val inactiveYoutube = if (sameOwner) emptySet() else snapshot.youtubeOrder.toHashSet()
        databaseIds.filterTo(local) { id ->
            id !in remote && id !in snapshot.localLikes && id !in inactiveYoutube && id !in recentActivity &&
                writes[id]?.liked != false && snapshot.pendingSpotify[id]?.liked != false
        }
        return orderedGroups(
            youtube = youtube,
            spotify = spotify,
            priority = order.priority,
            local = local.toList(),
            recent = recentActivity.entries.sortedByDescending { it.value }.map { it.key },
        )
    }

    fun initialLibraryDate(spotify: Boolean, index: Int): LocalDateTime =
        LocalDateTime(2000, if (spotify) 2 else 1, 25, 0, 0)
            .toInstant(TimeZone.UTC)
            .minus(index.toLong(), DateTimeUnit.SECOND)
            .toLocalDateTime(TimeZone.UTC)

}
