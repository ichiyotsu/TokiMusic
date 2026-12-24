package com.tokimusic.app.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WritableSongPlaylistsTest {
    private val own = Playlist(10L, "My playlist", creatorId = 7L)
    private val other = Playlist(11L, "Other", creatorId = 8L)
    private val subscribed = Playlist(12L, "Subscribed", creatorId = 7L, subscribed = true)
    private val qq = Playlist(QqPlaylistIds.dissPlaylistId(10L), "QQ playlist",
        creatorId = 7L, source = MusicSource.QQ, sourceId = "10")
    private val list = listOf(own, other, subscribed, qq, own, Playlist(-1L, "Daily", creatorId = 7L))

    @Test fun onlyOwnedWritableMatchingSourcePlaylistsAreListed() {
        assertEquals(listOf(own), writableSongPlaylists(MusicSource.NETEASE, list, 7L))
        assertTrue(writableSongPlaylists(MusicSource.NETEASE, list, 0L).isEmpty())
    }

    @Test fun qqAndLocalNeverUseNeteasePlaylistIds() {
        assertTrue(writableSongPlaylists(MusicSource.QQ, list, 7L).isEmpty())
        assertTrue(writableSongPlaylists(MusicSource.LOCAL, list, 7L).isEmpty())
    }
}
