package com.metrolist.music.utils.spotify

import okio.ByteString.Companion.encodeUtf8

/** Minimal character source so CSV quoting rules can run independently from file APIs. */
interface SpotifyCsvCharacterSource {
    fun read(): Int
    fun unread(value: Int)
}

/** Quoting is tracked across physical lines; doubled quotes remain inside one field. */
class SpotifyExportCsvRows(private val source: SpotifyCsvCharacterSource) {
    fun next(): List<String>? {
        val fields = mutableListOf<String>()
        val field = StringBuilder()
        var quoted = false
        var closedQuote = false
        var seenCharacter = false
        while (true) {
            val code = source.read()
            if (code == -1) {
                require(!quoted)
                if (!seenCharacter && fields.isEmpty()) return null
                fields += field.toString()
                return fields
            }
            seenCharacter = true
            val character = code.toChar()
            when {
                quoted && character == '"' -> {
                    val next = source.read()
                    if (next == '"'.code) field.append('"') else {
                        quoted = false
                        closedQuote = true
                        if (next != -1) source.unread(next)
                    }
                }
                quoted -> field.append(character)
                character == '"' -> {
                    require(field.isEmpty() && !closedQuote)
                    quoted = true
                }
                character == ',' -> {
                    fields += field.toString()
                    field.setLength(0)
                    closedQuote = false
                }
                character == '\n' || character == '\r' -> {
                    if (character == '\r') {
                        val next = source.read()
                        if (next != '\n'.code && next != -1) source.unread(next)
                    }
                    fields += field.toString()
                    return fields
                }
                closedQuote -> require(character.isWhitespace())
                character == '\uFEFF' && fields.isEmpty() && field.isEmpty() -> Unit
                else -> field.append(character)
            }
            if (field.length > SpotifyExportCsvParser.MAX_FIELD_LENGTH || fields.size > 256) {
                throw SpotifyExportTooLargeException()
            }
        }
    }
}

/** Platform-neutral Spotify CSV interpretation and stable playlist identity. */
object SpotifyExportCsvParser {
    const val MAX_TRACKS = 100_000
    const val MAX_FIELD_LENGTH = 1_048_576

    fun parse(
        fileName: String,
        rows: SpotifyExportCsvRows,
        artworkUrl: (String?) -> String?,
    ): SpotifyExportPlaylist {
        val header = rows.next()?.map { it.trim().removePrefix("\uFEFF").lowercase() }
            ?: throw IllegalArgumentException()
        val playlisted = header.containsAll(listOf("title", "artist", "source platform", "source url"))
        val titleIndex = header.indexOfFirst { it in SpotifyExportColumns.titles || (playlisted && it == "title") }
        val artistIndex = header.indexOfFirst { it in SpotifyExportColumns.artists || (playlisted && it == "artist") }
        require(titleIndex >= 0 && artistIndex >= 0)
        val uriIndex = header.indexOfFirst { it in SpotifyExportColumns.uris || (playlisted && it == "source url") }
        val durationIndex = header.indexOfFirst { it in SpotifyExportColumns.durations || (playlisted && it == "duration") }
        val artworkIndex = header.indexOfFirst { it in SpotifyExportColumns.albumArtworkUrls }
        val legacyArtists = header.getOrNull(durationIndex) == "duration (ms)"
        val tracks = mutableListOf<SpotifyExportTrack>()
        while (true) {
            val row = rows.next() ?: break
            if (row.all(String::isBlank)) continue
            if (tracks.size >= MAX_TRACKS) throw SpotifyExportTooLargeException()
            tracks += SpotifyExportTrack(
                title = row.getOrNull(titleIndex).orEmpty().trim(),
                artists = if (playlisted) listOf(row.getOrNull(artistIndex).orEmpty().trim()).filter(String::isNotEmpty)
                    else parseArtists(row.getOrNull(artistIndex).orEmpty(), legacyArtists),
                durationSeconds = if (playlisted) parseClockDuration(row.getOrNull(durationIndex))
                    else row.getOrNull(durationIndex)?.trim()?.toLongOrNull()
                        ?.takeIf { it in 1..Int.MAX_VALUE.toLong() }?.let { (it / 1000).toInt() },
                spotifyUri = row.getOrNull(uriIndex).orEmpty().trim(),
                albumArtworkUrl = artworkUrl(row.getOrNull(artworkIndex)),
            )
        }
        val name = playlistName(fileName)
        return SpotifyExportPlaylist(name, tracks, fingerprint(name, tracks))
    }

    fun playlistName(fileName: String): String = fileName.substringAfterLast('/').substringAfterLast('\\')
        .substringBeforeLast('.').replace('_', ' ').trim().ifEmpty { "Spotify" }

    private fun parseClockDuration(value: String?): Int? {
        val parts = value?.trim()?.split(':') ?: return null
        if (parts.size !in 2..3) return null
        val numbers = parts.map {
            it.toLongOrNull()?.takeIf { number -> number in 0..Int.MAX_VALUE.toLong() } ?: return null
        }
        if (numbers.drop(1).any { it >= 60 }) return null
        val seconds = numbers.fold(0L) { total, part -> total * 60 + part }
        return seconds.takeIf { it in 1..Int.MAX_VALUE.toLong() }?.toInt()
    }

    private fun parseArtists(value: String, legacy: Boolean): List<String> {
        val names = when {
            legacy || ';' in value -> value.split(';')
            else -> splitUnescapedCommas(value)
        }
        return names.map { it.replace("\\,", ",").trim() }.filter(String::isNotEmpty)
    }

    private fun splitUnescapedCommas(value: String): List<String> {
        val result = mutableListOf<String>()
        var start = 0
        value.forEachIndexed { index, character ->
            if (character == ',' && (index == 0 || value[index - 1] != '\\')) {
                result += value.substring(start, index)
                var next = index + 1
                while (next < value.length && value[next] in CSV_WHITESPACE) next++
                start = next
            }
        }
        result += value.substring(start)
        return result
    }

    fun fingerprint(name: String, tracks: List<SpotifyExportTrack>): String = buildString {
        fun add(value: String) {
            append(value)
            append('\u0000')
        }
        add(name)
        tracks.forEach { track ->
            add(track.spotifyUri)
            add(track.title)
            track.artists.forEach(::add)
            add(track.durationSeconds.toString())
        }
    }.encodeUtf8().sha256().hex()

    private val CSV_WHITESPACE = setOf(' ', '\t', '\n', '\u000B', '\u000C', '\r')
}
