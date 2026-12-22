package com.metrolist.music.repository

import com.metrolist.innertube.utils.morePreciseAlbumReleaseDate
import com.metrolist.music.db.InternalDatabase
import androidx.room3.immediateTransaction
import androidx.room3.useWriterConnection
import com.metrolist.innertube.models.PlaylistItem
import com.metrolist.innertube.pages.ArtistPage
import com.metrolist.music.db.daos.ArtistCatalogDao
import com.metrolist.music.db.daos.AlbumCatalogDao
import com.metrolist.music.db.daos.CoreLibraryDao
import com.metrolist.music.db.daos.PlayCountDao
import com.metrolist.music.db.daos.PlaylistCatalogDao
import com.metrolist.music.db.daos.SongLibraryDao
import com.metrolist.music.db.entities.ArtistEntity
import com.metrolist.music.db.entities.AlbumArtistMap
import com.metrolist.music.db.entities.AlbumEntity
import com.metrolist.music.db.entities.PlayCountEntity
import com.metrolist.music.db.entities.Playlist
import com.metrolist.music.db.entities.PlaylistEntity
import com.metrolist.music.db.entities.PlaylistSongMap
import com.metrolist.music.db.entities.Song
import com.metrolist.music.db.entities.SongAlbumMap
import com.metrolist.music.db.entities.SongArtistMap
import com.metrolist.music.db.entities.SongEntity
import com.metrolist.music.db.currentLocalDateTime
import kotlinx.datetime.LocalDateTime
import com.metrolist.music.utils.resizeYouTubeArtworkUrl
import com.metrolist.music.utils.TitleFeaturingParser
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

data class TrackArtistInput(
    val id: String?,
    val name: String,
)

data class AlbumArtistInput(
    val id: String?,
    val name: String,
)

data class TrackWriteInput(
    val song: SongEntity,
    val artists: List<TrackArtistInput>,
)

data class AlbumWriteInput(
    val album: AlbumEntity,
    val tracks: List<TrackWriteInput>,
    val artists: List<AlbumArtistInput>?,
)

/** Shared write operations that coordinate the library DAOs. */
class LibraryWriteRepository(database: InternalDatabase) :
    AlbumCatalogDao by database.albumCatalogDao,
    ArtistCatalogDao by database.artistCatalogDao,
    CoreLibraryDao by database.coreLibraryDao,
    PlayCountDao by database.playCountDao,
    PlaylistCatalogDao by database.playlistCatalogDao,
    SongLibraryDao by database.songLibraryDao {

    private val database = database

    suspend fun updateDownloadedInfo(songId: String, downloaded: Boolean, date: LocalDateTime?) {
        updateDownloadedInfoShared(songId, downloaded, date)
    }

    suspend fun inLibrary(songId: String, inLibrary: LocalDateTime?) {
        inLibraryShared(songId, inLibrary)
    }

    suspend fun insertSong(song: SongEntity, artists: List<TrackArtistInput>) {
        inWriteTransaction {
            if (insert(song) == -1L) {
                restoreMissingSongArtistsInTransaction(song.id, artists)
            } else {
                insertSongArtists(song.id, artists)
            }
        }
    }

    suspend fun restoreMissingSongArtists(songId: String, artists: List<TrackArtistInput>) {
        inWriteTransaction {
            restoreMissingSongArtistsInTransaction(songId, artists)
        }
    }

    suspend fun setSongLike(
        song: SongEntity,
        artists: List<TrackArtistInput>,
        liked: Boolean,
    ): SongEntity =
        inWriteTransaction {
            val stored = getSongByIdShared(song.id)?.song
            val updated = (stored ?: song).withLikeStatus(liked)
            if (stored == null) {
                insertSongInTransaction(updated, artists)
            } else {
                restoreMissingSongArtistsInTransaction(song.id, artists)
                update(updated)
            }
            updated
        }

    suspend fun updateSong(song: Song, updatedSong: SongEntity, artists: List<TrackArtistInput>) {
        inWriteTransaction {
            updateSongInTransaction(song, updatedSong, artists)
        }
    }

    suspend fun insertAlbum(input: AlbumWriteInput) {
        inWriteTransaction {
            val incomingAlbum = input.album
            if (insert(incomingAlbum) == -1L) {
                val existing = getAlbumEntity(incomingAlbum.id) ?: return@inWriteTransaction
                if (getAlbumSongMapCount(incomingAlbum.id) > 0) {
                    incomingAlbum.albumType?.let { updateAlbumTypeIfMissing(incomingAlbum.id, it) }
                    return@inWriteTransaction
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
            insertAlbumContents(input, includeArtists = true)
        }
    }

    suspend fun updateAlbum(album: AlbumEntity, input: AlbumWriteInput) {
        inWriteTransaction {
            val pageAlbum = input.album
            val currentAlbum = getAlbumEntity(pageAlbum.id) ?: album
            val acceptedReleaseDate = morePreciseAlbumReleaseDate(
                currentAlbum.releaseDate,
                pageAlbum.releaseDate,
                pageAlbum.year,
            )
            update(
                currentAlbum.copy(
                    id = pageAlbum.id,
                    playlistId = pageAlbum.playlistId,
                    title = pageAlbum.title,
                    year = pageAlbum.year,
                    releaseDate = acceptedReleaseDate ?: currentAlbum.releaseDate,
                    releaseDateSource = if (acceptedReleaseDate != null) {
                        pageAlbum.releaseDateSource
                    } else if (currentAlbum.releaseDate != null) {
                        currentAlbum.releaseDateSource
                    } else {
                        pageAlbum.releaseDateSource ?: currentAlbum.releaseDateSource
                    },
                    albumType = pageAlbum.albumType ?: currentAlbum.albumType,
                    thumbnailUrl = pageAlbum.thumbnailUrl,
                    songCount = pageAlbum.songCount,
                    duration = pageAlbum.duration,
                    explicit = pageAlbum.explicit,
                ),
            )
            if (input.tracks.isNotEmpty()) clearAlbumSongs(pageAlbum.id)
            insertAlbumContents(input, includeArtists = false)
            input.artists?.let { artists ->
                albumArtistMaps(album.id).forEach { delete(it) }
                insertAlbumArtists(pageAlbum.id, artists)
            }
        }
    }

    suspend fun updateArtist(artist: ArtistEntity, page: ArtistPage) {
        inWriteTransaction {
            update(
                artist.copy(
                    name = page.artist.title,
                    thumbnailUrl = page.artist.thumbnail?.resizeYouTubeArtworkUrl(544, 544),
                    lastUpdateTime = currentLocalDateTime(),
                ),
            )
        }
    }

    suspend fun updatePlaylist(playlist: com.metrolist.music.db.entities.PlaylistEntity, item: PlaylistItem) {
        inWriteTransaction {
            update(
                playlist.copy(
                    name = item.title,
                    browseId = item.id,
                    thumbnailUrl = item.thumbnail,
                    isEditable = item.isEditable,
                    remoteSongCount = item.songCountText?.let { Regex("""\d+""").find(it)?.value?.toIntOrNull() },
                    playEndpointParams = item.playEndpoint?.params,
                    shuffleEndpointParams = item.shuffleEndpoint?.params,
                    radioEndpointParams = item.radioEndpoint?.params,
                ),
            )
        }
    }

    suspend fun addSongToPlaylist(playlist: Playlist, songIds: List<String>) {
        inWriteTransaction {
            var position = playlist.songCount
            songIds.forEach { id ->
                if (getSongByIdShared(id) != null) {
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
    }

    suspend fun createPlaylistWithSongs(playlist: PlaylistEntity, tracks: List<TrackWriteInput>) {
        inWriteTransaction {
            insert(playlist)
            tracks.distinctBy { it.song.id }.forEachIndexed { index, track ->
                insertSongInTransaction(track.song, track.artists)
                insert(
                    PlaylistSongMap(
                        playlistId = playlist.id,
                        songId = track.song.id,
                        position = index,
                    ),
                )
            }
        }
    }

    /** Stores local additions first and returns their IDs in selection order for later sync. */
    suspend fun appendPlaylistTracks(
        playlist: PlaylistEntity,
        tracks: List<TrackWriteInput>,
    ): List<String> =
        inWriteTransaction {
            val existingMaps = playlistSongMaps(playlist.id, 0)
            val existingIds = existingMaps.mapTo(mutableSetOf()) { it.songId }
            var position = (existingMaps.maxOfOrNull { it.position } ?: -1) + 1
            val pending = tracks.distinctBy { it.song.id }.filterNot { it.song.id in existingIds }
            pending.forEach { track ->
                insertSongInTransaction(track.song, track.artists)
                insert(
                    PlaylistSongMap(
                        playlistId = playlist.id,
                        songId = track.song.id,
                        position = position++,
                    ),
                )
            }
            if (pending.isNotEmpty()) {
                updatePlaylistLastUpdated(playlist.id)
                if (playlist.browseId != null) pausePlaylistAutoSync(playlist.id)
            }
            pending.map { it.song.id }
        }

    suspend fun linkFeaturedArtist(song: Song, resolvedArtists: Map<String, ArtistEntity?>): Boolean =
        inWriteTransaction {
            val current = getSongByIdShared(song.id) ?: return@inWriteTransaction false
            if (current.title != song.title) return@inWriteTransaction false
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
                replacedMaps.forEach { map ->
                    delete(map)
                    maps.remove(map)
                }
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
            true
        }

    suspend fun incrementPlayCount(songId: String) {
        inWriteTransaction {
            val now = Clock.System.now().toLocalDateTime(TimeZone.UTC)
            val currentCount = getPlayCountByMonthValue(songId, now.year, now.monthNumber)
            if (currentCount <= 0) insertPlayCount(PlayCountEntity(songId, now.year, now.monthNumber, 0))
            incrementPlayCount(songId, now.year, now.monthNumber)
        }
    }

    private suspend fun restoreMissingSongArtistsInTransaction(songId: String, artists: List<TrackArtistInput>) {
        if (artists.none { it.name.isNotBlank() }) return
        val song = getSongByIdShared(songId) ?: return
        if (song.artists.any { it.name.isNotBlank() }) return
        song.artistMaps.forEach { delete(it) }
        insertSongArtists(songId, artists)
    }

    private suspend fun insertSongInTransaction(song: SongEntity, artists: List<TrackArtistInput>) {
        if (insert(song) == -1L) {
            restoreMissingSongArtistsInTransaction(song.id, artists)
        } else {
            insertSongArtists(song.id, artists)
        }
    }

    private suspend fun insertSongArtists(songId: String, artists: List<TrackArtistInput>) {
        artists.filter { it.name.isNotBlank() }.forEachIndexed { index, artist ->
            val artistId = artist.id ?: artistByName(artist.name)?.id ?: ArtistEntity.generateArtistId()
            insert(ArtistEntity(id = artistId, name = artist.name, channelId = artist.id))
            insert(SongArtistMap(songId = songId, artistId = artistId, position = index))
        }
    }

    private suspend fun updateSongInTransaction(song: Song, updatedSong: SongEntity, artists: List<TrackArtistInput>) {
        update(updatedSong)
        if (artists.any { it.name.isNotBlank() }) {
            songArtistMap(song.id).forEach { delete(it) }
            insertSongArtists(song.id, artists)
        }
    }

    private suspend fun insertAlbumContents(input: AlbumWriteInput, includeArtists: Boolean) {
        input.tracks.forEachIndexed { index, track ->
            insertSongInTransaction(track.song, track.artists)
            val existingSong = getSongByIdShared(track.song.id)
            if (existingSong != null) {
                val updatedSong = track.song.mergeTrackFieldsOnto(existingSong.song)
                updateSongInTransaction(existingSong, updatedSong, track.artists)
            }
            upsert(SongAlbumMap(songId = track.song.id, albumId = input.album.id, index = index))
        }
        if (includeArtists) input.artists?.let { insertAlbumArtists(input.album.id, it) }
    }

    private suspend fun insertAlbumArtists(albumId: String, artists: List<AlbumArtistInput>) {
        artists.forEachIndexed { index, artist ->
            val entity = ArtistEntity(
                id = artist.id ?: artistByName(artist.name)?.id ?: ArtistEntity.generateArtistId(),
                name = artist.name,
            )
            insert(entity)
            insert(AlbumArtistMap(albumId = albumId, artistId = entity.id, order = index))
        }
    }

    private fun SongEntity.mergeTrackFieldsOnto(existing: SongEntity): SongEntity =
        existing.copy(
            title = title,
            duration = duration,
            thumbnailUrl = thumbnailUrl,
            albumId = albumId,
            albumName = albumName,
            libraryAddToken = libraryAddToken,
            libraryRemoveToken = libraryRemoveToken,
        )

    private suspend fun <T> inWriteTransaction(block: suspend LibraryWriteRepository.() -> T): T =
        database.useWriterConnection { transactor ->
            transactor.immediateTransaction { block(this@LibraryWriteRepository) }
        }
}
