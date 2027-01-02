package com.tokimusic.app.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistTopBlurTest {
    @Test fun clearAtTopAndRevealOnRealScroll() {
        assertFalse(playlistTopBlurScrolled(0, 0))
        assertFalse(playlistTopBlurScrolled(0, -1))
        assertTrue(playlistTopBlurScrolled(0, 1))
        assertTrue(playlistTopBlurScrolled(1, 0))
        assertFalse(playlistTopBlurScrolled(0, 0))
    }
}
