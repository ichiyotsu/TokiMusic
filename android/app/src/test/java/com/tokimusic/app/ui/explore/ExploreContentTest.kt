package com.tokimusic.app.ui.explore

import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Playlist
import com.tokimusic.app.data.model.Song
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

    @Test fun historyCardsNeverGenerateSongsAndDeduplicateRealSourceIdentity() {
        val ne = Song(1, "original", emptyList(), source = MusicSource.NETEASE)
        val qq = Song(1, "QQ item", emptyList(), source = MusicSource.QQ)
        assertTrue(exploreHistoryTracks(emptyList(), emptyList()).isEmpty())
        assertEquals(listOf(ne, qq), exploreHistoryTracks(listOf(ne), listOf(1 to listOf(ne, qq))))
    }
}
