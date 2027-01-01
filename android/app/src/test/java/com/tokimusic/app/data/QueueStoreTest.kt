package com.tokimusic.app.data

import com.tokimusic.app.data.model.Artist
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Queue persistence tests (sixth round, batch 2, item 2): the last queue
 * is saved as JSON and restored on cold start without autoplay. A corrupt
 * entry must never crash the restore.
 */
class QueueStoreTest {
    private fun neSong() = Song(186016, "晴天", listOf(Artist(4721, "周杰伦")), albumName = "叶惠美", durationMs = 269_000)
    private fun qqSong() = Song(
        com.tokimusic.app.data.model.qqSongId("0039MnYb0qxYhV"), "晴天",
        listOf(Artist(4558, "周杰伦", mid = "0025NhlN2yWrP4")), source = MusicSource.QQ, sourceId = "0039MnYb0qxYhV", albumMid = "002KJbA2JH7GgY",
    )
    private fun localSong() = Song(
        com.tokimusic.app.data.model.localSongId("content://media/external/audio/media/42"), "本地歌",
        listOf(Artist(0, "未知歌手")), source = MusicSource.LOCAL, sourceId = "content://media/external/audio/media/42",
    )

    @Test
    fun unchangedPositionTicksDoNotWalkQueueOrAllocateIdLists() {
        val changes = QueuePersistenceChangeDetector()
        val items = List(1000) { Song(it.toLong(), "Synthetic $it", emptyList()) }
        var reads = 0
        val countedQueue = object : AbstractList<Song>() {
            override val size: Int get() = items.size
            override fun get(index: Int): Song {
                reads++
                return items[index]
            }
        }
        assertTrue(changes.shouldPersist(countedQueue, 0))
        assertEquals(1000, reads)
        repeat(1000) { assertFalse(changes.shouldPersist(countedQueue, 0)) }
        assertEquals(1000, reads)
        assertTrue(changes.shouldPersist(countedQueue, 1))
        assertEquals(1000, reads)
    }

    @Test
    fun queuePersistenceRetainsOriginalIdsAndIndexSemantics() {
        val changes = QueuePersistenceChangeDetector()
        val initial = listOf(neSong(), qqSong(), localSong())
        assertTrue(changes.shouldPersist(initial, 0))
        assertFalse(changes.shouldPersist(initial.map { it.copy(name = "New metadata") }, 0))
        assertTrue(changes.shouldPersist(initial, 1))
        assertTrue(changes.shouldPersist(initial.reversed(), 1))
        assertFalse(changes.shouldPersist(emptyList(), -1))
        assertTrue(changes.shouldPersist(initial, 0))
    }

    @Test
    fun providerAndSourceIdChangesPersistEvenWhenNumericIdCollides() {
        val changes = QueuePersistenceChangeDetector()
        val original = neSong()
        val qq = original.copy(source = MusicSource.QQ, sourceId = "synthetic-qq-a")
        assertTrue(changes.shouldPersist(listOf(original), 0))
        assertTrue(changes.shouldPersist(listOf(qq), 0))
        assertTrue(changes.shouldPersist(listOf(qq.copy(sourceId = "synthetic-qq-b")), 0))
        assertFalse(changes.shouldPersist(listOf(qq.copy(sourceId = "synthetic-qq-b", name = "metadata only")), 0))
    }

    @Test
    fun encodeDecodeRoundTripsAllSources() {
        val songs = listOf(neSong(), qqSong(), localSong())
        val restored = decodeQueue(encodeQueue(songs))
        assertEquals(3, restored.size)
        assertEquals(MusicSource.NETEASE, restored[0].source)
        assertEquals("晴天", restored[0].name)
        assertEquals("周杰伦", restored[0].artistText)
        assertEquals(4721L, restored[0].artists.single().id)
        assertEquals("叶惠美", restored[0].albumName)
        assertEquals(269_000L, restored[0].durationMs)
        assertEquals(MusicSource.QQ, restored[1].source)
        assertEquals("0039MnYb0qxYhV", restored[1].sourceId)
        assertEquals("0025NhlN2yWrP4", restored[1].artists.single().mid)
        assertEquals("002KJbA2JH7GgY", restored[1].albumMid)
        assertEquals(MusicSource.LOCAL, restored[2].source)
        assertEquals("content://media/external/audio/media/42", restored[2].sourceId)
    }

    @Test
    fun oldRecordsKeepNamesAndDoNotInventProviderIds() {
        val result = decodeQueue("""[{"id":1,"name":"旧歌","source":"QQ","artist":"歌手 A / 歌手 B"}]""").single()
        assertEquals(listOf("歌手 A", "歌手 B"), result.artists.map { it.name })
        assertTrue(result.artists.all { it.id == 0L && it.mid.isBlank() })
        assertEquals(0L, result.albumId)
        assertEquals("", result.albumMid)
    }

    @Test
    fun decodeEmptyOrCorruptReturnsEmpty() {
        assertTrue(decodeQueue("").isEmpty())
        assertTrue(decodeQueue("not json").isEmpty())
        assertTrue(decodeQueue("[{\"name\":\"\"}]").isEmpty())
        assertTrue(decodeQueue("[{\"id\":1}]").isEmpty())
    }

    @Test
    fun decodeUnknownSourceFallsBackToNetease() {
        val restored = decodeQueue("""[{"id":1,"name":"x","artist":"","album":"","pic":"","duration":0,"source":"NOPE","sourceId":""}]""")
        assertEquals(1, restored.size)
        assertEquals(MusicSource.NETEASE, restored[0].source)
    }
}
