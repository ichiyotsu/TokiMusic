package com.tokimusic.app.ui.player

import com.tokimusic.app.data.PlayerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerThemeTest {
    @Test
    fun newInstallUsesTokiAndLegacyInsSelectionsMigrateTogether() {
        assertEquals(PlayerTheme.Toki, PlayerTheme.resolve(null, 0, 0, 0))
        assertEquals(PlayerTheme.Ins, PlayerTheme.resolve(null, 1, 0, 0))
        assertEquals(PlayerTheme.Ins, PlayerTheme.resolve(null, 0, 1, 0))
        assertEquals(PlayerTheme.Ins, PlayerTheme.resolve(null, 0, 0, 1))
        assertEquals(PlayerTheme.Ins, PlayerTheme.resolve(null, 1, 1, 1))
        assertEquals(PlayerTheme.Toki, PlayerTheme.resolve("invalid", -1, 2, 0))
    }

    @Test
    fun explicitSelectionWinsOverLegacyPreferences() {
        assertEquals(PlayerTheme.Toki, PlayerTheme.resolve("toki", 1, 1, 1))
        assertEquals(PlayerTheme.Ins, PlayerTheme.resolve("ins", 0, 0, 0))
        assertFalse(PlayerTheme.Toki.isIns)
        assertTrue(PlayerTheme.Ins.isIns)
    }

    @Test
    fun moreSheetInsActionsAppearOnlyWithInsThemeAndAvailableSongAndLyrics() {
        assertFalse(moreSheetInsActionsAvailable(PlayerTheme.Toki.isIns, true, true))
        assertFalse(moreSheetInsActionsAvailable(PlayerTheme.Ins.isIns, false, true))
        assertFalse(moreSheetInsActionsAvailable(PlayerTheme.Ins.isIns, true, false))
        assertTrue(moreSheetInsActionsAvailable(PlayerTheme.Ins.isIns, true, true))
    }

    @Test
    fun insTransportDoublesTheNormalIconsButFitsCompactPanes() {
        val standard = insTransportDimensions(340f, compact = false)
        assertEquals(64f, standard.skipIcon, 0.01f)
        assertEquals(84f, standard.playIcon, 0.01f)
        val compact = insTransportDimensions(240f, compact = true)
        assertEquals(64f, compact.height, 0.01f)
        assertEquals(56f, compact.playIcon, 0.01f)
        assertEquals(56f, compact.skipIcon, 0.01f)
    }

    @Test
    fun insInlineLyricsAreLargerWhileTightLayoutKeepsTheArtistLineHeight() {
        val normal = insInlineLyricType(constrained = false)
        val tight = insInlineLyricType(constrained = true)
        assertEquals(20, normal.fontSizeSp)
        assertEquals(26, normal.lineHeightSp)
        assertEquals(18, tight.fontSizeSp)
        assertEquals(24, tight.lineHeightSp)
        assertTrue(normal.lineHeightSp > normal.fontSizeSp)
        assertTrue(tight.lineHeightSp > tight.fontSizeSp)
        assertEquals(0f, PlayerMetadataRowGap.value, 0.001f)
    }
}
