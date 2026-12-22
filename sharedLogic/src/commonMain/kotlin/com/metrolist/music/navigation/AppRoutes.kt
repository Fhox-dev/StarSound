package com.metrolist.music.navigation

/** Stable entry routes shared by the Android host and the future Wasm app host. */
object AppRoutes {
    const val Home = "home"
    const val Library = "library"
    const val Account = "settings"
    const val Search = "search_input"
    const val ListenTogether = "listen_together"
    const val SpotifyImport = "spotify_import"
    const val AccountProfile = "account"
    const val AccountSignIn = "settings/my_account/sign_in"
    const val AlbumDetailOffline = "album/{albumId}?offline={offline}"
    const val AllCharts = "all_charts"
    const val AppleMusicImport = "apple_music_import"
    const val ArtistDetail = "artist/{artistId}?isPodcastChannel={isPodcastChannel}&portraitSource={portraitSource}"
    const val ArtistAlbums = "artist/{artistId}/albums"
    const val ArtistDiscography = "artist/{artistId}/discography"
    const val ArtistGame = "artist/{artistId}/game"
    const val ArtistItems = "artist/{artistId}/items?browseId={browseId}&params={params}"
    const val ArtistSongs = "artist/{artistId}/songs"
    const val AutoPlaylist = "auto_playlist/{playlist}?offline={offline}"
    const val Browse = "browse/{browseId}"
    const val CachePlaylist = "cache_playlist/{playlist}"
    const val ArtistMix = "artist_mix/{playlistId}"
    const val DailyChart = "daily_chart/{market}"
    const val DailyCharts = "daily_charts"
    const val Genres = "genres_screen"
    const val History = "history"
    const val Iride = "iride"
    const val IrideMonthlyDrop = "iride/monthly-drop"
    const val LibraryAlbums = "library_albums"
    const val LibraryAlbumsOffline = "library_albums_offline"
    const val LibraryArtists = "library_artists"
    const val LibraryArtistsOffline = "library_artists_offline"
    const val LibraryPlaylists = "library_playlists"
    const val LibraryPlaylistsOffline = "library_playlists_offline"
    const val LibrarySongs = "library_songs"
    const val LibrarySongsLocal = "library_songs_local"
    const val LibrarySongsOffline = "library_songs_offline"
    const val ListenTogetherFromTopbar = "listen_together_from_topbar"
    const val LocalPlaylist = "local_playlist/{playlistId}?offline={offline}"
    const val Login = "login"
    const val MoodAndGenres = "mood_and_genres"
    const val MusicImport = "music_import"
    const val NewReleases = "new_releases"
    const val NewReleasesChart = "new_releases_chart/{market}"
    const val Notes = "notes"
    const val Onboarding = "onboarding"
    const val OnlinePlaylist = "online_playlist/{playlistId}?offline={offline}"
    const val OnlinePodcast = "online_podcast/{podcastId}"
    const val RecognitionHistory = "recognition_history"
    const val Recognition = "recognition?autoStart={autoStart}"
    const val Reverie = "reverie/{month}"
    const val RockModule = "rock_module"
    const val SearchQuery = "search/{query}"
    const val SettingsAbout = "settings/about"
    const val SettingsAi = "settings/ai"
    const val SettingsAndroidAuto = "settings/android_auto"
    const val SettingsBackupRestore = "settings/backup_restore"
    const val SettingsContent = "settings/content"
    const val SettingsContentDesignTest = "settings/content/design-test"
    const val SettingsContentRomanization = "settings/content/romanization"
    const val SettingsDiscordLogin = "settings/discord/login"
    const val SettingsEqualizer = "settings/equalizer"
    const val SettingsIntegrations = "settings/integrations"
    const val SettingsDiscord = "settings/integrations/discord"
    const val SettingsLastFm = "settings/integrations/lastfm"
    const val SettingsListenTogether = "settings/integrations/listen_together"
    const val SettingsMyAccount = "settings/my_account"
    const val SettingsPlayer = "settings/player"
    const val SettingsPrivacy = "settings/privacy"
    const val SettingsProfilePhoto = "settings/profile_photo"
    const val SettingsStorage = "settings/storage"
    const val SettingsUpdater = "settings/updater"
    const val SettingsInterface = "settings/interface"
    const val SettingsVisualPerformance = "settings/interface/visual_performance"
    const val Stats = "stats"
    const val TopPlaylist = "top_playlist/{top}"
    const val VideoPlayer = "video_player/{videoId}?title={title}"
    const val Wrapped = "wrapped"
    const val YouTubeBrowse = "youtube_browse/{browseId}?params={params}"

    val MainTabs: List<String> = listOf(Home, Library, Account, Search)

    val MusicSectionRoutes: Set<String> = setOf(
        History,
        NewReleases,
        AllCharts,
        DailyCharts,
        RockModule,
        RecognitionHistory,
        Stats,
        MoodAndGenres,
        Genres,
    )

    /** Build the same route patterns used by the Android graph, with URI-safe arguments. */
    fun album(albumId: String, offline: Boolean? = null): String =
        "album/${encodeRouteValue(albumId)}" + offlineQuery(offline)

    fun artist(
        artistId: String,
        isPodcastChannel: Boolean = false,
        portraitSource: String? = null,
    ): String = buildString {
        append("artist/")
        append(encodeRouteValue(artistId))
        if (isPodcastChannel || portraitSource != null) {
            append("?isPodcastChannel=")
            append(isPodcastChannel)
            portraitSource?.let {
                append("&portraitSource=")
                append(encodeRouteValue(it))
            }
        }
    }

    fun artistAlbums(artistId: String): String = "artist/${encodeRouteValue(artistId)}/albums"

    fun artistDiscography(artistId: String): String = "artist/${encodeRouteValue(artistId)}/discography"

    fun artistGame(artistId: String): String = "artist/${encodeRouteValue(artistId)}/game"

    fun artistItems(artistId: String, browseId: String? = null, params: String? = null): String =
        "artist/${encodeRouteValue(artistId)}/items" + optionalQuery(
            listOf("browseId" to browseId, "params" to params),
        )

    fun artistSongs(artistId: String): String = "artist/${encodeRouteValue(artistId)}/songs"

    fun autoPlaylist(playlist: String, offline: Boolean? = null): String =
        "auto_playlist/${encodeRouteValue(playlist)}" + offlineQuery(offline)

    fun browse(browseId: String): String = "browse/${encodeRouteValue(browseId)}"

    fun cachePlaylist(playlist: String): String = "cache_playlist/${encodeRouteValue(playlist)}"

    fun artistMix(id: String): String = "artist_mix/${encodeRouteValue(id)}"
    fun dailyChart(market: String): String = "daily_chart/${encodeRouteValue(market)}"

    fun localPlaylist(playlistId: String, offline: Boolean? = null): String =
        "local_playlist/${encodeRouteValue(playlistId)}" + offlineQuery(offline)

    fun newReleasesChart(market: String): String = "new_releases_chart/${encodeRouteValue(market)}"

    fun onlinePlaylist(playlistId: String, offline: Boolean? = null): String =
        "online_playlist/${encodeRouteValue(playlistId)}" + offlineQuery(offline)

    fun onlinePodcast(podcastId: String): String = "online_podcast/${encodeRouteValue(podcastId)}"

    fun search(query: String): String = "search/${encodeRouteValue(query)}"

    fun recognition(autoStart: Boolean = false): String =
        if (autoStart) "recognition?autoStart=true" else "recognition"

    fun reverie(month: String): String = "reverie/${encodeRouteValue(month)}"

    fun topPlaylist(top: String): String = "top_playlist/${encodeRouteValue(top)}"

    fun videoPlayer(videoId: String, title: String? = null): String = buildString {
        append("video_player/")
        append(encodeRouteValue(videoId))
        title?.let {
            append("?title=")
            append(encodeRouteValue(it))
        }
    }

    fun youTubeBrowse(browseId: String, params: String? = null): String =
        "youtube_browse/${encodeRouteValue(browseId)}" + optionalQuery(listOf("params" to params))

    fun belongsToSettings(route: String?): Boolean =
        route == Account || route?.startsWith("$Account/") == true

    fun isMusicDetailRoute(route: String): Boolean =
        route.startsWith(ArtistDetail.substringBefore('{')) ||
            route.startsWith(OnlinePodcast.substringBefore('{')) ||
            route.startsWith(Browse.substringBefore('{')) ||
            route.startsWith(YouTubeBrowse.substringBefore('{')) ||
            route == SearchQuery

    private fun offlineQuery(offline: Boolean?): String =
        offline?.let { "?offline=$it" }.orEmpty()

    private fun optionalQuery(parameters: List<Pair<String, String?>>): String {
        val present = parameters.filter { it.second != null }
        if (present.isEmpty()) return ""
        return present.joinToString(prefix = "?", separator = "&") { (name, value) ->
            "$name=${encodeRouteValue(requireNotNull(value))}"
        }
    }
}

/** Shared selection rule for the four primary destinations and their detail routes. */
fun isMainRouteSelected(
    currentRoute: String?,
    screenRoute: String,
    navigationRoutes: List<String>,
): Boolean {
    if (currentRoute == null) return false
    if (currentRoute == screenRoute) return true
    if (screenRoute in navigationRoutes && currentRoute.startsWith("$screenRoute/")) return true
    return screenRoute == AppRoutes.Search &&
        (currentRoute.startsWith("search/") || currentRoute == AppRoutes.SearchQuery)
}

/** RFC 3986 component encoding shared by Android, desktop, iOS and Web route callers. */
internal fun encodeRouteValue(value: String): String = buildString {
    val hex = "0123456789ABCDEF"
    value.encodeToByteArray().forEach { byte ->
        val unsigned = byte.toInt() and 0xFF
        val isUnreserved = unsigned in 'a'.code..'z'.code ||
            unsigned in 'A'.code..'Z'.code ||
            unsigned in '0'.code..'9'.code ||
            unsigned == '-'.code || unsigned == '.'.code || unsigned == '_'.code || unsigned == '~'.code
        if (isUnreserved) {
            append(unsigned.toChar())
        } else {
            append('%')
            append(hex[unsigned ushr 4])
            append(hex[unsigned and 0x0F])
        }
    }
}
