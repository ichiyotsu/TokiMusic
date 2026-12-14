package com.tokimusic.app.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackProgressPercentTest {
    @Test fun reportsWholePercentWhileSeeking() {
        assertEquals(0, playbackProgressPercent(0f, 1000L))
        assertEquals(38, playbackProgressPercent(375f, 1000L))
        assertEquals(100, playbackProgressPercent(1000f, 1000L))
    }

    @Test fun clampsInvalidAndOutOfRangeProgress() {
        assertEquals(0, playbackProgressPercent(-10f, 1000L))
        assertEquals(100, playbackProgressPercent(1200f, 1000L))
        assertEquals(0, playbackProgressPercent(300f, 0L))
        assertEquals(0, playbackProgressPercent(Float.NaN, 1000L))
    }
}
