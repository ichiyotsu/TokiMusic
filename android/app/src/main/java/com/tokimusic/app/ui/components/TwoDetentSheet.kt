package com.tokimusic.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.tokimusic.app.ui.theme.CoverColors
import com.tokimusic.app.ui.theme.LocalReduceMotion
import com.tokimusic.app.ui.theme.LocalTokiSheetGlass
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.theme.TokiSheetGlassStyle
import com.tokimusic.app.ui.theme.tokiSheetGlassModifier
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.abs

internal const val PartialSheetOffset = 1f / 3f
private val SheetInset = 12.dp // Half the shared 24dp content padding.
private val SheetShape = RoundedCornerShape(28.dp)

internal fun sheetSettleOffset(offset: Float, velocity: Float): Float = when {
    velocity < -900f -> 0f
    velocity > 900f -> if (offset > PartialSheetOffset * 0.6f) 1f else PartialSheetOffset
    else -> listOf(0f, PartialSheetOffset, 1f).minByOrNull { abs(it - offset) } ?: PartialSheetOffset
}

/** Shared shell and glass palette for Mine, player More and Listen Together. */
@Suppress("UNUSED_PARAMETER") // Existing callers still pass their cover; glass follows the app theme.
@Composable
fun TokiFloatingGlassSheet(
    onDismiss: () -> Unit,
    hazeState: HazeState?,
    coverColors: CoverColors? = null,
    onBackToParent: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val fallbackHaze = remember { HazeState() }
    val scheme = MaterialTheme.colorScheme
    CompositionLocalProvider(
        LocalContentColor provides scheme.onSurface,
        LocalTokiSheetGlass provides TokiSheetGlassStyle(
            hazeState = hazeState ?: fallbackHaze,
            veilColor = scheme.primaryContainer,
            accentColor = scheme.primary,
            accentOnColor = scheme.onPrimary,
            contentColor = scheme.onPrimaryContainer,
        ),
    ) {
        TokiTwoDetentSheet(
            onDismiss = onDismiss,
            onBackToParent = onBackToParent,
            background = if (hazeState == null) Modifier.background(MaterialTheme.colorScheme.surface)
                else tokiSheetGlassModifier(hazeState),
            content = content,
        )
    }
}

/**
 * Floating bottom sheet. The bottom is anchored above the navigation bar/IME at
 * both detents; changing height instead of translating a full-height column keeps
 * all four rounded corners, the bottom gap and the scroll viewport visible.
 */
@Composable
private fun TokiTwoDetentSheet(
    onDismiss: () -> Unit,
    onBackToParent: (() -> Unit)?,
    background: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    var closing by remember { mutableStateOf(false) }
    val offset = remember { Animatable(if (reduceMotion) PartialSheetOffset else 1f) }
    LaunchedEffect(reduceMotion) {
        if (!closing) {
            if (reduceMotion) offset.snapTo(PartialSheetOffset)
            else if (offset.value == 1f) offset.animateTo(PartialSheetOffset, TokiMotion.surfaceEnter())
        }
    }
    val dismissAnimated: () -> Unit = {
        if (!closing) {
            closing = true
            if (reduceMotion) currentOnDismiss()
            else scope.launch {
                offset.animateTo(1f, TokiMotion.exitTween())
                currentOnDismiss()
            }
        }
    }
    val settle: (Float) -> Unit = { velocity ->
        if (!closing) {
            val target = sheetSettleOffset(offset.value, velocity)
            if (target == 1f) dismissAnimated()
            else scope.launch {
                if (reduceMotion) offset.snapTo(target)
                else offset.animateTo(target, TokiMotion.surfaceEnter())
            }
        }
    }
    val latestSettle by rememberUpdatedState(settle)
    var predictiveStart by remember { mutableStateOf<Float?>(null) }
    PredictiveBackPreview(
        onProgress = { progress, _ ->
            if (onBackToParent == null && !closing) {
                val start = predictiveStart ?: offset.value.also { predictiveStart = it }
                scope.launch(start = CoroutineStart.UNDISPATCHED) {
                    offset.snapTo(start + progress * (1f - start) * 0.6f)
                }
            }
        },
        onCancel = {
            val start = predictiveStart
            predictiveStart = null
            if (start != null && !closing) scope.launch { offset.animateTo(start, TokiMotion.surfaceEnter()) }
        },
        onBack = {
            predictiveStart = null
            if (onBackToParent != null) onBackToParent() else dismissAnimated()
        },
    )

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val safe = WindowInsets.safeDrawing
        val left = with(density) { safe.getLeft(density, direction).toDp() } + SheetInset
        val right = with(density) { safe.getRight(density, direction).toDp() } + SheetInset
        val top = with(density) { safe.getTop(density).toDp() } + SheetInset
        val bottom = with(density) {
            maxOf(safe.getBottom(density), WindowInsets.ime.getBottom(density)).toDp()
        } + SheetInset
        val travel = (maxHeight - top - bottom).coerceAtLeast(0.dp)
        val travelPx = with(density) { travel.toPx() }.coerceAtLeast(1f)
        val progress = offset.value.coerceIn(0f, 1f)
        val moveBy: (Float) -> Float = { delta ->
            if (closing) 0f else {
                val start = offset.value
                val end = (start + delta / travelPx).coerceIn(0f, 1f)
                scope.launch(start = CoroutineStart.UNDISPATCHED) { offset.snapTo(end) }
                (end - start) * travelPx
            }
        }
        val currentMoveBy by rememberUpdatedState(moveBy)
        val nested = remember {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
                    if (source == NestedScrollSource.UserInput && available.y < 0f && offset.value > 0.001f)
                        Offset(0f, currentMoveBy(available.y)) else Offset.Zero

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset =
                    if (source == NestedScrollSource.UserInput && available.y > 0f)
                        Offset(0f, currentMoveBy(available.y)) else Offset.Zero

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (available.y < -900f && offset.value > 0.001f) {
                        latestSettle(available.y)
                        return available
                    }
                    return Velocity.Zero
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    if (offset.value > 0.001f && abs(offset.value - PartialSheetOffset) > 0.001f) {
                        latestSettle(available.y)
                        return available
                    }
                    return Velocity.Zero
                }
            }
        }
        // Keep the dismiss area interactive without darkening the window.
        Box(
            Modifier.fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = dismissAnimated,
                ),
        )
        val drag = rememberDraggableState { currentMoveBy(it) }
        val panelHeight = travel * (1f - progress)
        if (panelHeight > 0.dp) {
            val start = if (direction == androidx.compose.ui.unit.LayoutDirection.Ltr) left else right
            val end = if (direction == androidx.compose.ui.unit.LayoutDirection.Ltr) right else left
            Column(
                Modifier.align(Alignment.BottomCenter)
                    .padding(start = start, end = end, bottom = bottom)
                    .fillMaxWidth()
                    .height(panelHeight)
                    .clip(SheetShape)
                    .then(background)
                    .nestedScroll(nested)
                    .draggable(
                        state = drag,
                        orientation = Orientation.Vertical,
                        enabled = !closing,
                        onDragStopped = { velocity -> settle(velocity) },
                    ),
            ) {
                Box(Modifier.fillMaxWidth().height(28.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.size(32.dp, 4.dp).background(
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            RoundedCornerShape(2.dp),
                        ),
                    )
                }
                content()
            }
        }
    }
}
