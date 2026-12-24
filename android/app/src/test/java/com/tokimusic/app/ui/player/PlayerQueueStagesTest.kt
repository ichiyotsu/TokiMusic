package com.tokimusic.app.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerQueueStagesTest {
    @Test
    fun backCollapsesInReverseOrder() {
        assertEquals(PlayerQueueStage.Reveal, PlayerQueueStage.Full.collapse())
        assertEquals(PlayerQueueStage.Closed, PlayerQueueStage.Reveal.collapse())
        assertEquals(PlayerQueueStage.Closed, PlayerQueueStage.Closed.collapse())
        assertFalse(PlayerQueueStage.Closed.isOpen)
        assertTrue(PlayerQueueStage.Reveal.isOpen)
        assertTrue(PlayerQueueStage.Full.isOpen)
    }

    @Test
    fun onlyOpenStagesToggleWithAHandleTap() {
        assertEquals(PlayerQueueStage.Closed, playerQueueStageAfterHandleTap(PlayerQueueStage.Closed))
        assertEquals(PlayerQueueStage.Full, playerQueueStageAfterHandleTap(PlayerQueueStage.Reveal))
        assertEquals(PlayerQueueStage.Reveal, playerQueueStageAfterHandleTap(PlayerQueueStage.Full))
    }

    @Test
    fun revealedQueueAnimatesToFullHeightBelowTheSameCompactBar() {
        val view = 760f
        val header = 80f
        assertEquals(0f, playerQueueViewportDp(view, false, 0f, 0f, header), 0.01f)
        assertEquals(342f, playerQueueViewportDp(view, false, 1f, 0f, header), 0.01f)
        assertEquals(511f, playerQueueViewportDp(view, false, 1f, .5f, header), 0.01f)
        assertEquals(view - header, playerQueueViewportDp(view, false, 1f, 1f, header), 0.01f)
        assertEquals(240f, playerQueueViewportDp(320f, true, 1f, 1f, header), 0.01f)
        assertEquals(0f, playerQueueViewportDp(40f, true, 1f, 1f, header), 0.01f)
    }

    @Test
    fun onlyFullyExpandedInteractiveQueueShowsModeControls() {
        assertFalse(showExpandedQueueModeControls(PlayerQueueStage.Closed, true))
        assertFalse(showExpandedQueueModeControls(PlayerQueueStage.Reveal, true))
        assertFalse(showExpandedQueueModeControls(PlayerQueueStage.Full, false))
        assertTrue(showExpandedQueueModeControls(PlayerQueueStage.Full, true))
    }
    @Test
    fun overflowAndLongPressKeepAtMostOneInlineActionRowOpen() {
        assertEquals(0, queueInlineActionsAfterToggle(null, 0, true))
        assertEquals(3, queueInlineActionsAfterToggle(0, 3, true))
        assertNull(queueInlineActionsAfterToggle(3, 3, true))
        assertEquals(3, queueInlineActionsAfterToggle(3, 0, false))
        assertNull(queueInlineActionsAfterToggle(null, 0, false))
    }
}
