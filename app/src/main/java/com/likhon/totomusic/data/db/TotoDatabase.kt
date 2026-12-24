package com.likhon.totomusic.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        PlaylistEntity::class, PlaylistSongEntity::class, SongStatsEntity::class,
        PlaybackEventEntity::class, MoodAssignmentEntity::class, LyricsOverrideEntity::class,
        BookmarkEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class TotoDatabase : RoomDatabase() {

    abstract val dao: TotoDao

    companion object {
        @Volatile
        private var instance: TotoDatabase? = null

        /** v1 -> v2: analytics events, mood assignments, lyrics overrides. User data preserved. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS playback_events (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, songId INTEGER NOT NULL, " +
                        "startedAt INTEGER NOT NULL, endedAt INTEGER NOT NULL, listenedMs INTEGER NOT NULL, " +
                        "completionPercent INTEGER NOT NULL, skipped INTEGER NOT NULL, source TEXT NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_playback_events_songId ON playback_events(songId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_playback_events_startedAt ON playback_events(startedAt)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS mood_assignments (" +
                        "songId INTEGER NOT NULL PRIMARY KEY, mood TEXT NOT NULL)"
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS lyrics_overrides (" +
                        "songId INTEGER NOT NULL PRIMARY KEY, text TEXT NOT NULL, updatedAt INTEGER NOT NULL)"
                )
            }
        }

        /** v2 -> v3: bookmarks table + custom favourites order column. */
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS bookmarks (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, songId INTEGER NOT NULL, " +
                        "positionMs INTEGER NOT NULL, note TEXT NOT NULL, createdAt INTEGER NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_bookmarks_songId ON bookmarks(songId)")
                db.execSQL(
                    "ALTER TABLE song_stats ADD COLUMN favPosition INTEGER NOT NULL DEFAULT -1"
                )
            }
        }

        fun get(context: Context): TotoDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    TotoDatabase::class.java,
                    "toto_music.db"
                ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build().also { instance = it }
            }
    }
}
