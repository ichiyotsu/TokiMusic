package com.tokimusic.app.ui.home

import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Song
import com.tokimusic.app.ui.MixKind
import com.tokimusic.app.ui.MixPlaylist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MixPlaylistDataTest {
    private fun song(id: Long, art: String = "", source: MusicSource = MusicSource.NETEASE) =
        Song(id, "Song $id", emptyList(), picUrl = art, source = source)

    @Test fun frequentUsesOnlyThatGroupAndPreservesRealSourceIdentity() {
        val one = song(1, "first")
        val qq = song(1, "qq", MusicSource.QQ)
        val recent = song(2, "recent")
        val mixes = listOf(
            MixPlaylist(MixKind.Recent, listOf(recent)),
            MixPlaylist(MixKind.Frequent, listOf(one, one, qq)),
        )
        assertEquals(listOf(one, qq), mixPlaylistSongs(mixes, listOf(recent), MixPlaylistTab.Frequent))
    }

    @Test fun liveLikesDoNotFallBackToTheStaleMixPreview() {
        val mixes = listOf(MixPlaylist(MixKind.Liked, listOf(song(1, "removed"))))
        assertTrue(mixPlaylistSongs(mixes, emptyList(), MixPlaylistTab.Liked).isEmpty())
        val replacement = song(2, "new")
        assertEquals(listOf(replacement), mixPlaylistSongs(mixes, listOf(replacement), MixPlaylistTab.Liked))
    }

    @Test fun landingTileReportsRealSongCountAndARealCover() {
        val mixes = listOf(
            MixPlaylist(MixKind.Recent, listOf(song(3, "not-presented"))),
            MixPlaylist(MixKind.Frequent, listOf(song(1), song(2, "second"))),
        )
        val tile = mixPlaylistEntry(mixes, listOf(song(2, "second"), song(4, "liked")), "Mix")
        assertEquals("second", tile.coverUrl)
        assertEquals(3, tile.trackCount)
        assertEquals(0, mixPlaylistEntry(emptyList(), emptyList(), "Mix").trackCount)
    }
}
