package com.tokimusic.app.ui.explore

import com.tokimusic.app.data.model.Playlist
import com.tokimusic.app.data.model.MusicSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExploreContentTest {
    @Test fun moodFiltersRequireExplicitSourcePlaylistMetadata() {
        assertTrue(matchesPlaylistTheme(Playlist(1, "通勤精选"), ExploreMood.Commute.keywords))
        assertTrue(matchesPlaylistTheme(Playlist(2, "推荐", description = "Relax"), ExploreMood.Relax.keywords))
        assertFalse(matchesPlaylistTheme(Playlist(3, "推荐新歌"), ExploreMood.Energy.keywords))
        assertFalse(ExploreMood.entries.any { it.key == "cheerful" })
        assertTrue(matchesPlaylistTheme(Playlist(4, "Chill Mix"), ExploreMood.Relax.keywords))
        assertFalse(matchesPlaylistTheme(Playlist(5, "Feel Good"), ExploreMood.Relax.keywords))
    }
    @Test fun normalRecommendationsStayInSourceOrderAndNeverDuplicate() {
        val net = Playlist(1, "Net", source = MusicSource.NETEASE)
        val qq = Playlist(1, "QQ", source = MusicSource.QQ)
        val net2 = Playlist(2, "Second", source = MusicSource.NETEASE)
        val net3 = Playlist(3, "Third", source = MusicSource.NETEASE)
        val pool = listOf(net, qq, net2, net, net3)
        val grouped = recommendedPlaylistsForSource(pool, MusicSource.NETEASE, true)
        assertEquals(listOf(net, net2, net3), grouped)
        assertEquals(listOf(listOf(net, net2), listOf(net3)), grouped.chunked(2))
        assertEquals(listOf(qq), recommendedPlaylistsForSource(pool, MusicSource.QQ, true))
        assertTrue(recommendedPlaylistsForSource(pool, MusicSource.QQ, false).isEmpty())
        assertTrue(recommendedPlaylistsForSource(emptyList(), MusicSource.NETEASE, true).isEmpty())
    }
}
