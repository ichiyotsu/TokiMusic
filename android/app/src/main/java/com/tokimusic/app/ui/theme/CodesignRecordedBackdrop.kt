package com.tokimusic.app.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.haooz.softglass.backdrop.backdrops.LayerBackdrop
import dev.chrisbanes.haze.HazeState
import io.github.ichiyotsu.codesign.blur.CodesignChromeEdge
import io.github.ichiyotsu.codesign.blur.CodesignGaussianPreset
import io.github.ichiyotsu.codesign.blur.CodesignProgressiveBar
import io.github.ichiyotsu.codesign.blur.codesignBackdropSource

internal val LocalCodesignBackdrops = compositionLocalOf<Map<HazeState, LayerBackdrop>> { emptyMap() }

/** Keep existing Haze IDs only as routing keys for the exact shared renderer. */
@Composable
internal fun ProvideCodesignBackdrop(state: HazeState, backdrop: LayerBackdrop, content: @Composable () -> Unit) {
    val bindings = LocalCodesignBackdrops.current
    CompositionLocalProvider(LocalCodesignBackdrops provides (bindings + (state to backdrop)), content = content)
}

/** Every visible chrome consumes the separately recorded body, not itself. */
@Composable
internal fun Modifier.recordCodesignPage(backdrop: LayerBackdrop): Modifier =
    if (LocalGlassVisualization.current.samplesBlur && TokiBlurCapability.canSampleInWindow)
        codesignBackdropSource(backdrop) else this

/** Use the shared native progressive bar, not the old Haze mask's full-strength color plateau.
 * The measured extent includes real status/small-title space. A 12dp edge matches Canvas.
 * This is deliberately top-only. Bottom floating controls sample within each capsule; surrounding body stays clear.
 */
@Composable
internal fun TokiChromeProgressiveTopBar(
    state: HazeState,
    occupiedHeight: Dp,
    modifier: Modifier = Modifier,
    veil: Color = MaterialTheme.colorScheme.surfaceContainer,
) {
    val setting = LocalGlassVisualization.current
    val height = occupiedHeight + 12.dp
    val backdrop = LocalCodesignBackdrops.current[state]
    if (backdrop == null) {
        // Only legacy unbound sheet surfaces retain a Haze fallback.
        // No opaque layer is piled on top of a successfully recorded backdrop.
        Box(modifier.fillMaxWidth().height(height).tokiGlassFade(state, fadeFromTop = true))
        return
    }
    CodesignProgressiveBar(
        backdrop = backdrop,
        height = height,
        tint = veil,
        modifier = modifier.fillMaxWidth(),
        edge = CodesignChromeEdge.Top,
        preset = CodesignGaussianPreset(setting.blurRadiusDp, setting.veilAlpha),
        canSample = TokiBlurCapability.canSampleInWindow,
        detail = false,
    )
}
