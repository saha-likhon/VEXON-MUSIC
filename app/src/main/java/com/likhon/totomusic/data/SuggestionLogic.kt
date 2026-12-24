package com.likhon.totomusic.data

import kotlin.math.ln
import kotlin.random.Random

/**
 * Pure offline suggestion logic (no Android dependencies, unit-tested).
 *
 * Fixes two user complaints: Up Next after a search only contained other
 * versions of the same song, and suggestions were always the same list.
 * Everything is computed from the user's own library and listening history;
 * nothing leaves the phone.
 */
object SuggestionLogic {

    private val VERSION_WORDS = setOf(
        "remix", "lofi", "lo", "fi", "slowed", "reverb", "cover", "live",
        "acoustic", "instrumental", "karaoke", "sped", "up", "nightcore",
        "version", "edit", "remaster", "remastered", "extended", "radio",
        "official", "audio", "video", "lyrics", "lyric", "mv", "hd", "4k",
        "full", "song", "feat", "ft", "featuring", "with", "x"
    )

    /**
     * A key identifying the underlying song regardless of version tags, so
     * "Tum Hi Ho", "Tum Hi Ho (Lofi Remix)" and "Tum Hi Ho - Slowed + Reverb"
     * collapse to the same key. Bracketed parts and version words are dropped;
     * letters/digits of any script are kept, so non-English titles work too.
     */
    // Precompiled once: normalizedTitleKey runs per song over the whole
    // library, and compiling three regexes per call on the main thread
    // could stall startup on low-end phones.
    private val BRACKET_REGEX = Regex("""\([^)]*\)|\[[^\]]*]|\{[^}]*}""")
    private val FEAT_REGEX = Regex("""\b(feat|ft|featuring)\b.*$""")
    private val SPLIT_REGEX = Regex("""[^\p{L}\p{M}\p{N}\u200C\u200D]+""")

    fun normalizedTitleKey(title: String): String {
        var text = title.lowercase()
        // Drop bracketed segments: (…), […], {…}
        text = text.replace(BRACKET_REGEX, " ")
        // Drop "feat. …" tails.
        text = text.replace(FEAT_REGEX, " ")
        // Keep combining marks (\p{M}) and ZWJ/ZWNJ too: Bengali vowel signs
        // are marks, so splitting on them turned "কি"/"কী" and "মা"/"মি"
        // into the same key and fragmented every Bengali title.
        val words = text.split(SPLIT_REGEX)
            .filter { it.isNotEmpty() && it !in VERSION_WORDS }
        val key = words.joinToString(" ")
        // A title made only of version words keeps its raw form as the key.
        return key.ifEmpty { title.trim().lowercase() }
    }

    /** Keeps the first occurrence of each underlying song, drops other versions. */
    fun dedupeVersions(songs: List<Song>): List<Song> {
        val seen = HashSet<String>()
        return songs.filter { seen.add(normalizedTitleKey(it.title)) }
    }

    /**
     * Greedy diversity pick from an already-ranked candidate list: at most
     * [maxPerArtist] songs per artist and [maxPerAlbum] per album, and never
     * two versions of the same song. Caps relax in a second pass so the list
     * still fills when the library is small, but version duplicates are
     * never re-admitted.
     */
    fun diversePick(
        ranked: List<Song>,
        limit: Int,
        maxPerArtist: Int = 4,
        maxPerAlbum: Int = 3,
        excludeTitleKeys: Set<String> = emptySet()
    ): List<Song> {
        if (limit <= 0) return emptyList()
        val result = mutableListOf<Song>()
        val chosenIds = HashSet<Long>()
        val titleKeys = HashSet(excludeTitleKeys)
        val perArtist = HashMap<String, Int>()
        val perAlbum = HashMap<Long, Int>()

        fun tryAdd(song: Song, enforceCaps: Boolean): Boolean {
            if (result.size >= limit || song.id in chosenIds) return false
            val titleKey = normalizedTitleKey(song.title)
            if (titleKey in titleKeys) return false
            if (enforceCaps) {
                if ((perArtist[song.artist.lowercase()] ?: 0) >= maxPerArtist) return false
                if (song.albumId != 0L && (perAlbum[song.albumId] ?: 0) >= maxPerAlbum) {
                    return false
                }
            }
            result += song
            chosenIds += song.id
            titleKeys += titleKey
            perArtist[song.artist.lowercase()] =
                (perArtist[song.artist.lowercase()] ?: 0) + 1
            if (song.albumId != 0L) {
                perAlbum[song.albumId] = (perAlbum[song.albumId] ?: 0) + 1
            }
            return true
        }

        for (song in ranked) tryAdd(song, enforceCaps = true)
        if (result.size < limit) {
            for (song in ranked) tryAdd(song, enforceCaps = false)
        }
        return result
    }

    /**
     * "Radio" queue after tapping a song (e.g. from search): the seed song,
     * then similar songs from the whole library — same artist, genre and
     * album first, favourites and well-played songs boosted, recently played
     * songs pushed down, and other versions of the seed (or of each other)
     * excluded entirely.
     */
    fun radioQueue(
        seed: Song,
        library: List<Song>,
        playCounts: Map<Long, Int> = emptyMap(),
        favoriteIds: Set<Long> = emptySet(),
        recentIds: List<Long> = emptyList(),
        limit: Int = 50
    ): List<Song> {
        val seedTitleKey = normalizedTitleKey(seed.title)
        val recentIndex = recentIds.withIndex().associate { it.value to it.index }
        // Seed varies per day so the same song does not always produce the
        // identical radio queue, while staying stable within a day.
        val daySeed = System.currentTimeMillis() / 86_400_000L
        val random = Random(seed.id * 1_000_003L + library.size + daySeed * 97L)
        val ranked = library
            .filter { it.id != seed.id && normalizedTitleKey(it.title) != seedTitleKey }
            .map { song ->
                var score = random.nextDouble() * 9.0 // tie-break variety
                if (song.artist.equals(seed.artist, ignoreCase = true)) score += 30.0
                if (seed.genre.isNotBlank() &&
                    song.genre.equals(seed.genre, ignoreCase = true)
                ) score += 20.0
                if (song.albumId != 0L && song.albumId == seed.albumId) score += 14.0
                if (song.id in favoriteIds) score += 8.0
                score += ln(1.0 + (playCounts[song.id] ?: 0)) * 5.0
                val recentAt = recentIndex[song.id]
                if (recentAt != null) score -= (36 - recentAt).coerceAtLeast(6).toDouble()
                song to score
            }
            .sortedByDescending { it.second }
            .map { it.first }
        val picked = diversePick(
            ranked = ranked,
            limit = (limit - 1).coerceAtLeast(0),
            maxPerArtist = 5,
            maxPerAlbum = 3,
            excludeTitleKeys = setOf(seedTitleKey)
        )
        // Exploration: swap a few late slots for lower-ranked songs the
        // user rarely plays, so radio is not only the usual favourites.
        val pickedIds = picked.map { it.id }.toSet()
        val explorers = ranked.asReversed()
            .filter { it.id !in pickedIds && (playCounts[it.id] ?: 0) <= 1 }
            .take(3)
        val withExplorers = if (picked.size > 12 && explorers.isNotEmpty()) {
            val base = picked.dropLast(explorers.size)
            val merged = base.toMutableList()
            explorers.forEachIndexed { i, song ->
                val at = (merged.size * (i + 1) / (explorers.size + 1))
                    .coerceIn(0, merged.size)
                merged.add(at, song)
            }
            merged
        } else picked
        // Same artist rarely twice in a row.
        return listOf(seed) + FeatureLogic.interleaveArtists(withExplorers)
    }

    /**
     * "Made for you" mix that actually rotates: taste score (favourites,
     * play counts, artist affinity) plus a per-[seed] jitter, so passing a
     * new seed each day changes the order and the picks near the cut-off
     * instead of showing the identical list forever. Recently played songs
     * are pushed down; version duplicates never appear.
     */
    fun madeForYou(
        library: List<Song>,
        playCounts: Map<Long, Int> = emptyMap(),
        favoriteIds: Set<Long> = emptySet(),
        recentIds: List<Long> = emptyList(),
        seed: Long,
        limit: Int = 20
    ): List<Song> {
        if (library.isEmpty()) return emptyList()
        val artistPlays = HashMap<String, Int>()
        library.forEach { song ->
            val plays = playCounts[song.id] ?: 0
            if (plays > 0) {
                val key = song.artist.lowercase()
                artistPlays[key] = (artistPlays[key] ?: 0) + plays
            }
        }
        val maxArtistPlays = artistPlays.values.maxOrNull()?.toDouble() ?: 0.0
        val recentIndex = recentIds.withIndex().associate { it.value to it.index }
        val ranked = library.map { song ->
            val random = Random(seed * 1_000_003L + song.id)
            var score = random.nextDouble() * 18.0 // daily rotation jitter
            if (song.id in favoriteIds) score += 22.0
            score += ln(1.0 + (playCounts[song.id] ?: 0)) * 12.0
            if (maxArtistPlays > 0) {
                score += ((artistPlays[song.artist.lowercase()] ?: 0) / maxArtistPlays) * 16.0
            }
            val recentAt = recentIndex[song.id]
            if (recentAt != null) score -= (20 - recentAt).coerceAtLeast(4).toDouble()
            song to score
        }.sortedByDescending { it.second }.map { it.first }
        return diversePick(ranked, limit = limit, maxPerArtist = 4, maxPerAlbum = 3)
    }
}
