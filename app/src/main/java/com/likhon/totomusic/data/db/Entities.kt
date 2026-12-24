package com.likhon.totomusic.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/** A user-created playlist. Songs live in [PlaylistSongEntity]. */
@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

/**
 * Membership of one song in one playlist. [position] is the 0-based order
 * inside the playlist. Deleting the playlist cascades to its rows.
 */
@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "songId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("playlistId")]
)
data class PlaylistSongEntity(
    val playlistId: Long,
    val songId: Long,
    val position: Int
)

/** Per-song user stats: favourite flag, play count and last-played time. */
@Entity(tableName = "song_stats")
data class SongStatsEntity(
    @PrimaryKey val songId: Long,
    val isFavorite: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
    /** Custom favourites order (drag reorder); -1 = not placed yet. */
    val favPosition: Int = -1
)

/** A pinned moment inside one song (bookmark): tap to jump to [positionMs]. */
@Entity(tableName = "bookmarks", indices = [Index("songId")])
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val songId: Long,
    val positionMs: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

/** One real playback session for analytics (DNA/AI DJ/stats). */
@Entity(tableName = "playback_events", indices = [Index("songId"), Index("startedAt")])
data class PlaybackEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val songId: Long,
    val startedAt: Long,
    val endedAt: Long,
    val listenedMs: Long,
    val completionPercent: Int,
    val skipped: Boolean,
    val source: String = ""
)

/** User-assigned mood for a song (MoodSync manual assignment). */
@Entity(tableName = "mood_assignments")
data class MoodAssignmentEntity(
    @PrimaryKey val songId: Long,
    val mood: String
)

/** User-imported/edited lyrics, app storage only; audio files never modified. */
@Entity(tableName = "lyrics_overrides")
data class LyricsOverrideEntity(
    @PrimaryKey val songId: Long,
    val text: String,
    val updatedAt: Long = System.currentTimeMillis()
)
