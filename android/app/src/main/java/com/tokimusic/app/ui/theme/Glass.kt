package com.tokimusic.app.ui.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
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
/** 全局 chrome 玻璃：32dp 模糊 + 45% veil，即先前底栏配方，全 App 同步。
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
     * 全 App 同步这一套）：32dp 模糊 + surfaceContainer veil 45% +
     * tint（深色白 30%；浅色暖深 #2A2622 16% → 白 46%）+ 噪点
     * 0.02。底栏胶囊、MiniPlayer、悬浮标题栏、详情 chip、面板、
     * 搜索栏等所有玻璃表面共用，不再有 24dp 普通档 / 85dp 强档
     * 之分；主题色玻璃只换 veil 色相，强度仍为 [veilAlpha]。
     */
    val blurRadius: Dp = 32.dp
    const val veilAlpha: Float = 0.45f
    const val noise: Float = 0.02f
    const val darkTintAlpha: Float = 0.30f

    /**
     * 两档面板（播放页「更多」/「我的」，2026-12-13 批次 B 第 7/8 项）
     * 专用档：模糊降到全局一半 16dp、底色改黑色且更实（黑 veil
     * 0.80，旧口径主题 veil 0.45），滑动全程参数恒定不跳变。
     * 面板恒黑底，故内容恒走深色系（见 [TokiDarkSheetTheme]），
     * 浅色模式也不出现浅底浅字。按钮底同 16dp 模糊 + 封面主题
     * 色 veil 0.55（深色系容器，压黑底可读）。
     */
    val sheetBlurRadius: Dp = 16.dp
    const val sheetBlackVeilAlpha: Float = 0.80f
    const val sheetButtonVeilAlpha: Float = 0.55f

    // 兼容旧命名：强档即全局档，数值与上面完全一致。
    val strongBlurRadius: Dp = blurRadius
    const val strongVeilAlpha: Float = veilAlpha
    const val strongDarkTintAlpha: Float = darkTintAlpha
    val miniPlayerBlurRadius: Dp = blurRadius

    fun tints(dark: Boolean): List<HazeColorEffect> = if (dark) {
        listOf(HazeColorEffect.tint(Color.White.copy(alpha = darkTintAlpha)))
    } else {
        listOf(
            HazeColorEffect.tint(Color(0xFF2A2622).copy(alpha = 0.16f)),
            HazeColorEffect.tint(Color.White.copy(alpha = 0.46f)),
        )
    }

    fun strongTints(dark: Boolean): List<HazeColorEffect> = tints(dark)

    // 采样不可用时的兜底上色（与底栏原配方一致）。
    fun fallback(dark: Boolean): Color =
        if (dark) Color.Black.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.72f)
}

internal fun tokiBlurStyle(dark: Boolean, fade: HazeProgressive? = null, strong: Boolean = false): HazeBlurStyle = HazeBlurStyle {
    // strong 参数保留兼容旧调用方：全局只有一套配方，强弱无别。
    blurEnabled(true)
    blurRadius(TokiGlassParams.blurRadius)
    noiseFactor(TokiGlassParams.noise)
    backgroundColor(Color.Transparent)
    colorEffects(TokiGlassParams.tints(dark))
    fallbackColorEffect(HazeColorEffect.tint(TokiGlassParams.fallback(dark)))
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

/** 加强档内容源玻璃（底栏/悬浮标题，见 [TokiGlassParams]）。 */
@Composable
fun Modifier.tokiContentGlassStrong(state: HazeState): Modifier {
    val dark = LocalDarkTheme.current
    return hazeBlur(
        input = HazeInput.Sources(state),
        style = tokiBlurStyle(dark, strong = true),
        performanceMode = HazePerformanceMode.Quality,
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
fun Modifier.tokiContentGlassMiniPlayer(state: HazeState, veil: Color): Modifier {
    val dark = LocalDarkTheme.current
    return hazeBlur(
        input = HazeInput.Sources(state),
        style = tokiBlurStyle(dark),
        performanceMode = HazePerformanceMode.Quality,
    ).background(veil.copy(alpha = TokiGlassParams.veilAlpha))
}

/**
 * 全局玻璃 chrome（底栏同款）：统一模糊 + veil。veilColor 为空走
 * surfaceContainer，主题色玻璃传主题色（只换色相、强度恒 45%）。
 * 调用方必须位于 hazeSource 子树之外（兄弟浮层），否则 hazeBlur
 * 被抑制只剩 veil 平涂。
 */
@Composable
fun Modifier.tokiChromeGlass(
    state: HazeState,
    veilColor: Color? = null,
    // 2026-12-13 第 2 项：个别表面需要更透的磨砂（详情页歌曲
    // 列表底）时下调 veil 浓度；默认仍是全局 45% 口径。
    veilAlpha: Float = TokiGlassParams.veilAlpha,
): Modifier {
    val veil = veilColor ?: MaterialTheme.colorScheme.surfaceContainer
    return tokiContentGlassStrong(state).background(veil.copy(alpha = veilAlpha))
}

object TokiGlassFade {
    val topFadeExtra: Dp = 56.dp
}

@Composable
fun Modifier.tokiGlassFade(state: HazeState, fadeFromTop: Boolean): Modifier {
    val dark = LocalDarkTheme.current
    val fade = if (fadeFromTop) {
        HazeProgressive.LinearGradient(
            start = Offset(0f, 0f), startIntensity = 1f,
            end = Offset(0f, 1f), endIntensity = 0f,
        )
    } else {
        HazeProgressive.LinearGradient(
            start = Offset(0f, 0f), startIntensity = 0f,
            end = Offset(0f, 1f), endIntensity = 1f,
        )
    }
    return hazeBlur(
        input = HazeInput.Backdrop(state),
        style = tokiBlurStyle(dark, fade),
        performanceMode = HazePerformanceMode.Quality,
    )
}

/**
 * Scroll title / back chip. TokiStudio 0.1.10: the frost is ALWAYS on — no
 * scroll reporting, no cover animation. Frosted: content-source glass + a
 * 24% surfaceContainer veil + a 1dp outlineVariant stroke so the chip reads
 * on any background. Sampling unavailable (or no haze state): opaque
 * surfaceContainer at the veil alpha. 0.1.21 第 4 项：原「未磨砂 =
 * 实色 + 3dp primary 描边」的实色预设分支已删（描边常量随之删除）。
 *
 * [strong]（第二轮第 1/3 项）：悬浮标题与底栏同配方——32dp 模糊 + 45% veil。
 */
@Composable
fun TokiScrollChipBackdrop(
    shape: Shape,
    modifier: Modifier = Modifier,
    hazeState: HazeState? = null,
    strong: Boolean = false,
    // 详情页封面主题色：非空时 veil 换主题色相（强度仍全局 45%，
    // 模糊照常真采样，不再是实色块）。
    overrideColor: Color? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val frosted = TokiBlurCapability.canSampleInWindow
    val veilColor = overrideColor ?: scheme.surfaceContainer
    Box(
        modifier
            .clip(shape)
            .then(
                if (frosted && hazeState != null) {
                    Modifier.tokiChromeGlass(hazeState, veilColor)
                        .border(1.dp, scheme.outlineVariant.copy(alpha = 0.45f), shape)
                } else {
                    Modifier.background(veilColor.copy(alpha = TokiGlassParams.veilAlpha))
                        .border(1.dp, scheme.outlineVariant.copy(alpha = 0.45f), shape)
                },
            ),
    )
}

/**
 * 极淡阴影边缘（2026-12-13 批次 A 第 4 项，用户原话「一点点哦」）：
 * 详情页 MiniPlayer 与滚动后的顶栏悬浮件（返回/标题/收藏/关注）
 * 用——3dp elevation + 低 alpha spot/ambient 黑，只给玻璃件一圈
 * 可辨的边缘、不做投影感。[alpha] 0→1 平滑驱动（顶栏随离顶状态
 * 淡入、回顶淡出；MiniPlayer 在详情页恒 1）。alpha=0 时不挂
 * shadow 节点，静止在顶部与改前一字不变。须挂在 clip 之前
 * （shadow 按 [shape] 绘制、clip=false 不裁自身）。
 */
fun Modifier.tokiFaintShadow(alpha: Float, shape: Shape): Modifier {
    val a = alpha.coerceIn(0f, 1f)
    if (a <= 0.001f) return this
    return shadow(
        elevation = (3f * a).dp,
        shape = shape,
        clip = false,
        ambientColor = Color.Black.copy(alpha = 0.10f * a),
        spotColor = Color.Black.copy(alpha = 0.16f * a),
    )
}

/** [tokiFaintShadow] 的函数式入口（条件拼 modifier 时用）。 */
fun tokiFaintShadowModifier(alpha: Float, shape: Shape): Modifier =
    Modifier.tokiFaintShadow(alpha, shape)

/**
 * 详情页模板的页内 HazeState（2026-12-11 第 11 项）：详情页渐变
 * 背景在 DetailScaffold 内注册为 source，播放行/行内展开色块等
 * 内容玻璃经此采样背景真模糊（veil = 莫奈主题色 α0.45）。
 * null = 不在详情模板内，调用方回退同色半透明 veil。
 */
val LocalDetailHazeState = androidx.compose.runtime.compositionLocalOf<dev.chrisbanes.haze.HazeState?> { null }

/** [tokiChromeGlass] 的函数式入口（条件拼 modifier 时用）。 */
@Composable
fun tokiChromeGlassModifier(
    state: dev.chrisbanes.haze.HazeState,
    veilColor: Color? = null,
    veilAlpha: Float = TokiGlassParams.veilAlpha,
): Modifier = Modifier.tokiChromeGlass(state, veilColor, veilAlpha)

/** 两档面板玻璃样式（批次 B 第 7 项）：16dp 模糊 + 黑 tint + 黑 veil。 */
internal fun tokiSheetBlurStyle(): HazeBlurStyle = HazeBlurStyle {
    blurEnabled(true)
    blurRadius(TokiGlassParams.sheetBlurRadius)
    noiseFactor(TokiGlassParams.noise)
    backgroundColor(Color.Transparent)
    colorEffects(listOf(HazeColorEffect.tint(Color.Black.copy(alpha = 0.55f))))
    fallbackColorEffect(HazeColorEffect.tint(Color.Black.copy(alpha = 0.92f)))
}

/**
 * 两档面板本体背景（「更多」/「我的」共用）：采样根 hazeSource 的
 * 16dp 真模糊 + 黑色底（veil 0.80）。参数全程恒定，拖拽/撑满
 * 期间不随 offset 变化。调用方须在 hazeSource 子树之外。
 */
@Composable
fun Modifier.tokiSheetGlass(state: HazeState): Modifier =
    hazeBlur(
        input = HazeInput.Sources(state),
        style = tokiSheetBlurStyle(),
        performanceMode = HazePerformanceMode.Quality,
    ).background(Color.Black.copy(alpha = TokiGlassParams.sheetBlackVeilAlpha))

/** [tokiSheetGlass] 的函数式入口。 */
@Composable
fun tokiSheetGlassModifier(state: HazeState): Modifier = Modifier.tokiSheetGlass(state)

/**
 * 面板内按钮/卡片的主题玻璃（批次 B 第 7 项）：同 16dp 模糊采样
 * 根源，veil 换封面主题色（深色系容器）0.55；黑 tint 0.45 压住
 * 浅色页背板，保证白字在深浅模式下都可读（不浅底浅字）。
 */
@Composable
fun Modifier.tokiSheetButtonGlass(state: HazeState, veilColor: Color): Modifier =
    hazeBlur(
        input = HazeInput.Sources(state),
        style = HazeBlurStyle {
            blurEnabled(true)
            blurRadius(TokiGlassParams.sheetBlurRadius)
            noiseFactor(TokiGlassParams.noise)
            backgroundColor(Color.Transparent)
            colorEffects(listOf(HazeColorEffect.tint(Color.Black.copy(alpha = 0.45f))))
            fallbackColorEffect(HazeColorEffect.tint(Color.Black.copy(alpha = 0.85f)))
        },
        performanceMode = HazePerformanceMode.Quality,
    ).background(veilColor.copy(alpha = TokiGlassParams.sheetButtonVeilAlpha))

/**
 * 面板按钮主题（批次 B 第 7/8 项）：由面板调用方按封面色生成
 * （深色系，见 detailCoverTheme lightMode=false；无封面语境时
 * 调用方给全局中性深色）。[veilColor] 是卡片/按钮底色相，
 * [accentColor]/[accentOnColor] 给开关开态/滑杆等强调件，
 * [contentColor] 与 veil 成对（浅字）。
 */
data class TokiSheetGlassStyle(
    val hazeState: HazeState,
    val veilColor: Color,
    val accentColor: Color,
    val accentOnColor: Color,
    val contentColor: Color,
)

/** 当前面板的按钮主题；null = 不在两档面板内，组件走原口径。 */
val LocalTokiSheetGlass = compositionLocalOf<TokiSheetGlassStyle?> { null }

/**
 * 两档面板内容主题（批次 B 第 7/8 项）：面板恒黑底，内容恒深色
 * 系——深色 ColorScheme + LocalDarkTheme=true + 白内容色，深浅
 * 应用模式下文字/开关/卡片都成对可读。字体/形状沿用外层主题，
 * 只换色板。面板内弹窗（登录/确认）同属深色系，与面板一致。
 */
@Composable
fun TokiDarkSheetTheme(
    style: TokiSheetGlassStyle,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(
        LocalDarkTheme provides true,
        LocalContentColor provides Color.White,
        LocalTokiSheetGlass provides style,
    ) {
        MaterialTheme(
            colorScheme = tokiMusicColorScheme(),
            typography = MaterialTheme.typography,
            shapes = MaterialTheme.shapes,
            content = content,
        )
    }
}
