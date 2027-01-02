package com.tokimusic.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class OverflowFadeRowTest {
    @Test fun independentlyFadesOnlyHiddenEdgesAndMirrorsRtl() {
        assertEquals(false to false, overflowFadeSides(false, false, false))
        assertEquals(false to true, overflowFadeSides(false, true, false))
        assertEquals(true to false, overflowFadeSides(true, false, false))
        assertEquals(true to true, overflowFadeSides(true, true, false))
        assertEquals(true to false, overflowFadeSides(false, true, true))
        assertEquals(false to true, overflowFadeSides(true, false, true))
    }
    @Test fun capsMaskForNarrowViewport() {
        assertEquals(0f, overflowFadeFraction(0f, 16f), 0f)
        assertEquals(0.22f, overflowFadeFraction(40f, 16f), 0f)
        assertEquals(0.05f, overflowFadeFraction(320f, 16f), 0.0001f)
        assertEquals(0.075f, overflowFadeFraction(320f, 24f), 0.0001f)
        assertEquals(0.22f, overflowFadeFraction(40f, 24f), 0f)
    }
}
