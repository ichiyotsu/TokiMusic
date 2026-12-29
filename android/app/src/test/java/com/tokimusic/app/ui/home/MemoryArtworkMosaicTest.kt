package com.tokimusic.app.ui.home

import com.tokimusic.app.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Test

class MemoryArtworkMosaicTest {
    private fun song(id: Long, art: String) = Song(id, "Track $id", emptyList(), picUrl = art)

    @Test fun usesOnlyAvailableDistinctHistoryCoversInRankedOrder() {
        val tracks = listOf(song(1, ""), song(2, "a"), song(3, " a "), song(4, "b"),
            song(5, "c"), song(6, "d"), song(7, "e"))
        assertEquals(listOf("a", "b", "c", "d"), memoryArtworkUrls(tracks))
    }

    @Test fun sparseOrMissingArtNeverRepeatsOrInventsImages() {
        assertEquals(emptyList<String>(), memoryArtworkUrls(emptyList()))
        assertEquals(emptyList<String>(), memoryArtworkUrls(listOf(song(1, " "))))
        assertEquals(listOf("content://cover/1"), memoryArtworkUrls(listOf(
            song(1, "content://cover/1"), song(2, "content://cover/1"),
        )))
    }
}
