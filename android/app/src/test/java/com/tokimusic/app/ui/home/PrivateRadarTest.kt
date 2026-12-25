package com.tokimusic.app.ui.home

import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Playlist
import com.tokimusic.app.data.model.Song
import org.junit.Assert.*
import org.junit.Test

class PrivateRadarTest {
    private val first = Song(11L, "First synthetic song", emptyList())
    private val second = Song(12L, "Second synthetic song", emptyList())
    private val metadata = Playlist(PRIVATE_RADAR_METADATA_ID, "私人雷达", trackCount = 2)

    @Test
    fun radarMetadataMustBeTheRequestedDynamicPlaylistAndRealNeteaseSongRecords() {
        assertEquals(3136952023L, PRIVATE_RADAR_METADATA_ID)
        val foreign = first.copy(source = MusicSource.QQ)
        val invalidId = first.copy(id = 0L)
        val invalidName = second.copy(id = 99L, name = "")
        assertEquals(listOf(first, second), privateRadarMetadataTracks(
            metadata to listOf(first, foreign, invalidId, first, invalidName, second),
        ))
        assertNull(privateRadarMetadataTracks(metadata.copy(id = 123L) to listOf(first)))
        assertNull(privateRadarMetadataTracks(metadata.copy(name = "最近一周") to listOf(first)))
        assertNull(privateRadarMetadataTracks(metadata.copy(source = MusicSource.QQ) to listOf(first)))
        assertEquals(listOf(first), privateRadarMetadataTracks(metadata.copy(name = "私人雷達") to listOf(first)))
        assertEquals(listOf(first), privateRadarMetadataTracks(
            metadata.copy(name = " 私人雷达 | 根据听歌记录为你打造 ") to listOf(first),
        ))
    }

    @Test
    fun genuineEmptyAndUnavailableMetadataAreNotFilledWithOtherTracks() {
        assertEquals(emptyList<Song>(), privateRadarMetadataTracks(
            metadata.copy(trackCount = 0) to emptyList(),
        ))
        assertNull(privateRadarMetadataTracks(metadata to emptyList()))
        assertNull(privateRadarMetadataTracks(metadata to listOf(first.copy(id = 0L))))
        assertNull(privateRadarMetadataTracks(null))
    }

    @Test
    fun transientFailureRetainsOnlySameAccountVerifiedSongsAndLabelsThemStale() {
        assertEquals(PrivateRadarResult(listOf(first), true),
            resolvePrivateRadarResult(10L, 10L, listOf(first), null))
        assertEquals(PrivateRadarResult(emptyList(), false),
            resolvePrivateRadarResult(20L, 10L, listOf(first), null))
        assertEquals(PrivateRadarResult(emptyList(), false),
            resolvePrivateRadarResult(10L, 10L, listOf(first), metadata.copy(trackCount = 0) to emptyList()))
        assertEquals(PrivateRadarResult(listOf(second), false),
            resolvePrivateRadarResult(20L, 10L, listOf(first), metadata to listOf(second)))
    }

    @Test
    fun loggedInCardExistsEvenWithoutDataAndDisabledOrWrongAccountDetailNeverReusesTracks() {
        assertTrue(privateRadarVisible(true, false, 10L))
        assertFalse(privateRadarVisible(false, false, 10L))
        assertFalse(privateRadarVisible(true, true, 10L))
        assertFalse(privateRadarVisible(true, false, null))
        assertFalse(privateRadarVisible(true, false, 0L))
        val slot = HomeBlockOrder.visible(
            HomeBlockOrder.DEFAULT, true, privateRadarVisible(true, false, 10L), false, false,
        )
        assertEquals(listOf(HomeBlockOrder.DAILY, HomeBlockOrder.RADAR), slot)
        assertEquals(listOf(first), visiblePrivateRadarTracks(true, false, 10L, 10L, listOf(first)))
        assertTrue(visiblePrivateRadarTracks(true, false, 20L, 10L, listOf(first)).isEmpty())
        assertTrue(visiblePrivateRadarTracks(true, false, null, 10L, listOf(first)).isEmpty())
        assertTrue(visiblePrivateRadarTracks(false, false, 10L, 10L, listOf(first)).isEmpty())
        assertTrue(visiblePrivateRadarTracks(true, true, 10L, 10L, listOf(first)).isEmpty())
    }
}
