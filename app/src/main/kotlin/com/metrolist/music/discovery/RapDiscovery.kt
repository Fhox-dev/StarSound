package com.metrolist.music.discovery

import com.metrolist.innertube.YouTube
import com.metrolist.music.db.entities.GeneratedPlaylist
import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.PlaylistItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.WatchEndpoint
import com.metrolist.innertube.models.WatchEndpoint.WatchEndpointMusicSupportedConfigs.WatchEndpointMusicConfig.Companion.MUSIC_VIDEO_TYPE_ATV
import com.metrolist.innertube.pages.ArtistPage
import com.metrolist.music.playback.queues.YouTubeQueue
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.ConcurrentHashMap
import java.text.Normalizer
import java.time.LocalDate
import java.util.Locale
import kotlin.math.ln
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

private val marks = Regex("""\p{M}+""")
private val separators = Regex("""[^\p{L}\p{N}]+""")
private fun key(value: String) = Normalizer.normalize(value.lowercase(Locale.ROOT), Normalizer.Form.NFKD)
    .replace(marks, "").replace(separators, " ").trim()

private data class Scene(
    val language: String,
    val searches: List<String>,
    val market: Regex,
    val genre: Regex,
    val biography: Regex,
    val words: Set<String>,
    val current: List<String>,
    val new: List<String>,
    val best: List<String>,
)

private val italianRap = Scene(
    language = "it",
    searches = listOf("rap italiano", "hip hop italiano", "rap Italia", "Italian rap", "rap ita"),
    market = Regex("""\b(ita|italia|italian[oaie]?|it)\b|rapita|italianrap|hiphopita"""),
    genre = Regex("""rap|hip ?hop|trap"""),
    biography = Regex("""\b(italian[oaie]?|italy|italia)\b"""),
    words = "non che per sono una alla nel nella con come anche piu gli hai sei mia mio io questa questo quello quando ancora mai solo senza tutto della degli delle siamo sempre niente voglio faccio dove qui cosa stato cosi ogni perche molto mentre tuo tua miei noi tra gia ho".split(" ").toSet(),
    current = listOf("hit del momento", "classifica", "top hits", "in tendenza", "successi"),
    new = listOf("novità", "nuove uscite", "ultime uscite", "new music", "uscite settimana"),
    best = listOf("il meglio", "grandi successi", "migliori canzoni", "best of", "storia"),
)

internal object RapDiscovery {
    private const val prefix = GeneratedPlaylist.GENRE_DISCOVERY_PREFIX
    private const val minimum = 40
    private const val target = 50
    private val scene = italianRap
    private val gate = Semaphore(6)
    private val release = Regex("""(?im)^(?:released on|pubblicato il|data di uscita)\s*:?\s*(\d{4}-\d{2}-\d{2})""")

    data class Card(val code: String, val title: String, val artist: MixPortrait? = null) {
        val id get() = prefix + code
    }

    data class Playlist(val card: Card, val tracks: List<SongItem>, val views: Map<String, Long>)

    fun featured(day: LocalDate) = listOf(
        Card("now", "Rap del momento"),
        Card("new", "Novità rap"),
        Card("hits_${day.year}", "Hit del ${day.year}"),
        Card("best", "Il meglio del rap"),
    )

    fun years(day: LocalDate) = listOf(1, 5, 10, 15).map { year(day.year - it) }
    private fun year(number: Int) = Card("year_$number", "Rap $number")
    private fun artistCard(artist: MixPortrait) = Card("artist_${artist.id}", "Il meglio di ${artist.name}", artist)

    private data class Candidate(val track: SongItem, val frequency: Int, val localSources: Int)
    private data class Ranked(val candidate: Candidate, val views: Long, val date: LocalDate?, val language: String?) {
        val song get() = candidate.track
    }

    private class Daily(val date: LocalDate) {
        val results = ConcurrentHashMap<String, Playlist>()
        val sources = ConcurrentHashMap<String, List<List<SongItem>>>()
        val locks = ConcurrentHashMap<String, Mutex>()
        val details = ConcurrentHashMap<String, YouTube.TrackDetails>()
        val languages = ConcurrentHashMap<String, Boolean>()
        val pages = ConcurrentHashMap<String, ArtistPage>()
        val localArtists = ConcurrentHashMap.newKeySet<String>()
        val portraits = ConcurrentHashMap<String, Card>()
        val catalogs = ConcurrentHashMap<String, List<AlbumItem>>()
        val albums = ConcurrentHashMap<String, List<SongItem>>()
        var artists = emptyList<Card>()
    }
    private var cache: Daily? = null
    @Synchronized private fun daily(day: LocalDate): Daily =
        cache?.takeIf { it.date == day } ?: Daily(day).also { cache = it }

    fun preview(id: String, day: LocalDate): Card? = daily(day).portraits[id]
        ?: (featured(day) + years(day)).find { it.id == id }

    private suspend fun <T, R : Any> List<T>.parallel(block: suspend (T) -> R?): List<R> = coroutineScope {
        map { input ->
            async {
                gate.withPermit {
                    currentCoroutineContext().ensureActive()
                    withTimeoutOrNull(12_000) { block(input) }
                }
            }
        }.awaitAll().filterNotNull()
    }

    private fun queries(code: String, day: LocalDate): List<String> {
        val year = code.substringAfter('_', day.year.toString())
        val terms = when {
            code == "new" -> scene.new
            code == "best" -> scene.best
            code.startsWith("year_") -> listOf("", "hits", "classifica", "top", "successi")
            else -> scene.current
        }
        return scene.searches.mapIndexed { index, phrase ->
            val period = if (code == "best") "" else year
            "$phrase $period ${terms[index % terms.size]}".trim()
        }
    }

    private fun <T> interleave(rows: List<List<T>>) = sequence {
        for (index in 0 until (rows.maxOfOrNull { it.size } ?: 0)) {
            for (row in rows) if (index < row.size) yield(row[index])
        }
    }

    // Do not wait for radio or video conversion to find the artists. Even video rows
    // have real artist channel IDs. Only catalog audio is admitted to a playlist.
    private suspend fun sources(code: String, data: Daily): List<List<SongItem>> {
        val key = if (code.startsWith("hits_") && code.endsWith(data.date.year.toString())) "now" else code
        return data.locks.getOrPut(key) { Mutex() }.withLock {
            data.sources[key] ?: collectSources(key, data.date).also {
                if (it.size >= 3) data.sources[key] = it
            }
        }
    }

    private suspend fun collectSources(code: String, day: LocalDate): List<List<SongItem>> {
        val period = code.substringAfter('_', "").toIntOrNull()
        val hits = queries(code, day).parallel { query ->
            YouTube.search(query, YouTube.SearchFilter.FILTER_COMMUNITY_PLAYLIST).getOrNull()
                ?.items.orEmpty().filterIsInstance<PlaylistItem>().filter { item ->
                    val title = key(item.title)
                    !item.isPodcast && scene.genre.containsMatchIn(title) && scene.market.containsMatchIn(title)
                }
        }
        // Older years often occur only in multi-year collections. Titles prioritize sources,
        // never establish the release year of a track.
        val choices = interleave(hits).distinctBy { it.id }.toList().sortedByDescending {
            val title = key(it.title)
            when {
                period != null && period.toString() in title -> 3
                period != null && (period / 10 * 10).toString() in title -> 2
                period != null && Regex("""(?:19|20)\d{2}""").containsMatchIn(title) -> 0
                code != "best" && day.year.toString() in title -> 2
                else -> 1
            }
        }.take(5)
        return choices.parallel { choice ->
            YouTube.playlist(choice.id).getOrNull()?.songs.orEmpty()
                .filterNot { it.isEpisode }.distinctBy { it.id }
        }.filter { it.isNotEmpty() }.takeIf { it.size >= 3 }.orEmpty()
    }

    private fun audio(song: SongItem) = !song.isEpisode && song.musicVideoType == MUSIC_VIDEO_TYPE_ATV &&
        song.album?.id?.startsWith("MPRE") == true && !song.artists.firstOrNull()?.id.isNullOrBlank()

    private fun artistOrder(lists: List<List<SongItem>>): List<String> {
        val leads = lists.map { row -> row.mapNotNull { it.artists.firstOrNull()?.id }.groupingBy { it }.eachCount() }
        return leads.flatMap { it.keys }.distinct().filter { it.startsWith("UC") }
            .sortedByDescending { id -> leads.sumOf { (it[id] ?: 0).coerceAtMost(5) + if (id in it) 5 else 0 } }
    }

    private suspend fun page(id: String, data: Daily) =
        data.pages[id] ?: YouTube.artist(id).getOrNull()?.also { data.pages[id] = it }

    private fun italianBiography(artist: ArtistPage) = scene.biography.containsMatchIn(key(artist.description.orEmpty()))

    private suspend fun lyricsMatch(song: SongItem, data: Daily): Boolean? {
        data.languages[song.id]?.let { return it }
        val endpoint = YouTube.next(WatchEndpoint(videoId = song.id)).getOrNull()?.lyricsEndpoint ?: return null
        val words = YouTube.lyrics(endpoint).getOrNull()?.let { key(it).split(' ') } ?: return null
        if (words.size < 24) return null
        val matches = words.filter { it in scene.words }
        val accepted = matches.distinct().size >= 3 && matches.size * 100 >= words.size * 4
        data.languages[song.id] = accepted
        return accepted
    }

    private suspend fun localPage(id: String, data: Daily): ArtistPage? {
        val page = page(id, data) ?: return null
        if (id in data.localArtists) return page
        if (!italianBiography(page)) {
            val sample = page.sections.flatMap { it.items }.filterIsInstance<SongItem>()
                .firstOrNull { audio(it) && it.artists.first().id == id } ?: return null
            if (lyricsMatch(sample, data) != true) return null
        }
        data.localArtists.add(id)
        return page
    }

    private suspend fun info(song: SongItem, data: Daily) = data.details[song.id]
        ?: YouTube.trackDetails(song.id)?.also { data.details[song.id] = it }

    suspend fun artists(day: LocalDate, onArtist: (List<Card>) -> Unit = {}): List<Card> = withContext(Dispatchers.IO) {
        if (!GeneratedPlaylist.GENRE_DISCOVERY_ENABLED) return@withContext emptyList()
        val data = daily(day)
        synchronized(data) { data.artists }.takeIf { it.size == 4 }?.let { return@withContext it }
        val selected = mutableListOf<Card>()
        withTimeoutOrNull(35_000) {
            val lists = sources("now", data)
            val repeated = artistOrder(lists).filter { id ->
                lists.count { row -> row.any { it.artists.firstOrNull()?.id == id } } >= 2
            }
            for (batch in repeated.take(24).chunked(8)) {
                val choices = batch.parallel { id ->
                    val page = localPage(id, data) ?: return@parallel null
                    val url = page.artist.thumbnail?.takeIf { it.isNotBlank() } ?: return@parallel null
                    val song = page.sections.flatMap { it.items }.filterIsInstance<SongItem>()
                        .firstOrNull { audio(it) && it.artists.first().id == id } ?: return@parallel null
                    val views = info(song, data)?.viewCount?.toLongOrNull() ?: return@parallel null
                    artistCard(MixPortrait(id, page.artist.title, url)) to views
                }
                for ((card, _) in choices.sortedByDescending { it.second }) {
                    data.portraits[card.id] = card
                    selected.add(card)
                    onArtist(selected.toList())
                    if (selected.size == 4) break
                }
                if (selected.size == 4) break
            }
        }
        selected.toList().also { synchronized(data) { data.artists = it } }
    }

    private suspend fun albumTracks(album: AlbumItem, data: Daily): List<SongItem> {
        data.albums[album.id]?.let { return it }
        val tracks = if (album.playlistId.isNotBlank()) {
            YouTube.albumSongs(album.playlistId, album).getOrNull()
        } else null
        val songs = tracks?.takeIf { it.isNotEmpty() } ?: YouTube.album(album.id).getOrNull()?.songs.orEmpty()
        return songs.filter(::audio).also { if (it.isNotEmpty()) data.albums[album.id] = it }
    }

    private suspend fun catalog(id: String, data: Daily, year: Int): List<AlbumItem> {
        val page = localPage(id, data) ?: return emptyList()
        val shelves = page.sections.filter { it.items.firstOrNull() is AlbumItem }
        val shown = shelves.flatMap { it.items }.filterIsInstance<AlbumItem>()
        val albums = shelves.firstOrNull()?.items.orEmpty().filterIsInstance<AlbumItem>()
        val more = if (albums.none { it.year == year } && year < (albums.mapNotNull { it.year }.minOrNull() ?: year)) {
            data.catalogs[id] ?: shelves.firstOrNull()?.moreEndpoint?.let { endpoint ->
                YouTube.artistItems(endpoint).getOrNull()?.items?.filterIsInstance<AlbumItem>()?.also {
                    data.catalogs[id] = it
                }
            }.orEmpty()
        } else emptyList()
        return (shown + more).distinctBy { it.id }.filter { it.year == year && it.id.startsWith("MPRE") }
    }

    private suspend fun community(code: String, data: Daily): List<Candidate> {
        val lists = sources(code, data)
        if (lists.isEmpty()) return emptyList()
        val sources = lists.map { row -> row.mapTo(mutableSetOf()) { it.id } }
        val leads = lists.map { row -> row.mapNotNull { it.artists.firstOrNull()?.id }.toSet() }
        val artists = artistOrder(lists)
        val native = interleave(lists).filter(::audio).distinctBy { it.id }.toList()
        val year = code.substringAfter('_', "").toIntOrNull()
        val radios = if (code == "now") {
            native.sortedByDescending { song -> sources.count { song.id in it } }
                .distinctBy { it.artists.first().id }.take(3).parallel { seed ->
                    YouTube.next(YouTubeQueue.radioEndpoint(seed.id)).getOrNull()?.items.orEmpty().filter(::audio)
                }
        } else emptyList()
        val rows = when {
            code == "best" -> artists.take(36).parallel { id ->
                localPage(id, data)?.sections.orEmpty().flatMap { it.items }.filterIsInstance<SongItem>().filter(::audio)
            }
            else -> {
                val period = year ?: data.date.year
                val releases = artists.take(if (period < data.date.year - 5) 65 else 42).parallel { id ->
                    catalog(id, data, period).take(if (code == "new") 4 else 2)
                }
                val albums = interleave(releases).distinctBy { it.id }.take(if (code == "new") 90 else 45).toList()
                albums.parallel { album -> albumTracks(album, data) }
            }
        }
        val ids = (lists + radios).map { row -> row.mapTo(hashSetOf()) { it.id } }
        val direct = interleave(listOf(native) + radios).distinctBy { it.id }.toList()
        val catalog = interleave(rows).distinctBy { it.id }.toList()
        val quota = when {
            code == "new" -> 20
            year != null -> 40
            else -> 100
        }
        return (direct.take(quota) + catalog + direct).distinctBy { it.id }.take(250).map { song ->
            val lead = song.artists.first().id
            Candidate(song, ids.count { song.id in it }.coerceAtLeast(1), leads.count { lead in it })
        }
    }

    private suspend fun discography(id: String, artist: ArtistPage, data: Daily): List<Candidate> {
        val section = artist.sections.firstOrNull { (it.items.firstOrNull() as? SongItem)?.album != null }
        val expanded = section?.moreEndpoint?.let { YouTube.artistItems(it).getOrNull() }
        val songs = (expanded?.items.orEmpty() + section?.items.orEmpty()).filterIsInstance<SongItem>().toMutableList()
        if (songs.count(::audio) < 100) {
            val albums = artist.sections.flatMap { it.items }.filterIsInstance<AlbumItem>()
                .filter { it.id.startsWith("MPRE") }.distinctBy { it.id }.take(12)
            songs += albums.parallel { albumTracks(it, data) }.flatten()
        }
        return songs.filter(::audio).filter { song -> song.artists.any { it.id == id } }
            .distinctBy { it.id }.take(150).map { Candidate(it, 1, 0) }
    }

    private suspend fun details(candidate: Candidate, code: String, data: Daily): Ranked? {
        val song = candidate.track
        val info = info(song, data) ?: return null
        if ((info.musicVideoType ?: song.musicVideoType) != MUSIC_VIDEO_TYPE_ATV) return null
        val views = info.viewCount?.toLongOrNull()?.takeIf { it > 0 } ?: return null
        val language = info.defaultAudioLanguage?.substringBefore('-')?.lowercase(Locale.ROOT)?.takeUnless { it == "und" || it.isBlank() }
        if (language != null && language != scene.language) return null
        val date = release.find(info.shortDescription.orEmpty())?.groupValues?.get(1)?.let {
            runCatching { LocalDate.parse(it) }.getOrNull()
        }
        if (date != null && date > data.date) return null
        when (code) {
            "new" -> if (date == null || date < data.date.minusDays(29)) return null
            "now" -> if (date == null || date <= data.date.minusYears(1)) return null
            else -> if (code.startsWith("year_") || code.startsWith("hits_")) {
                val year = date?.year ?: song.album?.let { YouTube.album(it.id, withSongs = false).getOrNull()?.album?.year }
                if (year != code.substringAfter('_').toIntOrNull()) return null
            }
        }
        return Ranked(candidate, views, date, language)
    }

    private fun score(track: Ranked, code: String, day: LocalDate): Double = when (code) {
        "now" -> ln(1.0 + track.views) + ln(track.candidate.frequency.toDouble()) -
            (day.toEpochDay() - track.date!!.toEpochDay()) / 90.0
        "new" -> track.date!!.toEpochDay().toDouble()
        else -> track.views.toDouble()
    }

    private fun identity(song: SongItem) = song.artists.first().id to key(song.title).substringBefore(" feat ")

    private suspend fun local(track: Ranked, data: Daily, artist: MixPortrait?): Boolean {
        if (track.language == scene.language) return true
        val lead = track.song.artists.first().id ?: return false
        if (lead == artist?.id || lead in data.localArtists) return true
        return localPage(lead, data) != null || lyricsMatch(track.song, data) == true
    }

    private suspend fun select(
        card: Card, pool: List<Candidate>, data: Daily, onProgress: (Playlist) -> Unit,
    ): Playlist? {
        val others = data.results.values.filter { it.card.artist == null && it.card.id != card.id }
            .map { result -> result.tracks.map(::identity).toSet() }
        val ranked = mutableListOf<Ranked>()
        val order = compareByDescending<Ranked> { score(it, card.code, data.date) }
            .thenByDescending { it.views }.thenBy { it.song.id }
        fun pick(limitOverlap: Boolean): List<Ranked> {
            val picked = mutableListOf<Ranked>()
            val counts = mutableMapOf<String, Int>()
            val seen = mutableSetOf<Pair<String?, String>>()
            val overlap = IntArray(others.size)
            for (row in ranked.sortedWith(order)) {
                val key = identity(row.song)
                if (key in seen) continue
                val ids = row.song.artists.mapNotNull { it.id }.distinct()
                if (card.artist == null) {
                    if (ids.any { counts.getOrDefault(it, 0) >= 3 }) continue
                    if (limitOverlap && others.indices.any { key in others[it] && overlap[it] >= others[it].size / 5 }) continue
                    others.indices.forEach { if (key in others[it]) overlap[it]++ }
                }
                picked += row
                seen += key
                ids.forEach { counts[it] = counts.getOrDefault(it, 0) + 1 }
                if (picked.size == target) break
            }
            return picked
        }
        fun playlist(rows: List<Ranked>) = Playlist(card, rows.map { it.song }, rows.associate { it.song.id to it.views })
        for (batch in pool.chunked(10)) {
            val valid = batch.parallel { candidate ->
                details(candidate, card.code, data)?.takeIf { local(it, data, card.artist) }
            }
            for (row in valid) {
                ranked += row
                if (ranked.size <= target) onProgress(playlist(pick(true)))
            }
        }
        val chosen = pick(true).let { if (it.size < minimum) pick(false) else it }
        return chosen.takeIf { it.size >= minimum }?.let(::playlist)
    }

    suspend fun generate(id: String, day: LocalDate, onProgress: (Playlist) -> Unit = {}): Playlist? = withContext(Dispatchers.IO) {
        if (!GeneratedPlaylist.GENRE_DISCOVERY_ENABLED) return@withContext null
        val data = daily(day)
        synchronized(data) { data.results[id] }?.let { return@withContext it }
        val code = id.removePrefix(prefix)
        val card: Card
        val pool: List<Candidate>
        if (code.startsWith("artist_")) {
            val artistId = code.removePrefix("artist_")
            val artist = page(artistId, data) ?: return@withContext null
            card = artistCard(MixPortrait(artistId, artist.artist.title, artist.artist.thumbnail ?: return@withContext null))
            pool = discography(artistId, artist, data)
        } else {
            card = featured(day).find { it.code == code } ?: run {
                val number = code.substringAfter('_').toIntOrNull()?.takeIf { it in 1900..day.year }
                    ?: return@withContext null
                when (code) {
                    "year_$number" -> year(number)
                    "hits_$number" -> Card(code, "Hit del $number")
                    else -> return@withContext null
                }
            }
            pool = community(code, data)
        }
        select(card, pool, data, onProgress)?.also { data.results[id] = it }
    }
}
