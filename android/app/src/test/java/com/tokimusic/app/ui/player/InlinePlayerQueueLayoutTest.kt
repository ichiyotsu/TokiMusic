package com.tokimusic.app.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InlinePlayerQueueLayoutTest {
    @Test
    fun phonePortraitFinishesWithArtworkAndControlsAboveQueue() {
        val height = 760f
        val queue = inlinePlayerQueueHeightDp(height, shortControls = false)
        assertEquals(342f, queue, 0.01f)
        assertTrue(height - queue >= 290f)
        assertFalse(useInlineQueueSideBySide(390f, height))
    }

    @Test
    fun shortLandscapeReservesPlaybackSpaceAndUsesSideBySideArtwork() {
        val height = 320f
        val queue = inlinePlayerQueueHeightDp(height, shortControls = true)
        assertEquals(116f, queue, 0.01f)
        assertTrue(height - queue >= 204f)
        assertTrue(useInlineQueueSideBySide(690f, height))
        assertFalse(useInlineQueueSideBySide(390f, height))
    }

    @Test
    fun verySmallWindowsNeverGetNegativeOrUnboundedQueueSpace() {
        assertEquals(0f, inlinePlayerQueueHeightDp(0f, shortControls = false), 0.01f)
        assertEquals(0f, inlinePlayerQueueHeightDp(180f, shortControls = true), 0.01f)
    }

    @Test
    fun dragHandleOnlyClosesOnAnIntentionalDownwardMovement() {
        assertFalse(isInlineQueueCollapseDrag(-60f, 32f))
        assertFalse(isInlineQueueCollapseDrag(31.9f, 32f))
        assertTrue(isInlineQueueCollapseDrag(32f, 32f))
        assertFalse(isInlineQueueCollapseDrag(60f, 0f))
    }
}
