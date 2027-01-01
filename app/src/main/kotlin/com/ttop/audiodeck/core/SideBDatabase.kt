package com.ttop.audiodeck.core

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ttop.audiodeck.data.local.room.*

@Database(
    entities = [
        PlaylistEntity::class,
        SongEntity::class,
        HistoryEntity::class,
        PlayCountEntity::class,
        QueueEntity::class,
        InclExclEntity::class,
        LyricsEntity::class,
        AutoEqEntity::class,
        LibraryFolderEntity::class,
        IndexedSongEntity::class,
        SmartPlaylistEntity::class,
        SavedQueueEntity::class
    ],
    version = SideBDatabase.VERSION,
    exportSchema = false
)
abstract class SideBDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao
    abstract fun playCountDao(): PlayCountDao
    abstract fun historyDao(): HistoryDao
    abstract fun queueDao(): QueueDao
    abstract fun inclExclDao(): InclExclDao
    abstract fun lyricsDao(): LyricsDao
    abstract fun autoEqDao(): AutoEqDao
    abstract fun libraryDao(): LibraryDao
    abstract fun smartPlaylistDao(): SmartPlaylistDao
    abstract fun savedQueueDao(): SavedQueueDao

    companion object {
        /**
         * Indicates the current version of the database.
         *
         * When increasing this value, we must ensure we also make any necessary
         * changes in [com.ttop.audiodeck.data.local.backup.BackupManager].
         */
        const val VERSION = 9
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE PlaylistEntity ADD COLUMN custom_cover_uri TEXT")
                db.execSQL("ALTER TABLE PlaylistEntity ADD COLUMN description TEXT")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `QueueEntity` (`id` TEXT NOT NULL, `order` INTEGER NOT NULL, PRIMARY KEY(`id`))")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP TABLE IF EXISTS LyricsEntity")
                db.execSQL("""
                    CREATE TABLE LyricsEntity (
                        id INTEGER PRIMARY KEY NOT NULL,
                        lyrics TEXT,
                        provider TEXT,
                        is_instrumental INTEGER NOT NULL DEFAULT 0
                    )
                """.trimIndent())
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `AutoEqEntity` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, 
                        `label` TEXT NOT NULL, 
                        `source` TEXT NOT NULL, 
                        `rig` TEXT NOT NULL, 
                        `form` TEXT NOT NULL, 
                        `model_name` TEXT NOT NULL, 
                        `path` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_AutoEqEntity_label` ON `AutoEqEntity` (`label`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_AutoEqEntity_source` ON `AutoEqEntity` (`source`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_AutoEqEntity_model_name` ON `AutoEqEntity` (`model_name`)")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE _new_LyricsEntity (
                        id INTEGER PRIMARY KEY NOT NULL,
                        lyrics TEXT,
                        provider TEXT,
                        is_instrumental INTEGER NOT NULL DEFAULT 0,
                        offset INTEGER NOT NULL DEFAULT 0
                    )
                """)

                db.execSQL("""
                    INSERT INTO _new_LyricsEntity (id, lyrics, provider, is_instrumental, offset)
                    SELECT id, lyrics, provider, COALESCE(is_instrumental, 0), 0 FROM LyricsEntity
                """)

                db.execSQL("DROP TABLE LyricsEntity")
                db.execSQL("ALTER TABLE _new_LyricsEntity RENAME TO LyricsEntity")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `library_folders` (
                        `tree_uri` TEXT NOT NULL,
                        `display_path` TEXT NOT NULL,
                        `display_name` TEXT NOT NULL,
                        `added_at` INTEGER NOT NULL,
                        PRIMARY KEY(`tree_uri`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `indexed_songs` (
                        `id` INTEGER NOT NULL,
                        `content_uri` TEXT NOT NULL,
                        `tree_uri` TEXT NOT NULL,
                        `folder_path` TEXT NOT NULL,
                        `data` TEXT NOT NULL,
                        `file_name` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `track_number` INTEGER NOT NULL,
                        `year` INTEGER NOT NULL,
                        `size` INTEGER NOT NULL,
                        `duration` INTEGER NOT NULL,
                        `date_added` INTEGER NOT NULL,
                        `date_modified` INTEGER NOT NULL,
                        `album_id` INTEGER NOT NULL,
                        `album_name` TEXT NOT NULL,
                        `artist_id` INTEGER NOT NULL,
                        `artist_name` TEXT NOT NULL,
                        `album_artist_name` TEXT,
                        `genre_id` INTEGER NOT NULL,
                        `genre_name` TEXT,
                        `folder_art_uri` TEXT,
                        `lyrics_file_uri` TEXT,
                        `mime_type` TEXT,
                        `bitrate` INTEGER NOT NULL,
                        `sample_rate` INTEGER NOT NULL,
                        `channels` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_indexed_songs_content_uri` ON `indexed_songs` (`content_uri`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_indexed_songs_tree_uri` ON `indexed_songs` (`tree_uri`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_indexed_songs_folder_path` ON `indexed_songs` (`folder_path`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_indexed_songs_data` ON `indexed_songs` (`data`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_indexed_songs_album_id` ON `indexed_songs` (`album_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_indexed_songs_artist_id` ON `indexed_songs` (`artist_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_indexed_songs_genre_id` ON `indexed_songs` (`genre_id`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_indexed_songs_year` ON `indexed_songs` (`year`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_indexed_songs_date_added` ON `indexed_songs` (`date_added`)")

                db.execSQL("ALTER TABLE SongEntity ADD COLUMN content_uri TEXT")
                db.execSQL("ALTER TABLE HistoryEntity ADD COLUMN content_uri TEXT")
                db.execSQL("ALTER TABLE PlayCountEntity ADD COLUMN content_uri TEXT")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `smart_playlists` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `match_mode` TEXT NOT NULL,
                        `rules_json` TEXT NOT NULL,
                        `sort_by` TEXT NOT NULL,
                        `track_limit` INTEGER NOT NULL,
                        `created_at` INTEGER NOT NULL,
                        `updated_at` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `saved_queues` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `song_ids_json` TEXT NOT NULL,
                        `current_index` INTEGER NOT NULL,
                        `position_ms` INTEGER NOT NULL,
                        `track_count` INTEGER NOT NULL,
                        `total_duration_ms` INTEGER NOT NULL,
                        `current_song_title` TEXT NOT NULL,
                        `created_at` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }
    }
}