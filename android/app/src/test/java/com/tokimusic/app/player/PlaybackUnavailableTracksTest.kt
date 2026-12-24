package com.tokimusic.app.player

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackUnavailableTracksTest {
    @Test fun explicitRetryDoesNotPermanentlyBlacklistTrack() {
        val tracker = PlaybackUnavailableTracks()
        tracker.mark(1L)
        tracker.mark(2L)
        assertTrue(1L in tracker)
        tracker.allowExplicitRetry(1L)
        assertFalse(1L in tracker)
        assertTrue(2L in tracker)
        tracker.mark(1L)
        assertTrue(1L in tracker)
        tracker.clear()
        assertFalse(1L in tracker)
        assertFalse(2L in tracker)
    }
}
