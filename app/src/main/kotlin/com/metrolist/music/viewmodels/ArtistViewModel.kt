/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.music.viewmodels

import android.content.Context
import android.content.res.Configuration
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.metrolist.innertube.YouTube
import com.metrolist.innertube.models.filterExplicit
import com.metrolist.innertube.models.filterVideoSongs
import com.metrolist.innertube.models.filterYoutubeShorts
import com.metrolist.innertube.pages.latestRelease
import com.metrolist.innertube.utils.albumReleaseDate
import com.metrolist.music.data.remote.MusicBrainzRepository
import com.metrolist.music.db.entities.toAlbumEntity
import kotlinx.coroutines.flow.mapLatest
import com.metrolist.innertube.pages.ArtistPage
import com.metrolist.innertube.pages.withCatalogAlbums
import com.metrolist.music.R
import com.metrolist.music.constants.EnableITunesCatalogKey
import com.metrolist.music.constants.HideExplicitKey
import com.metrolist.music.constants.HideVideoSongsKey
import com.metrolist.music.constants.HideYoutubeShortsKey
import com.metrolist.music.data.remote.ArtistArtworkCandidate
import com.metrolist.music.data.remote.ArtistArtworkRepository
import com.metrolist.music.data.remote.artistTrackGenres
import com.metrolist.music.data.remote.AppleMusicArtistEditorial
import com.metrolist.music.discovery.HomeArtistMix
import com.metrolist.music.discovery.HomeMixStore
import com.metrolist.music.db.MusicDatabase
import com.metrolist.music.db.toKotlinxLocalDateTime
import com.metrolist.music.db.entities.ArtistEntity
import com.metrolist.music.extensions.filterExplicitAlbums
import com.metrolist.music.utils.SyncUtils
import com.metrolist.music.utils.dataStore
import com.metrolist.music.utils.reportException
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import timber.log.Timber
import java.util.Locale
import javax.inject.Inject
import com.metrolist.music.extensions.filterVideoSongs as filterVideoSongsLocal

private object ArtistPageCache {
    private data class CachedPage(val page: ArtistPage, val loadedAt: Long)

    private const val FreshWindowMs = 120_000L
    private val pages = object : LinkedHashMap<String, CachedPage>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, CachedPage>?) = size > 20
    }
    private val requests = mutableMapOf<String, Deferred<Result<ArtistPage>>>()
    private val prefetchedAt = mutableMapOf<String, Long>()
    private val requestScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Synchronized fun get(id: String): ArtistPage? = pages[id]?.page

    @Synchronized fun put(id: String, page: ArtistPage) {
        pages[id] = CachedPage(page, SystemClock.elapsedRealtime())
    }

    fun prefetch(id: String) {
        synchronized(this) {
            val cachedAt = pages[id]?.loadedAt
            if (cachedAt != null && SystemClock.elapsedRealtime() - cachedAt < FreshWindowMs) return
            prefetchedAt[id] = SystemClock.elapsedRealtime()
        }
        request(id)
    }

    suspend fun fetch(id: String): Result<ArtistPage> {
        val prefetched = synchronized(this) {
            val cached = pages[id]
            val requestedAt = prefetchedAt[id]
            if (
                cached != null && requestedAt != null && cached.loadedAt >= requestedAt &&
                SystemClock.elapsedRealtime() - requestedAt < FreshWindowMs
            ) {
                prefetchedAt.remove(id)
                cached.page
            } else null
        }
        if (prefetched != null) return Result.success(prefetched)
        return request(id).await()
    }

    private fun request(id: String): Deferred<Result<ArtistPage>> = synchronized(this) {
        requests[id]?.let { return@synchronized it }
        requestScope.async {
            try {
                YouTube.artist(id)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Result.failure(error)
            }
        }.also { deferred ->
            requests[id] = deferred
            requestScope.launch {
                try {
                    deferred.await().onSuccess { put(id, it) }
                } finally {
                    synchronized(this@ArtistPageCache) {
                        if (requests[id] === deferred) requests.remove(id)
                    }
                }
            }
        }
    }
}

internal fun prefetchArtistPage(artistId: String) {
    if (artistId.startsWith("UC")) ArtistPageCache.prefetch(artistId)
}

enum class AlbumReleaseType { ALBUM, EP, SINGLE }

data class RecentAlbumInfo(
    val album: com.metrolist.music.db.entities.Album,
    val type: AlbumReleaseType,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class ArtistViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: MusicDatabase,
    private val syncUtils: SyncUtils,
    private val musicBrainzRepository: MusicBrainzRepository,
    private val artistArtworkRepository: ArtistArtworkRepository,
    savedStateHandle: SavedStateHandle,
) : ViewModel() {
    val artistId = savedStateHandle.get<String>("artistId")!!

    private val isPodcastChannel = savedStateHandle.get<Boolean>("isPodcastChannel") ?: false
    var artistPage by mutableStateOf<ArtistPage?>(null)
    private val _cachedListeners = MutableStateFlow(ArtistPageCache.get(artistId)?.monthlyListenerCount)
    internal val cachedListeners = _cachedListeners.asStateFlow()
    var artistPageLoadFailed by mutableStateOf(false)
        private set
    private var artistFetchJob: Job? = null
    private val _appleMusicEditorial = MutableStateFlow<AppleMusicArtistEditorial?>(null)
    val appleMusicEditorial = _appleMusicEditorial.asStateFlow()
    private var editorialRequest: Pair<String, String?>? = null
    private var editorialJob: kotlinx.coroutines.Job? = null
    // Keep the shelf while a playlist detail is on top of this artist destination.
    private val _generatedArtistMixes = MutableStateFlow<List<HomeArtistMix>>(emptyList())
    internal val generatedArtistMixes = _generatedArtistMixes.asStateFlow()
    private var generatedMixPage: ArtistPage? = null
    private var generatedMixJob: Job? = null

    fun loadAppleMusicEditorial(name: String?, releaseTitle: String?) {
        if (name.isNullOrBlank() || isPodcastChannel || !artistId.startsWith("UC") || artistPage?.artist?.isProfile == true) {
            editorialJob?.cancel()
            editorialRequest = null
            _appleMusicEditorial.value = null
            return
        }
        val request = name to releaseTitle
        if (editorialRequest == request) return
        editorialRequest = request
        editorialJob?.cancel()
        _appleMusicEditorial.value = null
        editorialJob = viewModelScope.launch {
            val editorial = try {
                artistArtworkRepository.findAppleMusicEditorial(name, releaseTitle)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Timber.w(error, "Unable to load artist editorial artwork")
                null
            }
            if (editorialRequest != request) return@launch
            _appleMusicEditorial.value = editorial
            // A failed request must be retryable when the artist page becomes visible again.
            if (editorial == null) editorialRequest = null
        }
    }

    internal fun loadGeneratedArtistMixes(page: ArtistPage?) {
        if (page == null || !artistId.startsWith("UC") || generatedMixPage === page) return
        generatedMixPage = page
        generatedMixJob?.cancel()
        generatedMixJob = viewModelScope.launch {
            val mixes = try {
                HomeMixStore.forArtist(context, database, artistId, page)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Timber.w(error, "Unable to load generated artist playlists")
                if (generatedMixPage === page) generatedMixPage = null
                return@launch
            }
            if (generatedMixPage === page) _generatedArtistMixes.value = mixes
        }
    }

    private val _expandedTopSongs = MutableStateFlow<List<com.metrolist.innertube.models.SongItem>?>(null)
    val expandedTopSongs = _expandedTopSongs.asStateFlow()
    internal val trackGenres = artistTrackGenres(
        context, artistId, artistArtworkRepository, snapshotFlow { artistPage }, expandedTopSongs,
    ).flowOn(Dispatchers.IO).stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _apiSubscribed = MutableStateFlow<Boolean?>(null)

    val libraryArtist = database.artist(artistId)
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    private val libraryContentActive = MutableStateFlow(false)

    fun setLibraryContentActive(active: Boolean) {
        libraryContentActive.value = active
    }

    private fun librarySongsFlow() = context.dataStore.data
        .map { it[HideVideoSongsKey] ?: false }
        .distinctUntilChanged()
        .flatMapLatest { hideVideoSongs ->
            database.artistLikedSongs(artistId).map { it.filterVideoSongsLocal(hideVideoSongs) }
        }
        .flowOn(Dispatchers.Default)

    val libraryHasSongs = database.artistHasLikedSongs(artistId)
        .stateIn(viewModelScope, SharingStarted.Lazily, false)

    val externalArtistArtworks = kotlinx.coroutines.flow.combine(
        snapshotFlow { artistPage?.artist },
        libraryArtist,
    ) { online, local ->
        (online?.title ?: local?.artist?.name) to (online?.channelId ?: local?.artist?.channelId ?: artistId)
    }.distinctUntilChanged().flatMapLatest { (name, channelId) ->
        channelFlow<List<ArtistArtworkCandidate>> {
            send(emptyList())
            if (name != null && !isPodcastChannel) {
                val candidates = mutableListOf<ArtistArtworkCandidate>()
                val candidateMutex = Mutex()
                artistArtworkRepository.findArtworks(name, channelId) { candidate ->
                    candidateMutex.withLock {
                        candidates.add(candidate)
                        send(candidates.toList())
                    }
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val isChannelSubscribed = kotlinx.coroutines.flow.combine(
        _apiSubscribed,
        database.artist(artistId),
    ) { apiState, localArtist ->
        val locallyBookmarked = localArtist?.artist?.bookmarkedAt != null
        locallyBookmarked || (apiState == true)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, false)
    val librarySongs = libraryContentActive
        .flatMapLatest { active -> if (active) librarySongsFlow() else flowOf(emptyList()) }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val libraryAlbums = libraryContentActive
        .map { active -> active || !artistId.startsWith("UC") }
        .distinctUntilChanged()
        .flatMapLatest { active ->
            if (!active) {
                flowOf(emptyList())
            } else {
                context.dataStore.data
                    .map { it[HideExplicitKey] ?: false }
                    .distinctUntilChanged()
                    .flatMapLatest { hideExplicit ->
                        database.artistAlbumsPreview(artistId, previewSize = 20).map { it.filterExplicitAlbums(hideExplicit) }
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    suspend fun loadLibrarySongsForPlayback() = librarySongsFlow().first()

    val recentAlbum = kotlinx.coroutines.flow.combine(
        snapshotFlow { artistPage },
        libraryAlbums,
    ) { page, localAlbums ->
        if (page != null) {
            val (section, item) = page.latestRelease() ?: return@combine null
            val type = when {
                item.albumType?.contains("single", ignoreCase = true) == true ||
                    section.title.contains("Single", ignoreCase = true) ||
                    section.title.contains("Singol", ignoreCase = true) -> AlbumReleaseType.SINGLE
                item.albumType?.contains("EP", ignoreCase = true) == true ||
                    section.title.contains("EP", ignoreCase = true) -> AlbumReleaseType.EP
                else -> AlbumReleaseType.ALBUM
            }
            return@combine RecentAlbumInfo(item.toAlbumEntity(), type)
        }

        // Remote pages must never flash a guessed local album while YouTube loads.
        if (artistId.startsWith("UC")) return@combine null

        val localRecent = localAlbums.mapNotNull { album ->
            val date = albumReleaseDate(album.album.releaseDate, album.album.year)
            if (date != null) album to date else null
        }.maxByOrNull { it.second }?.first ?: return@combine null
        val type = when {
            localRecent.album.songCount <= 1 -> AlbumReleaseType.SINGLE
            localRecent.album.songCount in 2..6 -> AlbumReleaseType.EP
            else -> AlbumReleaseType.ALBUM
        }
        RecentAlbumInfo(localRecent, type)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.Lazily, null)

    // Only the visible release requests a more precise date. The page never waits for it.
    val recentAlbumPreciseDate = recentAlbum.mapLatest { info ->
        val album = info?.album?.album ?: return@mapLatest null
        if (album.releaseDate?.matches(Regex("""\d{4}-\d{2}(-\d{2})?""")) == true) return@mapLatest null
        val date = musicBrainzRepository.getAlbumReleaseDate(
            albumTitle = album.title,
            artistName = artistPage?.artist?.title ?: libraryArtist.value?.artist?.name,
            year = album.year,
        ) ?: return@mapLatest null
        album.id to date
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        if (!isPodcastChannel && artistId.startsWith("UC")) viewModelScope.launch(Dispatchers.IO) {
            val cache = context.getSharedPreferences("artist_monthly_listeners_v1", Context.MODE_PRIVATE)
            if (_cachedListeners.value == null &&
                System.currentTimeMillis() - cache.getLong("$artistId:time", 0L) in 0L..86_400_000L
            ) {
                _cachedListeners.value = cache.getString(artistId, null)
            }
            snapshotFlow { artistPage }.collect { page ->
                if (page == null) return@collect
                val listeners = page.monthlyListenerCount?.takeIf(String::isNotBlank)
                _cachedListeners.value = listeners
                cache.edit().putString(artistId, listeners)
                    .putLong("$artistId:time", System.currentTimeMillis()).apply()
            }
        }
        viewModelScope.launch {
            context.dataStore.data
                .map { preferences ->
                    listOf(HideExplicitKey, HideVideoSongsKey, HideYoutubeShortsKey, EnableITunesCatalogKey)
                        .map { preferences[it] == true }
                }
                .distinctUntilChanged()
                .collect {
                    fetchArtistsFromYTM()
                }
        }
    }

    fun fetchArtistsFromYTM() {
        artistFetchJob?.cancel()
        artistPageLoadFailed = false
        artistFetchJob = viewModelScope.launch {
            val preferences = context.dataStore.data.first()
            val hideExplicit = preferences[HideExplicitKey] == true
            val hideVideoSongs = preferences[HideVideoSongsKey] == true
            val hideYoutubeShorts = preferences[HideYoutubeShortsKey] == true
            val enableITunesCatalog = preferences[EnableITunesCatalogKey] == true
            val contentLanguage = Locale.forLanguageTag(YouTube.locale.hl)
            val contentConfiguration = Configuration(context.resources.configuration).apply {
                setLocale(contentLanguage)
            }
            val libraryShelfTitles = setOf(
                context.createConfigurationContext(contentConfiguration).getString(R.string.from_your_library),
                context.getString(R.string.from_your_library),
                "your library",
                "tua libreria",
                "tua raccolta",
            )
            fun filteredPage(page: ArtistPage) = page.copy(
                sections = page.sections
                    .filterNot { section ->
                        libraryShelfTitles.any { section.title.contains(it, ignoreCase = true) }
                    }
                    .map { section ->
                        section.copy(items = section.items.filterExplicit(hideExplicit, keepSongs = true).filterVideoSongs(hideVideoSongs).filterYoutubeShorts(hideYoutubeShorts))
                    }
                    .filter { it.items.isNotEmpty() },
            )
            val cachedPage = ArtistPageCache.get(artistId)
            if (cachedPage != null) {
                artistPage = filteredPage(cachedPage)
            } else if (!enableITunesCatalog) {
                artistPage?.let { page ->
                    val sections = page.sections.map { section ->
                        section.copy(items = section.items.filterNot { it.id.startsWith("itunes:") })
                    }
                    artistPage = filteredPage(page.copy(sections = sections))
                }
            }
            ArtistPageCache.fetch(artistId)
                .recoverCatching { error ->
                    currentCoroutineContext().ensureActive()
                    cachedPage ?: throw error
                }
                .onSuccess { page ->
                    currentCoroutineContext().ensureActive()
                    val filtered = withContext(Dispatchers.Default) { filteredPage(page) }

                    val loadCatalog = enableITunesCatalog && !isPodcastChannel &&
                        !page.artist.isProfile && artistId.startsWith("UC")
                    artistPage = filtered
                    _apiSubscribed.value = page.isSubscribed

                    if (loadCatalog || page.sections.any { it.moreEndpoint != null }) {
                        launch {
                            val catalog = if (loadCatalog) {
                                async(Dispatchers.IO) {
                                    YouTube.artistCatalogAlbums(page.artist.title).filterExplicit(hideExplicit)
                                }
                            } else null
                            val expandedSections = kotlinx.coroutines.coroutineScope {
                                page.sections.mapNotNull { section ->
                                    section.moreEndpoint?.let { endpoint ->
                                        async(Dispatchers.IO) {
                                            val allItems = section.items.toMutableList()
                                            val firstPage = YouTube.artistItems(endpoint).getOrNull()
                                            firstPage?.items?.let(allItems::addAll)
                                            val seenContinuations = mutableSetOf<String>()
                                            var continuation = firstPage?.continuation
                                            while (continuation != null && seenContinuations.add(continuation)) {
                                                currentCoroutineContext().ensureActive()
                                                val nextPage = YouTube.artistItemsContinuation(continuation).getOrNull()
                                                    ?: break
                                                allItems += nextPage.items
                                                continuation = nextPage.continuation
                                            }
                                            section.title to allItems.distinctBy { it.id }
                                        }
                                    }
                                }.awaitAll().toMap()
                            }
                            currentCoroutineContext().ensureActive()
                            val currentPage = artistPage ?: return@launch
                            val expandedPage = currentPage.copy(
                                sections = currentPage.sections.map { section ->
                                    expandedSections[section.title]?.let { items ->
                                        section.copy(
                                            items = items.filterExplicit(hideExplicit, keepSongs = true)
                                                .filterVideoSongs(hideVideoSongs)
                                                .filterYoutubeShorts(hideYoutubeShorts),
                                        )
                                    } ?: section
                                },
                            )
                            artistPage = if (catalog != null) {
                                val shortReleases = expandedPage.sections
                                    .filter { section ->
                                        section.title.contains("singl", ignoreCase = true) ||
                                            section.title.contains("singol", ignoreCase = true) ||
                                            section.title.contains("EP", ignoreCase = true)
                                    }
                                    .flatMap { section ->
                                        section.items.filterIsInstance<com.metrolist.innertube.models.AlbumItem>()
                                    }
                                    .distinctBy { it.id }
                                withContext(Dispatchers.Default) {
                                    expandedPage.withCatalogAlbums(
                                        catalog.await(),
                                        context.getString(R.string.albums),
                                        context.getString(R.string.external_artist_singles),
                                        shortReleases,
                                    )
                                }
                            } else expandedPage
                        }
                    }

                    _expandedTopSongs.value = null
                    val topSongsMoreEndpoint = filtered.sections.firstOrNull { section ->
                        (section.items.firstOrNull() as? com.metrolist.innertube.models.SongItem)?.album != null
                    }?.moreEndpoint
                    if (topSongsMoreEndpoint != null) {
                        launch {
                            withContext(Dispatchers.IO) { YouTube.artistItems(topSongsMoreEndpoint) }
                                .onSuccess { itemsPage ->
                                    _expandedTopSongs.value = itemsPage.items
                                        .filterIsInstance<com.metrolist.innertube.models.SongItem>()
                                        .filterVideoSongs(hideVideoSongs)
                                        .filterYoutubeShorts(hideYoutubeShorts)
                                }
                        }
                    }
                }.onFailure {
                    currentCoroutineContext().ensureActive()
                    artistPageLoadFailed = artistPage == null
                    reportException(it)
                }
        }
    }

    fun toggleChannelSubscription() {
        val channelId = artistPage?.artist?.channelId ?: artistId
        val isCurrentlySubscribed = isChannelSubscribed.value
        val shouldBeSubscribed = !isCurrentlySubscribed

        _apiSubscribed.value = shouldBeSubscribed

        viewModelScope.launch(Dispatchers.IO) {
            val existing = database.getArtistById(artistId)
            val artist = existing ?: artistPage?.artist?.let {
                ArtistEntity(id = artistId, name = it.title, channelId = it.channelId, thumbnailUrl = it.thumbnail)
            } ?: return@launch
            val updated = artist.copy(
                bookmarkedAt = if (shouldBeSubscribed) java.time.LocalDateTime.now().toKotlinxLocalDateTime() else null,
                isPodcastChannel = artist.isPodcastChannel || isPodcastChannel,
            )
            if (existing == null) database.insert(updated) else database.update(updated)
            if (isPodcastChannel) syncUtils.subscribeChannel(channelId, shouldBeSubscribed)
            else syncUtils.accountFavorites.writeArtistFavorite(
                updated,
                channelId,
                shouldBeSubscribed,
                previouslyBookmarkedAt = artist.bookmarkedAt,
            )
        }
    }
}
