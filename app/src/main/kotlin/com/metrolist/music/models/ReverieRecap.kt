package com.metrolist.music.models

import com.metrolist.music.db.entities.CategoryStats
import com.metrolist.music.db.entities.EventWithSong
import com.metrolist.music.db.toJavaLocalDateTime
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
    val listening = events.filter {
        YearMonth.from(requireNotNull(it.event.timestamp.toJavaLocalDateTime())) == month && it.event.playTime > 0 &&
            !it.song.song.isEpisode && (!hideVideoSongs || !it.song.song.isVideo) &&
            (!hideExplicit || !it.song.song.explicit)
    }
    val ranking = compareByDescending<ReverieRank> { it.milliseconds }
        .thenByDescending { it.plays }.thenBy { it.id }
    fun rank(id: String, title: String, subtitle: String, artwork: String?, rows: List<EventWithSong>): ReverieRank {
        val representative = rows.groupBy { it.song.id }.values
            .sortedWith(compareByDescending<List<EventWithSong>> { group -> group.sumOf { it.event.playTime } }
                .thenBy { it.first().song.id }).first().first().song
        return ReverieRank(id, title, subtitle, artwork, rows.sumOf { it.event.playTime }, rows.size, representative.toMediaMetadata())
    }
    val songs = listening.groupBy { it.song.id }.map { (id, rows) ->
        val song = rows.first().song
        rank(id, song.title, song.orderedArtists.joinToString { it.name }, song.thumbnailUrl, rows)
    }.sortedWith(ranking)
    val artists = listening.flatMap { row -> row.song.orderedArtists.distinctBy { it.id }.map { it to row } }
        .groupBy { it.first.id }.map { (id, pairs) ->
            val artist = pairs.first().first
            rank(id, artist.name, "", artist.thumbnailUrl, pairs.map { it.second })
        }.sortedWith(ranking)
    val albums = listening.filter { it.song.album != null }.groupBy { it.song.album!!.id }.map { (id, rows) ->
        val song = rows.first().song
        val album = song.album!!
        val artwork = album.thumbnailUrl?.takeIf(String::isNotBlank)
            ?: rows.firstNotNullOfOrNull { it.song.thumbnailUrl?.takeIf(String::isNotBlank) }
        rank(id, album.title, song.orderedArtists.joinToString { it.name }, artwork, rows)
    }.sortedWith(ranking)
    val days = LongArray(month.lengthOfMonth())
    listening.forEach { days[it.event.timestamp.day - 1] += it.event.playTime }
    return ReverieRecap(
        month, listening.sumOf { it.event.playTime }, listening.size, songs, artists, albums,
        // Category membership comes from YouTube Music playlists; it is not an inferred audio mood.
        categories.filter { (it.timeListened ?: 0) > 0 }.sortedByDescending { it.timeListened }, days.toList(),
    )
}
