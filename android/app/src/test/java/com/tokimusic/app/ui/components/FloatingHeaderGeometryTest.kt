package com.tokimusic.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FloatingHeaderGeometryTest {
    @Test fun subtitleIsIndependentAndAddsNoSpaceWhenAbsent() {
        assertEquals(64f, FloatingHeaderGeometry.unmeasuredHeightDp(0f, false), 0f)
        assertEquals(112f, FloatingHeaderGeometry.unmeasuredHeightDp(0f, true), 0f)
        assertEquals(88f, FloatingHeaderGeometry.unmeasuredHeightDp(24f, false), 0f)
        assertEquals(136f, FloatingHeaderGeometry.unmeasuredHeightDp(24f, true), 0f)
        assertEquals(56f, FloatingHeaderGeometry.primaryControlHeightDp, 0f)
        assertEquals(48f, FloatingHeaderGeometry.subtitleHeightDp, 0f)
        assertEquals(24f, FloatingHeaderGeometry.outerMarginDp, 0f)
    }

    @Test fun fullActualNameIsRetainedAndDuplicateOrBlankSubtitleOmitted() {
        val longName = "A very long song playlist title kept whole for accessibility"
        assertEquals(longName, FloatingHeaderGeometry.subtitle("Playlist", " " + longName + " "))
        assertNull(FloatingHeaderGeometry.subtitle("Playlist", "Playlist"))
        assertNull(FloatingHeaderGeometry.subtitle("Playlist", "  "))
        assertNull(FloatingHeaderGeometry.subtitle("Playlist", null))
    }
}
