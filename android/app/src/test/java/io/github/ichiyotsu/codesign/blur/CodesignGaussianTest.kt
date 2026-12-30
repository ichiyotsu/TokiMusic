package io.github.ichiyotsu.codesign.blur

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CodesignGaussianTest {
    @Test fun presetsMatchCanvas() {
        assertEquals(CodesignGaussianPreset(16, .2125f), CodesignGaussianPreset.forPercent(25))
        assertEquals(CodesignGaussianPreset(32, .425f), CodesignGaussianPreset.forPercent(50))
        assertEquals(CodesignGaussianPreset(48, .6375f), CodesignGaussianPreset.forPercent(75))
        assertEquals(CodesignGaussianPreset(0, 1f), CodesignGaussianPreset.forPercent(100))
        assertFalse(CodesignGaussianPreset.forPercent(100).samplesBlur)
        assertTrue(CodesignGaussianPreset.forPercent(50).samplesBlur)
    }
    @Test fun coverageUsesActualExtent() {
        assertEquals(.75f, codesignChromeCoverage(120f, 160f), .001f)
        assertEquals(0f, codesignChromeCoverage(42f, 0f), .001f)
        assertEquals(1f, codesignChromeCoverage(180f, 160f), .001f)
        assertEquals(0f, codesignChromeCoverage(Float.NaN, 160f), .001f)
    }
    @Test fun maskStartsAfterMeasuredCoverageAndMirrors() {
        val top = CodesignChromeEdge.Top
        val bottom = CodesignChromeEdge.Bottom
        assertEquals(1f, codesignCoveredMaskAlpha(.5f, .5f, top), .001f)
        assertEquals(.5f, codesignCoveredMaskAlpha(.75f, .5f, top), .001f)
        assertEquals(0f, codesignCoveredMaskAlpha(1f, .5f, top), .001f)
        assertEquals(1f, codesignCoveredMaskAlpha(.5f, .5f, bottom), .001f)
        assertEquals(.5f, codesignCoveredMaskAlpha(.25f, .5f, bottom), .001f)
        assertEquals(0f, codesignCoveredMaskAlpha(0f, .5f, bottom), .001f)
    }
}
