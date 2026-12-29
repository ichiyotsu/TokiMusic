package com.tokimusic.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.LocalReduceMotion
import com.tokimusic.app.ui.theme.LocalTokiSheetGlass
import com.tokimusic.app.ui.theme.tokiFaintShadow
import com.tokimusic.app.ui.theme.tokiSheetButtonGlass
import com.tokimusic.app.ui.theme.tokiSolidChromeShadow
import com.tokimusic.app.ui.theme.tokiChromeRim
import dev.chrisbanes.haze.HazeState
import kotlin.math.ceil
import kotlin.math.floor

internal fun LayoutCoordinates.dropdownRegionInWindow(): IntRect? {
    val bounds = boundsInWindow()
    if (bounds.isEmpty) return null
    val left = ceil(bounds.left).toInt()
    val top = ceil(bounds.top).toInt()
    val right = floor(bounds.right).toInt()
    val bottom = floor(bounds.bottom).toInt()
    return if (right > left && bottom > top) IntRect(left, top, right, bottom) else null
}

/** End-align to the trigger; flip vertically before sliding over content. */
internal fun glassDropdownPosition(
    anchor: IntRect,
    region: IntRect,
    window: IntSize,
    menu: IntSize,
    direction: LayoutDirection,
    gap: Int,
    preferAbove: Boolean,
    coverTrigger: Boolean = false,
): IntOffset {
    val left = region.left.coerceIn(0, window.width)
    val top = region.top.coerceIn(0, window.height)
    val right = region.right.coerceIn(left, window.width)
    val bottom = region.bottom.coerceIn(top, window.height)
    val outset = if (coverTrigger) 2 * gap else 0
    val endAligned = if (direction == LayoutDirection.Ltr) anchor.right - menu.width + outset else anchor.left - outset
    val above = anchor.top - gap - menu.height
    val below = anchor.bottom + gap
    val aboveFits = above >= top
    val belowFits = below + menu.height <= bottom
    val preferred = when {
        // Keep the current-value footer at the same height as the closed trigger.
        coverTrigger -> anchor.bottom + gap - menu.height
        preferAbove && aboveFits -> above
        !preferAbove && belowFits -> below
        aboveFits -> above
        belowFits -> below
        preferAbove -> above
        else -> below
    }
    return IntOffset(
        endAligned.coerceIn(left, maxOf(left, right - menu.width)),
        preferred.coerceIn(top, maxOf(top, bottom - menu.height)),
    )
}

/** Focusable popup on top of the content, constrained to the enclosing pane. */
@Composable
internal fun <T> TokiGlassDropdown(
    expanded: Boolean,
    onDismiss: () -> Unit,
    options: List<T>,
    selected: T,
    optionLabel: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    region: IntRect?,
    hazeState: HazeState? = null,
    expandFromValue: Boolean = false,
    showSelectedArrow: Boolean = true,
) {
    if (!expanded || region == null) return
    val density = LocalDensity.current
    val inset = with(density) { 6.dp.roundToPx() }
    val gap = with(density) { 6.dp.roundToPx() }
    val available = IntRect(
        region.left + inset, region.top + inset, region.right - inset, region.bottom - inset,
    )
    if (available.width <= 0 || available.height <= 0) return
    val width = minOf(if (expandFromValue) 150.dp else 190.dp, with(density) { available.width.toDp() })
    val maxHeight = with(density) { available.height.toDp() }
    val provider = remember(available, gap, expandFromValue) {
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize,
            ): IntOffset = glassDropdownPosition(
                anchorBounds, available, windowSize, popupContentSize, layoutDirection, gap,
                preferAbove = expandFromValue, coverTrigger = expandFromValue,
            )
        }
    }
    val reduceMotion = LocalReduceMotion.current
    var shown by remember { mutableStateOf(reduceMotion) }
    LaunchedEffect(Unit) { shown = true }
    val entrance by animateFloatAsState(
        if (shown || reduceMotion) 1f else 0f,
        tween(if (reduceMotion) 0 else 150),
        label = "dropdown entrance",
    )
    val sheet = LocalTokiSheetGlass.current
    val dark = LocalDarkTheme.current
    val scheme = MaterialTheme.colorScheme
    val frostSource = hazeState ?: sheet?.hazeState
    val radius = RoundedCornerShape(34.dp)
    val accent = sheet?.accentColor ?: scheme.primary
    val accentInk = sheet?.accentOnColor ?: scheme.onPrimary
    val bodyInk = sheet?.contentColor ?: scheme.onPrimaryContainer
    val surface = sheet?.veilColor ?: lerp(scheme.surfaceContainerHigh, scheme.primaryContainer, 0.7f)
    // Popup lives in its own window. In light mode, explicitly avoid the
    // cross-window sheet Haze + outlined card combination: its source is in
    // the host window and its pale edge/shadow can expose a rectangular rim.
    // Render one shape-clipped, softly tinted panel; ordinary sheet cards
    // and the established dark dropdown treatment are left alone.
    val frost = when {
        !dark -> Modifier.clip(radius).background(lerp(surface, Color.White, 0.08f)).tokiChromeRim(radius)
        frostSource != null -> Modifier.tokiSheetButtonGlass(frostSource, surface, radius)
        else -> Modifier.clip(radius).background(surface).tokiChromeRim(radius)
    }
    val panelShadow = Modifier.tokiSolidChromeShadow(radius)

    Popup(
        popupPositionProvider = provider,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Column(
            Modifier.width(width).heightIn(max = maxHeight)
                .graphicsLayer {
                    alpha = entrance
                    translationY = (1f - entrance) * (if (expandFromValue) 4.dp else (-4).dp).toPx()
                }
                .then(panelShadow)
                .then(frost)
                .verticalScroll(rememberScrollState())
                .selectableGroup()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            val displayed = if (expandFromValue) options.filterNot { it == selected } + selected else options
            for (option in displayed) {
                val isSelected = option == selected
                Box(
                    Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (isSelected) accent else Color.Transparent)
                        .selectable(selected = isSelected, role = Role.RadioButton) {
                            onDismiss()
                            if (!isSelected || !expandFromValue) onSelect(option)
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val color = if (isSelected) accentInk else bodyInk
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TokiText(
                            optionLabel(option),
                            style = MaterialTheme.typography.labelLarge,
                            textAlign = TextAlign.Center,
                            color = color,
                        )
                        if (isSelected && expandFromValue && showSelectedArrow) {
                            Icon(Icons.Rounded.ArrowDropUp, contentDescription = null, tint = color)
                        }
                    }
                }
            }
        }
    }
}
