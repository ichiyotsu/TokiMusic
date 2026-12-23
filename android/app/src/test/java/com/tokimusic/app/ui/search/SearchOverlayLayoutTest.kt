package com.tokimusic.app.ui.search

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchOverlayLayoutTest {
    @Test fun horizontalNavigationPreservesEveryOriginalSearchScope() {
        assertEquals(
            listOf(SearchFilter.Artists, SearchFilter.Songs, SearchFilter.Lyrics, SearchFilter.Playlists),
            searchScopeOptions,
        )
    }

    @Test fun miniPlayerYieldsToImeAndReturnsWhenOnlyNavigationInsetRemains() {
        assertFalse(searchImeVisible(0, 24))
        assertFalse(searchImeVisible(48, 48))
        assertTrue(searchImeVisible(360, 48))
        assertTrue(searchImeVisible(240, 0))
        assertFalse(searchImeVisible(0, 0))
    }
}
