package com.tokimusic.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DockGeometryTest {
    @Test fun equalPillsFitMeasuredPhoneOrTablet() {
        assertEquals(72f, DockGeometry.selectionHeight + 2f * DockGeometry.inset, 0f)
        assertEquals(56f, DockGeometry.selectionHeight, 0f)
        assertEquals(8f, DockGeometry.inset, 0f)
        assertEquals(24f, DockGeometry.iconSize, 0f)
        for (width in listOf(240f, 320f, 360f, 412f, 600f, 1200f)) {
            val item = DockGeometry.itemWidth(width, 3, true)
            assertTrue(item >= 48f)
            assertTrue(3f * item + 16f + 56f + 8f <= width)
            assertTrue(item <= 64f)
        }
        assertEquals(64f, DockGeometry.itemWidth(360f, 3, true), 0f)
        assertEquals(64f, DockGeometry.itemWidth(600f, 2, false), 0f)
    }
    @Test fun narrowWindowSpendsInsetAndGapBeforeTouchTargetWidth() {
        for (width in listOf(200f, 204f, 220f, 224f, 240f)) {
            val item = DockGeometry.itemWidth(width, 3, true)
            val inset = DockGeometry.horizontalInset(width, 3, true)
            val gap = DockGeometry.sideGap(width, 3, true)
            assertTrue(item >= 48f)
            assertTrue(item * 3f + inset * 2f + 56f + gap <= width + 0.001f)
        }
        assertEquals(8f, DockGeometry.horizontalInset(360f, 3, true), 0f)
        assertEquals(8f, DockGeometry.sideGap(360f, 3, true), 0f)
    }
    @Test fun bottomInsetAndPlayerAnchorShareExactlyOneSafeArea() {
        for (inset in listOf(0f, 16f, 24f, 48f)) {
            assertEquals(maxOf(inset + 2f, 22f) + 72f + 8f,
                DockGeometry.miniPlayerBottom(inset, true, 72f), 0.001f)
            assertEquals(inset + 16f, DockGeometry.miniPlayerBottom(inset, false, 72f), 0.001f)
        }
    }
    @Test fun pressStretchClampsWithoutChangingLayoutAndDisablesForReduceMotion() {
        assertEquals(1.1f, DockGeometry.pressScaleX(2f, false), 0.001f)
        assertEquals(1.08f, DockGeometry.pressScaleY(2f, false), 0.001f)
        assertEquals(1f, DockGeometry.pressScaleX(-1f, false), 0f)
        assertEquals(1f, DockGeometry.pressScaleY(1f, true), 0f)
        assertEquals(1f, DockGeometry.pressScaleX(1f, true), 0f)
    }
}
