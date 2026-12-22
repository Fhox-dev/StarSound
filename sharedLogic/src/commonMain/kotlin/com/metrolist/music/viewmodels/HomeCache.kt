package com.metrolist.music.viewmodels

import com.metrolist.innertube.pages.ExplorePage
import com.metrolist.innertube.pages.HomePage
import com.metrolist.music.db.entities.LocalItem
import com.metrolist.music.db.entities.Song
import com.metrolist.music.models.DischiPerTeItem
import com.metrolist.music.models.ForYouShelfItem
import com.metrolist.music.models.SimilarRecommendation
import com.metrolist.music.utils.PlatformLock
import kotlin.time.Clock

object HomeCache {
    private val lifecycleLock = PlatformLock()
    private var viewModelCreatedInProcess = false
    private var homeSessionRefreshStarted = false

    fun markViewModelCreated(): Boolean = lifecycleLock.withLock {
        val first = !viewModelCreatedInProcess
        viewModelCreatedInProcess = true
        first
    }

    fun markHomeSessionRefreshStarted(): Boolean = lifecycleLock.withLock {
        if (homeSessionRefreshStarted) return@withLock false
        homeSessionRefreshStarted = true
        true
    }

    var homePage: HomePage? = null
    var quickPicks: List<Song>? = null
    var keepListening: List<LocalItem>? = null
    var forgottenFavorites: List<Song>? = null
    var similarRecommendations: List<SimilarRecommendation>? = null
    var dailyDiscover: List<DailyDiscoverItem>? = null
    var communityPlaylists: List<CommunityPlaylistItem>? = null
    var dischiPerTe: List<DischiPerTeItem>? = null
    var forYouShelves: List<ForYouShelfItem>? = null
    var explorePage: ExplorePage? = null
    var lastLoadedAt: Long = 0L
    private const val CACHE_TTL_MS = 15 * 60 * 1000L

    fun isStale(): Boolean = Clock.System.now().toEpochMilliseconds() - lastLoadedAt > CACHE_TTL_MS

    fun clear() {
        homePage = null
        quickPicks = null
        keepListening = null
        forgottenFavorites = null
        similarRecommendations = null
        dailyDiscover = null
        communityPlaylists = null
        dischiPerTe = null
        forYouShelves = null
        explorePage = null
        lastLoadedAt = 0L
    }
}
