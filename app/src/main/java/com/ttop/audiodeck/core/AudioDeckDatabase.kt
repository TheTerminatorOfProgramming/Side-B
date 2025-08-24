/*
 * Copyright (c) 2024 Christians Martínez Alvarado
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.ttop.audiodeck.core

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.ttop.audiodeck.data.local.room.HistoryDao
import com.ttop.audiodeck.data.local.room.HistoryEntity
import com.ttop.audiodeck.data.local.room.InclExclDao
import com.ttop.audiodeck.data.local.room.InclExclEntity
import com.ttop.audiodeck.data.local.room.LyricsDao
import com.ttop.audiodeck.data.local.room.LyricsEntity
import com.ttop.audiodeck.data.local.room.PlayCountDao
import com.ttop.audiodeck.data.local.room.PlayCountEntity
import com.ttop.audiodeck.data.local.room.PlaylistDao
import com.ttop.audiodeck.data.local.room.PlaylistEntity
import com.ttop.audiodeck.data.local.room.SongEntity

@Database(
    entities = [
        PlaylistEntity::class,
        SongEntity::class,
        HistoryEntity::class,
        PlayCountEntity::class,
        InclExclEntity::class,
        LyricsEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AudioDeckDatabase : RoomDatabase() {
    abstract fun playlistDao(): PlaylistDao
    abstract fun playCountDao(): PlayCountDao
    abstract fun historyDao(): HistoryDao
    abstract fun inclExclDao(): InclExclDao
    abstract fun lyricsDao(): LyricsDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE PlaylistEntity ADD COLUMN custom_cover_uri TEXT")
                db.execSQL("ALTER TABLE PlaylistEntity ADD COLUMN description TEXT")
            }
        }
    }
}