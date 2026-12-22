package com.metrolist.music.discovery

import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.platform.LocalContext
import com.metrolist.innertube.models.SongItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class WelcomePlaylist(
    val description: String,
    val portrait: String,
    val guests: List<String>,
    val tracks: List<SongItem>,
)

private val cache = LruCache<String, WelcomePlaylist>(28)

@Composable
internal fun rememberWelcomePlaylist(id: String): WelcomePlaylist? = key(id) {
    val context = LocalContext.current.applicationContext
    val playlist by produceState(cache.get(id), id) {
        if (value == null && WelcomeGenre.fromId(id) != null) {
            value = withContext(Dispatchers.IO) {
                val json = context.assets.open("welcome/$id.json").bufferedReader().use { it.readText() }
                Json.decodeFromString<WelcomePlaylist>(json).also { cache.put(id, it) }
            }
        }
    }
    playlist
}
