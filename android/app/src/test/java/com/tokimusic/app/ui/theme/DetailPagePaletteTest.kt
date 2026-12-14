package com.tokimusic.app.ui.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test

class DetailPagePaletteTest {
    @Test
    fun shadedPageBackgroundAndTextFollowModeRatherThanArtworkBrightness() {
        val covers = listOf(
            CoverColors(Color.Black, Color.Black),
            CoverColors(Color.White, Color.White),
            CoverColors(Color(0xFFBA3327), Color(0xFF812119)),
            CoverColors(Color(0xFF366CD5), Color(0xFF0234A0)),
        )
        for (cover in covers) {
            val light = detailPagePalette(cover, lightMode = true)
            val dark = detailPagePalette(cover, lightMode = false)
            assertTrue(light.background.relativeLuminance() > 0.75)
            assertTrue(dark.background.relativeLuminance() < 0.06)
            for (palette in listOf(light, dark)) {
                val strong = palette.controls.title
                val dim = glassFallbackColor(palette.controls.titleDim, palette.background)
                assertTrue(contrast(strong, palette.background) >= 4.5)
                assertTrue(contrast(dim, palette.background) >= 4.5)
            }
        }
    }

    @Test
    fun themedCanvasKeepsArtworkHueInBothModes() {
        val warm = CoverColors(Color(0xFFCC3322), Color(0xFF9A3028))
        val cool = CoverColors(Color(0xFF154CCC), Color(0xFF183A80))
        for (lightMode in listOf(false, true)) {
            val warmBackground = detailPagePalette(warm, lightMode).background
            val coolBackground = detailPagePalette(cool, lightMode).background
            assertTrue(warmBackground.red > warmBackground.blue)
            assertTrue(coolBackground.blue > coolBackground.red)
        }
    }

    private fun contrast(a: Color, b: Color): Double {
        val first = a.relativeLuminance()
        val second = b.relativeLuminance()
        return (maxOf(first, second) + 0.05) / (minOf(first, second) + 0.05)
    }
}
