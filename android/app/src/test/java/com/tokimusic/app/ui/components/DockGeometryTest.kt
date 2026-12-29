package com.tokimusic.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DockGeometryTest {
    @Test fun equalPillsFitMeasuredPhoneOrTablet() {
        assertEquals(56f, DockGeometry.selectionHeight + 2f * DockGeometry.inset, 0f)
        assertEquals(24f, DockGeometry.iconSize, 0f)
        for (width in listOf(240f, 320f, 360f, 412f, 600f, 1200f)) {
            val item = DockGeometry.itemWidth(width, 3, true)
            assertTrue(item >= 48f)
            assertTrue(3f * item + 8f + 56f + 8f <= width)
            assertTrue(item <= 96f)
        }
        assertEquals(76.8f, DockGeometry.itemWidth(360f, 3, true), 0.01f)
        assertEquals(96f, DockGeometry.itemWidth(600f, 2, false), 0f)
    }
    @Test fun bottomInsetAndPlayerAnchorShareExactlyOneSafeArea() {
        for (inset in listOf(0f, 16f, 24f, 48f)) {
            assertEquals(maxOf(inset + 2f, 22f) + 56f + 8f,
                DockGeometry.miniPlayerBottom(inset, true, 56f), 0.001f)
            assertEquals(inset + 16f, DockGeometry.miniPlayerBottom(inset, false, 56f), 0.001f)
        }
    }
}
