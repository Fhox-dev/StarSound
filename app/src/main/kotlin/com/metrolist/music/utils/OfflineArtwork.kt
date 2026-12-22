package com.metrolist.music.utils

import android.content.Context
import android.graphics.BitmapFactory
import coil3.ImageLoader
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.Options
import com.metrolist.innertube.respectOfflineMode
import com.metrolist.music.ui.utils.resize
import java.io.File
import java.security.MessageDigest
import okhttp3.OkHttpClient
import okhttp3.Request

internal object OfflineArtwork {
    private val client by lazy { OkHttpClient.Builder().respectOfflineMode().build() }

    fun isSaved(context: Context, url: String?): Boolean {
        if (url.isNullOrBlank()) return false
        val artwork = when {
            url.startsWith("file:") -> File(android.net.Uri.parse(url).path ?: return false)
            url.startsWith("/") -> File(url)
            else -> file(context, url)
        }
        if (!artwork.isFile || artwork.length() == 0L) return false
        return runCatching {
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(artwork.absolutePath, options)
            options.outWidth > 0 && options.outHeight > 0
        }.getOrDefault(false)
    }

    fun savedFile(context: Context, url: String): File? = file(context, url).takeIf(File::isFile)

    fun configure(builder: ImageLoader.Builder, context: Context): ImageLoader.Builder =
        builder.components {
            add(Mapper(context.applicationContext))
            // Player covers use Uri requests and their own quality switch. Saved files take priority.
            add(object : coil3.map.Mapper<String, String> {
                override fun map(data: String, options: Options): String? =
                    if (PerformanceModes.value.lowerOnlineQuality) data.browsingThumbnail() else null
            })
            add(OkHttpNetworkFetcherFactory(client))
        }

    // Only artwork copied for offline playback. Playlist originals belong to the library.
    private fun directory(context: Context) = context.filesDir.resolve("download-artwork")

    fun downloadedFiles(context: Context): List<File> =
        directory(context).listFiles()?.filter { it.isFile && it.extension != "tmp" }.orEmpty()

    fun clearDownloads(context: Context) {
        val files = downloadedFiles(context)
        val failures = files.count { !it.delete() && it.exists() }
        check(failures == 0) { "Could not delete all offline covers" }
    }

    private fun file(context: Context, url: String): File {
        val key = when {
            url.startsWith("https://lh3.googleusercontent.com/") -> url.substringBefore("=w").substringBefore("=s")
            url.startsWith("https://yt3.ggpht.com/") -> url.substringBefore("=s")
            else -> url
        }
        val hash = MessageDigest.getInstance("SHA-256").digest(key.toByteArray())
            .joinToString("") { "%02x".format(it) }
        return directory(context).resolve(hash)
    }

    fun save(context: Context, url: String) {
        if (!url.startsWith("https://") && !url.startsWith("http://")) return
        val target = file(context, url)
        if (isSaved(context, url)) return
        val request = Request.Builder().url(url.resize(512, 512)).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return
            val body = response.body
            target.parentFile?.mkdirs()
            val temp = File.createTempFile("artwork-", ".tmp", target.parentFile)
            try {
                temp.outputStream().use { body.byteStream().copyTo(it) }
                if (temp.length() > 0) temp.renameTo(target)
            } finally {
                temp.delete()
            }
        }
    }

    private class Mapper(private val context: Context) : coil3.map.Mapper<String, File> {
        override fun map(data: String, options: Options): File? =
            data.takeIf { it.startsWith("https://") || it.startsWith("http://") }
                ?.let { file(context, it).takeIf(File::isFile) }
    }
}
