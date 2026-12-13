package com.metrolist.music.models

import com.metrolist.music.db.entities.CategoryStats
import com.metrolist.music.db.entities.EventWithSong
import com.metrolist.music.models.aggregateReverieRecap
import com.metrolist.music.models.ReverieMonth
import com.metrolist.music.models.ReverieRecapArtistInput
import com.metrolist.music.models.ReverieRecapAlbumInput
import com.metrolist.music.models.ReverieRecapCategoryInput
import com.metrolist.music.models.ReverieRecapEventInput
import com.metrolist.music.models.ReverieRecapSongInput
import com.metrolist.music.models.ReverieRankSummary
import java.time.YearMonth
import java.util.Locale

data class ReverieGenre(val name: String, val milliseconds: Long, val songCount: Int, val soundtrack: MediaMetadata)

data class ReverieRank(
    val id: String,
    val title: String,
    val subtitle: String,
    val artwork: String?,
    val milliseconds: Long,
    val plays: Int,
    val soundtrack: MediaMetadata,
)

data class ReverieRecap(
    val month: YearMonth,
    val milliseconds: Long,
    val plays: Int,
    val songs: List<ReverieRank>,
    val artists: List<ReverieRank>,
    val albums: List<ReverieRank>,
    val categories: List<CategoryStats>,
    val dailyMilliseconds: List<Long>,
    val genres: List<ReverieGenre> = emptyList(),
) {
    val minutes: Long get() = milliseconds / 60_000
    val activeDays: Int get() = dailyMilliseconds.count { it > 0 }
    val peakDay: Int get() = dailyMilliseconds.indices.maxByOrNull { dailyMilliseconds[it] }?.plus(1) ?: 1
    val eligible: Boolean get() = hasEnoughReverieData(songs.size, milliseconds, activeDays)
    val chapters: List<ReverieChapter> get() = reverieChapterOrder(month, buildList {
        add(ReverieChapter.OVERTURE)
        add(ReverieChapter.TIME)
        add(ReverieChapter.RHYTHM)
        if (artists.isNotEmpty()) add(ReverieChapter.ARTIST)
        add(ReverieChapter.SONG)
        if (genres.isNotEmpty()) add(ReverieChapter.GENRES)
        if (categories.isNotEmpty()) add(ReverieChapter.COLOURS)
        if (albums.isNotEmpty()) add(ReverieChapter.ALBUM)
        add(ReverieChapter.POSTER)
    })

    private val soundtracks: Map<ReverieChapter, MediaMetadata> by lazy {
        val available = songs.map { it.soundtrack }.distinctBy { it.id }
        val genreTrack = genres.firstOrNull()?.soundtrack
        val candidates = buildList {
            available.forEachIndexed { index, track ->
                add(track.toReverieSoundtrackCandidate("available:$index"))
            }
            genreTrack?.let { add(it.toReverieSoundtrackCandidate("genre")) }
        }
        val metadataByKey = buildMap {
            available.forEachIndexed { index, track -> put("available:$index", track) }
            genreTrack?.let { put("genre", it) }
        }
        val selected = assignReverieSoundtracks(
            chapters = chapters,
            available = candidates.take(available.size),
            genreCandidate = candidates.lastOrNull()?.takeIf { genreTrack != null },
            artistId = artists.firstOrNull()?.id,
            albumId = albums.firstOrNull()?.id,
        )
        selected.mapNotNull { (chapter, candidate) ->
            metadataByKey[candidate.key]?.let { chapter to it }
        }.toMap()
    }

    private fun MediaMetadata.toReverieSoundtrackCandidate(key: String) = ReverieSoundtrackCandidate(
        key = key,
        id = id,
        artistIds = artists.map { it.id }.toSet(),
        artistKeys = artists.map {
            it.id?.takeIf(String::isNotBlank) ?: it.name.trim().lowercase(Locale.ROOT)
        }.filter(String::isNotBlank).toSet(),
        albumId = album?.id,
    )

    fun soundtrack(chapter: ReverieChapter): MediaMetadata? = soundtracks[chapter]

    fun backgroundArtworkId(chapter: ReverieChapter): String? = when (chapter) {
        ReverieChapter.OVERTURE -> songs.firstOrNull()?.id
        ReverieChapter.POSTER -> albums.firstOrNull()?.id ?: songs.firstOrNull()?.id
        ReverieChapter.ARTIST -> artists.firstOrNull()?.id
        ReverieChapter.ALBUM -> albums.firstOrNull()?.id
        ReverieChapter.SONG -> songs.firstOrNull()?.id
        else -> soundtrack(chapter)?.id ?: songs.firstOrNull()?.id
    }
}


fun rankReverieGenres(songs: List<ReverieRank>, assignments: Map<String, List<String>>): List<ReverieGenre> =
    rankReverieGenreAssignments(
        songs.map { ReverieGenreSong(it.id, it.milliseconds) },
        assignments,
    ).mapNotNull { ranked ->
        songs.firstOrNull { it.id == ranked.representativeSongId }?.let {
            ReverieGenre(ranked.name, ranked.milliseconds, ranked.songCount, it.soundtrack)
        }
    }

/** Snapshot only recorded listening. Preview playback never enters the history database. */
fun createReverieRecap(
    month: YearMonth,
    events: List<EventWithSong>,
    categories: List<CategoryStats> = emptyList(),
    hideVideoSongs: Boolean = false,
    hideExplicit: Boolean = false,
): ReverieRecap {
    val sharedEvents = events.map { row ->
        val song = row.song
        ReverieRecapEventInput(
            timestamp = row.event.timestamp,
            playTime = row.event.playTime,
            song = ReverieRecapSongInput(
                id = song.id,
                title = song.title,
                artwork = song.thumbnailUrl,
                explicit = song.song.explicit,
                video = song.song.isVideo,
                episode = song.song.isEpisode,
                artists = song.orderedArtists.map { artist ->
                    ReverieRecapArtistInput(artist.id, artist.name, artist.thumbnailUrl)
                },
                album = song.album?.let { album ->
                    ReverieRecapAlbumInput(album.id, album.title, album.thumbnailUrl)
                },
            ),
        )
    }
    val aggregated = aggregateReverieRecap(
        month = ReverieMonth(month.year, month.monthValue),
        events = sharedEvents,
        categories = categories.map { ReverieRecapCategoryInput(it.name, it.timeListened) },
        hideVideoSongs = hideVideoSongs,
        hideExplicit = hideExplicit,
    )
    fun ReverieRankSummary.toAppRank(): ReverieRank {
        val representative = events.first { it.song.id == representativeSongId }.song
        return ReverieRank(
            id = id,
            title = title,
            subtitle = subtitle,
            artwork = artwork,
            milliseconds = milliseconds,
            plays = plays,
            soundtrack = representative.toMediaMetadata(),
        )
    }
    return ReverieRecap(
        month = month,
        milliseconds = aggregated.milliseconds,
        plays = aggregated.plays,
        songs = aggregated.songs.map { it.toAppRank() },
        artists = aggregated.artists.map { it.toAppRank() },
        albums = aggregated.albums.map { it.toAppRank() },
        categories = aggregated.categoryIndexes.map(categories::get),
        dailyMilliseconds = aggregated.dailyMilliseconds,
    )
}
