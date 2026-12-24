package com.tokimusic.app.ui.explore

import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Playlist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExploreRecentHistoryTest {
    @Test fun recentPlaylistIsMovedToFrontWithSourceAwareIdentity() {
        val netease = Playlist(42, "A", source = MusicSource.NETEASE)
        val qq = Playlist(42, "B", source = MusicSource.QQ)
        val history = pushRecentPlaylist(listOf(netease), qq)
        assertEquals(listOf(qq, netease), history)
        assertEquals(listOf(netease.copy(name = "Updated"), qq),
            pushRecentPlaylist(history, netease.copy(name = "Updated")))
    }

    @Test fun historyLimitAndSourceSwitches() {
        val history = (1L..50L).fold(emptyList<Playlist>()) { current, id ->
            pushRecentPlaylist(current, Playlist(id, "Test $id"))
        }
        assertEquals(40, history.size)
        assertEquals(50L, history.first().id)
        assertFalse(recentSourceVisible(MusicSource.QQ, true, false))
        assertFalse(recentSourceVisible(MusicSource.NETEASE, false, true))
        assertFalse(recentSourceVisible(MusicSource.YOUTUBEMUSIC, true, true))
        assertTrue(recentSourceVisible(MusicSource.LOCAL, false, false))
    }
}
