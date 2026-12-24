package com.tokimusic.app.player

import com.tokimusic.app.data.model.MusicSource
import org.junit.Assert.*
import org.junit.Test

class ScrobbleTrackerTest {
    private fun sample(position: Long, id: Long = 101, index: Int = 0,
        source: MusicSource = MusicSource.NETEASE, generation: Long = 0,
        discontinuity: Long = 0, playing: Boolean = true, ended: Boolean = false,
    ) = ScrobbleSample(id, source, index, generation, discontinuity, position, 240_000, playing, ended)

    @Test fun eligibilityRequiresEveryCondition() {
        assertEquals(42L, eligibleScrobbleAccount(true, true, true, 42, true, true))
        assertNull(eligibleScrobbleAccount(false, true, true, 42, true, true))
        assertNull(eligibleScrobbleAccount(true, false, true, 42, true, true))
        assertNull(eligibleScrobbleAccount(true, true, false, 42, true, true))
        assertNull(eligibleScrobbleAccount(true, true, true, 42, false, true))
        assertNull(eligibleScrobbleAccount(true, true, true, 42, true, false))
        assertNull(eligibleScrobbleAccount(true, true, true, null, true, true))
    }

    @Test fun truePlaybackAtEndExactlyOnceAndDuplicateEntrySeparate() {
        val tracker = ScrobbleTracker()
        for (t in 0..31) assertTrue(tracker.update(42, sample(t * 1000L), t * 1000L).isEmpty())
        assertEquals(listOf(ScrobbleSubmission(42, 101, 32)),
            tracker.update(42, sample(32_000, playing = false, ended = true), 32_000))
        assertTrue(tracker.update(42, sample(32_000, playing = false, ended = true), 33_000).isEmpty())
        for (t in 0..31) assertTrue(tracker.update(42,
            sample(t * 1000L, index = 1), 34_000 + t * 1000L).isEmpty())
        assertEquals(listOf(ScrobbleSubmission(42, 101, 32)),
            tracker.update(42, sample(32_000, index = 1, playing = false, ended = true), 66_000))
    }

    @Test fun bufferingPausedAndSeekCannotAccumulate() {
        val tracker = ScrobbleTracker()
        for (t in 0..40) assertTrue(tracker.update(42,
            sample(0, playing = false), t * 1000L).isEmpty())
        for (t in 1..40) assertTrue(tracker.update(42,
            sample(t * 20_000L, discontinuity = t.toLong()), 40_000 + t * 1000L).isEmpty())
        assertTrue(tracker.update(42, sample(800_000, playing = false, ended = true), 81_000).isEmpty())
    }

    @Test fun optOutAndAccountSwitchDoNotBackfillOldPlayback() {
        val tracker = ScrobbleTracker()
        for (t in 0..45) tracker.update(42, sample(t * 1000L), t * 1000L)
        assertTrue(tracker.update(null, sample(46_000), 46_000).isEmpty())
        assertTrue(tracker.update(99, sample(46_000), 47_000).isEmpty())
        assertTrue(tracker.update(99, sample(0, id = 102), 48_000).isEmpty())
    }

    @Test fun crossSourceSameIdDoesNotMergeAndTemporaryMissingSampleDoesNotDuplicate() {
        val tracker = ScrobbleTracker()
        for (t in 0..45) tracker.update(42, sample(t * 1000L), t * 1000L)
        assertTrue(tracker.update(42, null, 46_000).isEmpty())
        assertEquals(listOf(ScrobbleSubmission(42, 101, 45)),
            tracker.update(42, sample(0, source = MusicSource.QQ), 47_000))
        for (t in 0..40) assertTrue(tracker.update(42,
            sample(t * 1000L, source = MusicSource.QQ), 48_000 + t * 1000L).isEmpty())
        assertTrue(tracker.update(42, sample(0, source = MusicSource.LOCAL), 89_000).isEmpty())
    }
}
