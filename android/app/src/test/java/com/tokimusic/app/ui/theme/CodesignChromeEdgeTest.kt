package com.tokimusic.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CodesignChromeEdgeTest {
    @Test fun usesOneNeutralLowContrastRimAndSubtleShadow() {
        assertEquals(0.5f, CodesignChromeEdge.rimWidthDp, 0f)
        assertEquals(0.06f, CodesignChromeEdge.rimAlpha(false), 0f)
        assertEquals(0.10f, CodesignChromeEdge.rimAlpha(true), 0f)
        assertEquals(1.5f, CodesignChromeEdge.shadowDp(false), 0f)
        assertEquals(1f, CodesignChromeEdge.shadowDp(true), 0f)
        assertTrue(CodesignChromeEdge.shadowAmbientAlpha < CodesignChromeEdge.shadowSpotAlpha)
        assertTrue(CodesignChromeEdge.shadowSpotAlpha < 0.2f)
    }
}
