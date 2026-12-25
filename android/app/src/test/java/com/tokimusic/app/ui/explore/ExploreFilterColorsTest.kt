package com.tokimusic.app.ui.explore

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.tokimusic.app.data.GlassVisualization
import com.tokimusic.app.ui.components.floatingFilterColors
import com.tokimusic.app.ui.components.FloatingFilterColors
import com.tokimusic.app.ui.theme.TokiGlassParams
import com.tokimusic.app.ui.theme.tokiMusicColorScheme
import com.tokimusic.app.ui.theme.tokiMusicLightColorScheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExploreFilterColorsTest {
    private fun contrast(a: Color, b: Color): Float {
        val l1 = a.luminance()
        val l2 = b.luminance()
        return (maxOf(l1, l2) + 0.05f) / (minOf(l1, l2) + 0.05f)
    }

    @Test fun darkFilterLabelsContrastOnBlackPageAndNeutralCardAcrossPresets() {
        val scheme = tokiMusicColorScheme()
        val backdrops = listOf(scheme.background, scheme.surfaceContainer)
        for (level in GlassVisualization.entries) {
            val selected = floatingFilterColors(scheme, true, level, true)
            val unselected = floatingFilterColors(scheme, true, level, false)
            for (source in backdrops) {
                // Approximate only the uniform dark page/card, not arbitrary artwork.
                val haze = Color.White.copy(
                    alpha = TokiGlassParams.darkTintAlpha * level.tintScale,
                ).compositeOver(source)
                fun surface(colors: FloatingFilterColors) =
                    colors.veil!!.copy(alpha = level.veilAlpha).compositeOver(haze)
                val selectedSurface = surface(selected)
                val unselectedSurface = surface(unselected)
                assertTrue("selected $level on $source", contrast(selected.ink, selectedSurface) >= 4.5f)
                assertTrue("unselected $level on $source", contrast(unselected.ink, unselectedSurface) >= 4.5f)
                assertTrue(selectedSurface.luminance() > unselectedSurface.luminance())
            }
            assertTrue(unselected.ink.luminance() > scheme.onSurfaceVariant.luminance())
            assertTrue(selected.ink != Color.Black && selected.ink != Color.White)
            if (level.samplesBlur) {
                assertNotNull(selected.inkShadow)
                assertNotNull(unselected.inkShadow)
            } else {
                assertNull(selected.inkShadow)
                assertNull(unselected.inkShadow)
            }
        }
    }

    @Test fun selectedInkChangesAsFrostBecomesLightAndSolid() {
        val scheme = tokiMusicColorScheme()
        val low = floatingFilterColors(scheme, true, GlassVisualization.P25, true)
        val high = floatingFilterColors(scheme, true, GlassVisualization.P100, true)
        assertTrue(low.ink.luminance() > 0.75f)
        assertTrue(high.ink.luminance() < 0.06f)
        assertTrue(high.veil!!.luminance() < Color.White.luminance())
    }

    @Test fun lightPaletteKeepsAccentAndInactiveInk() {
        val scheme = tokiMusicLightColorScheme()
        for (level in GlassVisualization.entries) {
            val selected = floatingFilterColors(scheme, false, level, true)
            val unselected = floatingFilterColors(scheme, false, level, false)
            assertEquals(scheme.primary, selected.veil)
            assertEquals(scheme.primary, selected.edge)
            assertNull(selected.inkShadow)
            assertEquals(scheme.onSurfaceVariant, unselected.ink)
            assertNull(unselected.veil)
            assertNull(unselected.edge)
            assertNull(unselected.inkShadow)
        }
    }
}
