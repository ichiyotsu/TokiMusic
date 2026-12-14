package com.tokimusic.desktop.platform

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class WindowCornersTest {
    @Test
    fun onlyRestoredWindowsRound() {
        assertTrue(shouldRoundWindow(floating = true, nativeMaximized = false, nativeFullscreen = false))
        assertFalse(shouldRoundWindow(floating = false, nativeMaximized = false, nativeFullscreen = false))
        assertFalse(shouldRoundWindow(floating = true, nativeMaximized = true, nativeFullscreen = false))
        assertFalse(shouldRoundWindow(floating = true, nativeMaximized = false, nativeFullscreen = true))
    }

    @Test
    fun fallbackRoundsOnlyTheExtremeCornersAndKeepsTheResizeEdges() {
        val shape = fallbackCornerShape(640, 480, 8f)
        assertEquals(640f, shape.width)
        assertEquals(480f, shape.height)
        assertEquals(16.0, shape.arcWidth)
        assertEquals(16.0, shape.arcHeight)
        assertFalse(shape.contains(0.5, 0.5))
        assertTrue(shape.contains(1.0, 240.0))
        assertTrue(shape.contains(320.0, 1.0))
        assertTrue(shape.contains(635.0, 4.0))
    }

    @Test
    fun fallbackRadiusStaysWithinAReallySmallWindow() {
        val shape = fallbackCornerShape(22, 12, 8f)
        assertEquals(12.0, shape.arcWidth)
        assertEquals(12.0, shape.arcHeight)
    }
}
