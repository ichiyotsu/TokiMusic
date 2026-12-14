package com.tokimusic.app.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerQueueStagesTest {
    @Test
    fun backAndDownCollapseInReverseOrder() {
        assertEquals(PlayerQueueStage.Reveal, PlayerQueueStage.Full.collapse())
        assertEquals(PlayerQueueStage.Closed, PlayerQueueStage.Reveal.collapse())
        assertEquals(PlayerQueueStage.Closed, PlayerQueueStage.Closed.collapse())
        assertFalse(PlayerQueueStage.Closed.isOpen)
        assertTrue(PlayerQueueStage.Reveal.isOpen)
        assertTrue(PlayerQueueStage.Full.isOpen)
        assertEquals(PlayerQueueStage.Reveal, playerQueueStageAfterDrag(PlayerQueueStage.Full, 32f, 32f))
        assertEquals(PlayerQueueStage.Closed, playerQueueStageAfterDrag(PlayerQueueStage.Reveal, 40f, 32f))
    }

    @Test
    fun onlyIntentionalUpwardDragExpandsTheRevealedQueue() {
        assertEquals(PlayerQueueStage.Reveal, playerQueueStageAfterDrag(PlayerQueueStage.Reveal, -31.9f, 32f))
        assertEquals(PlayerQueueStage.Full, playerQueueStageAfterDrag(PlayerQueueStage.Reveal, -32f, 32f))
        assertEquals(PlayerQueueStage.Full, playerQueueStageAfterDrag(PlayerQueueStage.Full, -120f, 32f))
        assertEquals(PlayerQueueStage.Closed, playerQueueStageAfterDrag(PlayerQueueStage.Closed, -120f, 32f))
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
}
