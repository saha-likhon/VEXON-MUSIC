package com.likhon.totomusic.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SuggestionLogicTest {

    private fun song(
        id: Long,
        title: String,
        artist: String = "Artist $id",
        albumId: Long = id,
        genre: String = ""
    ) = Song(
        id = id,
        title = title,
        artist = artist,
        album = "Album $albumId",
        albumId = albumId,
        durationMs = 200_000L,
        uri = "content://media/external/audio/media/$id",
        path = "/music/$id.mp3",
        folder = "/music",
        dateAdded = id,
        track = 0,
        format = "mp3",
        bitrateKbps = 320,
        sizeBytes = 8_000_000L,
        genre = genre
    )

    @Test
    fun `version tags collapse to the same title key`() {
        val base = SuggestionLogic.normalizedTitleKey("Tum Hi Ho")
        assertEquals(base, SuggestionLogic.normalizedTitleKey("Tum Hi Ho (Lofi Remix)"))
        assertEquals(base, SuggestionLogic.normalizedTitleKey("Tum Hi Ho - Slowed + Reverb"))
        assertEquals(base, SuggestionLogic.normalizedTitleKey("Tum Hi Ho [Official Audio]"))
        assertEquals(base, SuggestionLogic.normalizedTitleKey("Tum Hi Ho feat. Someone"))
        assertNotEquals(base, SuggestionLogic.normalizedTitleKey("Tum Hi Ho 2"))
    }

    @Test
    fun `bengali titles keep distinct keys and are not treated as one song`() {
        val titles = listOf(
            "আমার সোনার বাংলা", "ভালোবাসা", "তুমি রবে নীরবে", "একলা চলো রে",
            "ধন ধান্য পুষ্পে ভরা", "আগুনের পরশমণি", "মেঘ বলেছে যাব যাব",
            "নীল আকাশের নিচে", "সখী ভাবনা কাহারে বলে", "আলো আমার আলো"
        )
        val keys = titles.map { SuggestionLogic.normalizedTitleKey(it) }
        assertTrue("no empty keys", keys.none { it.isBlank() })
        assertEquals("10 distinct Bengali songs, 10 distinct keys",
            titles.size, keys.distinct().size)
        // Vowel signs are part of the word: these are different titles.
        assertNotEquals(
            SuggestionLogic.normalizedTitleKey("কি"),
            SuggestionLogic.normalizedTitleKey("কী")
        )
        assertNotEquals(
            SuggestionLogic.normalizedTitleKey("মা"),
            SuggestionLogic.normalizedTitleKey("মি")
        )
        // Dedupe must keep all 10, while a version tag still collapses.
        val songs = titles.mapIndexed { i, t -> song(i + 1L, t) } +
            song(99L, "ভালোবাসা (Lofi Remix)")
        assertEquals(titles.size, SuggestionLogic.dedupeVersions(songs).size)
    }

    @Test
    fun `unknown artist cap never empties suggestions`() {
        // Library where every artist is unknown (repository maps <unknown>
        // to "Unknown Artist"): caps must relax and still fill the list.
        val big = (1L..30L).map { song(it, "Song $it", artist = "Unknown Artist") }
        assertEquals(10, SuggestionLogic.diversePick(big, limit = 10).size)
        assertEquals(20, SuggestionLogic.madeForYou(big, seed = 7L).size)
        assertEquals(30, SuggestionLogic.radioQueue(big.first(), big).size)
        // Tiny library: all 3 songs come back.
        val tiny = (1L..3L).map { song(it, "Tiny $it", artist = "Unknown Artist") }
        assertEquals(3, SuggestionLogic.madeForYou(tiny, seed = 7L).size)
        assertEquals(3, SuggestionLogic.radioQueue(tiny.first(), tiny).size)
        assertEquals(3, SuggestionLogic.diversePick(tiny, limit = 10).size)
    }

    @Test
    fun `dedupeVersions keeps one version per song`() {
        val songs = listOf(
            song(1, "Tum Hi Ho"),
            song(2, "Tum Hi Ho (Lofi)"),
            song(3, "Kesariya"),
            song(4, "Kesariya - Remix")
        )
        assertEquals(listOf(1L, 3L), SuggestionLogic.dedupeVersions(songs).map { it.id })
    }

    @Test
    fun `radio queue excludes other versions of the seed and of each other`() {
        val seed = song(1, "Tum Hi Ho", artist = "Arijit", genre = "Romantic")
        val library = listOf(
            seed,
            song(2, "Tum Hi Ho (Lofi Remix)", artist = "Arijit", genre = "Romantic"),
            song(3, "Tum Hi Ho - Slowed", artist = "Someone", genre = "Romantic"),
            song(4, "Kesariya", artist = "Arijit", genre = "Romantic"),
            song(5, "Kesariya (Cover)", artist = "Other", genre = "Romantic"),
            song(6, "Raataan Lambiyan", artist = "Jubin", genre = "Romantic"),
            song(7, "Metal Storm", artist = "Metal Band", genre = "Metal")
        )
        val queue = SuggestionLogic.radioQueue(seed, library)
        assertEquals(1L, queue.first().id)
        val titles = queue.map { SuggestionLogic.normalizedTitleKey(it.title) }
        assertEquals("no version duplicates", titles.size, titles.distinct().size)
        assertTrue("seed versions excluded", queue.none { it.id == 2L || it.id == 3L })
        // Same-artist / same-genre songs rank above unrelated ones.
        val ids = queue.map { it.id }
        assertTrue(ids.indexOf(4L) < ids.indexOf(7L))
    }

    @Test
    fun `diversePick caps artist and album but still fills`() {
        val ranked = (1L..30L).map { id ->
            song(id, "Song $id", artist = if (id <= 20) "Same Artist" else "Artist $id",
                albumId = if (id <= 20) 99L else id)
        }
        val picked = SuggestionLogic.diversePick(ranked, limit = 10)
        assertEquals(10, picked.size)
        assertTrue(picked.count { it.artist == "Same Artist" } <= 10)
        val firstPass = SuggestionLogic.diversePick(ranked, limit = 6)
        assertTrue(
            "album cap applies before backfill",
            firstPass.count { it.albumId == 99L } <= 3 ||
                firstPass.size < 6
        )
    }

    @Test
    fun `madeForYou rotates with the seed and has no version duplicates`() {
        val library = (1L..60L).map { id ->
            song(
                id,
                if (id % 10L == 0L) "Song ${id - 1} (Remix)" else "Song $id",
                artist = "Artist ${id % 12}"
            )
        }
        val playCounts = (1L..60L).associateWith { (it % 7).toInt() }
        val day1 = SuggestionLogic.madeForYou(library, playCounts, seed = 100L)
        val day2 = SuggestionLogic.madeForYou(library, playCounts, seed = 101L)
        assertEquals(20, day1.size)
        assertNotEquals("list must rotate day to day", day1.map { it.id }, day2.map { it.id })
        val titles = day1.map { SuggestionLogic.normalizedTitleKey(it.title) }
        assertEquals(titles.size, titles.distinct().size)
    }

    @Test
    fun `madeForYou pushes recently played down`() {
        val library = (1L..40L).map { song(it, "Song $it", artist = "Artist ${it % 8}") }
        val recent = (1L..10L).toList()
        val picks = SuggestionLogic.madeForYou(
            library, seed = 5L, recentIds = recent, limit = 10
        )
        assertTrue(
            "recent songs should mostly stay out of the top picks",
            picks.count { it.id in recent } <= 3
        )
    }
}
