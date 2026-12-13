package com.tokimusic.desktop

import androidx.compose.ui.graphics.Color
import com.tokimusic.desktop.data.lyric.LyricLine
import com.tokimusic.desktop.data.lyric.LyricWord
import com.tokimusic.desktop.ui.components.miniPlayerLyricText
import com.tokimusic.desktop.ui.theme.compositeOver
import com.tokimusic.desktop.ui.theme.glassChipColor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Glass colour math (Android ui/theme/Glass.kt recipes, composited on the
 * desktop because there is no backdrop sampling) and the MiniPlayer's
 * lyric-line rule (Android PlayerScreen.miniPlayerLyricText).
 */
class GlassAndMiniPlayerTest {
    @Test fun compositeOverMath() {
        // Opaque front wins; transparent front shows the back; halves blend.
        assertEquals(Color.Red, compositeOver(Color.Red, Color.Blue))
        assertEquals(Color.Blue, compositeOver(Color.Transparent, Color.Blue))
        // Compose Color packs sRGB channels at 8 bits, so a 0.5 alpha is
        // stored as 128/255; tolerance 0.01 covers that quantisation.
        val half = compositeOver(Color(1f, 0f, 0f, 0.5f), Color(0f, 0f, 1f, 1f))
        assertEquals(0.5f, half.red, 0.01f)
        assertEquals(0.5f, half.blue, 0.01f)
        assertEquals(1f, half.alpha, 0.001f)
    }

    @Test fun glassRecipeIsUnified() {
        // 大改版统一配方：regular 与 strong 同值（veil 0.45 + 深色白
        // tint 30%），不再分档。
        val sc = Color(0xFF1C1C1E)
        val regular = glassChipColor(strong = false, dark = true, backdrop = Color.Black, surfaceContainer = sc)
        val strong = glassChipColor(strong = true, dark = true, backdrop = Color.Black, surfaceContainer = sc)
        assertEquals(strong, regular)
        assertEquals(1f, regular.alpha, 0.001f)
        // 黑底 + 白 tint 30% 后 veil 45%：红通道约 0.3*0.55+0.11*0.45。
        assertEquals(0.3f * 0.55f + sc.red * 0.45f, regular.red, 0.01f)
    }

    @Test fun lightChipStaysLight() {
        val chip = glassChipColor(
            strong = true,
            dark = false,
            backdrop = Color.White,
            surfaceContainer = Color(0xFFF5F2F7),
        )
        assertTrue(chip.red > 0.85f, "light chip over white stays light, got $chip")
    }

    private fun line(start: Long, text: String) =
        LyricLine(start, 4000, listOf(LyricWord(start, 1000, text)))

    @Test fun miniPlayerLyricPicksActiveLine() {
        val lines = listOf(line(0, "第一行"), line(5000, "第二行"), line(9000, "第三行"))
        assertEquals("第一行", miniPlayerLyricText(lines, 0, "歌名"))
        assertEquals("第二行", miniPlayerLyricText(lines, 6000, "歌名"))
        assertEquals("第三行", miniPlayerLyricText(lines, 60_000, "歌名"))
    }

    @Test fun miniPlayerLyricFallsBackToTitle() {
        assertEquals("歌名", miniPlayerLyricText(emptyList(), 1000, "歌名"))
    }
}
