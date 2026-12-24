package com.likhon.totomusic.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
abstract class TotoDao {

    // --- Observation ----------------------------------------------------------

    @Query("SELECT * FROM playlists ORDER BY createdAt ASC, id ASC")
    abstract fun observePlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_songs WHERE playlistId = :playlistId ORDER BY position ASC")
    abstract fun observePlaylistSongs(playlistId: Long): Flow<List<PlaylistSongEntity>>

    @Query("SELECT * FROM playlist_songs ORDER BY playlistId ASC, position ASC")
    abstract fun observeAllPlaylistSongs(): Flow<List<PlaylistSongEntity>>

    @Query("SELECT * FROM song_stats")
    abstract fun observeStats(): Flow<List<SongStatsEntity>>

    // --- Playlists ------------------------------------------------------------

    @Insert
    protected abstract suspend fun insertPlaylistEntity(entity: PlaylistEntity): Long

    /** Creates a playlist and returns its new id. */
    open suspend fun insertPlaylist(name: String): Long =
        insertPlaylistEntity(PlaylistEntity(name = name))

    @Query("UPDATE playlists SET name = :name WHERE id = :id")
    abstract suspend fun renamePlaylist(id: Long, name: String)

    @Delete
    abstract suspend fun deletePlaylist(entity: PlaylistEntity)

    /** Deletes by id; member rows are removed by the FK cascade. */
    @Query("DELETE FROM playlists WHERE id = :id")
    abstract suspend fun deletePlaylist(id: Long)

    // --- Playlist songs ---------------------------------------------------------

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    protected abstract suspend fun insertPlaylistSong(entity: PlaylistSongEntity): Long

    @Query("SELECT COALESCE(MAX(position), -1) FROM playlist_songs WHERE playlistId = :playlistId")
    protected abstract suspend fun maxPosition(playlistId: Long): Int

    /** Appends [songId] at the end; no-op if it is already in the playlist. */
    @Transaction
    open suspend fun addSongToPlaylist(playlistId: Long, songId: Long) {
        val next = maxPosition(playlistId) + 1
        insertPlaylistSong(PlaylistSongEntity(playlistId, songId, next))
    }

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId AND songId = :songId")
    abstract suspend fun removeSongFromPlaylist(playlistId: Long, songId: Long)

    @Query("DELETE FROM playlist_songs WHERE playlistId = :playlistId")
    protected abstract suspend fun clearPlaylistSongs(playlistId: Long)

    /** Rewrites the playlist's order to exactly [songIds] (duplicates dropped). */
    @Transaction
    open suspend fun setPlaylistOrder(playlistId: Long, songIds: List<Long>) {
        clearPlaylistSongs(playlistId)
        songIds.distinct().forEachIndexed { index, songId ->
            insertPlaylistSong(PlaylistSongEntity(playlistId, songId, index))
        }
    }

    // --- Song stats -------------------------------------------------------------

    @Query("SELECT * FROM song_stats WHERE songId = :songId")
    protected abstract suspend fun statsFor(songId: Long): SongStatsEntity?

    @Upsert
    protected abstract suspend fun upsertStats(entity: SongStatsEntity)

    /** Sets the favourite flag, preserving play count / last-played. */
    @Transaction
    open suspend fun setFavorite(songId: Long, isFavorite: Boolean) {
        val current = statsFor(songId) ?: SongStatsEntity(songId = songId)
        upsertStats(current.copy(isFavorite = isFavorite))
    }

    /** Increments the play count and stamps [now], preserving the favourite flag. */
    @Transaction
    open suspend fun recordPlay(songId: Long, now: Long = System.currentTimeMillis()) {
        val current = statsFor(songId) ?: SongStatsEntity(songId = songId)
        upsertStats(
            current.copy(
                playCount = current.playCount + 1,
                lastPlayedAt = now
            )
        )
    }

    /** Clears play history (counts + last-played) but keeps favourites. */
    @Query("UPDATE song_stats SET playCount = 0, lastPlayedAt = 0")
    abstract suspend fun clearHistory()

    // --- Bookmarks + favourites order (v3) -----------------------------------

    @Query("SELECT * FROM bookmarks ORDER BY songId ASC, positionMs ASC")
    abstract fun observeBookmarks(): Flow<List<BookmarkEntity>>

    @Insert
    abstract suspend fun insertBookmark(entity: BookmarkEntity): Long

    @Query("DELETE FROM bookmarks WHERE id = :id")
    abstract suspend fun deleteBookmark(id: Long)

    /** Rewrites the custom favourites order to exactly [songIds]. */
    @Transaction
    open suspend fun setFavoritesOrder(songIds: List<Long>) {
        songIds.distinct().forEachIndexed { index, songId ->
            val current = statsFor(songId) ?: SongStatsEntity(songId = songId)
            upsertStats(current.copy(isFavorite = true, favPosition = index))
        }
    }

    // --- Analytics / moods / lyrics (v2) -------------------------------------
    @Query("SELECT * FROM playback_events ORDER BY startedAt DESC LIMIT 5000")
    abstract fun observeEvents(): Flow<List<PlaybackEventEntity>>

    @Insert
    abstract suspend fun insertEvent(entity: PlaybackEventEntity)

    @Query("DELETE FROM playback_events")
    abstract suspend fun clearEvents()

    @Query("SELECT * FROM mood_assignments")
    abstract fun observeMoods(): Flow<List<MoodAssignmentEntity>>

    @Upsert
    abstract suspend fun upsertMood(entity: MoodAssignmentEntity)

    @Query("DELETE FROM mood_assignments WHERE songId = :songId")
    abstract suspend fun deleteMood(songId: Long)

    @Query("SELECT * FROM lyrics_overrides")
    abstract fun observeLyricsOverrides(): Flow<List<LyricsOverrideEntity>>

    @Upsert
    abstract suspend fun upsertLyrics(entity: LyricsOverrideEntity)

    @Query("DELETE FROM lyrics_overrides WHERE songId = :songId")
    abstract suspend fun deleteLyrics(songId: Long)
}
