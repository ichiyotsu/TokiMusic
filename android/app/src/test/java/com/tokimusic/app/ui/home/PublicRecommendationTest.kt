package com.tokimusic.app.ui.home

import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Song
import com.tokimusic.app.ui.AuthState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PublicRecommendationTest {
    private val netease = Song(10L, "public song", emptyList(), source = MusicSource.NETEASE)
    private val qq = Song(20L, "other source", emptyList(), source = MusicSource.QQ)

    @Test fun signedOutOnlyUsesExistingNeteaseFeed() {
        assertEquals(listOf(netease), publicRecommendationSongs(true, false, AuthState.LoggedOut, listOf(netease, qq)))
        assertEquals(listOf(netease), publicRecommendationSongs(true, false, AuthState.Expired, listOf(netease)))
    }

    @Test fun signedInDisabledUnknownOrFailedFeedDoesNotShowPublicCard() {
        assertTrue(publicRecommendationSongs(true, true, AuthState.LoggedIn, listOf(netease)).isEmpty())
        assertTrue(publicRecommendationSongs(false, false, AuthState.LoggedOut, listOf(netease)).isEmpty())
        assertTrue(publicRecommendationSongs(true, false, AuthState.Unknown, listOf(netease)).isEmpty())
        assertTrue(publicRecommendationSongs(true, false, AuthState.Offline, listOf(netease)).isEmpty())
        assertTrue(publicRecommendationSongs(true, false, AuthState.LoggedOut, emptyList()).isEmpty())
    }
}
