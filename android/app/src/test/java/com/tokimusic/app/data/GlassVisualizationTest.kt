package com.tokimusic.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
            assertNull(chromeBlurPreset(level, detailChrome = true))
        }
        assertEquals(listOf(8, 16, 24, 0), GlassVisualization.entries.map { it.blurRadiusDp })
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

    @Test fun explicitAndDetailOpacityNeverScale() {
        GlassVisualization.entries.forEach { level ->
            assertEquals(0.45f, chromeVeilAlpha(level, detailChrome = true), 0.00001f)
            listOf(0.26f, 0.4f, 0.5f, 0.58f, 0.72f, 0.84f).forEach { explicit ->
                assertEquals(explicit, chromeVeilAlpha(level, detailChrome = true, explicitAlpha = explicit), 0.00001f)
                assertEquals(explicit, chromeVeilAlpha(level, explicitAlpha = explicit), 0.00001f)
            }
        }
        GlassVisualization.entries.forEach { level ->
            assertEquals(0.84f, miniPlayerChromeVeilAlpha(level, detailChrome = true, themed = true), 0.00001f)
            assertEquals(0.45f, miniPlayerChromeVeilAlpha(level, detailChrome = true, themed = false), 0.00001f)
        }
    }
}
