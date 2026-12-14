package com.tokimusic.desktop

import com.tokimusic.shared.player.PadPlayerLayout
import com.tokimusic.shared.player.PlayerQueueStage
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class PadPlaybackParityTest {
    @Test fun landscapeQueueRevealsExpandsAndCollapsesInOrder() {
        val reveal = PlayerQueueStage.Reveal
        val full = PadPlayerLayout.queueStageAfterDrag(reveal, -32f, 32f)
        assertEquals(PlayerQueueStage.Full, full)
        assertEquals(reveal, PadPlayerLayout.queueStageAfterDrag(full, +32f, 32f))
        assertEquals(PlayerQueueStage.Closed, reveal.collapse())
        assertEquals(reveal, PadPlayerLayout.queueStageAfterDrag(reveal, -31f, 32f))
    }

    @Test fun twoColumnQueueLeavesRoomForPlaybackAtShortAndTallWindowHeights() {
        for (height in listOf(400f, 800f)) {
            val compact = height < PadPlayerLayout.COMPACT_HEIGHT_DP
            val reserve = PadPlayerLayout.queuePlaybackReserveDp(height, 1f)
            val reveal = PadPlayerLayout.queueViewportDp(height, compact, 1f, 0f, reserve)
            val full = PadPlayerLayout.queueViewportDp(height, compact, 1f, 1f, reserve)
            assertTrue(reveal > 0f && full > reveal)
            assertEquals(reserve, height - full, 0.01f)
        }
    }
}
