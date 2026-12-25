package com.tokimusic.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tokimusic.app.data.GlassVisualization
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.LocalGlassVisualization
import com.tokimusic.app.ui.theme.TokiScrollChipBackdrop
import com.tokimusic.app.ui.theme.tokiSolidChromeShadow
import dev.chrisbanes.haze.HazeState

/** The floating filter's palette is independent of the cover artwork.
 * Keep its four global blur/veil presets unchanged. For thin dark glass,
 * keep pale ink; at the two stronger levels, the light-gray selected tone
 * instead takes charcoal ink. Text shadows are optional for frost only:
 * they help retain a local edge as artwork travels under the chip.
 */
internal data class FloatingFilterColors(
    val veil: Color?,
    val edge: Color?,
    val ink: Color,
    val inkShadow: Color? = null,
)

internal fun floatingFilterColors(
    scheme: ColorScheme,
    dark: Boolean,
    visualization: GlassVisualization,
    selected: Boolean,
): FloatingFilterColors {
    if (dark) {
        if (!selected) {
            return FloatingFilterColors(
                veil = Color(0xFF54545A),
                edge = null,
                ink = Color(0xFFE2E2E6),
                inkShadow = if (visualization.samplesBlur) Color.Black.copy(alpha = 0.85f) else null,
            )
        }
        val lightGlass = visualization == GlassVisualization.P25 || visualization == GlassVisualization.P50
        val veil = if (lightGlass) Color(0xFFB0B0B6) else Color(0xFFCDCDD3)
        return FloatingFilterColors(
            veil = veil,
            edge = veil,
            ink = if (lightGlass) Color(0xFFF7F7F9) else Color(0xFF24242A),
            inkShadow = when {
                !visualization.samplesBlur -> null
                lightGlass -> Color.Black.copy(alpha = 0.85f)
                else -> Color.White.copy(alpha = 0.70f)
            },
        )
    }
    // Retain the light theme's established accent selection and text roles.
    if (!selected) return FloatingFilterColors(null, null, scheme.onSurfaceVariant)
    val selectedSurface = scheme.primary.copy(alpha = visualization.veilAlpha).compositeOver(scheme.surfaceContainer)
    fun contrast(ink: Color): Float = (maxOf(ink.luminance(), selectedSurface.luminance()) + 0.05f) /
        (minOf(ink.luminance(), selectedSurface.luminance()) + 0.05f)
    val ink = listOf(scheme.onPrimary, scheme.onSurface, Color.Black, Color.White).maxBy { contrast(it) }
    return FloatingFilterColors(scheme.primary, scheme.primary, ink)
}

/** Shared Codesign floating scope chip for Explore and Search. */
@Composable
internal fun TokiFloatingFilterChip(
    label: String,
    selected: Boolean,
    hazeState: HazeState,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = floatingFilterColors(
        MaterialTheme.colorScheme, LocalDarkTheme.current,
        LocalGlassVisualization.current, selected,
    )
    val density = LocalDensity.current
    val labelStyle = MaterialTheme.typography.titleSmall
    val inkShadow = colors.inkShadow?.let {
        Shadow(color = it, blurRadius = with(density) { 1.5.dp.toPx() })
    }
    Box(
        Modifier.heightIn(min = 48.dp)
            .tokiSolidChromeShadow(CircleShape)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Tab, onClick = onClick)
            .semantics { this.selected = selected },
        contentAlignment = Alignment.Center,
    ) {
        TokiScrollChipBackdrop(
            shape = CircleShape, hazeState = hazeState, strong = true,
            modifier = Modifier.matchParentSize(), overrideColor = colors.veil,
            detailEdgeColor = colors.edge, detailChrome = false,
        )
        TokiText(label, Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            color = if (enabled) colors.ink else colors.ink.copy(alpha = 0.5f),
            style = if (inkShadow != null) labelStyle.copy(shadow = inkShadow) else labelStyle)
    }
}
