package com.likhon.totomusic.data

import android.content.ContentUris
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.RandomAccessFile
import java.nio.charset.Charset

/**
 * Reads the device's local music library from MediaStore. No network access.
 *
 * Requires READ_MEDIA_AUDIO (API 33+) / READ_EXTERNAL_STORAGE (older) to have
 * been granted by the UI layer; without it [scan] simply returns an empty list.
 */
class MusicRepository(context: Context) {

    private val appContext: Context = context.applicationContext

    /**
     * Scans all music on external storage, sorted by title (case-insensitive).
     * Runs on IO. Any failure (missing permission, missing column, OEM quirk)
     * yields an empty list instead of crashing.
     */
    suspend fun scan(): List<Song> = withContext(Dispatchers.IO) {
        val collection: Uri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        val baseProjection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.MIME_TYPE,
            MediaStore.Audio.Media.YEAR
        )
        // GENRE column exists in MediaStore.Audio.Media only on API 30+.
        // Asking for it on Android 10 (API 29) or lower throws
        // "Invalid column genre" and the whole scan came back empty.
        val projection = if (android.os.Build.VERSION.SDK_INT >= 30) {
            baseProjection + MediaStore.Audio.Media.GENRE
        } else baseProjection
        // IS_MUSIC is 0 for some perfectly playable files (voice notes aside,
        // downloaded songs are often flagged wrongly), so also accept anything
        // with a real duration. The UI filters by min duration / folder.
        val selection =
            "(${MediaStore.Audio.Media.IS_MUSIC} != 0 OR ${MediaStore.Audio.Media.DURATION} > 0)"

        val songs = mutableListOf<Song>()
        try {
            appContext.contentResolver.query(
                collection, projection, selection, null, null
            )?.use { cursor ->
                val cols = Columns(cursor)
                while (cursor.moveToNext()) {
                    songs += cols.readSong(cursor) ?: continue
                }
            }
        } catch (e: SecurityException) {
            return@withContext emptyList()
        } catch (e: Exception) {
            // Missing column on some OEM build, provider died, etc.
            return@withContext emptyList()
        }
        songs.sortBy { it.title.lowercase() }
        songs
    }

    /** Column indices resolved once; -1 when a column is absent. */
    private class Columns(cursor: Cursor) {
        private val id = cursor.getColumnIndex(MediaStore.Audio.Media._ID)
        private val title = cursor.getColumnIndex(MediaStore.Audio.Media.TITLE)
        private val artist = cursor.getColumnIndex(MediaStore.Audio.Media.ARTIST)
        private val album = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM)
        private val albumId = cursor.getColumnIndex(MediaStore.Audio.Media.ALBUM_ID)
        private val duration = cursor.getColumnIndex(MediaStore.Audio.Media.DURATION)
        private val data = cursor.getColumnIndex(MediaStore.Audio.Media.DATA)
        private val dateAdded = cursor.getColumnIndex(MediaStore.Audio.Media.DATE_ADDED)
        private val track = cursor.getColumnIndex(MediaStore.Audio.Media.TRACK)
        private val size = cursor.getColumnIndex(MediaStore.Audio.Media.SIZE)
        private val mime = cursor.getColumnIndex(MediaStore.Audio.Media.MIME_TYPE)
        private val genre = if (android.os.Build.VERSION.SDK_INT >= 30)
            cursor.getColumnIndex(MediaStore.Audio.Media.GENRE) else -1
        private val year = cursor.getColumnIndex(MediaStore.Audio.Media.YEAR)

        fun readSong(cursor: Cursor): Song? {
            if (id < 0) return null
            val songId = cursor.longOr(id, -1L)
            if (songId < 0L) return null

            val path = cursor.stringOr(data, "")
            val durationMs = cursor.longOr(duration, 0L).coerceAtLeast(0L)
            val sizeBytes = cursor.longOr(size, 0L).coerceAtLeast(0L)
            val mimeType = cursor.stringOr(mime, "")

            val rawTitle = cursor.stringOr(title, "").trim()
            val titleText = rawTitle.ifEmpty {
                path.substringAfterLast('/').substringBeforeLast('.').ifEmpty { "Unknown" }
            }
            val artistText = cursor.stringOr(artist, "").trim()
                .takeIf { it.isNotEmpty() && it != "<unknown>" } ?: "Unknown Artist"
            val albumText = cursor.stringOr(album, "").trim()
                .takeIf { it.isNotEmpty() && it != "<unknown>" } ?: "Unknown Album"

            return Song(
                id = songId,
                title = titleText,
                artist = artistText,
                album = albumText,
                albumId = cursor.longOr(albumId, 0L),
                durationMs = durationMs,
                uri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, songId
                ).toString(),
                path = path,
                folder = path.substringBeforeLast('/', ""),
                dateAdded = cursor.longOr(dateAdded, 0L),
                track = cursor.intOr(track, 0),
                format = formatOf(path, mimeType),
                bitrateKbps = if (durationMs > 0L && sizeBytes > 0L) {
                    (sizeBytes * 8L / durationMs).toInt() // bits per ms == kbps
                } else 0,
                sizeBytes = sizeBytes,
                genre = cursor.stringOr(genre, "").trim().takeIf { it != "<unknown>" } ?: "",
                year = cursor.intOr(year, 0).coerceAtLeast(0)
            )
        }

        private fun Cursor.stringOr(index: Int, fallback: String): String =
            if (index < 0 || isNull(index)) fallback else getString(index) ?: fallback

        private fun Cursor.longOr(index: Int, fallback: Long): Long =
            if (index < 0 || isNull(index)) fallback else getLong(index)

        private fun Cursor.intOr(index: Int, fallback: Int): Int =
            if (index < 0 || isNull(index)) fallback else getInt(index)
    }

    /**
     * Embedded lyrics for [song], or null when there are none.
     *
     * Parses the ID3v2 USLT (unsynchronised lyrics) frame directly from the
     * file when its path is readable (MP3 and other ID3-tagged files).
     * Never throws.
     */
    suspend fun lyrics(song: Song): String? = withContext(Dispatchers.IO) {
        try {
            if (song.path.isEmpty()) return@withContext null
            // Local .lrc beside the audio file (same basename) wins.
            val lrc = File(song.path.substringBeforeLast('.') + ".lrc")
            if (lrc.isFile && lrc.canRead()) {
                val text = lrc.readText(Charsets.UTF_8).trim()
                if (text.isNotEmpty()) return@withContext text
            }
            val file = File(song.path)
            if (!file.isFile || !file.canRead()) return@withContext null
            readUsltLyrics(file)?.trim()?.takeIf { it.isNotEmpty() }
        } catch (e: Exception) {
            null
        }
    }

    // --- Minimal ID3v2 USLT parser -------------------------------------------

    private fun readUsltLyrics(file: File): String? {
        RandomAccessFile(file, "r").use { raf ->
            val header = ByteArray(10)
            if (raf.length() < 10 || raf.read(header) < 10) return null
            if (header[0] != 'I'.code.toByte() ||
                header[1] != 'D'.code.toByte() ||
                header[2] != '3'.code.toByte()
            ) return null

            val majorVersion = header[3].toInt() and 0xFF // 2, 3 or 4
            if (majorVersion !in 2..4) return null
            val tagSize = synchsafe(header, 6)
            if (tagSize <= 0) return null
            val tagEnd = minOf(10L + tagSize, raf.length())

            // v2.2 uses 3-char frame ids and 3-byte sizes; v2.3/v2.4 use 4+4+2.
            val frameHeaderSize = if (majorVersion == 2) 6 else 10
            val lyricsFrameId = if (majorVersion == 2) "ULT" else "USLT"

            var pos = 10L
            while (pos + frameHeaderSize <= tagEnd) {
                raf.seek(pos)
                val frameHeader = ByteArray(frameHeaderSize)
                if (raf.read(frameHeader) < frameHeaderSize) return null
                // Padding / end of frames.
                if (frameHeader[0] == 0.toByte()) return null

                val frameId: String
                val frameSize: Long
                if (majorVersion == 2) {
                    frameId = String(frameHeader, 0, 3, Charsets.US_ASCII)
                    frameSize = ((frameHeader[3].toInt() and 0xFF) shl 16 or
                        ((frameHeader[4].toInt() and 0xFF) shl 8) or
                        (frameHeader[5].toInt() and 0xFF)).toLong()
                } else {
                    frameId = String(frameHeader, 0, 4, Charsets.US_ASCII)
                    frameSize = if (majorVersion == 4) {
                        synchsafe(frameHeader, 4).toLong()
                    } else {
                        ((frameHeader[4].toInt() and 0xFF) shl 24 or
                            ((frameHeader[5].toInt() and 0xFF) shl 16) or
                            ((frameHeader[6].toInt() and 0xFF) shl 8) or
                            (frameHeader[7].toInt() and 0xFF)).toLong()
                    }
                }
                if (frameSize < 0 || pos + frameHeaderSize + frameSize > tagEnd + frameHeaderSize) {
                    return null
                }

                if (frameId == lyricsFrameId) {
                    val payloadSize = frameSize.coerceAtMost(MAX_LYRICS_BYTES.toLong()).toInt()
                    val payload = ByteArray(payloadSize)
                    raf.seek(pos + frameHeaderSize)
                    var read = 0
                    while (read < payloadSize) {
                        val n = raf.read(payload, read, payloadSize - read)
                        if (n < 0) break
                        read += n
                    }
                    return decodeUslt(payload.copyOf(read))
                }
                pos += frameHeaderSize + frameSize
            }
            return null
        }
    }

    /** USLT payload: encoding byte, 3-byte language, descriptor, then text. */
    private fun decodeUslt(payload: ByteArray): String? {
        if (payload.size < 5) return null
        val encoding = payload[0].toInt() and 0xFF
        val charset: Charset = when (encoding) {
            0 -> Charsets.ISO_8859_1
            1 -> Charsets.UTF_16      // with BOM
            2 -> Charsets.UTF_16BE
            3 -> Charsets.UTF_8
            else -> Charsets.UTF_8
        }
        val wide = encoding == 1 || encoding == 2
        // Skip encoding(1) + language(3), then the null-terminated descriptor.
        var start = 4
        if (wide) {
            // Descriptor ends at a 00 00 pair aligned to 2-byte units.
            while (start + 1 < payload.size &&
                !(payload[start] == 0.toByte() && payload[start + 1] == 0.toByte())
            ) start += 2
            start += 2
        } else {
            while (start < payload.size && payload[start] != 0.toByte()) start++
            start += 1
        }
        if (start >= payload.size) return null
        return String(payload, start, payload.size - start, charset)
            .replace("\u0000", "")
    }

    private fun synchsafe(bytes: ByteArray, offset: Int): Int =
        ((bytes[offset].toInt() and 0x7F) shl 21) or
            ((bytes[offset + 1].toInt() and 0x7F) shl 14) or
            ((bytes[offset + 2].toInt() and 0x7F) shl 7) or
            (bytes[offset + 3].toInt() and 0x7F)

    companion object {
        private const val MAX_LYRICS_BYTES = 512 * 1024

        /** Extension from the path, falling back to the MIME subtype. */
        internal fun formatOf(path: String, mimeType: String): String {
            val ext = path.substringAfterLast('.', "").lowercase()
            if (ext.isNotEmpty() && ext.length <= 5 && ext.all { it.isLetterOrDigit() }) {
                return when (ext) {
                    "mpeg" -> "mp3"
                    "mp4", "m4a", "aac" -> if (ext == "aac") "aac" else "m4a"
                    "wave" -> "wav"
                    "aif" -> "aiff"
                    else -> ext
                }
            }
            val subtype = mimeType.substringAfter('/', "").lowercase()
                .substringBefore(';').trim()
            return when (subtype) {
                "mpeg", "mp3" -> "mp3"
                "x-flac", "flac" -> "flac"
                "mp4", "x-m4a", "m4a" -> "m4a"
                "aac", "aacp" -> "aac"
                "ogg", "opus", "vorbis" -> subtype
                "wav", "x-wav", "wave" -> "wav"
                "aiff", "x-aiff" -> "aiff"
                "alac", "x-alac" -> "alac"
                "amr", "3gpp", "midi", "x-midi" -> subtype.removePrefix("x-")
                "" -> "audio"
                else -> subtype.removePrefix("x-")
            }
        }
    }
}
