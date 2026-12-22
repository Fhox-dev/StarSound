package com.metrolist.music.discovery

import android.content.Context
import android.util.AtomicFile
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.metrolist.innertube.OfflineNetwork
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.AlbumItem
import com.metrolist.innertube.models.ArtistItem
import com.metrolist.innertube.models.SongItem
import com.metrolist.innertube.models.WatchEndpoint
import com.metrolist.innertube.pages.ArtistPage
import com.metrolist.music.constants.HideExplicitKey
import com.metrolist.music.constants.HideVideoSongsKey
import com.metrolist.music.data.remote.artworkPalette
import com.metrolist.music.data.remote.genreArtistIds
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.playback.queues.YouTubeQueue
import com.metrolist.music.ui.utils.resize
import com.metrolist.music.utils.dataStore
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZonedDateTime
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import timber.log.Timber

private fun Context.mixFilters() = dataStore.data.map {
    MixFilters(it[HideExplicitKey] == true, it[HideVideoSongsKey] == true)
}.distinctUntilChanged()

internal fun mixDays() = flow {
    while (true) {
        val now = ZonedDateTime.now()
        val day = now.toLocalDate()
        emit(day)
        delay(Duration.between(now, day.plusDays(1).atStartOfDay(now.zone)).toMillis().coerceAtLeast(1L))
    }
}

/** One replaceable metadata file. No audio, library rows or background job. */
internal object HomeMixStore {
    private val lock = Mutex()
    private var current: HomeMixCatalog? = null
    private var storedArtistMixes: StoredArtistMixes? = null
    // Keep progress across brief visits, without dropping yesterday’s shelves until replacements are ready.
    private var pending: HomeMixCatalog? = null
    private var retryAt = 0L
    private var lastAttempt: Pair<LocalDate, MixFilters>? = null
    private val json = Json { ignoreUnknownKeys = true }
    private fun file(context: Context) = AtomicFile(context.cacheDir.resolve("home_artist_mixes_v1.json"))
    private fun artistMixesFile(context: Context) = AtomicFile(context.cacheDir.resolve("artist_mixes_v1.json"))

    private fun read(context: Context): HomeMixCatalog? {
        current?.let { return it }
        return runCatching { json.decodeFromString<HomeMixCatalog>(file(context).readFully().decodeToString()) }
            .getOrNull()?.also { current = it }
    }

    private fun save(context: Context, catalog: HomeMixCatalog) {
        val target = file(context)
        val output = target.startWrite()
        try {
            output.write(json.encodeToString(catalog).encodeToByteArray())
            target.finishWrite(output)
        } catch (e: Exception) {
            target.failWrite(output)
            throw e
        }
    }

    private fun readArtistMixes(context: Context): StoredArtistMixes? {
        storedArtistMixes?.let { return it }
        return runCatching {
            json.decodeFromString<StoredArtistMixes>(artistMixesFile(context).readFully().decodeToString())
        }.getOrNull()?.also { storedArtistMixes = it }
    }

    private fun saveArtistMixes(context: Context, mixes: StoredArtistMixes) {
        val target = artistMixesFile(context)
        val output = target.startWrite()
        try {
            output.write(json.encodeToString(mixes).encodeToByteArray())
            target.finishWrite(output)
            storedArtistMixes = mixes
        } catch (e: Exception) {
            target.failWrite(output)
            throw e
        }
    }

    suspend fun find(context: Context, id: String): HomeArtistMix? = withContext(Dispatchers.IO) {
        val filters = context.mixFilters().first()
        lock.withLock {
            read(context)?.takeIf { it.filters == filters }?.mixes?.find { it.id == id }
                ?: readArtistMixes(context)?.takeIf { it.filters == filters }?.mixes?.get(id)
        }
    }

    suspend fun refreshRadio(
        context: Context, database: MusicDatabase, id: String, day: LocalDate, force: Boolean,
        artistPage: ArtistPage? = null,
    ): HomeArtistMix? = withContext(Dispatchers.IO) {
        val filters = context.mixFilters().first()
        val cached = find(context, id) ?: return@withContext null
        val artistId = cached.artist.id
        val oldSeed = cached.tracks.firstOrNull()?.id ?: return@withContext cached
        val date = day.toString()
        val lastDay = cached.radioDay ?: lock.withLock {
            read(context)?.radioSeeds?.get(artistId)?.takeIf { it.songId == oldSeed }?.day
                ?: readArtistMixes(context)?.day
        }
        if ((!force && lastDay == date) || OfflineNetwork.enabled.first()) return@withContext cached
        val fresh = withTimeoutOrNull(25_000) {
            val page = artistPage ?: YouTube.artist(artistId).getOrNull() ?: return@withTimeoutOrNull null
            buildMix(database, artistId, page, filters, true, day, RadioSeed("", oldSeed), allowPartialRadio = true)
        } ?: return@withContext cached
        val seed = RadioSeed(date, fresh.tracks.first().id)
        fun HomeMixCatalog.replaceRadio() = copy(
            mixes = mixes.map { if (it.id == id) fresh else it },
            radioSeeds = radioSeeds + (artistId to seed),
        )
        lock.withLock {
            read(context)?.takeIf { it.filters == filters && it.mixes.any { mix -> mix.id == id } }?.let {
                val updated = it.replaceRadio()
                save(context, updated)
                current = updated
            }
            pending = pending?.let { if (it.filters == filters) it.replaceRadio() else it }
            readArtistMixes(context)?.takeIf { it.filters == filters && id in it.mixes }?.let {
                saveArtistMixes(context, it.copy(mixes = it.mixes + (id to fresh)))
            }
        }
        fresh
    }

    /** Return both official playlists for any artist page, building and caching missing ones on demand. */
    suspend fun forArtist(
        context: Context,
        database: MusicDatabase,
        artistId: String,
        page: ArtistPage,
    ): List<HomeArtistMix> = withContext(Dispatchers.IO) {
        val filters = context.mixFilters().first()
        val today = LocalDate.now()
        val todayKey = today.toString()
        val ids = listOf("radio_$artistId", "top_$artistId")
        val radio = refreshRadio(context, database, ids.first(), today, force = false, artistPage = page)
        val existing = lock.withLock {
            val catalog = read(context)?.takeIf { it.filters == filters }
            val saved = readArtistMixes(context)?.takeIf { it.day == todayKey && it.filters == filters }
            val top = catalog?.mixes?.firstOrNull { it.id == ids.last() } ?: saved?.mixes?.get(ids.last())
            listOfNotNull(radio, top)
        }
        if (OfflineNetwork.enabled.first()) return@withContext existing

        val existingById = existing.associateBy { it.id }
        val missing = listOf(true, false).filter { radio ->
            val id = (if (radio) "radio_" else "top_") + artistId
            id !in existingById
        }
        if (missing.isEmpty()) return@withContext existing.sortedByDescending { it.radio }

        val generated = coroutineScope {
            missing.map { radio ->
                async {
                    withTimeoutOrNull(22_000) {
                        buildMix(
                            database,
                            artistId,
                            page,
                            filters,
                            radio,
                            today,
                            previous = null,
                            allowPartialRadio = true,
                        )
                    }
                }
            }.awaitAll().filterNotNull()
        }
        if (generated.isNotEmpty()) {
            lock.withLock {
                val latest = readArtistMixes(context)?.takeIf { it.filters == filters }
                // Keep yesterday's seeds for artists whose pages haven't reopened yet.
                val retained = latest?.mixes.orEmpty().filterValues { it.radio || latest?.day == todayKey }
                    .mapValues { (_, mix) ->
                        if (mix.radio && mix.radioDay == null) mix.copy(radioDay = latest?.day) else mix
                    }
                val combined = retained + generated.associateBy { it.id }
                val stored = StoredArtistMixes(
                    day = todayKey,
                    filters = filters,
                    mixes = combined.entries.toList().takeLast(120).associate { it.key to it.value },
                )
                saveArtistMixes(context, stored)
            }
        }
        (existing + generated).distinctBy { it.id }.sortedByDescending { it.radio }
    }

    /** Keep an artist's fixed top-25 set, but refresh its order from the same view-count lookup used by song details. */
    suspend fun refreshTopTrackViews(context: Context, id: String, force: Boolean = false): HomeArtistMix? = withContext(Dispatchers.IO) {
        val filters = context.mixFilters().first()
        val cached = lock.withLock {
            read(context)?.takeIf { it.filters == filters }?.mixes?.find { it.id == id }
                ?: readArtistMixes(context)?.takeIf { it.filters == filters }?.mixes?.get(id)
        }
            ?: return@withContext null
        if (cached.radio || cached.tracks.isEmpty()) return@withContext cached

        val now = System.currentTimeMillis()
        if (!force && now - cached.viewCountRefreshedAt in 0 until ArtistTrackViewRefreshIntervalMillis) {
            return@withContext cached
        }
        if (OfflineNetwork.enabled.first()) return@withContext cached

        val ranked = withTimeoutOrNull(25_000) { tracksByViews(cached.tracks) } ?: return@withContext cached
        val refreshed = cached.copy(
            tracks = ranked.map { it.song },
            viewCounts = ranked.mapNotNull { track -> track.views?.let { track.song.id to it } }.toMap(),
            viewCountRefreshedAt = now,
        )
        lock.withLock {
            val latest = read(context)
            val updated = latest?.withTrackRanking(refreshed)
            if (updated != null) {
                current = updated
                save(context, updated)
            }
            val standalone = readArtistMixes(context)
            if (standalone?.mixes?.containsKey(id) == true) {
                saveArtistMixes(context, standalone.copy(mixes = standalone.mixes + (id to refreshed)))
            }
            pending = pending?.withTrackRanking(refreshed) ?: pending
            updated?.mixes?.firstOrNull { it.id == id } ?: refreshed
        }
    }

    private suspend fun tracksByViews(tracks: List<SongItem>): List<RankedTrack>? = coroutineScope {
        val gate = Semaphore(5)
        val ranked = tracks.mapIndexed { index, song ->
            async {
                val views = gate.withPermit {
                    YouTube.getViewCount(song.id).getOrNull()
                }
                RankedTrack(index, song, views)
            }
        }.awaitAll()
        if (ranked.none { it.views != null }) return@coroutineScope null
        ranked.sortedWith(compareByDescending<RankedTrack> { it.views ?: Long.MIN_VALUE }.thenBy { it.index })
    }

    private data class RankedTrack(val index: Int, val song: SongItem, val views: Long?)

    private fun HomeMixCatalog.withTrackRanking(updated: HomeArtistMix): HomeMixCatalog? {
        val existing = mixes.firstOrNull { it.id == updated.id } ?: return null
        if (existing.tracks.map { it.id }.toSet() != updated.tracks.map { it.id }.toSet()) return null
        return copy(mixes = mixes.map { if (it.id == updated.id) updated else it })
    }

    suspend fun browse(
        context: Context,
        database: MusicDatabase,
        connected: StateFlow<Boolean>,
        visible: MutableStateFlow<HomeMixCatalog?>,
        onCacheRead: () -> Unit,
    ) = withContext(Dispatchers.IO) {
        combine(connected, OfflineNetwork.enabled, context.mixFilters(), mixDays()) { online, offline, filters, day ->
            Triple(online && !offline, filters, day)
        }.distinctUntilChanged().collectLatest { (online, filters, day) ->
            val stored = lock.withLock { read(context) }
            val cached = stored?.takeIf { it.filters == filters }
            val hour = LocalTime.now().hour
            fun present(catalog: HomeMixCatalog) {
                visible.value = catalog.rotated(hour / 3)
            }
            if (cached != null) present(cached) else visible.value = null
            onCacheRead()
            val today = day.toString()
            if (!online || cached?.day == today && cached.complete) return@collectLatest
            if (lastAttempt == (day to filters) && System.currentTimeMillis() < retryAt) return@collectLatest
            try {
                val listened = database.mostPlayedArtists(0L, limit = 48).first()
                    .filter { it.id.startsWith("UC") && !it.artist.isPodcastChannel }
                val progress = lock.withLock { pending }
                val start = progress?.takeIf { it.day == today && it.filters == filters }
                    ?: cached?.takeIf { it.day == today }
                val mixes = start?.mixes.orEmpty().toMutableList()
                val history = (progress ?: stored)?.radioSeeds.orEmpty().toMutableMap()
                fun snapshot() = HomeMixCatalog(today, filters, mixes.toList(), history.toMap())
                val used = mixes.mapTo(mutableSetOf()) { it.artist.id }
                val names = mixes.mapTo(mutableSetOf()) { it.artist.name.trim().lowercase() }
                val seeds = ArrayDeque((listened.take(12).shuffled() + listened.drop(12).shuffled())
                    .map { it.id }.distinct())
                val fallback = ArrayDeque(genreArtistIds.values.shuffled())
                var attempts = 0
                var lastSaved = cached?.takeIf { it.day == today }?.mixes?.size ?: 0
                while (attempts < 44) {
                    val radios = mixes.count { it.radio }
                    val tops = mixes.size - radios
                    if (radios >= MixShelfSize && tops >= MixShelfSize) break
                    val want = buildList {
                        if (radios < MixShelfSize) add(true)
                        if (tops < MixShelfSize) add(false)
                    }
                    val requests = want.mapNotNull { radio ->
                        var id: String
                        do {
                            id = seeds.removeFirstOrNull() ?: fallback.removeFirstOrNull() ?: return@mapNotNull null
                        } while (!used.add(id))
                        radio to id
                    }
                    if (requests.isEmpty()) break
                    attempts += requests.size
                    val batch = coroutineScope {
                        requests.map { (radio, id) ->
                            async {
                                withTimeoutOrNull(22_000) {
                                    buildMix(database, id, filters, radio, day, history[id])
                                }
                            }
                        }.awaitAll().filterNotNull()
                    }
                    currentCoroutineContext().ensureActive()
                    for (mix in batch) {
                        if (!names.add(mix.artist.name.trim().lowercase())) continue
                        mixes.add(mix)
                        if (mix.radio) history[mix.artist.id] = RadioSeed(today, mix.tracks.first().id)
                        // Related artists provide extra seeds even with no listening history.
                        mix.guests.forEach { if (it.id !in used) seeds.addLast(it.id) }
                    }
                    val catalog = snapshot()
                    lock.withLock {
                        pending = catalog
                        if (catalog.radios.isNotEmpty() && catalog.topTracks.size >= MixMinimum) {
                            current = catalog
                            present(catalog)
                            if (catalog.complete || mixes.size - lastSaved >= 6) {
                                save(context, catalog)
                                lastSaved = mixes.size
                            }
                        }
                    }
                    if (catalog.complete) break
                    if (mixes.size >= MixMinimum * 2) delay(600)
                    if (attempts >= 8 && mixes.isEmpty()) break
                }
                val ready = snapshot()
                lock.withLock {
                    if (ready.complete) pending = null
                    if (ready.topTracks.isNotEmpty() && (ready.radios.isNotEmpty() || cached?.radios.isNullOrEmpty())) {
                        current = ready
                        present(ready)
                        if (lastSaved != mixes.size) save(context, ready)
                    }
                }
                lastAttempt = day to filters
                retryAt = System.currentTimeMillis() + 15 * 60_000L
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.w(e, "Could not refresh Home artist playlists")
            }
        }
    }
}

private suspend fun buildMix(
    database: MusicDatabase,
    id: String,
    filters: MixFilters,
    radio: Boolean,
    day: LocalDate,
    previous: RadioSeed?,
): HomeArtistMix? {
    val page = YouTube.artist(id).getOrNull() ?: return null
    return buildMix(database, id, page, filters, radio, day, previous)
}

private suspend fun buildMix(
    database: MusicDatabase,
    id: String,
    page: ArtistPage,
    filters: MixFilters,
    radio: Boolean,
    day: LocalDate,
    previous: RadioSeed?,
    allowPartialRadio: Boolean = false,
): HomeArtistMix? {
    val portrait = page.artist.thumbnail?.takeIf { it.isNotBlank() } ?: return null
    val lead = MixPortrait(id, page.artist.title, portrait)
    val section = page.sections.firstOrNull { (it.items.firstOrNull() as? SongItem)?.album != null }
        ?: page.sections.firstOrNull { it.items.firstOrNull() is SongItem }
    val expanded = section?.moreEndpoint?.let { YouTube.artistItems(it).getOrNull() }
    fun credited(songs: List<SongItem>) = filters.eligible(songs.filter { song ->
        song.artists.any { it.id == id || ((!radio || it.id.isNullOrBlank()) && it.name.equals(lead.name, true)) }
    })
    if (!radio) {
        val tracks = credited((expanded?.items.orEmpty() + section?.items.orEmpty()).filterIsInstance<SongItem>())
        return tracks.takeIf { it.isNotEmpty() }?.let { HomeArtistMix(lead, it.take(MixLength)) }
    }

    // The seed pool is independent of the 25-track playback limit.
    val items = page.sections.flatMap { it.items }
    var candidates = credited((expanded?.items.orEmpty() + items).filterIsInstance<SongItem>())
    var continuation = expanded?.continuation
    val visited = mutableSetOf<String>()
    while (candidates.size < 2) {
        val token = continuation?.takeIf { visited.add(it) } ?: break
        val more = YouTube.artistItemsContinuation(token).getOrNull() ?: break
        candidates = credited(candidates + more.items.filterIsInstance<SongItem>())
        continuation = more.continuation
    }
    if (candidates.size < 2) {
        for (album in items.filterIsInstance<AlbumItem>().distinctBy { it.id }) {
            val songs = YouTube.album(album.id).getOrNull()?.songs ?: continue
            candidates = credited(candidates + songs)
            if (candidates.size >= 2) break
        }
    }
    val seed = selectRadioSeed(candidates, previous, day, id)
    return seed?.let { radioMix(database, page, lead, it, filters, allowPartial = allowPartialRadio) }
        ?.copy(radioDay = day.toString())
}

private val portraitAccents = android.util.LruCache<String, Int>(64)

internal fun cachedArtistMixAccent(portrait: String): Int? = portraitAccents.get(portrait)

internal suspend fun artistMixAccent(context: Context, portrait: String): Int? =
    cachedArtistMixAccent(portrait) ?: withContext(Dispatchers.IO) {
        withTimeoutOrNull(3000) {
            val request = ImageRequest.Builder(context).data(portrait.resize(320, 320))
                .size(320).allowHardware(false).build()
            (context.imageLoader.execute(request) as? SuccessResult)?.image?.toBitmap()?.let {
                // Prefer large mid-tone regions over tiny saturated details. Keep neutrals neutral.
                val palette = artworkPalette(it)
                val total = palette.swatches.sumOf { swatch -> swatch.population }
                val tone = palette.swatches.filter { swatch ->
                    swatch.population >= total * 0.05f && swatch.hsl[2] in 0.055f..0.92f
                }.maxByOrNull { swatch ->
                    swatch.population * (0.55f + swatch.hsl[1]) * (1f - kotlin.math.abs(swatch.hsl[2] - 0.4f))
                } ?: palette.dominantSwatch
                tone?.hsl?.copyOf()?.let { hsl ->
                    hsl[2] = (0.22f + hsl[2] * 0.55f).coerceIn(0.26f, 0.62f)
                    androidx.core.graphics.ColorUtils.HSLToColor(hsl)
                }
            }?.also { portraitAccents.put(portrait, it) }
        }
    }

private suspend fun radioMix(
    database: MusicDatabase,
    page: ArtistPage,
    lead: MixPortrait,
    first: SongItem,
    filters: MixFilters,
    allowPartial: Boolean = false,
): HomeArtistMix? {
    var next = YouTube.next(YouTubeQueue.radioEndpoint(first.id)).getOrNull()
        ?.takeIf { it.items.size > 1 }
        ?: YouTube.next(WatchEndpoint(videoId = first.id)).getOrNull() ?: return null
    var tracks = filters.tracks(listOf(first) + next.items)
    for (attempt in 1..2) {
        if (tracks.size == MixLength) break
        val token = next.continuation ?: break
        next = YouTube.next(next.endpoint, token).getOrNull() ?: break
        tracks = filters.tracks(tracks + next.items)
    }
    if (tracks.isEmpty() || (!allowPartial && tracks.size != MixLength)) return null
    val known = page.sections.flatMap { it.items }.filterIsInstance<ArtistItem>().associateBy { it.id }
    val guests = mutableListOf<MixPortrait>()
    for (artist in radioGuests(lead, tracks).sortedByDescending { known[it.id]?.thumbnail != null }.take(4)) {
        val id = artist.id ?: continue
        val photo = known[id]?.thumbnail ?: database.getArtistById(id)?.thumbnailUrl
            ?: YouTube.artist(id).getOrNull()?.artist?.thumbnail ?: continue
        if (photo.isBlank() || photo == lead.url || guests.any { it.url == photo }) continue
        guests.add(MixPortrait(id, artist.name, photo))
        if (guests.size == 2) return HomeArtistMix(lead, tracks, guests, radio = true)
    }
    return if (allowPartial) HomeArtistMix(lead, tracks, guests, radio = true) else null
}
