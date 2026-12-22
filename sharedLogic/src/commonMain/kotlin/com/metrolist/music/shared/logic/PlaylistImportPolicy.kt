package com.metrolist.music.shared.logic

import com.metrolist.music.db.entities.ArtistEntity
import com.metrolist.music.db.entities.Song
import com.metrolist.music.db.entities.SongEntity

data class ImportedSongLog(val title: String, val artists: String)

/** Platform-neutral parsing and model conversion for CSV and M3U playlist imports. */
object PlaylistImportPolicy {
    fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        var current = StringBuilder()
        var inQuotes = false

        for (char in line) {
            when {
                char == '"' -> inQuotes = !inQuotes
                char == ',' && !inQuotes -> {
                    result.add(current.toString())
                    current = StringBuilder()
                }

                else -> current.append(char)
            }
        }
        result.add(current.toString())
        return result.map { it.trim().trim('"') }
    }

    fun previewCsv(lines: List<String>, maxRows: Int = 6): List<List<String>> =
        lines.take(maxRows).map(::parseCsvLine)

    fun csvHasHeader(lines: List<String>): Boolean =
        lines.isNotEmpty() && lines[0].contains(",")

    fun songFromCsv(
        columns: List<String>,
        artistColumnIndex: Int,
        titleColumnIndex: Int,
    ): Song? {
        if (artistColumnIndex >= columns.size || titleColumnIndex >= columns.size) return null

        val title = columns[titleColumnIndex].trim()
        val artistNames = columns[artistColumnIndex].trim()
        if (title.isEmpty() || artistNames.isEmpty()) return null

        val artists = artistNames.split(";", ",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { ArtistEntity(id = "", name = it) }
        return Song(
            song = SongEntity(id = "", title = title),
            artists = artists,
        )
    }

    fun importCsvLines(
        lines: List<String>,
        hasHeader: Boolean,
        artistColumnIndex: Int,
        titleColumnIndex: Int,
        onProgress: (Int) -> Unit = {},
        onLogUpdate: (List<ImportedSongLog>) -> Unit = {},
        onFailure: (Exception) -> Unit = {},
    ): List<Song> {
        val songs = mutableListOf<Song>()
        val recentLogs = mutableListOf<ImportedSongLog>()
        val startIndex = if (hasHeader) 1 else 0
        val totalLines = lines.size - startIndex

        try {
            lines.drop(startIndex).forEachIndexed { index, line ->
                val columns = parseCsvLine(line)
                if (columns.isNotEmpty()) {
                    songFromCsv(columns, artistColumnIndex, titleColumnIndex)?.let { song ->
                        songs.add(song)
                        recentLogs.add(0, ImportedSongLog(
                            title = song.song.title,
                            artists = song.artists.joinToString(", ") { it.name },
                        ))
                        if (recentLogs.size > 3) recentLogs.removeAt(recentLogs.lastIndex)
                        onLogUpdate(recentLogs.toList())
                    }
                }
                onProgress(((index + 1) * 100) / totalLines)
            }
        } catch (error: Exception) {
            onFailure(error)
        }
        return songs
    }

    fun songsFromM3u(lines: List<String>): List<Song> {
        if (lines.isEmpty() || !lines.first().startsWith("#EXTM3U")) return emptyList()

        return buildList {
            lines.forEach { rawLine ->
                if (rawLine.startsWith("#EXTINF:")) {
                    val metadata = rawLine.substringAfter("#EXTINF:")
                    val artists = metadata.substringAfter(',').substringBefore(" - ").split(';')
                    val title = metadata.substringAfter(',').substringAfter(" - ")
                    add(
                        Song(
                            song = SongEntity(id = "", title = title),
                            artists = artists.map { ArtistEntity(id = "", name = it) },
                        ),
                    )
                }
            }
        }
    }
}
