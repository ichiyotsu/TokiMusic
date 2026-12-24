package com.tokimusic.app.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeHeroModeTest {
    @Test fun loginPromptOnlyForUnusedOnlineSource() {
        assertTrue(shouldShowHomeSourceLogin(true, false, true, false, false))
        assertFalse(shouldShowHomeSourceLogin(true, false, true, true, false))
        assertFalse(shouldShowHomeSourceLogin(true, false, true, false, true))
        assertFalse(shouldShowHomeSourceLogin(true, false, true, false, null))
        assertFalse(shouldShowHomeSourceLogin(false, false, true, false, false))
        assertFalse(shouldShowHomeSourceLogin(true, true, true, false, false))
        assertFalse(shouldShowHomeSourceLogin(true, false, false, false, false))
    }

    @Test fun recommendationRowKeepsOriginalCardWidthAndPadCap() {
        assertEquals(168f, homeRecommendationRowCardWidthDp(400f, false), 0.001f)
        assertEquals(164f, homeRecommendationRowCardWidthDp(392f, false), 0.001f)
        assertEquals(176f, homeRecommendationRowCardWidthDp(800f, true), 0.001f)
        assertEquals(200f, homeRecommendationRowCardWidthDp(1200f, true), 0.001f)
        assertTrue(homeRecommendationRowCardWidthDp(40f, false) > 0f)
    }

    @Test fun populatedOnlineHomeDoesNotRenderAPlaybackOrStartCard() {
        assertEquals(HomeHeroMode.None, homeHeroMode(false, true, false, true))
        assertEquals(HomeHeroMode.None, homeHeroMode(false, false, false, true))
    }

    @Test fun emptyOnlineHomeAlsoDoesNotRenderTheRemovedStartCard() {
        assertEquals(HomeHeroMode.None, homeHeroMode(false, false, false, false))
    }

    @Test fun localWithoutMediaUsesAnActionThatCanPopulateTheLibrary() {
        assertEquals(HomeHeroMode.GrantAudio, homeHeroMode(true, false, false, false))
        assertEquals(HomeHeroMode.ScanLocal, homeHeroMode(true, true, false, false))
    }

    @Test fun importedLocalSongsStayAccessibleWithoutScanPermission() {
        assertEquals(HomeHeroMode.OpenLibrary, homeHeroMode(true, false, true, true))
    }
}
