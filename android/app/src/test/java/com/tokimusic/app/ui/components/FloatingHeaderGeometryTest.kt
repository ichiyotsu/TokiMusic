package com.tokimusic.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FloatingHeaderGeometryTest {
    @Test fun subtitleIsIndependentAndAddsNoSpaceWhenAbsent() {
        assertEquals(64f, FloatingHeaderGeometry.unmeasuredHeightDp(0f, false), 0f)
        assertEquals(120f, FloatingHeaderGeometry.unmeasuredHeightDp(0f, true), 0f)
        assertEquals(88f, FloatingHeaderGeometry.unmeasuredHeightDp(24f, false), 0f)
        assertEquals(144f, FloatingHeaderGeometry.unmeasuredHeightDp(24f, true), 0f)
        assertEquals(56f, FloatingHeaderGeometry.primaryControlHeightDp, 0f)
        assertEquals(48f, FloatingHeaderGeometry.subtitleHeightDp, 0f)
        assertEquals(8f, FloatingHeaderGeometry.secondaryGapDp, 0f)
        assertEquals(24f, FloatingHeaderGeometry.outerMarginDp, 0f)
    }

    @Test fun fullActualNameIsRetainedAndDuplicateOrBlankSubtitleOmitted() {
        val longName = "A very long song playlist title kept whole for accessibility"
        assertEquals(longName, FloatingHeaderGeometry.subtitle("Playlist", " " + longName + " "))
        assertNull(FloatingHeaderGeometry.subtitle("Playlist", "Playlist"))
        assertNull(FloatingHeaderGeometry.subtitle("Playlist", "  "))
        assertNull(FloatingHeaderGeometry.subtitle("Playlist", null))
    }
    @Test fun onlyOverflowGetsMarqueeAndReduceMotionRemainsStatic() {
        assertFalse(FloatingHeaderGeometry.subtitleOverflows(120, 0))
        assertFalse(FloatingHeaderGeometry.subtitleOverflows(120, 120))
        assertTrue(FloatingHeaderGeometry.subtitleOverflows(121, 120))
        assertTrue(FloatingHeaderGeometry.subtitleMarqueeEnabled(121, 120, false))
        assertFalse(FloatingHeaderGeometry.subtitleMarqueeEnabled(121, 120, true))
        assertFalse(FloatingHeaderGeometry.subtitleMarqueeEnabled(119, 120, false))
    }
}
