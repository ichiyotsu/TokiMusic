package com.tokimusic.app.ui

import com.tokimusic.shared.player.PadPlayerLayout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AdaptivePadMemoryLayoutTest {
    @Test fun narrowLandscapeKeepsLyricsPaneAndCompactTransport() {
        val layout = PadPlayerLayout.supportingPaneMetrics(600f, 460f)
        assertTrue(600f - layout.leftWidthDp >= 264f)
        assertTrue(layout.controlsWidthDp >= 244f)
        assertTrue(layout.compactControls)
        assertTrue(layout.artworkWidthDp < layout.controlsWidthDp)
    }

    @Test fun normalTabletKeepsArtworkAlignedWithControls() {
        val layout = PadPlayerLayout.supportingPaneMetrics(1280f, 1000f)
        assertEquals(layout.controlsWidthDp, layout.artworkWidthDp, 0.01f)
        assertTrue(layout.leftWidthDp <= 600f)
        assertTrue(!layout.compactControls)
    }

    @Test fun shortOrEnlargedTextWindowsReduceArtworkNotControls() {
        val normal = PadPlayerLayout.supportingPaneMetrics(1100f, 650f, 1f)
        val largeText = PadPlayerLayout.supportingPaneMetrics(1100f, 650f, 2f)
        assertEquals(normal.controlsWidthDp, largeText.controlsWidthDp, 0.01f)
        assertTrue(largeText.artworkWidthDp < normal.artworkWidthDp)
        val short = PadPlayerLayout.supportingPaneMetrics(1100f, 400f)
        assertTrue(short.compactControls)
        assertTrue(short.artworkWidthDp >= 96f)
    }

    @Test fun measuredTinyWindowNeverHasNegativeOrOversizeGeometry() {
        for (width in listOf(0f, 100f, 600f, 840f, 1280f, 2000f)) {
            val layout = PadPlayerLayout.supportingPaneMetrics(width, 420f)
            assertTrue(layout.leftWidthDp in 0f..width)
            assertTrue(layout.controlsWidthDp in 0f..layout.leftWidthDp)
            assertTrue(layout.artworkWidthDp in 0f..layout.controlsWidthDp)
        }
    }
}
