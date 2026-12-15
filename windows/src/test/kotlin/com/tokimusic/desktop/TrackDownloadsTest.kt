package com.tokimusic.desktop

import com.tokimusic.desktop.data.MusicSource
import com.tokimusic.desktop.data.Song
import com.tokimusic.desktop.player.TrackDownloads
import org.junit.jupiter.api.Test
import kotlinx.coroutines.runBlocking
import java.nio.file.Files
import kotlin.test.assertEquals
import kotlin.test.assertContentEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class TrackDownloadsTest {
    @Test fun offlineLookupIgnoresIncompleteFilesAndSeparatesProviders() {
        val folder = Files.createTempDirectory("toki-download-test").toFile()
        try {
            val song = Song(1L, "Song", emptyList())
            val key = "6b86b273ff34fce19d6b804eff5a3f57"
            val directory = folder.resolve("TokiMusic/NETEASE/$key").apply { mkdirs() }
            directory.resolve("unfinished.part").writeText("data")
            directory.resolve("empty.mp3").createNewFile()
            assertNull(TrackDownloads.localFile(folder, song))
            TrackDownloads.writeMetadata(directory.resolve("track.json"), song)
            assertEquals(emptyList(), TrackDownloads.list(folder))
            val valid = directory.resolve("Track - Song.mp3").apply { writeText("test audio fixture") }
            assertEquals(valid, TrackDownloads.localFile(folder, song))
            assertEquals(listOf(song), TrackDownloads.list(folder))
            assertNull(TrackDownloads.localFile(folder, song.copy(source = MusicSource.QQ, sourceId = "1")))
        } finally {
            folder.deleteRecursively()
        }
    }
    @Test fun finalizedDownloadReappearsWithoutNetworkAndRejectsTruncation() = runBlocking {
        val folder = Files.createTempDirectory("toki-download-media").toFile()
        try {
            val payload = checkNotNull(javaClass.getResourceAsStream("/sample.mp3")).use { it.readBytes() }
            val song = Song(42L, "Offline", emptyList())
            assertFailsWith<java.io.IOException> {
                TrackDownloads.persistAudio(folder, song, "mp3", (payload.size + 1).toLong(), payload.inputStream())
            }
            assertEquals(emptyList(), TrackDownloads.list(folder))
            TrackDownloads.persistAudio(folder, song, "mp3", payload.size.toLong(), payload.inputStream())
            assertEquals(listOf(song), TrackDownloads.list(folder))
            assertContentEquals(payload, checkNotNull(TrackDownloads.localFile(folder, song)).readBytes())
        } finally {
            folder.deleteRecursively()
        }
    }

}
