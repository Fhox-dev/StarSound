/**
 * Room KMP database and versioned migrations for Iride.
 */
package com.metrolist.music.db

import androidx.room3.AutoMigration
import androidx.room3.ConstructedBy
import androidx.room3.Database
import androidx.room3.DeleteColumn
import androidx.room3.DeleteTable
import androidx.room3.RenameColumn
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.room3.ColumnTypeConverters
import androidx.room3.migration.AutoMigrationSpec
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.SQLiteStatement
import androidx.sqlite.async.executeSQL
import androidx.sqlite.async.prepare
import androidx.sqlite.async.step
import androidx.sqlite.SQLiteDriver
import com.metrolist.music.db.daos.*
import com.metrolist.music.db.entities.*
import com.metrolist.music.utils.sharedIoDispatcher
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

@ConstructedBy(InternalDatabaseConstructor::class)
@Database(
    entities = [
        SongEntity::class,
        ArtistEntity::class,
        AlbumEntity::class,
        PlaylistEntity::class,
        SongArtistMap::class,
        SongAlbumMap::class,
        AlbumArtistMap::class,
        PlaylistSongMap::class,
        SearchHistory::class,
        FormatEntity::class,
        LyricsEntity::class,
        Event::class,
        RelatedSongMap::class,
        SetVideoIdEntity::class,
        PlayCountEntity::class,
        RecognitionHistory::class,
        SpeedDialItem::class,
        PodcastEntity::class,
        PlaylistCategoryEntity::class,
        PlaylistCategorySongMap::class,
    ],
    views = [
        SortedSongArtistMap::class,
        SortedSongAlbumMap::class,
        PlaylistSongMapPreview::class,
    ],
    version = 52,
    exportSchema = true,
    autoMigrations = [
        AutoMigration(from = 2, to = 3),
        AutoMigration(from = 3, to = 4),
        AutoMigration(from = 4, to = 5),
        AutoMigration(from = 5, to = 6, spec = Migration5To6::class),
        AutoMigration(from = 6, to = 7, spec = Migration6To7::class),
        AutoMigration(from = 7, to = 8, spec = Migration7To8::class),
        AutoMigration(from = 8, to = 9),
        AutoMigration(from = 9, to = 10, spec = Migration9To10::class),
        AutoMigration(from = 10, to = 11, spec = Migration10To11::class),
        AutoMigration(from = 11, to = 12, spec = Migration11To12::class),
        AutoMigration(from = 12, to = 13, spec = Migration12To13::class),
        AutoMigration(from = 13, to = 14, spec = Migration13To14::class),
        AutoMigration(from = 14, to = 15),
        AutoMigration(from = 15, to = 16),
        AutoMigration(from = 16, to = 17, spec = Migration16To17::class),
        AutoMigration(from = 17, to = 18),
        AutoMigration(from = 18, to = 19, spec = Migration18To19::class),
        AutoMigration(from = 19, to = 20, spec = Migration19To20::class),
        AutoMigration(from = 20, to = 21, spec = Migration20To21::class),
        AutoMigration(from = 21, to = 22, spec = Migration21To22::class),
        AutoMigration(from = 22, to = 23, spec = Migration22To23::class),
        AutoMigration(from = 23, to = 24, spec = Migration23To24::class),
        AutoMigration(from = 24, to = 25),
        AutoMigration(from = 25, to = 26),
        AutoMigration(from = 26, to = 27),
        AutoMigration(from = 27, to = 28),
        AutoMigration(from = 28, to = 29),
        AutoMigration(from = 29, to = 30, spec = Migration29To30::class),
        AutoMigration(from = 30, to = 31),
        AutoMigration(from = 31, to = 32),
        AutoMigration(from = 32, to = 33),
        AutoMigration(from = 33, to = 34),
        AutoMigration(from = 34, to = 35),
        AutoMigration(from = 35, to = 36, spec = Migration35To36::class),
        AutoMigration(from = 36, to = 37),
        AutoMigration(from = 37, to = 38),
        AutoMigration(from = 38, to = 39),
        AutoMigration(from = 39, to = 40),
        AutoMigration(from = 40, to = 41),
        AutoMigration(from = 41, to = 42, spec = Migration41To42::class),
        AutoMigration(from = 42, to = 43),
        AutoMigration(from = 44, to = 45),
        AutoMigration(from = 45, to = 46),
        AutoMigration(from = 46, to = 47),
        AutoMigration(from = 47, to = 48),
        AutoMigration(from = 49, to = 50),
        AutoMigration(from = 51, to = 52),
    ],
)
@ColumnTypeConverters(SharedDateTimeConverters::class)
abstract class InternalDatabase : RoomDatabase() {
    abstract val dao: DatabaseMaintenanceDao
    abstract val albumCatalogDao: AlbumCatalogDao
    abstract val artistCatalogDao: ArtistCatalogDao
    abstract val playCountDao: PlayCountDao
    abstract val catalogSearchDao: CatalogSearchDao
    abstract val coreLibraryDao: CoreLibraryDao
    abstract val playlistCatalogDao: PlaylistCatalogDao
    abstract val eventDao: EventDao
    abstract val playlistCategoryDao: PlaylistCategoryDao
    abstract val podcastDao: PodcastDao
    abstract val recognitionHistoryDao: RecognitionHistoryDao
    abstract val songLibraryDao: SongLibraryDao
    abstract val speedDialDao: SpeedDialDao
    abstract val searchHistoryDao: SearchHistoryDao
    abstract val mediaCacheDao: MediaCacheDao
    abstract val setVideoIdDao: SetVideoIdDao

    companion object {
        const val DB_NAME = "song.db"
    }
}

@Suppress("KotlinNoActualForExpect")
expect object InternalDatabaseConstructor : RoomDatabaseConstructor<InternalDatabase> {
    override fun initialize(): InternalDatabase
}

/** Supplies the database engine for the current platform without changing the shared schema. */
internal expect fun internalDatabaseSQLiteDriver(): SQLiteDriver

fun buildInternalDatabase(builder: RoomDatabase.Builder<InternalDatabase>): InternalDatabase =
    builder
        .setDriver(internalDatabaseSQLiteDriver())
        .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
        .setQueryCoroutineContext(sharedIoDispatcher)
        .addMigrations(
            MIGRATION_1_2,
            MIGRATION_21_24,
            MIGRATION_22_24,
            MIGRATION_24_25,
            MIGRATION_43_44,
            MIGRATION_48_49,
            MIGRATION_50_51,
        ).addCallback(
            object : RoomDatabase.Callback() {
                override suspend fun onOpen(connection: SQLiteConnection) {
                    connection.executeSQL("PRAGMA busy_timeout = 60000")
                    connection.executeSQL("PRAGMA cache_size = -16000")
                    connection.executeSQL("PRAGMA wal_autocheckpoint = 1000")
                    connection.executeSQL("PRAGMA synchronous = NORMAL")
                }
            },
        ).build()

private fun databaseTimestamp(dateTime: LocalDateTime?): Long? =
    dateTime?.toInstant(TimeZone.UTC)?.toEpochMilliseconds()
private suspend fun SQLiteConnection.forEachRow(sql: String, action: suspend (SQLiteStatement) -> Unit) {
    val statement = prepare(sql)
    try {
        while (statement.step()) action(statement)
    } finally {
        statement.close()
    }
}

private suspend fun SQLiteConnection.hasColumn(table: String, column: String): Boolean {
    val statement = prepare("PRAGMA table_info('$table')")
    try {
        while (statement.step()) {
            if (statement.getText(1) == column) return true
        }
    } finally {
        statement.close()
    }
    return false
}

private suspend fun SQLiteConnection.executeBound(sql: String, vararg values: Any?) {
    val statement = prepare(sql)
    try {
        values.forEachIndexed { offset, value -> statement.bindValue(offset + 1, value) }
        statement.step()
    } finally {
        statement.close()
    }
}

private fun SQLiteStatement.bindValue(index: Int, value: Any?) {
    when (value) {
        null -> bindNull(index)
        is Boolean -> bindLong(index, if (value) 1L else 0L)
        is Byte -> bindLong(index, value.toLong())
        is Short -> bindLong(index, value.toLong())
        is Int -> bindLong(index, value.toLong())
        is Long -> bindLong(index, value)
        is Float -> bindDouble(index, value.toDouble())
        is Double -> bindDouble(index, value)
        is String -> bindText(index, value)
        is ByteArray -> bindBlob(index, value)
        else -> error("Unsupported SQLite bind type: ${value::class}")
    }
}

private suspend fun SQLiteConnection.insertMigrationRow(
    table: String,
    vararg values: Pair<String, Any?>,
    ignoreConflict: Boolean = false,
) {
    val verb = if (ignoreConflict) "INSERT OR IGNORE" else "INSERT"
    val columns = values.joinToString(", ") { "`${it.first}`" }
    val placeholders = values.joinToString(", ") { "?" }
    val statement = prepare("$verb INTO `$table` ($columns) VALUES ($placeholders)")
    try {
        values.forEachIndexed { offset, (_, value) -> statement.bindValue(offset + 1, value) }
        statement.step()
    } finally {
        statement.close()
    }
}


val MIGRATION_1_2 =
    object : Migration(1, 2) {
        override suspend fun migrate(db: SQLiteConnection) {
            data class OldSongEntity(
                val id: String,
                val title: String,
                val duration: Int = -1,
                val thumbnailUrl: String? = null,
                val albumId: String? = null,
                val albumName: String? = null,
                val liked: Boolean = false,
                val totalPlayTime: Long = 0,
                val downloadState: Int = 0,
                val createDate: LocalDateTime = currentLocalDateTime(),
                val modifyDate: LocalDateTime = currentLocalDateTime(),
            )


            val artistMap = mutableMapOf<Int, String>()
            val artists = mutableListOf<ArtistEntity>()
            db.forEachRow("SELECT * FROM artist") { row ->
                val oldId = row.getInt(0)
                val newId = ArtistEntity.generateArtistId()
                artistMap[oldId] = newId
                artists.add(
                    ArtistEntity(
                        id = newId,
                        name = row.getText(1),
                    ),
                )
            }

            val playlistMap = mutableMapOf<Int, String>()
            val playlists = mutableListOf<PlaylistEntity>()
            db.forEachRow("SELECT * FROM playlist") { row ->
                val oldId = row.getInt(0)
                val newId = PlaylistEntity.generatePlaylistId()
                playlistMap[oldId] = newId
                playlists.add(
                    PlaylistEntity(
                        id = newId,
                        name = row.getText(1),
                    ),
                )
            }
            val playlistSongMaps = mutableListOf<PlaylistSongMap>()
            db.forEachRow("SELECT * FROM playlist_song") { row ->
                playlistSongMaps.add(
                    PlaylistSongMap(
                        playlistId = playlistMap[row.getInt(1)]!!,
                        songId = row.getText(2),
                        position = row.getInt(3),
                    ),
                )
            }
            playlistSongMaps.sortBy { it.position }
            val playlistSongCount = mutableMapOf<String, Int>()
            playlistSongMaps.map { map ->
                if (map.playlistId !in playlistSongCount) playlistSongCount[map.playlistId] = 0
                map.copy(position = playlistSongCount[map.playlistId]!!).also {
                    playlistSongCount[map.playlistId] = playlistSongCount[map.playlistId]!! + 1
                }
            }
            val songs = mutableListOf<OldSongEntity>()
            val songArtistMaps = mutableListOf<SongArtistMap>()
            db.forEachRow("SELECT * FROM song") { row ->
                val songId = row.getText(0)
                songs.add(
                    OldSongEntity(
                        id = songId,
                        title = row.getText(1),
                        duration = row.getInt(3),
                        liked = row.getInt(4) == 1,
                        createDate =
                            Instant.fromEpochMilliseconds(row.getLong(8)).toLocalDateTime(TimeZone.UTC),
                        modifyDate =
                            Instant.fromEpochMilliseconds(row.getLong(9)).toLocalDateTime(TimeZone.UTC),
                    ),
                )
                songArtistMaps.add(
                    SongArtistMap(
                        songId = songId,
                        artistId = artistMap[row.getInt(2)]!!,
                        position = 0,
                    ),
                )
            }
            db.executeSQL("DROP TABLE IF EXISTS song")
            db.executeSQL("DROP TABLE IF EXISTS artist")
            db.executeSQL("DROP TABLE IF EXISTS playlist")
            db.executeSQL("DROP TABLE IF EXISTS playlist_song")
            db.executeSQL(
                "CREATE TABLE IF NOT EXISTS `song` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `duration` INTEGER NOT NULL, `thumbnailUrl` TEXT, `albumId` TEXT, `albumName` TEXT, `liked` INTEGER NOT NULL, `totalPlayTime` INTEGER NOT NULL, `isTrash` INTEGER NOT NULL, `download_state` INTEGER NOT NULL, `create_date` INTEGER NOT NULL, `modify_date` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
            db.executeSQL(
                "CREATE TABLE IF NOT EXISTS `artist` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `thumbnailUrl` TEXT, `bannerUrl` TEXT, `description` TEXT, `createDate` INTEGER NOT NULL, `lastUpdateTime` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
            db.executeSQL(
                "CREATE TABLE IF NOT EXISTS `album` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `year` INTEGER, `thumbnailUrl` TEXT, `songCount` INTEGER NOT NULL, `duration` INTEGER NOT NULL, `createDate` INTEGER NOT NULL, `lastUpdateTime` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
            db.executeSQL(
                "CREATE TABLE IF NOT EXISTS `playlist` (`id` TEXT NOT NULL, `name` TEXT NOT NULL, `author` TEXT, `authorId` TEXT, `year` INTEGER, `thumbnailUrl` TEXT, `createDate` INTEGER NOT NULL, `lastUpdateTime` INTEGER NOT NULL, PRIMARY KEY(`id`))",
            )
            db.executeSQL(
                "CREATE TABLE IF NOT EXISTS `song_artist_map` (`songId` TEXT NOT NULL, `artistId` TEXT NOT NULL, `position` INTEGER NOT NULL, PRIMARY KEY(`songId`, `artistId`), FOREIGN KEY(`songId`) REFERENCES `song`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`artistId`) REFERENCES `artist`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            )
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_song_artist_map_songId` ON `song_artist_map` (`songId`)")
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_song_artist_map_artistId` ON `song_artist_map` (`artistId`)")
            db.executeSQL(
                "CREATE TABLE IF NOT EXISTS `song_album_map` (`songId` TEXT NOT NULL, `albumId` TEXT NOT NULL, `index` INTEGER, PRIMARY KEY(`songId`, `albumId`), FOREIGN KEY(`songId`) REFERENCES `song`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`albumId`) REFERENCES `album`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            )
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_song_album_map_songId` ON `song_album_map` (`songId`)")
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_song_album_map_albumId` ON `song_album_map` (`albumId`)")
            db.executeSQL(
                "CREATE TABLE IF NOT EXISTS `album_artist_map` (`albumId` TEXT NOT NULL, `artistId` TEXT NOT NULL, `order` INTEGER NOT NULL, PRIMARY KEY(`albumId`, `artistId`), FOREIGN KEY(`albumId`) REFERENCES `album`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`artistId`) REFERENCES `artist`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            )
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_album_artist_map_albumId` ON `album_artist_map` (`albumId`)")
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_album_artist_map_artistId` ON `album_artist_map` (`artistId`)")
            db.executeSQL(
                "CREATE TABLE IF NOT EXISTS `playlist_song_map` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `playlistId` TEXT NOT NULL, `songId` TEXT NOT NULL, `position` INTEGER NOT NULL, FOREIGN KEY(`playlistId`) REFERENCES `playlist`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`songId`) REFERENCES `song`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )",
            )
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_playlist_song_map_playlistId` ON `playlist_song_map` (`playlistId`)")
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_playlist_song_map_songId` ON `playlist_song_map` (`songId`)")
            db.executeSQL("CREATE TABLE IF NOT EXISTS `download` (`id` INTEGER NOT NULL, `songId` TEXT NOT NULL, PRIMARY KEY(`id`))")
            db.executeSQL(
                "CREATE TABLE IF NOT EXISTS `search_history` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `query` TEXT NOT NULL)",
            )
            db.executeSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_search_history_query` ON `search_history` (`query`)")
            db.executeSQL("CREATE VIEW `sorted_song_artist_map` AS SELECT * FROM song_artist_map ORDER BY position")
            db.executeSQL(
                "CREATE VIEW `playlist_song_map_preview` AS SELECT * FROM playlist_song_map WHERE position <= 3 ORDER BY position",
            )
            artists.forEach { artist ->
                db.insertMigrationRow(
                    "artist",
                    "id" to artist.id,
                    "name" to artist.name,
                    "createDate" to databaseTimestamp(artist.lastUpdateTime),
                    "lastUpdateTime" to databaseTimestamp(artist.lastUpdateTime),
                )
            }
            songs.forEach { song ->
                db.insertMigrationRow(
                    "song",
                    "id" to song.id,
                    "title" to song.title,
                    "duration" to song.duration,
                    "liked" to song.liked,
                    "totalPlayTime" to song.totalPlayTime,
                    "isTrash" to false,
                    "download_state" to song.downloadState,
                    "create_date" to databaseTimestamp(song.createDate),
                    "modify_date" to databaseTimestamp(song.modifyDate),
                )
            }
            songArtistMaps.forEach { songArtistMap ->
                db.insertMigrationRow(
                    "song_artist_map",
                    "songId" to songArtistMap.songId,
                    "artistId" to songArtistMap.artistId,
                    "position" to songArtistMap.position,
                )
            }
            playlists.forEach { playlist ->
                db.insertMigrationRow(
                    "playlist",
                    "id" to playlist.id,
                    "name" to playlist.name,
                    "createDate" to databaseTimestamp(currentLocalDateTime()),
                    "lastUpdateTime" to databaseTimestamp(currentLocalDateTime()),
                )
            }
            playlistSongMaps.forEach { playlistSongMap ->
                db.insertMigrationRow(
                    "playlist_song_map",
                    "playlistId" to playlistSongMap.playlistId,
                    "songId" to playlistSongMap.songId,
                    "position" to playlistSongMap.position,
                )
            }
        }
    }

val MIGRATION_21_24 =
    object : Migration(21, 24) {
        override suspend fun migrate(db: SQLiteConnection) {

            if (!db.hasColumn("song", "libraryAddToken")) {
                db.executeSQL("ALTER TABLE song ADD COLUMN libraryAddToken TEXT DEFAULT ''")
            }
            if (!db.hasColumn("song", "libraryRemoveToken")) {
                db.executeSQL("ALTER TABLE song ADD COLUMN libraryRemoveToken TEXT DEFAULT ''")
            }
            if (!db.hasColumn("song", "romanizeLyrics")) {
                db.executeSQL("ALTER TABLE song ADD COLUMN romanizeLyrics INTEGER NOT NULL DEFAULT 1")
            }
            if (!db.hasColumn("song", "isDownloaded")) {
                db.executeSQL("ALTER TABLE song ADD COLUMN isDownloaded INTEGER NOT NULL DEFAULT 0")
            }

            if (!db.hasColumn("song", "isUploaded")) {
                db.executeSQL("ALTER TABLE `song` ADD COLUMN `isUploaded` INTEGER NOT NULL DEFAULT 0")
            }
        }
    }

val MIGRATION_22_24 =
    object : Migration(22, 24) {
        override suspend fun migrate(db: SQLiteConnection) {
            if (!db.hasColumn("song", "isUploaded")) {
                db.executeSQL("ALTER TABLE `song` ADD COLUMN `isUploaded` INTEGER NOT NULL DEFAULT 0")
            }
        }
    }


@DeleteColumn(tableName = "song", columnName = "isTrash")
@DeleteColumn(tableName = "playlist", columnName = "author")
@DeleteColumn(tableName = "playlist", columnName = "authorId")
@DeleteColumn(tableName = "playlist", columnName = "year")
@DeleteColumn(tableName = "playlist", columnName = "thumbnailUrl")
@DeleteColumn(tableName = "playlist", columnName = "createDate")
@DeleteColumn(tableName = "playlist", columnName = "lastUpdateTime")
@RenameColumn(tableName = "song", fromColumnName = "download_state", toColumnName = "downloadState")
@RenameColumn(tableName = "song", fromColumnName = "create_date", toColumnName = "createDate")
@RenameColumn(tableName = "song", fromColumnName = "modify_date", toColumnName = "modifyDate")
class Migration5To6 : AutoMigrationSpec {
    override suspend fun onPostMigrate(db: SQLiteConnection) {
        db.forEachRow("SELECT id FROM playlist WHERE id NOT LIKE 'LP%'") { row ->
            val id = row.getText(0)
            db.executeBound("UPDATE playlist SET browseId = ? WHERE id = ?", id, id)
        }
    }
}

class Migration6To7 : AutoMigrationSpec {
    override suspend fun onPostMigrate(db: SQLiteConnection) {
        db.forEachRow("SELECT id, createDate FROM song") { row ->
            db.executeBound("UPDATE song SET inLibrary = ? WHERE id = ?", row.getLong(1), row.getText(0))
        }
    }
}

@DeleteColumn(tableName = "song", columnName = "createDate")
@DeleteColumn(tableName = "song", columnName = "modifyDate")
class Migration7To8 : AutoMigrationSpec

@DeleteTable(tableName = "download")
class Migration9To10 : AutoMigrationSpec

@DeleteColumn(tableName = "song", columnName = "downloadState")
@DeleteColumn(tableName = "artist", columnName = "bannerUrl")
@DeleteColumn(tableName = "artist", columnName = "description")
@DeleteColumn(tableName = "artist", columnName = "createDate")
class Migration10To11 : AutoMigrationSpec

@DeleteColumn(tableName = "album", columnName = "createDate")
class Migration11To12 : AutoMigrationSpec {
    override suspend fun onPostMigrate(db: SQLiteConnection) {
        db.executeSQL("UPDATE album SET bookmarkedAt = lastUpdateTime")
        db.forEachRow("SELECT DISTINCT albumId, albumName FROM song") { row ->
            db.insertMigrationRow(
                "album",
                "id" to row.getText(0),
                "title" to row.getText(1),
                "songCount" to 0,
                "duration" to 0,
                "lastUpdateTime" to 0,
                ignoreConflict = true,
            )
        }
        db.executeSQL("CREATE INDEX IF NOT EXISTS `index_song_albumId` ON `song` (`albumId`)")
    }
}

class Migration12To13 : AutoMigrationSpec {
    override suspend fun onPostMigrate(db: SQLiteConnection) {
    }
}

class Migration13To14 : AutoMigrationSpec {

    override suspend fun onPostMigrate(db: SQLiteConnection) {
        db.executeSQL("UPDATE playlist SET createdAt = '${databaseTimestamp(currentLocalDateTime())}'")
        db.executeSQL(
            "UPDATE playlist SET lastUpdateTime = '${databaseTimestamp(currentLocalDateTime())}'",
        )
    }
}

@DeleteColumn(tableName = "song", columnName = "isLocal")
@DeleteColumn(tableName = "song", columnName = "localPath")
@DeleteColumn(tableName = "artist", columnName = "isLocal")
@DeleteColumn(tableName = "playlist", columnName = "isLocal")
class Migration16To17 : AutoMigrationSpec {
    override suspend fun onPostMigrate(db: SQLiteConnection) {
        db.executeSQL("UPDATE playlist SET bookmarkedAt = lastUpdateTime")
        db.executeSQL("UPDATE playlist SET isEditable = 1 WHERE browseId IS NOT NULL")
    }
}

class Migration18To19 : AutoMigrationSpec {
    override suspend fun onPostMigrate(db: SQLiteConnection) {
        db.executeSQL("UPDATE song SET explicit = 0 WHERE explicit IS NULL")
    }
}

class Migration19To20 : AutoMigrationSpec {
    override suspend fun onPostMigrate(db: SQLiteConnection) {
        db.executeSQL("UPDATE song SET explicit = 0 WHERE explicit IS NULL")
    }
}

@DeleteColumn(tableName = "song", columnName = "artistName")
class Migration20To21 : AutoMigrationSpec

class Migration21To22 : AutoMigrationSpec {
    override suspend fun onPostMigrate(db: SQLiteConnection) {
        if (!db.hasColumn("song", "libraryAddToken")) {
            db.executeSQL("ALTER TABLE song ADD COLUMN libraryAddToken TEXT DEFAULT ''")
        }
        if (!db.hasColumn("song", "libraryRemoveToken")) {
            db.executeSQL("ALTER TABLE song ADD COLUMN libraryRemoveToken TEXT DEFAULT ''")
        }
        if (!db.hasColumn("song", "romanizeLyrics")) {
            db.executeSQL("ALTER TABLE song ADD COLUMN romanizeLyrics INTEGER NOT NULL DEFAULT 1")
        }
        if (!db.hasColumn("song", "isDownloaded")) {
            db.executeSQL("ALTER TABLE song ADD COLUMN isDownloaded INTEGER NOT NULL DEFAULT 0")
        }
    }
}

class Migration22To23 : AutoMigrationSpec {
    override suspend fun onPostMigrate(db: SQLiteConnection) {
    }
}

class Migration23To24 : AutoMigrationSpec {
    override suspend fun onPostMigrate(db: SQLiteConnection) {
        if (!db.hasColumn("song", "isUploaded")) {
            db.executeSQL("ALTER TABLE `song` ADD COLUMN `isUploaded` INTEGER NOT NULL DEFAULT 0")
        }
    }
}

val MIGRATION_24_25 =
    object : Migration(24, 25) {
        override suspend fun migrate(db: SQLiteConnection) {
            if (!db.hasColumn("format", "perceptualLoudnessDb")) {
                db.executeSQL("ALTER TABLE format ADD COLUMN perceptualLoudnessDb REAL DEFAULT NULL")
            }
        }
    }

val MIGRATION_43_44 =
    object : Migration(43, 44) {
        override suspend fun migrate(db: SQLiteConnection) {
            db.executeSQL(
                """
                CREATE TABLE IF NOT EXISTS playlist_category_new (
                    id TEXT NOT NULL PRIMARY KEY,
                    playlistId TEXT NOT NULL,
                    name TEXT NOT NULL,
                    colorHex TEXT,
                    position INTEGER NOT NULL,
                    isAuto INTEGER NOT NULL,
                    createdAt INTEGER
                )
                """.trimIndent(),
            )
            db.executeSQL(
                """
                INSERT INTO playlist_category_new (id, playlistId, name, colorHex, position, isAuto, createdAt)
                SELECT id, playlistId, name, colorHex, position, 0, createdAt FROM playlist_category
                """.trimIndent(),
            )
            db.executeSQL("DROP TABLE playlist_category")
            db.executeSQL("ALTER TABLE playlist_category_new RENAME TO playlist_category")
            db.executeSQL("CREATE INDEX IF NOT EXISTS index_playlist_category_playlistId ON playlist_category (playlistId)")
        }
    }

class Migration29To30 : AutoMigrationSpec {
    override suspend fun onPostMigrate(db: SQLiteConnection) {
        if (!db.hasColumn("song", "isVideo")) {
            db.executeSQL("ALTER TABLE song ADD COLUMN isVideo INTEGER NOT NULL DEFAULT 0")
        }

        if (!db.hasColumn("lyrics", "provider")) {
            db.executeSQL("ALTER TABLE lyrics ADD COLUMN provider TEXT NOT NULL DEFAULT 'Unknown'")
        }
    }
}

@DeleteTable(tableName = "auto_playlist_song_order")
class Migration41To42 : AutoMigrationSpec

class Migration35To36 : AutoMigrationSpec {
    override suspend fun onPostMigrate(db: SQLiteConnection) {
        if (!db.hasColumn("song", "isCached")) {
            db.executeSQL("ALTER TABLE song ADD COLUMN isCached INTEGER NOT NULL DEFAULT 0")
        }
    }
}

val MIGRATION_48_49 =
    object : Migration(48, 49) {
        override suspend fun migrate(db: SQLiteConnection) {
            // Fix for Pixel 9a crash: song + event tables missing indices after earlier autoMigrations.
            // Create them idempotently; Room will validate them at version 49.
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_song_inLibrary` ON `song` (`inLibrary`)")
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_song_liked` ON `song` (`liked`)")
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_song_isDownloaded` ON `song` (`isDownloaded`)")
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_song_title` ON `song` (`title`)")
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_song_albumId` ON `song` (`albumId`)")
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_event_songId` ON `event` (`songId`)")
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_event_timestamp` ON `event` (`timestamp`)")
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_event_songId_timestamp` ON `event` (`songId`, `timestamp`)")
            // Defensive: ensure other tables' indices that Room expects also exist (idempotent)
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_search_history_query` ON `search_history` (`query`)")
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_song_artist_map_songId` ON `song_artist_map` (`songId`)")
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_song_artist_map_artistId` ON `song_artist_map` (`artistId`)")
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_song_album_map_songId` ON `song_album_map` (`songId`)")
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_song_album_map_albumId` ON `song_album_map` (`albumId`)")
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_album_artist_map_albumId` ON `album_artist_map` (`albumId`)")
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_album_artist_map_artistId` ON `album_artist_map` (`artistId`)")
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_playlist_song_map_playlistId` ON `playlist_song_map` (`playlistId`)")
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_playlist_song_map_songId` ON `playlist_song_map` (`songId`)")
            db.executeSQL("CREATE INDEX IF NOT EXISTS `index_playlist_category_playlistId` ON `playlist_category` (`playlistId`)")
        }
    }

val MIGRATION_50_51 =
    object : Migration(50, 51) {
        override suspend fun migrate(db: SQLiteConnection) {
            db.executeSQL("DROP VIEW IF EXISTS `playlist_song_map_preview`")
            db.executeSQL(
                "CREATE VIEW `playlist_song_map_preview` AS SELECT * FROM playlist_song_map WHERE position <= 4 ORDER BY position",
            )
        }
    }
