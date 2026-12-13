package com.tokimusic.desktop

import androidx.compose.ui.graphics.Color
import com.tokimusic.desktop.data.Artist
import com.tokimusic.desktop.data.MusicSource
import com.tokimusic.desktop.data.Playlist
import com.tokimusic.desktop.data.Song
import com.tokimusic.desktop.ui.OnboardingKind
import com.tokimusic.desktop.ui.components.navIndicatorCenterDp
import com.tokimusic.desktop.ui.components.twoDetentAnchors
import com.tokimusic.desktop.ui.components.twoDetentSettle
import com.tokimusic.desktop.ui.onboardingKind
import com.tokimusic.desktop.ui.screens.interleavePlaylists
import com.tokimusic.desktop.ui.screens.playerSegmentCornerDp
import com.tokimusic.desktop.ui.theme.CoverColors
import com.tokimusic.desktop.ui.theme.CoverColorsFallback
import com.tokimusic.desktop.ui.theme.TokiGlassParams
import com.tokimusic.desktop.ui.theme.detailCoverTheme
import com.tokimusic.desktop.ui.theme.detailCoverThemeFor
import com.tokimusic.desktop.ui.theme.sheetButtonTheme
import com.tokimusic.desktop.ui.theme.sheetGlassColor
import com.tokimusic.desktop.ui.theme.glassVeilColor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** 2026-12-11 大改版同步的纯函数单测。 */
class RedesignSyncTest {

    private fun song(id: Long, source: MusicSource = MusicSource.NETEASE) =
        Song(id, "s$id", listOf(Artist(1, "a")), source = source)

    @Test fun glassParamsUnified() {
        assertEquals(0.45f, TokiGlassParams.veilAlpha)
        assertEquals(0.30f, TokiGlassParams.darkTintAlpha)
        assertEquals(0.16f, TokiGlassParams.lightWarmTintAlpha)
        assertEquals(0.46f, TokiGlassParams.lightWhiteTintAlpha)
        assertEquals(0.26f, TokiGlassParams.detailListVeilAlpha)
        // 主题色只换 veil 色相、alpha 不变：同 alpha 不同色相结果不同，
        // 0.26 档比 0.45 档更透（更接近背景）。
        val bg = Color.Black
        val full = glassVeilColor(true, bg, Color.Red, 0.45f)
        val list = glassVeilColor(true, bg, Color.Red, TokiGlassParams.detailListVeilAlpha)
        assertTrue(full.red > list.red)
    }

    @Test fun detailThemeLightDarkRoles() {
        val top = Color(0xFF3366CC)
        val bottom = Color(0xFF1A3366)
        val light = detailCoverTheme(top, bottom, lightMode = true)
        val dark = detailCoverTheme(top, bottom, lightMode = false)
        // 浅色 container 亮、onContainer 暗；深色反之。
        assertTrue(light.container.red + light.container.green + light.container.blue >
            light.onContainer.red + light.onContainer.green + light.onContainer.blue)
        assertTrue(dark.onContainer.red + dark.onContainer.green + dark.onContainer.blue >
            dark.container.red + dark.container.green + dark.container.blue)
        // titleDim 是 title 的 0.78 alpha。
        assertEquals(0.78f, light.titleDim.alpha, 0.01f)
        assertEquals(0.78f, dark.titleDim.alpha, 0.01f)
    }

    @Test fun detailThemeAlwaysGenerated() {
        // 批次 B 第 5 项：主题色恒生成——无封面 fallback / 灰色封面
        // 也生成（旧 detailCoverThemeOrNull 已删）。
        val colors = CoverColors(Color.Red, Color(0xFF660000))
        assertNotNull(detailCoverThemeFor(colors, lightMode = false))
        assertNotNull(detailCoverThemeFor(CoverColorsFallback, lightMode = true))
        val gray = CoverColors(Color(0xFF808080), Color(0xFF606060))
        assertNotNull(detailCoverThemeFor(gray, lightMode = false))
        // 深浅分系：同封面浅色 container 亮于深色 container。
        val light = detailCoverThemeFor(colors, lightMode = true)
        val dark = detailCoverThemeFor(colors, lightMode = false)
        assertTrue(
            light.container.red + light.container.green + light.container.blue >
                dark.container.red + dark.container.green + dark.container.blue,
        )
    }

    @Test fun sheetButtonThemeNeutralAndDark() {
        // 无封面：中性深灰底 + 白字；有封面：恒深色系（浅色模式
        // 下 sheet 仍黑底，按钮走深色色板）。
        val neutral = sheetButtonTheme(null)
        assertEquals(Color(0xFF2C2C2E), neutral.container)
        assertEquals(Color.White, neutral.onContainer)
        val themed = sheetButtonTheme(CoverColors(Color.Red, Color(0xFF660000)))
        val dark = detailCoverThemeFor(CoverColors(Color.Red, Color(0xFF660000)), lightMode = false)
        assertEquals(dark.container, themed.container)
        // 黑底低模糊合成：veil 0.80 后接近黑。
        val sheet = sheetGlassColor(Color.White)
        assertTrue(sheet.red < 0.1f && sheet.green < 0.1f && sheet.blue < 0.1f)
        assertEquals(0.80f, TokiGlassParams.sheetBlackVeilAlpha)
        assertEquals(0.55f, TokiGlassParams.sheetButtonVeilAlpha)
    }

    @Test fun buildMixesDedupeMinLimit() {
        val frequent = (1L..40L).map { song(it) } + song(1)
        val recent = (1L..4L).map { song(it) }
        val liked = (1L..6L).map { song(it, MusicSource.QQ) }
        val mixes = buildMixes(frequent, recent, liked)
        // recent 不足 5 首被过滤；frequent 去重后截 30。
        assertEquals(listOf(MixKind.Frequent, MixKind.Liked), mixes.map { it.kind })
        assertEquals(30, mixes[0].songs.size)
        assertEquals(6, mixes[1].songs.size)
        assertTrue(buildMixes(emptyList(), emptyList(), emptyList()).isEmpty())
    }

    @Test fun onboardingKindBranches() {
        // 已展示过当前版：不再弹。
        assertEquals(OnboardingKind.None, onboardingKind(true, 33, 32, 33))
        assertEquals(OnboardingKind.None, onboardingKind(false, 34, 0, 33))
        // 新装无数据无启动记录：欢迎使用。
        assertEquals(OnboardingKind.Welcome, onboardingKind(false, 0, 0, 33))
        // 有数据或启动过旧版：欢迎回到。
        assertEquals(OnboardingKind.WelcomeBack, onboardingKind(true, 0, 0, 33))
        assertEquals(OnboardingKind.WelcomeBack, onboardingKind(false, 0, 32, 33))
        assertEquals(OnboardingKind.WelcomeBack, onboardingKind(true, 32, 32, 33))
    }

    @Test fun navIndicatorCenters() {
        assertEquals(40f, navIndicatorCenterDp(0))
        assertEquals(104f, navIndicatorCenterDp(1))
        assertEquals(168f, navIndicatorCenterDp(2))
    }

    @Test fun twoDetentAnchorsAndSettle() {
        val (full, twoThirds, closed) = twoDetentAnchors(900f)
        assertEquals(0f, full)
        assertEquals(300f, twoThirds)
        assertEquals(900f, closed)
        assertEquals(300f, twoDetentSettle(320f, 0f, 900f))
        assertEquals(0f, twoDetentSettle(120f, 0f, 900f))
        assertEquals(900f, twoDetentSettle(700f, 0f, 900f))
        // 快速下滑直接关闭、快速上滑撑满。
        assertEquals(900f, twoDetentSettle(300f, 2000f, 900f))
        assertEquals(0f, twoDetentSettle(300f, -2000f, 900f))
    }

    @Test fun playerSegmentCorner() {
        assertEquals(28f, playerSegmentCornerDp(true))
        assertEquals(16f, playerSegmentCornerDp(false))
    }

    @Test fun interleavePlaylistsAlternates() {
        val a = listOf(Playlist(1, "a1"), Playlist(2, "a2"), Playlist(3, "a3"))
        val b = listOf(Playlist(4, "b1"))
        assertEquals(listOf(1L, 4L, 2L, 3L), interleavePlaylists(a, b).map { it.id })
        assertEquals(a, interleavePlaylists(a, emptyList()))
        assertEquals(b, interleavePlaylists(emptyList(), b))
    }
}
