package com.tokimusic.app.ui.search

import com.tokimusic.app.data.model.MusicSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchBatchTest {
    @Test fun everyNeteaseScopeIsPrefetchedExactlyOnceAndPreferredFirst() {
        for (preferred in SearchFilter.entries) {
            val scopes = searchPrefetchScopes(MusicSource.NETEASE, preferred)
            assertEquals(preferred, scopes.first())
            assertEquals(SearchFilter.entries.toSet(), scopes.toSet())
            assertEquals(4, scopes.size)
        }
    }

    @Test fun removedLocalAndQqLyricsNeverRequestUnsupportedScopes() {
        assertEquals(setOf(SearchFilter.Artists, SearchFilter.Songs, SearchFilter.Playlists),
            searchPrefetchScopes(MusicSource.QQ, SearchFilter.Lyrics).toSet())
        assertTrue(searchPrefetchScopes(MusicSource.LOCAL, SearchFilter.Songs).isEmpty())
        assertTrue(searchPrefetchScopes(MusicSource.YOUTUBEMUSIC, SearchFilter.Songs).isEmpty())
    }

    @Test fun newerKeywordSourceAndClearedBatchRejectDelayedResponses() {
        val guard = SearchBatchGuard()
        val sameKeyword = SearchBatchKey("mock metadata", MusicSource.NETEASE)
        val first = guard.beginIfDifferent(sameKeyword)!!
        assertTrue(guard.accepts(first))
        assertNull(guard.beginIfDifferent(sameKeyword))
        assertTrue(guard.accepts(first))
        val second = guard.beginIfDifferent(SearchBatchKey("next", MusicSource.NETEASE))!!
        assertFalse(guard.accepts(first)); assertTrue(guard.accepts(second))
        val switched = guard.beginIfDifferent(SearchBatchKey("next", MusicSource.QQ))!!
        assertFalse(guard.accepts(second)); assertTrue(guard.accepts(switched))
        guard.clear()
        assertFalse(guard.accepts(switched))
        val again = guard.beginIfDifferent(sameKeyword)!!
        assertFalse(guard.accepts(first)); assertTrue(guard.accepts(again))
    }
}
