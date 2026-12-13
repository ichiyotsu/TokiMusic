package com.tokimusic.desktop

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * Scrobble decision (Android scrobbleReportSeconds) — full truth
 * tables. (Library stats-source resolution deleted with the NetEase
 * level/duration sync, 2026-12-11.)
 */
class LibraryStatsSourceTest {

    @Test
    fun scrobbleThresholdIsFourMinutesOrTrackLength() {
        // Played past the 240s threshold of a longer track: report.
        assertEquals(240, scrobbleReportSeconds(playedMs = 240_000, durationMs = 300_000, reported = false, ended = false))
        // Short track: its own duration is the threshold.
        assertEquals(200, scrobbleReportSeconds(playedMs = 200_000, durationMs = 120_000, reported = false, ended = false))
        // Unknown duration falls back to the 240s threshold.
        assertEquals(240, scrobbleReportSeconds(playedMs = 240_000, durationMs = 0, reported = false, ended = false))
        // Below threshold and still playing: nothing yet.
        assertNull(scrobbleReportSeconds(playedMs = 100_000, durationMs = 300_000, reported = false, ended = false))
    }

    @Test
    fun scrobbleEndedRuleAndAlreadyReported() {
        // Ended with >= 30s played: report the partial play.
        assertEquals(100, scrobbleReportSeconds(playedMs = 100_000, durationMs = 300_000, reported = false, ended = true))
        // Ended under 30s: never reported.
        assertNull(scrobbleReportSeconds(playedMs = 20_000, durationMs = 300_000, reported = false, ended = true))
        // Already reported this play: no duplicate.
        assertNull(scrobbleReportSeconds(playedMs = 240_000, durationMs = 300_000, reported = true, ended = false))
        assertNull(scrobbleReportSeconds(playedMs = 0, durationMs = 300_000, reported = false, ended = true))
    }
}
