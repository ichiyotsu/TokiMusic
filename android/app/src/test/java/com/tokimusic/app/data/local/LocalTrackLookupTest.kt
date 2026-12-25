package com.tokimusic.app.data.local

import com.tokimusic.app.data.model.Artist
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LocalTrackLookupTest {
    private fun track(source: String, id: String, title: String, artist: String, uri: String) =
        LocalTrack(source, id, title, artist, "", 0L, uri, "mp3")

    private fun song(source: MusicSource, id: Long, sourceId: String, title: String, artist: String? = null) =
        Song(id, title, artist?.let { listOf(Artist(1L, it)) }.orEmpty(), source = source, sourceId = sourceId)

    @Test
    fun exactIdentityTakesPrecedenceOverAnEarlierTitleMatchAndDuplicateUsesFirst() {
        val titleMatch = track("NETEASE", "88", "Song name", "Singer", "a")
        val exactMatch = track("NETEASE", "12", "Different", "Other", "b")
        val laterDuplicate = exactMatch.copy(uri = "c")
        val lookup = LocalTrackLookup(listOf(titleMatch, exactMatch, laterDuplicate))
        assertEquals(exactMatch, lookup.findFor(song(MusicSource.NETEASE, 12, "", "Songname", "Singer")))
        assertEquals(titleMatch, lookup.findFor(song(MusicSource.NETEASE, 99, "", "Songname", "Singer")))
    }

    @Test
    fun blankArtistAndMetadataFallbackKeepFirstMatchingRegistration() {
        val first = track("", "", "Same  Title", "Singer / Guest, Other", "first")
        val second = track("", "", "same title", "Different, Guest", "second")
        val lookup = LocalTrackLookup(listOf(first, second))
        assertEquals(first, lookup.findFor(song(MusicSource.NETEASE, 1, "", "SAMETITLE")))
        assertEquals(second, lookup.findFor(song(MusicSource.NETEASE, 1, "", "same\ttitle", " different ")))
        assertNull(lookup.findFor(song(MusicSource.NETEASE, 1, "", "same title", "Guest")))
    }

    @Test
    fun sourceIdNamespacedAndLocalOrBlankTitleDoesNotMatch() {
        val qq = track("QQ", "mid", "QQ title", "A", "qq")
        val yt = track("YOUTUBEMUSIC", "mid", "YT title", "B", "yt")
        val blank = track("QQ", "", "   ", "", "blank")
        val lookup = LocalTrackLookup(listOf(qq, yt, blank))
        assertEquals(qq, lookup.findFor(song(MusicSource.QQ, -1, "mid", "other")))
        assertEquals(yt, lookup.findFor(song(MusicSource.YOUTUBEMUSIC, -1, "mid", "other")))
        assertNull(lookup.findFor(song(MusicSource.LOCAL, 1, "qq", "QQ title", "A")))
        assertNull(lookup.findFor(song(MusicSource.QQ, 1, "", "   ")))
    }

    @Test
    fun indexedLookupMatchesLinearBaselineOverMixedFixture() {
        // Test the original linear algorithm independently, including duplicate,
        // fallback, missing and blank keys. Synthetic metadata only.
        val tracks = List(200) { i ->
            val source = listOf("NETEASE", "QQ", "YOUTUBEMUSIC", "")[i % 4]
            track(source, if (i % 9 == 0) "" else (i % 41).toString(),
                "Title ${i % 23}", "Artist ${i % 5} / Guest", "local-$i")
        }
        val lookup = LocalTrackLookup(tracks)
        for (i in 0 until 500) {
            val probe = song(MusicSource.entries[i % 4], (i % 50).toLong(),
                if (i % 9 == 0) "" else (i % 50).toString(),
                "Title${i % 29}", if (i % 3 == 0) null else "Artist ${i % 7}")
            assertEquals("probe $i", baseline(tracks, probe), lookup.findFor(probe))
        }
    }

    /** Report diagnostic timings only, never assert a performance threshold.
     * Exact application Kotlin matcher, metadata-only elapsed time (including
     * construction of the new index); excludes Android, JSON and file IO. */
    @Test
    fun syntheticBatchBenchmark() {
        val random = java.util.Random(241225)
        val tracks = List(1000) { i ->
            track("NETEASE", i.toString(), "Title $i", "Artist ${i % 19}", "local-$i")
        }
        val exact = List(200) {
            val i = random.nextInt(tracks.size)
            song(MusicSource.NETEASE, i.toLong(), "", "Title $i", "Artist ${i % 19}")
        }
        val mixed = exact.mapIndexed { j, previous ->
            when (j % 20) {
                0, 1 -> previous.copy(id = -j.toLong() - 1, name = "Missing $j")
                2, 3, 4, 5 -> previous.copy(id = -j.toLong() - 1)
                else -> previous
            }
        }
        for ((name, probes) in listOf("exact" to exact, "mixed" to mixed)) {
            val expected = probes.map { baseline(tracks, it) }
            assertEquals(expected, LocalTrackLookup(tracks).let { lookup -> probes.map(lookup::findFor) })
            fun measure(indexed: Boolean): Long {
                val start = System.nanoTime()
                val actual = if (indexed) {
                    LocalTrackLookup(tracks).let { lookup -> probes.map(lookup::findFor) }
                } else probes.map { baseline(tracks, it) }
                val elapsed = System.nanoTime() - start
                assertEquals(expected, actual)
                return elapsed
            }
            repeat(3) { measure(false); measure(true) }
            val before = ArrayList<Long>()
            val after = ArrayList<Long>()
            repeat(7) { round ->
                if (round % 2 == 0) {
                    before += measure(false); after += measure(true)
                } else {
                    after += measure(true); before += measure(false)
                }
            }
            val beforeNs = before.sorted()[3]
            val afterNs = after.sorted()[3]
            println("LOCAL_LOOKUP_BENCHMARK $name records=1000 probes=200 warmup=3 runs=7 " +
                "medianBeforeMs=${beforeNs / 1_000_000.0} medianAfterMs=${afterNs / 1_000_000.0} " +
                "elapsedReductionPercent=${100.0 * (1.0 - afterNs.toDouble() / beforeNs)}")
        }
    }

    private fun normalize(text: String) = text.lowercase().replace(Regex("\\s+"), "")
    private fun baseline(tracks: List<LocalTrack>, song: Song): LocalTrack? {
        when (song.source) {
            MusicSource.NETEASE -> tracks.firstOrNull {
                it.originSource == "NETEASE" && it.originId.isNotBlank() && it.originId == song.id.toString()
            }?.let { return it }
            MusicSource.QQ, MusicSource.YOUTUBEMUSIC -> if (song.sourceId.isNotBlank()) {
                tracks.firstOrNull {
                    it.originSource == song.source.name && it.originId == song.sourceId
                }?.let { return it }
            }
            MusicSource.LOCAL -> return null
        }
        val title = normalize(song.name)
        if (title.isBlank()) return null
        val artist = normalize(song.artists.firstOrNull()?.name.orEmpty())
        return tracks.firstOrNull {
            normalize(it.title) == title &&
                (artist.isBlank() || normalize(it.artist.substringBefore(" / ").substringBefore(",")) == artist)
        }
    }

}
