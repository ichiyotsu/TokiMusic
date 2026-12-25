package com.tokimusic.app.ui.search

import androidx.compose.ui.unit.dp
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
    @Test fun inputFloatsAboveEitherChromeOrImeWithoutDoubleCounting() {
        assertEquals(102.dp, searchBottomAnchor(false, 24.dp, 102.dp))
        assertEquals(280.dp, searchBottomAnchor(true, 280.dp, 102.dp))
        assertEquals(16.dp, searchBottomAnchor(false, 0.dp, 16.dp))
        assertEquals(0.dp, searchBottomAnchor(false, 0.dp, (-1).dp))
    }
}
