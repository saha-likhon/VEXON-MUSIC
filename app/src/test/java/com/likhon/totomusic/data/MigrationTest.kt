package com.likhon.totomusic.data

import androidx.sqlite.db.SupportSQLiteDatabase
import com.likhon.totomusic.data.db.TotoDatabase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

/**
 * Migration SQL checks without an emulator: a recording fake
 * SupportSQLiteDatabase captures every execSQL the migrations run, so we
 * can prove v2 -> v3 adds bookmarks + favPosition and never drops data.
 */
class MigrationTest {

    private fun recordingDb(sql: MutableList<String>): SupportSQLiteDatabase =
        Proxy.newProxyInstance(
            javaClass.classLoader,
            arrayOf(SupportSQLiteDatabase::class.java)
        ) { _, method, args ->
            if (method.name == "execSQL" && args?.firstOrNull() is String) {
                sql += args[0] as String
            }
            when (method.returnType) {
                java.lang.Boolean.TYPE -> false
                Integer.TYPE -> 0
                java.lang.Long.TYPE -> 0L
                else -> null
            }
        } as SupportSQLiteDatabase

    @Test
    fun migration2to3AddsBookmarksAndFavPositionWithoutDropping() {
        val sql = mutableListOf<String>()
        TotoDatabase.MIGRATION_2_3.migrate(recordingDb(sql))
        val joined = sql.joinToString("\n")
        assertTrue(joined.contains("CREATE TABLE IF NOT EXISTS bookmarks"))
        assertTrue(joined.contains("index_bookmarks_songId"))
        assertTrue(
            joined.contains(
                "ALTER TABLE song_stats ADD COLUMN favPosition INTEGER NOT NULL DEFAULT -1"
            )
        )
        assertFalse("migration must not drop user data", joined.contains("DROP", true))
        assertFalse(joined.contains("DELETE", true))
        assertEquals(2, TotoDatabase.MIGRATION_2_3.startVersion)
        assertEquals(3, TotoDatabase.MIGRATION_2_3.endVersion)
    }

    @Test
    fun migration1to2NeverDrops() {
        val sql = mutableListOf<String>()
        TotoDatabase.MIGRATION_1_2.migrate(recordingDb(sql))
        val joined = sql.joinToString("\n")
        assertFalse(joined.contains("DROP", true))
        assertFalse(joined.contains("DELETE", true))
    }
}
