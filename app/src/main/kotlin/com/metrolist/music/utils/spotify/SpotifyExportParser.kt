package com.metrolist.music.utils.spotify

import java.io.BufferedInputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.io.PushbackReader
import java.net.URI
import java.util.Locale
import java.util.zip.ZipInputStream

/** Reads exports in memory without extracting ZIP paths onto the filesystem. */
object SpotifyExportParser {
    const val MAX_BYTES = 128L * 1024 * 1024
    private const val MAX_ENTRIES = 2048

    fun parse(input: InputStream, fileName: String): SpotifyExportResult {
        val buffered = BufferedInputStream(input)
        buffered.mark(4)
        val signature = IntArray(4) { buffered.read() }
        buffered.reset()
        val isZip = signature[0] == 0x50 && signature[1] == 0x4b &&
            ((signature[2] == 3 && signature[3] == 4) || (signature[2] == 5 && signature[3] == 6))
        if (!isZip) {
            require(fileName.endsWith(".csv", true))
            return SpotifyExportResult(listOf(parseCsv(BoundedInputStream(buffered), fileName)))
        }
        val playlists = mutableListOf<SpotifyExportPlaylist>()
        var entries = 0
        // One budget spans every entry, including CSV entries rejected as malformed.
        val budget = ReadBudget()
        ZipInputStream(buffered).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (++entries > MAX_ENTRIES) throw SpotifyExportTooLargeException()
                if (!entry.isDirectory && entry.name.endsWith(".csv", true)) {
                    if (entry.size > MAX_BYTES) throw SpotifyExportTooLargeException()
                    try {
                        playlists += parseCsv(BoundedInputStream(zip, budget), entry.name)
                    } catch (error: SpotifyExportTooLargeException) {
                        throw error
                    } catch (_: IllegalArgumentException) {
                        playlists += SpotifyExportPlaylist(
                            name = SpotifyExportCsvParser.playlistName(entry.name),
                            tracks = emptyList(),
                            fingerprint = SpotifyExportCsvParser.fingerprint(entry.name, emptyList()),
                            invalid = true,
                        )
                    }
                }
                // Drain through the same budget; closeEntry alone would bypass size limits.
                val remaining = BoundedInputStream(zip, budget)
                val buffer = ByteArray(8192)
                while (remaining.read(buffer) != -1) Unit
                zip.closeEntry()
            }
        }
        require(playlists.isNotEmpty())
        return SpotifyExportResult(playlists)
    }

    private fun parseCsv(input: InputStream, fileName: String): SpotifyExportPlaylist {
        val source = PushbackReader(InputStreamReader(input, Charsets.UTF_8), 1)
        val rows = SpotifyExportCsvRows(object : SpotifyCsvCharacterSource {
            override fun read(): Int = source.read()
            override fun unread(value: Int) = source.unread(value)
        })
        return SpotifyExportCsvParser.parse(fileName, rows, ::spotifyArtworkUrl)
    }

    private fun spotifyArtworkUrl(value: String?): String? {
        val url = value?.trim()?.takeIf(String::isNotEmpty) ?: return null
        val uri = runCatching { URI(url) }.getOrNull() ?: return null
        val host = uri.host?.lowercase(Locale.ROOT) ?: return null
        return url.takeIf {
            uri.scheme.equals("https", ignoreCase = true) &&
                (host == "scdn.co" || host.endsWith(".scdn.co") || host.endsWith(".spotifycdn.com"))
        }
    }

    private class ReadBudget(var count: Long = 0)

    private class BoundedInputStream(
        private val delegate: InputStream,
        private val budget: ReadBudget = ReadBudget(),
    ) : InputStream() {
        override fun read(): Int = delegate.read().also { if (it != -1) record(1) }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
            delegate.read(buffer, offset, length).also { if (it > 0) record(it) }

        private fun record(count: Int) {
            budget.count += count
            if (budget.count > MAX_BYTES) throw SpotifyExportTooLargeException()
        }
    }

}
