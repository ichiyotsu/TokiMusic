package com.tokimusic.app.ui.home

import org.junit.Assert.assertEquals
import org.junit.Test

class HomeHeroModeTest {
    @Test fun actualHistoryWinsEvenWhenOffline() {
        assertEquals(HomeHeroMode.Resume, homeHeroMode(true, true, false, false))
        assertEquals(HomeHeroMode.Resume, homeHeroMode(true, false, true, false))
    }

    @Test fun onlineWithoutHistoryOpensRealSearch() {
        assertEquals(HomeHeroMode.Search, homeHeroMode(false, false, false, false))
    }

    @Test fun localWithoutMediaUsesAnActionThatCanPopulateTheLibrary() {
        assertEquals(HomeHeroMode.GrantAudio, homeHeroMode(false, true, false, false))
        assertEquals(HomeHeroMode.ScanLocal, homeHeroMode(false, true, true, false))
    }

    @Test fun importedLocalSongsStayAccessibleWithoutScanPermission() {
        assertEquals(HomeHeroMode.OpenLibrary, homeHeroMode(false, true, false, true))
    }
}
