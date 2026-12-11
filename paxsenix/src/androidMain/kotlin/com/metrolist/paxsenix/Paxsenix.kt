package com.metrolist.paxsenix

import android.content.Context

/** Android entry point that retains the existing HTTP engine and public API. */
object Paxsenix {
    @Volatile
    private var service: PaxsenixLyricsService? = null

    fun init(context: Context) {
        if (service != null) return
        synchronized(this) {
            if (service != null) return
            val appVersion = try {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "Unknown"
            } catch (_: Exception) {
                "Unknown"
            }
            service = PaxsenixLyricsService(appVersion)
        }
    }

    private val lyricsService: PaxsenixLyricsService
        get() = service ?: throw IllegalStateException("Paxsenix.init() must be called first")

    suspend fun getLyrics(
        title: String,
        artist: String,
        duration: Int,
        album: String? = null,
    ): Result<String> = lyricsService.getLyrics(title, artist, duration, album)

    suspend fun getAllLyrics(
        title: String,
        artist: String,
        duration: Int,
        album: String? = null,
        callback: (String) -> Unit,
    ) = lyricsService.getAllLyrics(title, artist, duration, album, callback)
}
