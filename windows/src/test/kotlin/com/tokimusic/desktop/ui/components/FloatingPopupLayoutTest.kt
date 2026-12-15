package com.tokimusic.desktop.ui.components

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class FloatingPopupLayoutTest {
    @Test
    fun onlyWideLandscapeUsesTheRightRegion() {
        assertTrue(useWidePopup(1280f, 800f))
        assertFalse(useWidePopup(1000f, 1200f))
        assertFalse(useWidePopup(999f, 800f))
        assertFalse(useWidePopup(1200f, 1200f))
    }

    @Test
    fun sheetStillSupportsBothDetentsAndDismissal() {
        val height = 600f
        assertEquals(Triple(0f, 200f, 600f), twoDetentAnchors(height))
        assertEquals(200f, twoDetentSettle(170f, 0f, height))
        assertEquals(600f, twoDetentSettle(170f, 1400f, height))
    }
}
