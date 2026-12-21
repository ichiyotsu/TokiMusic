package com.tokimusic.app.ui.player

import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerLayoutDraftTest {
    @Test
    fun draftKeepsEachSectionIndependentAndLeavesOriginalUnchanged() {
        val installed = PlayerLayoutDraft(0, 1, 0)
        val pending = installed.withPreset(PlayerLayoutSection.Cover, 1)
            .withPreset(PlayerLayoutSection.Lyrics, 1)
        assertEquals(0, installed.preset(PlayerLayoutSection.Cover))
        assertEquals(0, installed.preset(PlayerLayoutSection.Lyrics))
        assertEquals(PlayerLayoutDraft(1, 1, 1), pending)
        assertEquals(PlayerLayoutDraft(1, 0, 1), pending.withPreset(PlayerLayoutSection.Controls, 0))
    }
}
