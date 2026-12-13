package com.tokimusic.desktop.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
