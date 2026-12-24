package com.tokimusic.app.data.playback

import com.tokimusic.app.data.api.QqSongUrlResult
import com.tokimusic.app.data.api.SongUrlResult
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class PlaybackSourceRouterTest {
    private fun track(source: MusicSource) = Song(42L, "Fixture", emptyList(), source = source, sourceId = "fixture")

    @Test fun disabledSourceAfterActualLocalMissNeverCallsNetwork() = runBlocking {
        var calls = 0
        val provider = PlaybackSourceAdapter { _, _ -> calls++; PlaybackAddress("fixture", PlaybackOrigin.Provider) }
        val local = LocalPlaybackSource({ false }, { null }, {})
        val router = PlaybackSourceRouter(local, mapOf(MusicSource.QQ to provider), { "disabled" }, {})
        assertTrue(router.resolve(track(MusicSource.QQ), true) is SourcePlaybackResult.Unavailable)
        assertEquals(0, calls)
    }

    @Test fun localCopyWinsEvenWhenOriginatingSourceIsOff() = runBlocking {
        val local = LocalPlaybackSource({ false }, { "content://fixture" }, {})
        val router = PlaybackSourceRouter(local, emptyMap(), { "disabled" }, {})
        val result = router.resolve(track(MusicSource.NETEASE), false) as SourcePlaybackResult.Ready
        assertEquals(PlaybackOrigin.Local, result.address.origin)
        assertEquals("content://fixture", result.address.uri)
    }

    @Test fun unavailableQqNeverCallsNeteaseAndNoAccountNeverCallsCustom() = runBlocking {
        var neCalls = 0
        var qqCalls = 0
        var customCalls = 0
        val qq = QqPlaybackSource({ false }, CustomPlaybackSource { customCalls++; null }, { qqCalls++; QqSongUrlResult.NotLoggedIn }, { _, _ -> })
        val ne = PlaybackSourceAdapter { _, _ -> neCalls++; null }
        val router = PlaybackSourceRouter(PlaybackSourceAdapter { _, _ -> null }, mapOf(MusicSource.QQ to qq, MusicSource.NETEASE to ne), { null }, {})
        assertTrue(router.resolve(track(MusicSource.QQ), false) is SourcePlaybackResult.Unavailable)
        assertEquals(0, neCalls)
        assertEquals(0, customCalls)
        assertEquals(0, qqCalls)
    }

    @Test fun lateProviderResponseDiscardedWhenSourceSwitchesOff() = runBlocking {
        var disabled = false
        val provider = PlaybackSourceAdapter { _, _ -> disabled = true; PlaybackAddress("fixture", PlaybackOrigin.Provider) }
        val router = PlaybackSourceRouter(PlaybackSourceAdapter { _, _ -> null }, mapOf(MusicSource.QQ to provider), { if (disabled) "off" else null }, {})
        assertTrue(router.resolve(track(MusicSource.QQ), false) is SourcePlaybackResult.Unavailable)
    }

    @Test fun providerCancellationPropagatesAndTrialIsNotPlayable() = runBlocking {
        val cancelled = PlaybackSourceAdapter { _, _ -> throw CancellationException("fixture") }
        val router = PlaybackSourceRouter(PlaybackSourceAdapter { _, _ -> null }, mapOf(MusicSource.QQ to cancelled), { null }, {})
        try { router.resolve(track(MusicSource.QQ), false); fail("Cancellation was swallowed") } catch (_: CancellationException) {}
        val ne = NeteasePlaybackSource(CustomPlaybackSource { null }, { SongUrlResult("fixture", freeTrialEndSec = 10) }, {})
        assertNull(ne.resolve(track(MusicSource.NETEASE), false))
    }

    @Test fun localFileMustExistInBothModes() = runBlocking {
        val local = LocalPlaybackSource({ false }, { error("LOCAL must not query a remote cache") }, {})
        val router = PlaybackSourceRouter(local, emptyMap(), { null }, {})
        assertNull(router.resolve(track(MusicSource.LOCAL), false).uriOrNull())
        assertNull(router.resolve(track(MusicSource.LOCAL), true).uriOrNull())
    }
}
