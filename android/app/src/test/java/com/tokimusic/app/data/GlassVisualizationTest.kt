package com.tokimusic.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class GlassVisualizationTest {
    @Test fun presetsScaleRadiusAndTintsUntilSolidAt100() {
        assertEquals(listOf(25, 50, 75, 100), GlassVisualization.entries.map { it.percent })
        val expected = listOf(0.2125f, 0.425f, 0.6375f, 1f)
        GlassVisualization.entries.zip(expected).forEach { (level, alpha) ->
            assertEquals(alpha, level.veilAlpha, 0.00001f)
            assertEquals(alpha, chromeVeilAlpha(level), 0.00001f)
            assertEquals(alpha, miniPlayerChromeVeilAlpha(level, detailChrome = false, themed = false), 0.00001f)
            assertEquals(level, chromeBlurPreset(level, detailChrome = false))
            assertEquals(level, chromeBlurPreset(level, detailChrome = true))
        }
        assertEquals(listOf(16, 32, 48, 0), GlassVisualization.entries.map { it.blurRadiusDp })
        assertEquals(listOf(0.25f, 0.5f, 0.75f, 0f), GlassVisualization.entries.map { it.tintScale })
        assertTrue(GlassVisualization.P25.samplesBlur)
        assertTrue(GlassVisualization.P50.samplesBlur)
        assertTrue(GlassVisualization.P75.samplesBlur)
        assertFalse(GlassVisualization.P100.samplesBlur)
    }

    @Test fun persistenceRoundTripsAndInvalidValuesDefaultTo50() {
        GlassVisualization.entries.forEach {
            assertEquals(it, GlassVisualization.fromStoredPercent(it.percent))
        }
        listOf(-1, 0, 1, 49, 51, 101, 999).forEach {
            assertEquals(GlassVisualization.P50, GlassVisualization.fromStoredPercent(it))
        }
        assertEquals(GlassVisualization.P50, GlassVisualization.default)
    }

    @Test fun detailChromeTracksPresetAndSolidOverridesExplicitOpacity() {
        GlassVisualization.entries.forEach { level ->
            assertEquals(level.veilAlpha, chromeVeilAlpha(level, detailChrome = true), 0.00001f)
            listOf(0.26f, 0.4f, 0.5f, 0.58f, 0.72f, 0.84f).forEach { explicit ->
                val expected = if (level == GlassVisualization.P100) 1f else explicit
                assertEquals(expected, chromeVeilAlpha(level, detailChrome = true, explicitAlpha = explicit), 0.00001f)
                assertEquals(expected, chromeVeilAlpha(level, explicitAlpha = explicit), 0.00001f)
            }
            assertEquals(level.veilAlpha, miniPlayerChromeVeilAlpha(level, detailChrome = true, themed = true), 0.00001f)
            assertEquals(level.veilAlpha, miniPlayerChromeVeilAlpha(level, detailChrome = true, themed = false), 0.00001f)
        }
    }

    @Test fun progressiveGaussianMaskIsSmoothMirroredAndBounded() {
        assertEquals(1f, smoothGlassMaskAlpha(0f, true), 0f)
        assertEquals(0f, smoothGlassMaskAlpha(1f, true), 0f)
        assertEquals(0.5f, smoothGlassMaskAlpha(0.5f, true), 0.00001f)
        val top = (0..100).map { smoothGlassMaskAlpha(it / 100f, true) }
        assertTrue(top.zipWithNext().all { (a,b) -> a >= b })
        (0..100).forEach {
            assertEquals(top[it], smoothGlassMaskAlpha(1f - it / 100f, false), 0.00001f)
        }
    }
    @Test fun progressiveChromeCoversFullMeasuredRowsThenFadesOver24dp() {
        val full = chromeMaskCoverage(160f, 24f)
        assertEquals(160f / 184f, full, 0.00001f)
        assertEquals(1f, coveredChromeMaskAlpha(0f, full, true), 0f)
        assertEquals(1f, coveredChromeMaskAlpha(full, full, true), 0.00001f)
        assertEquals(0.5f, coveredChromeMaskAlpha(full + (1f - full) / 2f, full, true), 0.00001f)
        assertEquals(0f, coveredChromeMaskAlpha(1f, full, true), 0.00001f)
        (0..100).forEach {
            val position = it / 100f
            assertEquals(coveredChromeMaskAlpha(position, full, true),
                coveredChromeMaskAlpha(1f - position, full, false), 0.00001f)
        }
    }
}
