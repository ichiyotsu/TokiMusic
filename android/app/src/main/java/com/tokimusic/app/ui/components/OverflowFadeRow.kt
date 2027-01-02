package com.tokimusic.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

internal fun overflowFadeSides(backward: Boolean, forward: Boolean, rtl: Boolean): Pair<Boolean, Boolean> =
    if (rtl) forward to backward else backward to forward

internal fun overflowFadeFraction(width: Float, edge: Float): Float =
    if (width <= 0f) 0f else (edge / width).coerceIn(0f, 0.22f)

/** Codesign: fade only an edge that has real hidden content. No offscreen layer for short rows. */
@Composable
internal fun OverflowFadeRow(
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(0.dp),
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalAlignment: Alignment.Vertical = Alignment.Top,
    userScrollEnabled: Boolean = true,
    fadeEdge: Dp = 16.dp,
    content: LazyListScope.() -> Unit,
) {
    val edges by remember(state) {
        derivedStateOf { state.canScrollBackward to state.canScrollForward }
    }
    val fade = if (edges.first || edges.second) Modifier
        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
        .drawWithContent {
            drawContent()
            val (left, right) = overflowFadeSides(edges.first, edges.second, layoutDirection == LayoutDirection.Rtl)
            val fraction = overflowFadeFraction(size.width, fadeEdge.toPx())
            if (fraction > 0f) {
                drawRect(
                    Brush.horizontalGradient(
                        0f to (if (left) Color.Transparent else Color.Black),
                        fraction to Color.Black,
                        1f - fraction to Color.Black,
                        1f to (if (right) Color.Transparent else Color.Black),
                    ),
                    blendMode = BlendMode.DstIn,
                )
            }
        } else Modifier
    LazyRow(
        modifier = modifier.clipToBounds().then(fade),
        state = state,
        contentPadding = contentPadding,
        horizontalArrangement = horizontalArrangement,
        verticalAlignment = verticalAlignment,
        userScrollEnabled = userScrollEnabled,
        content = content,
    )
}
