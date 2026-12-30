package com.tokimusic.app.ui.theme

import android.os.Build
import io.github.ichiyotsu.codesign.blur.CodesignGaussianPreset
import io.github.ichiyotsu.codesign.blur.codesignGlassSurface
import com.tokimusic.app.data.GlassVisualization
import com.tokimusic.app.data.chromeVeilAlpha
import com.tokimusic.app.data.chromeBlurPreset
import com.tokimusic.app.data.miniPlayerChromeVeilAlpha
import com.tokimusic.app.data.smoothGlassMaskAlpha
import com.tokimusic.app.data.coveredChromeMaskAlpha
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeFeatureFlags
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazePerformanceMode
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/**
 * Capsule and title chrome follow TokiStudio 0.1.10.
 * [HazeInput.Backdrop] samples pixels already drawn in the window.
 * Light frost is a 16% warm dark wash then 46% white. Dark frost is 20% white.
 * Sampling unavailable: opaque surfaceContainer. No second opaque fill on
 * a frosted title. (0.1.21 第 4 项：玻璃关的实色预设——原 TokiUI 的
 * 莫奈悬浮底栏那套，含 3dp primary 描边——已整套删除，全应用只剩
 * 玻璃一条外观路径；这里的 opaque 分支只是采样不可用时的兜底。)
 *
 * 0.1.10 rewrote the scroll-title chip: the frost is ALWAYS on (the old
 * scroll-overlap reporting, which kept losing the blur on 0.1.7/0.1.8/0.1.9,
 * is deleted). Size-changing surfaces (nav capsule, title chips) sample from
 * the content source ([tokiContentGlass]) so the blur never black-edges
 * during a size animation; fixed-size surfaces keep [tokiGlass].
 */
@OptIn(ExperimentalHazeApi::class)
object TokiBlurCapability {
    init {
        HazeFeatureFlags.isPlatformBackdropEnabled = true
    }

    val canSampleInWindow: Boolean
        get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
}

// 大排查 D2/D3：tokiChrome / tokiContentChrome / tokiChromeStrong /
// tokiGlassStrong 无任何调用者，已删（导航胶囊在用下面的
// tokiContentChromeStrong；固定尺寸面走 tokiGlass）。
// 0.1.21 第 4 项：chromeBlurActive 已删——玻璃模糊开关删除后不再有
// 「设置 && 能力」的组合判断，各处直接看 TokiBlurCapability。
/** Global exterior chrome: graduated frost with the selected visualization-strength veil.
 * 0.1.18 第 22 项：回 0.1.15 的样子——0.1.17 第 4 项换的主题紫
 * TokiNavBar（#5C4861）撤掉。0.1.21 第 4 项：玻璃关的实色分支删除，
 * 本函数只剩玻璃配方；采样不可用时 Haze 样式自带 fallback 上色兜底。 */
@Composable
fun tokiContentChromeStrong(state: HazeState): Modifier {
    return Modifier.tokiChromeGlass(state)
}

object TokiGlassParams {
    /**
     * 全局唯一玻璃配方（2026-12-11 用户定调：以先前底栏效果为准，
     * 全 App 同步这一套）：32dp 模糊 + surfaceContainer veil +
     * tint（深色白 30%；浅色暖深 #2A2622 16% → 白 46%）+ 噪点
     * 0.02。底栏胶囊、MiniPlayer、悬浮标题栏、详情 chip、面板、
     * 搜索栏等所有玻璃表面共用，不再有 24dp 普通档 / 85dp 强档
     * 之分；主玻璃用可视化档位，详情页沿用 [veilAlpha]。
     */
    val blurRadius: Dp = 32.dp
    // Legacy detail/artwork tint strength. General chrome reads LocalGlassVisualization.
    const val veilAlpha: Float = GlassVisualization.LEGACY_DETAIL_VEIL_ALPHA
    const val noise: Float = 0.02f
    const val darkTintAlpha: Float = 0.30f

    // The panel still uses the 32dp chrome blur. Its content has a distinct
    // focal plane, with a tighter blur and more color without becoming opaque.
    val sheetCardBlurRadius: Dp = 18.dp
    const val sheetCardVeilLightAlpha: Float = 0.73f
    const val sheetCardVeilDarkAlpha: Float = 0.80f

    // 兼容旧命名：强档即全局档，数值与上面完全一致。
    val strongBlurRadius: Dp = blurRadius
    const val strongVeilAlpha: Float = veilAlpha
    const val strongDarkTintAlpha: Float = darkTintAlpha
    val miniPlayerBlurRadius: Dp = blurRadius

    fun tints(dark: Boolean, strength: Float = 1f): List<HazeColorEffect> = if (dark) {
        listOf(HazeColorEffect.tint(Color.White.copy(alpha = darkTintAlpha * strength)))
    } else {
        listOf(
            HazeColorEffect.tint(Color(0xFF2A2622).copy(alpha = 0.16f * strength)),
            HazeColorEffect.tint(Color.White.copy(alpha = 0.46f * strength)),
        )
    }

    fun strongTints(dark: Boolean): List<HazeColorEffect> = tints(dark)

    // 采样不可用时的兜底上色（与底栏原配方一致）。
    fun fallback(dark: Boolean, strength: Float = 1f): Color =
        if (dark) Color.Black.copy(alpha = maxOf(0.12f, 0.45f * strength))
        else Color.White.copy(alpha = maxOf(0.18f, 0.72f * strength))
}

internal fun tokiBlurStyle(
    dark: Boolean,
    fade: HazeProgressive? = null,
    strong: Boolean = false,
    preset: GlassVisualization? = null,
): HazeBlurStyle = HazeBlurStyle {
    // Detail/explicit legacy surfaces retain the 32dp recipe. Ordinary glass
    // scales both the radius and extra tint layers to avoid a milky low preset.
    val strength = preset?.tintScale ?: 1f
    blurEnabled(preset?.samplesBlur != false)
    blurRadius(preset?.blurRadiusDp?.dp ?: TokiGlassParams.blurRadius)
    noiseFactor(TokiGlassParams.noise)
    backgroundColor(Color.Transparent)
    colorEffects(TokiGlassParams.tints(dark, strength))
    fallbackColorEffect(HazeColorEffect.tint(TokiGlassParams.fallback(dark, strength)))
    if (fade != null) progressive(fade)
}

@Composable
fun Modifier.tokiGlass(state: HazeState): Modifier {
    val dark = LocalDarkTheme.current
    return hazeBlur(
        input = HazeInput.Backdrop(state),
        style = tokiBlurStyle(dark),
        performanceMode = HazePerformanceMode.Quality,
    )
}

/**
 * Content-source glass: same parameters as [tokiGlass] (radius/tint/fallback/
 * noise unchanged), only the input changes — [HazeInput.Sources] consumes the
 * `hazeSource` content root directly. For surfaces whose size animates (nav
 * capsule, title chips): platform window-background sampling black-edges or
 * drops out during the size animation; content-source sampling redraws through
 * Haze and stays complete. (The TokiUI blur ban covers the content-input
 * mode for navigation; `Sources` is the sanctioned 0.1.10 replacement.)
 */
@Composable
fun Modifier.tokiContentGlass(state: HazeState): Modifier {
    val dark = LocalDarkTheme.current
    return hazeBlur(
        input = HazeInput.Sources(state),
        style = tokiBlurStyle(dark),
        performanceMode = HazePerformanceMode.Quality,
    )
}

/** One bounded Gaussian source effect for every exterior chrome surface.
 * The neutral veil is applied only once; fallback is opaque and follows the same hue. */
private fun gaussianChromeStyle(
    preset: GlassVisualization,
    veil: Color,
    maskBrush: Brush? = null,
    maskVeil: Boolean = false,
): HazeBlurStyle = HazeBlurStyle {
    blurEnabled(preset.samplesBlur)
    blurRadius(preset.blurRadiusDp.dp)
    noiseFactor(0f)
    backgroundColor(Color.Transparent)
    colorEffects(if (maskVeil) listOf(HazeColorEffect.tint(veil.copy(alpha = preset.veilAlpha))) else emptyList())
    fallbackColorEffect(HazeColorEffect.tint(veil.copy(alpha = 1f)))
    // A single full Gaussian result is mixed back into the clear backdrop by this mask.
    if (maskBrush != null) mask(maskBrush)
}

@Composable
fun Modifier.tokiContentGlassStrong(
    state: HazeState,
    detailChrome: Boolean = false,
    fallbackVeil: Color? = null,
): Modifier {
    val preset = chromeBlurPreset(LocalGlassVisualization.current, detailChrome)
    if (!preset.samplesBlur) return this
    val veil = fallbackVeil ?: MaterialTheme.colorScheme.surfaceContainer
    val style = remember(preset, veil) { gaussianChromeStyle(preset, veil) }
    return hazeBlur(
        input = HazeInput.Sources(state),
        style = style,
        performanceMode = HazePerformanceMode.Balanced,
    )
}

/**
 * MiniPlayer 专用玻璃（0.1.18 第 25 项）：85dp 强模糊；Haze 样式
 * 本身仍不上色（colorEffects 为空、fallback 全透明）。0.1.19 第 5 项：
 * 纯模糊在完全黑色的背景上糊出来也是黑、MiniPlayer 看不见——在
 * 模糊之上叠一层动态底 [veil]（background 形式，与
 * tokiContentChromeStrong 的 veil 同款叠法）：基准 25% 深灰，按
 * 当前歌曲封面亮度动态提亮/加深（见 miniPlayerGlassVeil）。噪点与
 * 全应用玻璃同值 0.02（磨砂质感，不是上色）。0.1.21 第 4 项：玻璃
 * 关的实色回退已删，MiniPlayer 恒套这个 modifier。
 */
@Composable
fun Modifier.tokiContentGlassMiniPlayer(
    state: HazeState,
    veil: Color,
    detailChrome: Boolean = false,
): Modifier {
    val dark = LocalDarkTheme.current
    val tint = if (detailChrome) lerp(veil, Color.Black, if (dark) 0.15f else 0.07f) else veil
    val visualization = LocalGlassVisualization.current
    val backdrop = LocalCodesignBackdrops.current[state]
    if (backdrop != null) {
        val alpha = miniPlayerChromeVeilAlpha(visualization, detailChrome, themed = true)
        return codesignGlassSurface(backdrop, CodesignGaussianPreset(visualization.blurRadiusDp, alpha), tint)
    }
    return tokiContentGlassStrong(state, detailChrome = detailChrome, fallbackVeil = tint)
        .background(tint.copy(alpha = if (TokiBlurCapability.canSampleInWindow) miniPlayerChromeVeilAlpha(visualization, detailChrome, themed = true) else 1f))

}

/**
 * 全局玻璃 chrome（底栏同款）：统一模糊 + veil。veilColor 为空走
 * surfaceContainer，默认色罩随可视化档位，显式强度不变。
 * 调用方必须位于 hazeSource 子树之外（兄弟浮层），否则 hazeBlur
 * 被抑制只剩 veil 平涂。
 */
@Composable
fun Modifier.tokiChromeGlass(
    state: HazeState,
    veilColor: Color? = null,
    // Detail and special explicit surfaces preserve their established recipe.
    veilAlpha: Float? = null,
    detailChrome: Boolean = false,
    shape: Shape = androidx.compose.ui.graphics.RectangleShape,
): Modifier {
    val veil = veilColor ?: MaterialTheme.colorScheme.surfaceContainer
    val visualization = LocalGlassVisualization.current
    val resolvedAlpha = chromeVeilAlpha(visualization, detailChrome, veilAlpha)
    val backdrop = LocalCodesignBackdrops.current[state]
    if (backdrop != null) {
        return codesignGlassSurface(backdrop, CodesignGaussianPreset(visualization.blurRadiusDp, resolvedAlpha), veil, shape = shape)
    }
    return tokiContentGlassStrong(state, detailChrome, fallbackVeil = veil)
        .background(veil.copy(alpha = if (TokiBlurCapability.canSampleInWindow) resolvedAlpha else 1f))
}

object TokiGlassFade {
    val topFadeExtra: Dp = 24.dp
}

@Composable
fun Modifier.tokiGlassFade(
    state: HazeState,
    fadeFromTop: Boolean,
    detailChrome: Boolean = false,
    artworkSurface: Boolean = false,
    occupiedFraction: Float = 0f,
): Modifier {
    val preset = chromeBlurPreset(LocalGlassVisualization.current, detailChrome)
    val surface = MaterialTheme.colorScheme.surfaceContainer
    // Include the exact occupied edge as a stop: the complete header/filter
    // remains at full intensity and the fade starts strictly outside it.
    val covered = if (artworkSurface) 0f else occupiedFraction.coerceIn(0f, 1f)
    fun maskStops(color: Color): Array<Pair<Float, Color>> {
        val positions = (listOf(0f, 1f) + (0..8).map { i ->
            val fromEdge = covered + (1f - covered) * i / 8f
            if (fadeFromTop) fromEdge else 1f - fromEdge
        }).distinct().sorted()
        return positions.map { position ->
            position to color.copy(alpha = coveredChromeMaskAlpha(position, covered, fadeFromTop))
        }.toTypedArray()
    }
    val brush = remember(fadeFromTop, covered) { Brush.verticalGradient(*maskStops(Color.Black)) }
    if (artworkSurface && (!preset.samplesBlur || !TokiBlurCapability.canSampleInWindow)) return this
    if (!preset.samplesBlur || !TokiBlurCapability.canSampleInWindow) {
        // No sampling in the solid preset; keep the same measured edge fade.
        return background(Brush.verticalGradient(*maskStops(surface)))
    }
    val style = remember(preset, surface, brush, artworkSurface) {
        if (artworkSurface) HazeBlurStyle {
            // Artwork keeps its own themed gradient and existing current-window backdrop.
            blurEnabled(true)
            blurRadius(preset.blurRadiusDp.dp)
            backgroundColor(Color.Transparent)
            colorEffects(emptyList())
            fallbackColorEffect(null)
            mask(brush)
        } else gaussianChromeStyle(preset, surface, maskBrush = brush, maskVeil = true)
    }
    return hazeBlur(
        input = if (artworkSurface) HazeInput.Backdrop(state) else HazeInput.Sources(state),
        style = style,
        performanceMode = HazePerformanceMode.Balanced,
    )
}

/** Codesign 2026-12-30.1: one subdued, neutral rim; no lens glow or paired strokes. */
@Composable
fun Modifier.tokiChromeRim(shape: Shape): Modifier {
    val dark = LocalDarkTheme.current
    return border(
        CodesignChromeEdge.rimWidthDp.dp,
        MaterialTheme.colorScheme.onSurface.copy(alpha = CodesignChromeEdge.rimAlpha(dark)),
        shape,
    )
}

/**
 * Scroll title / back chip. TokiStudio 0.1.10: the frost is ALWAYS on — no
 * scroll reporting, no cover animation. Frosted: content-source glass + a
 * a level-scaled surfaceContainer veil + a 1dp outlineVariant stroke so the chip reads
 * on any background. Sampling unavailable (or no haze state): opaque
 * surfaceContainer at the veil alpha. 0.1.21 第 4 项：原「未磨砂 =
 * 实色 + 3dp primary 描边」的实色预设分支已删（描边常量随之删除）。
 *
 * [strong]：悬浮标题与底栏同配方，普通色罩与模糊随档位，详情沿用原配方。
 */
@Composable
fun TokiScrollChipBackdrop(
    shape: Shape,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    strong: Boolean = false,
    // 详情页封面主题色：非空时 veil 换主题色相（保留详情 45%，
    // 模糊照常真采样，不再是实色块）。
    overrideColor: Color? = null,
    detailEdgeColor: Color? = null,
    veilAlpha: Float? = null,
    detailChrome: Boolean = overrideColor != null || detailEdgeColor != null,
) {
    val scheme = MaterialTheme.colorScheme
    val resolvedAlpha = chromeVeilAlpha(
        LocalGlassVisualization.current,
        detailChrome = detailChrome,
        explicitAlpha = veilAlpha,
    )
    val frosted = TokiBlurCapability.canSampleInWindow
    val veilColor = overrideColor ?: scheme.surfaceContainer
    Box(
        modifier
            .clip(shape)
            .then(
                if (frosted && hazeState != null) {
                    Modifier.tokiChromeGlass(hazeState, veilColor, resolvedAlpha, detailChrome = detailChrome)
                } else {
                    Modifier.background(veilColor.copy(alpha = 1f))
                },
            )
            .tokiChromeRim(shape),
    )
}

/** Use before shape clipping; avoid stacking a second shadow on a floating surface. */
@Composable
fun Modifier.tokiSolidChromeShadow(
    shape: Shape,
    detailChrome: Boolean = false,
    alreadyShadowed: Boolean = false,
): Modifier =
    if (alreadyShadowed) this else tokiFaintShadow(1f, shape)

/** Detail and regular chrome share exactly the same neutral shadow. */
@Composable
fun Modifier.tokiFaintShadow(alpha: Float, shape: Shape, detailChrome: Boolean = false): Modifier {
    val a = alpha.coerceIn(0f, 1f)
    if (a <= 0.001f) return this
    val dark = LocalDarkTheme.current
    return shadow(
        elevation = (CodesignChromeEdge.shadowDp(dark) * a).dp,
        shape = shape,
        clip = false,
        ambientColor = Color.Black.copy(alpha = CodesignChromeEdge.shadowAmbientAlpha * a),
        spotColor = Color.Black.copy(alpha = CodesignChromeEdge.shadowSpotAlpha * a),
    )
}

@Composable
fun tokiFaintShadowModifier(alpha: Float, shape: Shape, detailChrome: Boolean = false): Modifier =
    Modifier.tokiFaintShadow(alpha, shape, detailChrome)

/**
 * 详情页模板的页内 HazeState（2026-12-11 第 11 项）：详情页渐变
 * 背景在 DetailScaffold 内注册为 source，播放行/行内展开色块等
 * 内容玻璃经此采样背景真模糊（veil = 莫奈主题色 α0.45）。
 * null = 不在详情模板内，调用方回退同色半透明 veil。
 */
val LocalDetailHazeState = androidx.compose.runtime.compositionLocalOf<dev.chrisbanes.haze.HazeState?> { null }

/** DetailScaffold's conditional modifier keeps its legacy/default or explicit veil unchanged. */
@Composable
fun tokiChromeGlassModifier(
    state: dev.chrisbanes.haze.HazeState,
    veilColor: Color? = null,
    veilAlpha: Float = TokiGlassParams.veilAlpha,
): Modifier = Modifier.tokiChromeGlass(state, veilColor, veilAlpha, detailChrome = true)

/** Floating sheets use the bottom bar's content-source frost, not a second blur recipe. */
@Composable
fun tokiSheetGlassModifier(state: HazeState, pageTint: Color? = null): Modifier =
    Modifier.tokiChromeGlass(state, veilColor = pageTint)

/** Only quick sheet entrances postpone their secondary blur passes. */
internal val LocalSheetCardBlurEnabled = compositionLocalOf { true }

/** A separately frosted card: real source blur, theme glaze, and a fine rounded edge. */
@Composable
fun Modifier.tokiSheetButtonGlass(
    state: HazeState,
    veilColor: Color,
    shape: Shape,
): Modifier {
    val dark = LocalDarkTheme.current
    val preset = LocalGlassVisualization.current
    val opacity = if (!preset.samplesBlur) 1f else if (dark) TokiGlassParams.sheetCardVeilDarkAlpha else TokiGlassParams.sheetCardVeilLightAlpha
    // Keep the song/panel hue; move only its tone toward the theme surface
    // so the ink stays readable even over near-white or near-black artwork.
    val glaze = lerp(veilColor, if (dark) Color.Black else Color.White, if (dark) 0.28f else 0.08f)
    val blur = if (LocalSheetCardBlurEnabled.current && preset.samplesBlur) {
        val style = remember(glaze, preset) {
            HazeBlurStyle {
                blurEnabled(true)
                blurRadius(preset.blurRadiusDp.dp)
                noiseFactor(TokiGlassParams.noise)
                backgroundColor(Color.Transparent)
                colorEffects(emptyList())
                fallbackColorEffect(HazeColorEffect.tint(glaze))
            }
        }
        Modifier.hazeBlur(
            input = HazeInput.Sources(state),
            style = style,
            performanceMode = HazePerformanceMode.Quality,
        )
    } else Modifier
    return clip(shape)
        .then(blur)
        .background(glaze.copy(alpha = opacity))
        .tokiChromeRim(shape)
}

/** Theme roles used by content cards and their interactive accents. */
data class TokiSheetGlassStyle(
    val hazeState: HazeState,
    val veilColor: Color,
    val accentColor: Color,
    val accentOnColor: Color,
    val contentColor: Color,
)

/** 当前面板的按钮主题；null = 不在两档面板内，组件走原口径。 */
val LocalTokiSheetGlass = compositionLocalOf<TokiSheetGlassStyle?> { null }
