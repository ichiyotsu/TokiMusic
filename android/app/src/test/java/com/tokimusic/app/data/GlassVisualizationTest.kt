package com.tokimusic.app.data

import org.junit.Assert.assertEquals
import org.junit.Test

class GlassVisualizationTest {
    @Test fun presetsScaleEightyFivePercentNotOpacityItself() {
        assertEquals(listOf(25, 50, 75, 100), GlassVisualization.entries.map { it.percent })
        val expected = listOf(0.2125f, 0.425f, 0.6375f, 0.85f)
        GlassVisualization.entries.zip(expected).forEach { (level, alpha) ->
            assertEquals(alpha, level.veilAlpha, 0.00001f)
            assertEquals(alpha, chromeVeilAlpha(level), 0.00001f)
        }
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
        assertEquals(0.85f, miniPlayerChromeVeilAlpha(detailChrome = false, themed = false), 0.00001f)
        assertEquals(0.84f, miniPlayerChromeVeilAlpha(detailChrome = true, themed = true), 0.00001f)
        assertEquals(0.45f, miniPlayerChromeVeilAlpha(detailChrome = true, themed = false), 0.00001f)
    }
}
