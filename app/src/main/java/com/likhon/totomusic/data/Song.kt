package com.likhon.totomusic.data

/**
 * One local audio file, as read from MediaStore.
 *
 * [uri] is the playable content URI (content://media/external/audio/media/<id>).
 * [path] is the absolute file path (may be empty on newer Android versions,
 * where MediaStore no longer exposes it reliably).
 * [folder] is the parent directory path of [path].
 * [format] is a lowercase extension-style tag: "mp3", "flac", "m4a", ...
 * [bitrateKbps] is estimated from file size and duration; 0 when unknown.
 */
data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val durationMs: Long,
    val uri: String,
    val path: String,
    val folder: String,
    val dateAdded: Long,
    val track: Int,
    val format: String,
    val bitrateKbps: Int,
    val sizeBytes: Long,
    val genre: String = "",
    val year: Int = 0
) {
    /** Album art content URI for this song's album. */
    val artworkUri: String
        get() = "content://media/external/audio/albumart/$albumId"

    /** True for lossless formats (shown with an HD/lossless badge in the UI). */
    val isLossless: Boolean
        get() = format.lowercase() in LOSSLESS_FORMATS

    /** Last path segment of [folder], e.g. "Music" for "/storage/emulated/0/Music". */
    val folderName: String
        get() = folder.trimEnd('/').substringAfterLast('/').ifEmpty { folder }

    companion object {
        private val LOSSLESS_FORMATS = setOf("flac", "wav", "alac", "aiff", "aif")
    }
}

/** True for phone call-recording files, detected from their folder path / title. */
val Song.isCallRecording: Boolean
    get() {
        val p = (folder + "/" + title).lowercase()
        return listOf(
            "call recording", "call recordings", "call_record", "callrecord",
            "call record", "recorded calls", "phone record", "sound_recorder/call",
            "sound recorder/call", "recordings/call", "miui/sound_recorder"
        ).any { it in p }
    }
