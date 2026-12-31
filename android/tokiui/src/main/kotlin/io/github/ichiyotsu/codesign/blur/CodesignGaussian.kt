package io.github.ichiyotsu.codesign.blur

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.haooz.nexioui.progressiveblurtopbar.ProgressiveBlurTopBar
import com.haooz.softglass.backdrop.GlassBackdrop
import com.haooz.softglass.backdrop.GlassEffectScope
import com.haooz.softglass.backdrop.backdrops.LayerBackdrop
import com.haooz.softglass.backdrop.backdrops.layerBackdrop
import com.haooz.softglass.backdrop.backdrops.rememberLayerBackdrop
import com.haooz.softglass.backdrop.drawBackdrop
import com.haooz.softglass.backdrop.effects.blur
import com.haooz.softglass.platform.isRenderEffectSupported
import com.haooz.softglass.platform.isRuntimeShaderSupported

/**
 * Codesign-owned adapter; renderer from the separately Apache-2.0 licensed
 * Canvas Test.11 renderer subtree; NexioUI 0.2.2 for the native top haze band.
 * See README and renderer/LICENSE. No AGPL application source copied.
 */
data class CodesignGaussianPreset(val blurDp: Int, val veilAlpha: Float) {
    companion object {
        fun forPercent(percent: Int): CodesignGaussianPreset = when (percent) {
            25 -> CodesignGaussianPreset(16, .2125f)
            75 -> CodesignGaussianPreset(48, .6375f)
            100 -> CodesignGaussianPreset(0, 1f)
            else -> CodesignGaussianPreset(32, .425f)
        }
    }
    val samplesBlur: Boolean get() = blurDp > 0
}

enum class CodesignChromeEdge { Top, Bottom }

val LocalCodesignBackdrop = compositionLocalOf<LayerBackdrop?> { null }

@Composable
fun rememberCodesignBackdrop(): LayerBackdrop = rememberLayerBackdrop()

/**
 * Put this once on the full, opaque BODY sibling, before its background.
 * The chrome must be in later siblings, never descendants of the source.
 * Always record on actual draw by default so image/text/scroll changes cannot
 * leave stale pixels. Set a stable recordKey and a draw-time mustRecord
 * predicate if the caller can account for all subsequent content updates.
 */
fun Modifier.codesignBackdropSource(
    backdrop: LayerBackdrop,
    recordKey: Any? = null,
    mustRecord: (() -> Boolean)? = null,
    alwaysRecord: Boolean = mustRecord == null,
): Modifier = layerBackdrop(backdrop, recordKey = recordKey, mustRecord = mustRecord, alwaysRecord = alwaysRecord)

/**
 * Shared capsule surface (same SoftGlass Gaussian draw path and preset as
 * Canvas Test.11). Callers retain their own rim, shadow and clip. The veil is
 * emitted once in the sampled surface; no second opaque background overlay.
 */
@Composable
fun Modifier.codesignGlassSurface(
    backdrop: GlassBackdrop?,
    preset: CodesignGaussianPreset,
    veil: Color,
    shape: Shape = RectangleShape,
    canSample: Boolean = true,
    sampleBackdrop: Boolean = true,
    fallback: Color = veil,
): Modifier {
    if (backdrop == null || !preset.samplesBlur || !canSample || !isRenderEffectSupported()) {
        return background(fallback.copy(alpha = 1f), shape)
    }
    if (!sampleBackdrop) return background(veil.copy(alpha = preset.veilAlpha.coerceIn(0f, 1f)), shape)
    val shapeProvider = remember(shape) { { shape } }
    val effects: GlassEffectScope.() -> Unit = remember(preset.blurDp) {
        { blur(preset.blurDp.dp.toPx()) }
    }
    val surface: DrawScope.() -> Unit = remember(veil, preset.veilAlpha) {
        { drawRect(veil.copy(alpha = preset.veilAlpha.coerceIn(0f, 1f))) }
    }
    return drawBackdrop(
        backdrop = backdrop,
        shape = shapeProvider,
        effects = effects,
        shadow = null,
        onDrawSurface = surface,
        melt = false,
        pressLight = null,
    )
}

/** Full opacity at the occupied edge then a smooth transition to clear. */
fun codesignCoveredMaskAlpha(position: Float, coverage: Float, edge: CodesignChromeEdge): Float {
    val covered = if (coverage.isFinite()) coverage.coerceIn(0f, 1f) else 0f
    val distance = (if (edge == CodesignChromeEdge.Top) position else 1f - position).coerceIn(0f, 1f)
    if (distance <= covered || covered >= 1f) return 1f
    val t = ((distance - covered) / (1f - covered)).coerceIn(0f, 1f)
    return 1f - t * t * (3f - 2f * t)
}

fun codesignChromeCoverage(occupiedPx: Float, totalPx: Float): Float =
    if (totalPx.isFinite() && totalPx > 0f && occupiedPx.isFinite()) (occupiedPx / totalPx).coerceIn(0f, 1f) else 0f

private fun progressiveBrush(coverage: Float, edge: CodesignChromeEdge, color: Color): Brush {
    val c = if (coverage.isFinite()) coverage.coerceIn(0f, 1f) else 0f
    val positions = (listOf(0f, 1f) + (0..12).map {
        val p = c + (1f - c) * it / 12f
        if (edge == CodesignChromeEdge.Top) p else 1f - p
    }).distinct().sorted()
    return Brush.verticalGradient(*positions.map {
        it to color.copy(alpha = codesignCoveredMaskAlpha(it, c, edge))
    }.toTypedArray())
}

/**
 * Progressive root chrome. Top defaults to the exact Test.11 main-screen
 * Nexio native two-pass COUI blur (misnamed useFakeProgressiveBlur; real
 * sampled variable-radius Gaussian, not merely a translucent fill).
 * An explicit detail=true opts into the library AGSL branch; Test.11 defaults
 * to the native COUI branch for both main and detail through its theme. The bottom and optional
 * measured coverage extension mask one sampled Gaussian surface; foreground
 * widgets are siblings of the effect, so text/icons never blur or fade.
 *
 * A null source, disabled sampling or 100% solid selects a no-sampling
 * surface fade. Use artwork chrome separately, not this global backdrop.
 */
@Composable
fun CodesignProgressiveBar(
    backdrop: GlassBackdrop?,
    height: Dp,
    tint: Color,
    modifier: Modifier = Modifier,
    edge: CodesignChromeEdge = CodesignChromeEdge.Top,
    preset: CodesignGaussianPreset = CodesignGaussianPreset.forPercent(50),
    canSample: Boolean = true,
    detail: Boolean = false,
    coverage: Float = 0f,
    nativeTop: Boolean = true,
    tintIntensity: Float = .12f,
    sampleTrack: () -> Float = { 0f },
    resampleKey: Int = 0,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val sampled = backdrop != null && preset.samplesBlur && canSample && isRenderEffectSupported()
    val boundedHeight = height.coerceAtLeast(1.dp)
    Box(modifier = modifier) {
        // Nexio COUI uses RuntimeShader and would otherwise draw no top effect on Android 12/12L.
        // The same recorded Gaussian + progressive mask is available through RenderEffect on API 31–32.
        if (sampled && backdrop != null && edge == CodesignChromeEdge.Top && nativeTop && isRuntimeShaderSupported()) {
            ProgressiveBlurTopBar(
                backdrop = backdrop,
                height = boundedHeight,
                tintColor = tint,
                tintIntensity = tintIntensity.coerceIn(0f, 1f),
                useFakeProgressiveBlur = !detail,
                useGradientMask = false,
                sampleTrack = sampleTrack,
                resampleKey = resampleKey,
                content = {},
            )
        } else if (sampled && backdrop != null) {
            val mask = remember(coverage, edge) { progressiveBrush(coverage, edge, Color.Black) }
            Box(Modifier.fillMaxWidth().height(boundedHeight)
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    drawRect(mask, blendMode = BlendMode.DstIn)
                }
                .codesignGlassSurface(
                    backdrop, preset.copy(veilAlpha = tintIntensity.coerceIn(0f, 1f)),
                    tint, canSample = true,
                ),
            )
        } else {
            val brush = remember(coverage, edge, tint) { progressiveBrush(coverage, edge, tint) }
            Box(Modifier.fillMaxWidth().height(boundedHeight).background(brush))
        }
        content()
    }
}
