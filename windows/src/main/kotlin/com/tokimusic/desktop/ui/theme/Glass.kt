package com.tokimusic.desktop.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * Desktop glass — single-source recipe aligned with Android
 * ui/theme/Glass.kt TokiGlassParams (2026-12-11 全局统一口径):
 * 32dp blur equivalent + surfaceContainer veil alpha 0.45 + tint
 * (dark: white 30%; light: warm dark #2A2622 16% then white 46%)
 * + 1dp outlineVariant border at 45%.
 *
 * Compose Desktop has no portable backdrop sampling (no Haze), so each
 * glass surface is drawn as the flat composite of the SAME layers over
 * the page colour. Over the solid page colour this is the exact settled
 * colour of Android's stack; over page content it is the documented
 * approximation. There is no regular/strong tier any more — [strong]
 * parameters on the entry points below are kept only so existing call
 * sites compile unchanged; both tiers resolve to this one recipe.
 * Theme-coloured glass only swaps the veil hue (see [glassVeilColor]),
 * the alpha stays [TokiGlassParams.veilAlpha]; the detail song-list
 * backing is the one sanctioned exception at
 * [TokiGlassParams.detailListVeilAlpha].
 */
object TokiGlassParams {
    /** Android blur radius; desktop has no sampler, kept as the recipe's identity. */
    val blurRadius = 32.dp
    const val veilAlpha: Float = 0.45f
    const val noise: Float = 0.02f
    const val darkTintAlpha: Float = 0.30f
    const val lightWarmTintAlpha: Float = 0.16f
    const val lightWhiteTintAlpha: Float = 0.46f
    const val borderAlpha: Float = 0.45f

    /** 详情页歌曲列表底磨砂（更透）：主题色 veil alpha 0.26。 */
    const val detailListVeilAlpha: Float = 0.26f

    /**
     * 两档面板（「更多」/「我的」，批次 B 第 7/8 项）专用档：模糊
     * 降到全局一半 16dp（桌面无采样，数值作配方标识）、底色改黑色
     * 且更实（黑 veil 0.80）；按钮底同档 + 主题色 veil 0.55。
     * 面板恒黑底，内容恒深色系（[TokiDarkSheetTheme]）。
     */
    val sheetBlurRadius = 16.dp
    const val sheetBlackVeilAlpha: Float = 0.80f
    const val sheetButtonVeilAlpha: Float = 0.55f

    // 兼容旧命名：强档即全局档，数值与上面完全一致。
    const val strongVeilAlpha: Float = veilAlpha
    const val strongDarkTintAlpha: Float = darkTintAlpha
}

/** Alpha-composite [front] over [back] (both straight-alpha colours). */
fun compositeOver(front: Color, back: Color): Color {
    val a = front.alpha + back.alpha * (1f - front.alpha)
    if (a <= 0f) return Color.Transparent
    fun ch(f: Float, b: Float) = (f * front.alpha + b * back.alpha * (1f - front.alpha)) / a
    return Color(ch(front.red, back.red), ch(front.green, back.green), ch(front.blue, back.blue), a)
}

/**
 * The settled colour of a chrome glass surface over [backdrop] (pure,
 * tested): tint layers first, then the veil at [veilAlpha]. [veilColor]
 * is surfaceContainer for neutral glass or the cover theme colour for
 * themed glass — only the hue changes, never the alpha.
 */
fun glassVeilColor(
    dark: Boolean,
    backdrop: Color,
    veilColor: Color,
    veilAlpha: Float = TokiGlassParams.veilAlpha,
): Color {
    var c = backdrop
    c = if (dark) {
        compositeOver(Color.White.copy(alpha = TokiGlassParams.darkTintAlpha), c)
    } else {
        c = compositeOver(Color(0xFF2A2622).copy(alpha = TokiGlassParams.lightWarmTintAlpha), c)
        compositeOver(Color.White.copy(alpha = TokiGlassParams.lightWhiteTintAlpha), c)
    }
    return compositeOver(veilColor.copy(alpha = veilAlpha), c)
}

/** Back-compat entry: [strong] no longer selects a tier (one recipe). */
fun glassChipColor(strong: Boolean, dark: Boolean, backdrop: Color, surfaceContainer: Color): Color =
    glassVeilColor(dark, backdrop, surfaceContainer)

/**
 * Android TokiScrollChipBackdrop, desktop form: nav capsule, title chips,
 * back chip and glass icon buttons. [overrideColor] swaps the veil hue
 * to a cover theme colour (detail pages); alpha stays the global 0.45.
 */
@Composable
fun TokiGlassBackdrop(
    shape: Shape,
    modifier: Modifier = Modifier,
    strong: Boolean = false,
    backdrop: Color = tokiPageColor(),
    overrideColor: Color? = null,
    veilAlpha: Float = TokiGlassParams.veilAlpha,
) {
    val scheme = MaterialTheme.colorScheme
    val dark = LocalDarkTheme.current
    Box(
        modifier
            .clip(shape)
            .background(glassVeilColor(dark, backdrop, overrideColor ?: scheme.surfaceContainer, veilAlpha))
            .border(1.dp, scheme.outlineVariant.copy(alpha = TokiGlassParams.borderAlpha), shape),
    )
}

/**
 * MiniPlayer / panel glass (Android tokiContentGlassMiniPlayer): blur
 * with no tint + the dynamic [veil] over it. Desktop: the veil
 * composited over the page colour.
 */
@Composable
fun MiniPlayerGlassBackdrop(
    shape: Shape,
    veil: Color,
    modifier: Modifier = Modifier,
    backdrop: Color = tokiPageColor(),
) {
    Box(
        modifier
            .clip(shape)
            .background(compositeOver(veil, backdrop)),
    )
}

/**
 * 极淡阴影边缘（Android tokiFaintShadow，批次 A 第 4 项）：详情页
 * MiniPlayer 与滚动后的顶栏悬浮件用——3dp elevation + 低 alpha
 * spot/ambient 黑。alpha 0→1 平滑驱动；0 时不挂 shadow 节点。
 * 须挂在 clip 之前（shadow 按 shape 绘制、clip=false 不裁自身）。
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
 * 两档面板本体合成色（Android tokiSheetGlass 的桌面合成）：16dp
 * 模糊采样层等价为黑 tint 0.55 压在背板色上，再叠黑 veil 0.80。
 * 参数全程恒定，拖拽/撑满期间不随 offset 变化。
 */
fun sheetGlassColor(backdrop: Color): Color =
    compositeOver(
        Color.Black.copy(alpha = TokiGlassParams.sheetBlackVeilAlpha),
        compositeOver(Color.Black.copy(alpha = 0.55f), backdrop),
    )

/**
 * 面板内按钮/卡片主题玻璃合成色（Android tokiSheetButtonGlass）：
 * 黑 tint 0.45 压背板 + 主题色 veil 0.55，白字深浅模式都可读。
 */
fun sheetButtonGlassColor(veilColor: Color, backdrop: Color): Color =
    compositeOver(
        veilColor.copy(alpha = TokiGlassParams.sheetButtonVeilAlpha),
        compositeOver(Color.Black.copy(alpha = 0.45f), backdrop),
    )

/** 面板按钮主题（Android TokiSheetGlassStyle，桌面无 hazeState）。 */
data class TokiSheetGlassStyle(
    val veilColor: Color,
    val accentColor: Color,
    val accentOnColor: Color,
    val contentColor: Color,
    /** 合成背板色（面板打开时页面底色，打开前捕获）。 */
    val backdrop: Color,
)

/** 当前面板的按钮主题；null = 不在两档面板内，组件走原口径。 */
val LocalTokiSheetGlass = compositionLocalOf<TokiSheetGlassStyle?> { null }

/**
 * 两档面板内容主题（批次 B 第 7/8 项）：面板恒黑底，内容恒深色
 * 系——深色 ColorScheme + LocalDarkTheme=true + 白内容色。字体/
 * 形状沿用外层，只换色板；面板内弹窗同属深色系。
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
            colorScheme = tokiDarkColorScheme(),
            typography = MaterialTheme.typography,
            shapes = MaterialTheme.shapes,
            content = content,
        )
    }
}
