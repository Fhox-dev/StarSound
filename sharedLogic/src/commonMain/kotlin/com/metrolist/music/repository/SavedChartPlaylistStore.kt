package com.metrolist.music.repository

import androidx.room3.immediateTransaction
import androidx.room3.useWriterConnection
import com.metrolist.innertube.models.SongItem
import com.metrolist.music.data.remote.ChartBackendPolicy
import com.metrolist.music.data.remote.ChartMarket
import com.metrolist.music.data.remote.ChartTrack
import com.metrolist.music.data.remote.DailyChart
import com.metrolist.music.db.InternalDatabase
import com.metrolist.music.db.currentLocalDateTime
import com.metrolist.music.db.daos.CoreLibraryDao
import com.metrolist.music.db.daos.PlaylistCatalogDao
import com.metrolist.music.db.entities.Playlist
import com.metrolist.music.db.entities.PlaylistEntity
import com.metrolist.music.db.entities.PlaylistSongMap
import com.metrolist.music.db.toLibraryTrackWriteInput
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

/** Shared persistence rules for bookmarked daily chart playlists. */
class SavedChartPlaylistStore(
    private val database: InternalDatabase,
    private val writes: LibraryWriteRepository,
) :
    CoreLibraryDao by database.coreLibraryDao,
    PlaylistCatalogDao by database.playlistCatalogDao {

    private val lock = Mutex()

    fun playlist(market: ChartMarket): Flow<Playlist?> =
        database.playlistCatalogDao.playlist(ChartBackendPolicy.playlistId(market.code))

    suspend fun toggleBookmark(chart: DailyChart, songs: Map<String, SongItem>, title: String) = lock.withLock {
        val market = ChartMarket(chart.marketCode)
        val id = ChartBackendPolicy.playlistId(market.code)
        val previous = playlistBlocking(id)?.playlist
        if (previous?.bookmarkedAt != null) {
            inWriteTransaction {
                playlistBlocking(id)?.playlist?.let { update(it.copy(bookmarkedAt = null)) }
            }
            return@withLock
        }
        val today = todayUtc()
        if (chart.tracks.isEmpty() || !ChartBackendPolicy.supportsMarket(market.code) ||
            !ChartBackendPolicy.shouldUpdateSavedChart(chart.date, null, today.toString())
        ) {
            return@withLock
        }

        val fingerprint = ChartBackendPolicy.rankingFingerprint(chart.date, chart.tracks.map { it.spotifyId })
        val entity = (previous ?: PlaylistEntity(id = id, name = title)).copy(
            name = title,
            browseId = null,
            isLocal = true,
            isEditable = false,
            isAutoSync = false,
            bookmarkedAt = currentLocalDateTime(),
            lastUpdateTime = chart.date.toDatabaseDateTime(),
            remoteSongCount = chart.tracks.size,
            playEndpointParams = fingerprint,
        )
        inWriteTransaction {
            val latest = playlistBlocking(id)?.playlist
            if (latest != null && !ChartBackendPolicy.shouldUpdateSavedChart(
                    chart.date,
                    latest.lastUpdateTime?.toDate()?.toString(),
                    today.toString(),
                )
            ) {
                update(latest.copy(bookmarkedAt = latest.bookmarkedAt ?: currentLocalDateTime()))
                return@inWriteTransaction
            }
            val current = entity.copy(
                createdAt = latest?.createdAt ?: entity.createdAt,
                bookmarkedAt = latest?.bookmarkedAt ?: entity.bookmarkedAt,
            )
            if (latest == null) insert(current) else update(current)
            mergeResolvedSongs(
                id = entity.id,
                chart = chart,
                songs = songs,
                clearPrevious = ChartBackendPolicy.shouldReplaceSavedChart(
                    latest?.playEndpointParams,
                    fingerprint,
                    latest?.lastUpdateTime?.toDate()?.toString(),
                    chart.date,
                ),
            )
        }
    }

    suspend fun synchronize(chart: DailyChart, songs: Map<String, SongItem>, title: String) = lock.withLock {
        val market = ChartMarket(chart.marketCode)
        val today = todayUtc()
        val previous = playlistBlocking(ChartBackendPolicy.playlistId(market.code))?.playlist ?: return@withLock
        if (chart.tracks.isEmpty() || previous.bookmarkedAt == null || !ChartBackendPolicy.supportsMarket(market.code) ||
            !ChartBackendPolicy.shouldUpdateSavedChart(
                chart.date,
                previous.lastUpdateTime?.toDate()?.toString(),
                today.toString(),
            )
        ) {
            return@withLock
        }
        val fingerprint = ChartBackendPolicy.rankingFingerprint(chart.date, chart.tracks.map { it.spotifyId })
        // A cache hit can come from several screens. Resolved tracks are filled independently.
        if (previous.playEndpointParams == fingerprint && previous.remoteSongCount == chart.tracks.size &&
            previous.name == title
        ) return@withLock
        inWriteTransaction {
            val latest = playlistBlocking(previous.id)?.playlist ?: return@inWriteTransaction
            if (latest.bookmarkedAt == null || !ChartBackendPolicy.shouldUpdateSavedChart(
                    chart.date,
                    latest.lastUpdateTime?.toDate()?.toString(),
                    today.toString(),
                )
            ) {
                return@inWriteTransaction
            }
            update(
                latest.copy(
                    name = title,
                    remoteSongCount = chart.tracks.size,
                    lastUpdateTime = chart.date.toDatabaseDateTime(),
                    playEndpointParams = fingerprint,
                ),
            )
            mergeResolvedSongs(
                id = previous.id,
                chart = chart,
                songs = songs,
                clearPrevious = ChartBackendPolicy.shouldReplaceSavedChart(
                    latest.playEndpointParams,
                    fingerprint,
                    latest.lastUpdateTime?.toDate()?.toString(),
                    chart.date,
                ),
            )
        }
    }

    suspend fun resolved(track: ChartTrack, song: SongItem, charts: Collection<DailyChart>) = lock.withLock {
        charts.forEach { chart ->
            val currentTrack = chart.tracks.find { it.spotifyId == track.spotifyId } ?: return@forEach
            val id = ChartBackendPolicy.playlistId(ChartMarket(chart.marketCode).code)
            val playlist = playlistBlocking(id)?.playlist ?: return@forEach
            if (playlist.bookmarkedAt == null || playlist.lastUpdateTime?.toDate()?.toString() != chart.date) {
                return@forEach
            }
            inWriteTransaction {
                val latest = playlistBlocking(id)?.playlist ?: return@inWriteTransaction
                if (latest.bookmarkedAt == null || latest.lastUpdateTime?.toDate()?.toString() != chart.date) {
                    return@inWriteTransaction
                }
                insertChartSong(song)
                val existing = playlistSongMaps(song.id).firstOrNull { it.playlistId == id }
                if (existing == null) {
                    insert(PlaylistSongMap(playlistId = id, songId = song.id, position = currentTrack.rank - 1))
                } else if (existing.position != currentTrack.rank - 1) {
                    update(existing.copy(position = currentTrack.rank - 1))
                }
            }
        }
    }

    private suspend fun mergeResolvedSongs(
        id: String,
        chart: DailyChart,
        songs: Map<String, SongItem>,
        clearPrevious: Boolean,
    ) {
        if (clearPrevious) clearPlaylist(id)
        val existing = playlistSongMaps(id, 0).associateBy { it.songId }
        chart.tracks.mapNotNull { track -> songs[track.spotifyId]?.let { track to it } }
            .distinctBy { it.second.id }
            .forEach { (track, song) ->
                insertChartSong(song)
                val previous = existing[song.id]
                if (previous == null) {
                    insert(PlaylistSongMap(playlistId = id, songId = song.id, position = track.rank - 1))
                } else if (previous.position != track.rank - 1) {
                    update(previous.copy(position = track.rank - 1))
                }
            }
    }

    private suspend fun insertChartSong(song: SongItem) {
        val input = song.toLibraryTrackWriteInput()
        writes.insertSong(input.song, input.artists)
    }

    private suspend fun <T> inWriteTransaction(block: suspend SavedChartPlaylistStore.() -> T): T =
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction { block(this@SavedChartPlaylistStore) }
        }

    private fun todayUtc(): LocalDate {
        val now = Clock.System.now().toLocalDateTime(TimeZone.UTC)
        return LocalDate(now.year, now.monthNumber, now.dayOfMonth)
    }

    private fun String.toDatabaseDateTime(): LocalDateTime {
        val date = LocalDate.parse(this)
        return LocalDateTime(date.year, date.monthNumber, date.dayOfMonth, 0, 0)
    }

    private fun LocalDateTime.toDate(): LocalDate = LocalDate(year, monthNumber, dayOfMonth)
}
