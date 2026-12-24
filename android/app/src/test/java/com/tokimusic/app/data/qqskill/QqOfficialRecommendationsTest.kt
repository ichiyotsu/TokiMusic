package com.tokimusic.app.data.qqskill

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Test

class QqOfficialRecommendationsTest {
    private class Keys : QqSkillKeyStore {
        var stored: String? = null
        override fun exists() = stored != null
        override fun load() = stored
        override fun save(key: String) { stored = key }
        override fun clear() { stored = null }
    }
    private class Api : QqDailyMixApi {
        var calls = 0
        var result: QqDailyResult = QqDailyResult.Ready(listOf(
            QqDailyTrack("Synthetic", "Synthetic track", "Synthetic artist", "https://i2.y.qq.com/a/song/Synthetic"),
        ))
        override suspend fun daily(key: String): QqDailyResult { calls++; return result }
        override fun cancel() = Unit
    }

    @Test fun dormantFeatureIgnoresStoredKeyAndExplicitRefresh() = runBlocking {
        val keys = Keys().apply { stored = "qmk-synthetic" }
        val api = Api()
        val c = QqOfficialRecommendations(keys, api, this, { true }, { 1_000L }, { 1L })
        assertFalse(c.featureEnabled)
        assertFalse(c.state.value.configured)
        c.refresh(force = true)
        c.sourceChanged()
        assertFalse(c.configure("qmk-other-synthetic"))
        assertEquals(0, api.calls)
        assertEquals("qmk-synthetic", keys.stored)
        assertTrue(c.state.value.tracks.isEmpty())
        assertFalse(c.state.value.loading)
    }

    @Test fun optInDailyCacheFailureFallbackAndClear() = runBlocking {
        val keys = Keys()
        val api = Api()
        var sourceOn = true
        var now = 1_000L
        var day = 1L
        val c = QqOfficialRecommendations(keys, api, this, { sourceOn }, { now }, { day }, featureEnabled = true)
        c.refresh()
        assertEquals(0, api.calls)
        assertFalse(c.configure("invalid"))
        assertTrue(c.configure("qmk-synthetic"))
        withTimeout(3_000) { c.state.first { it.tracks.isNotEmpty() } }
        val firstTracks = c.state.value.tracks
        assertEquals(1, api.calls)
        c.refresh()
        c.refresh(force = true)
        assertEquals(1, api.calls)
        day++
        now += 61_000
        api.result = QqDailyResult.Failed(QqDailyProblem.RateLimited)
        c.refresh()
        withTimeout(3_000) { c.state.first { it.problem == QqDailyProblem.RateLimited } }
        assertEquals(firstTracks, c.state.value.tracks)
        assertEquals(2, api.calls)
        now += 61_000
        c.refresh(force = true)
        assertEquals(2, api.calls)
        sourceOn = false
        c.sourceChanged()
        assertTrue(c.state.value.tracks.isEmpty())
        c.refresh(force = true)
        assertEquals(2, api.calls)
        c.clear()
        assertFalse(keys.exists())
        assertFalse(c.state.value.configured)
    }

    @Test fun disablingSourceCancelsPendingRequestAndNoCrossAccountData() = runBlocking {
        val keys = Keys()
        var allowed = true
        val entered = CompletableDeferred<Unit>()
        val cancelled = CompletableDeferred<Unit>()
        val api = object : QqDailyMixApi {
            override suspend fun daily(key: String): QqDailyResult {
                entered.complete(Unit)
                try { awaitCancellation() } finally { cancelled.complete(Unit) }
            }
            override fun cancel() = Unit
        }
        val c = QqOfficialRecommendations(keys, api, this, { allowed }, { 1000L }, { 1L }, featureEnabled = true)
        assertTrue(c.configure("qmk-synthetic"))
        withTimeout(3_000) { entered.await() }
        allowed = false
        c.sourceChanged()
        withTimeout(3_000) { cancelled.await() }
        assertTrue(c.state.value.sourceOff)
        assertFalse(c.state.value.loading)
        assertTrue(c.state.value.tracks.isEmpty())
    }
}
