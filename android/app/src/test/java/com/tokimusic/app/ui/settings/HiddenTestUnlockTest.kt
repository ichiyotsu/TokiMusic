package com.tokimusic.app.ui.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HiddenTestUnlockTest {
    @Test fun exactlyFiveQuickTapsUnlockOnce() {
        val unlock = HiddenTestUnlock()
        repeat(4) { assertFalse(unlock.tap(100L + it * 200L)) }
        assertTrue(unlock.tap(900))
        assertFalse(unlock.tap(1_000))
    }

    @Test fun pauseRestartsSequence() {
        val unlock = HiddenTestUnlock()
        assertFalse(unlock.tap(100))
        assertFalse(unlock.tap(200))
        repeat(4) { assertFalse(unlock.tap(1_000L + it * 100L)) }
        assertTrue(unlock.tap(1_400))
    }

    @Test fun totalDurationAlsoBoundsSequence() {
        val unlock = HiddenTestUnlock()
        repeat(5) { assertFalse(unlock.tap(it * 710L)) }
        repeat(3) { assertFalse(unlock.tap(3_000L + it * 100L)) }
        assertTrue(unlock.tap(3_300))
    }

    @Test fun timeReversalRestartsSequence() {
        val unlock = HiddenTestUnlock()
        repeat(4) { assertFalse(unlock.tap(1_000L + it * 50L)) }
        repeat(4) { assertFalse(unlock.tap(100L + it * 50L)) }
        assertTrue(unlock.tap(300))
    }
}
