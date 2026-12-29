package com.tokimusic.app.ui.components

import com.tokimusic.app.ui.theme.tokiSolidChromeShadow
import com.tokimusic.app.ui.theme.tokiChromeRim
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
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
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.tokimusic.app.ui.theme.CoverColors
import com.tokimusic.app.ui.theme.LocalReduceMotion
import com.tokimusic.app.ui.theme.LocalSheetCardBlurEnabled
import com.tokimusic.app.ui.theme.LocalTokiSheetGlass
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.theme.TokiSheetGlassStyle
import com.tokimusic.app.ui.theme.tokiSheetGlassModifier
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch
import kotlin.math.abs

internal const val PartialSheetOffset = 1f / 3f
internal val SheetGripHeight = 28.dp
internal val SheetGripThickness = 4.dp

/** A quick, linear rise with a short velocity taper and no bounce. */
internal fun quickSheetEntranceFraction(fraction: Float): Float {
    val t = fraction.coerceIn(0f, 1f)
    val linearEnd = 0.72f
    val tail = 1f - linearEnd
    if (t <= linearEnd) return t / (linearEnd + tail / 2f)
    val remaining = 1f - t
    return 1f - remaining * remaining / (tail * (1f + linearEnd))
}

/** The maximum detent is additionally clamped to measured content height during layout. */
internal fun sheetOpeningOffset(initiallyExpanded: Boolean): Float =
    if (initiallyExpanded) 0f else PartialSheetOffset

/** The content height includes the handle. Unknown or tall content can use all safe space. */
internal fun sheetMinOffset(contentHeightPx: Float?, safeHeightPx: Float): Float {
    if (contentHeightPx == null || safeHeightPx <= 0f) return 0f
    return (1f - contentHeightPx / safeHeightPx).coerceIn(0f, 1f)
}

internal fun sheetSettleOffset(offset: Float, velocity: Float, minOffset: Float = 0f): Float {
    val partialOffset = maxOf(PartialSheetOffset, minOffset)
    val position = offset.coerceIn(minOffset, 1f)
    val dismissVelocityThreshold = minOffset + (partialOffset - minOffset) * 0.6f
    return when {
        velocity < -900f -> minOffset
        velocity > 900f -> if (position > dismissVelocityThreshold || partialOffset == minOffset) 1f else partialOffset
        else -> listOf(minOffset, partialOffset, 1f).minByOrNull { abs(it - position) } ?: partialOffset
    }
}

/** Keep a fully opened sheet anchored to its content, even if the next page is taller. */
internal fun sheetRestingOffset(detent: Float, bound: Float): Float =
    if (detent < 1f && detent <= bound + 0.001f) 0f else detent

internal val LocalFloatingSheetContentHeight = compositionLocalOf<((Int?) -> Unit)?> { null }

/** Put inside verticalScroll and before content padding to report unconstrained content height. */
@Composable
internal fun Modifier.reportFloatingSheetContentHeight(): Modifier {
    val reportHeight = LocalFloatingSheetContentHeight.current
    return if (reportHeight == null) this else onSizeChanged { reportHeight(it.height) }
}

/** Shared shell and glass palette for Mine, player More and Listen Together. */
@Suppress("UNUSED_PARAMETER") // Existing callers still pass their cover; glass follows the app theme.
@Composable
fun TokiFloatingGlassSheet(
    onDismiss: () -> Unit,
    hazeState: HazeState?,
    coverColors: CoverColors? = null,
    onBackToParent: (() -> Unit)? = null,
    pageTint: Color? = null,
    initiallyExpanded: Boolean = false,
    quickEntrance: Boolean = false,
    gripHeight: Dp = SheetGripHeight,
    cornerRadius: Dp = PopupCornerRadius,
    content: @Composable ColumnScope.() -> Unit,
) {
    val popupHaze = hazeState ?: LocalPopupBackdrop.current
    val fallbackHaze = remember { HazeState() }
    val scheme = MaterialTheme.colorScheme
    CompositionLocalProvider(
        LocalContentColor provides scheme.onSurface,
        LocalTokiSheetGlass provides TokiSheetGlassStyle(
            hazeState = popupHaze ?: fallbackHaze,
            veilColor = scheme.primaryContainer,
            accentColor = scheme.primary,
            accentOnColor = scheme.onPrimary,
            contentColor = scheme.onPrimaryContainer,
        ),
    ) {
        TokiTwoDetentSheet(
            onDismiss = onDismiss,
            onBackToParent = onBackToParent,
            initiallyExpanded = initiallyExpanded,
            quickEntrance = quickEntrance,
            gripHeight = gripHeight,
            cornerRadius = cornerRadius,
            background = if (popupHaze == null) Modifier.background(MaterialTheme.colorScheme.surface)
                else tokiSheetGlassModifier(popupHaze, pageTint),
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
    initiallyExpanded: Boolean,
    quickEntrance: Boolean,
    gripHeight: Dp,
    cornerRadius: Dp,
    background: Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val padRegion = usePadPopupRegion()
    val reduceMotion = LocalReduceMotion.current
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val scope = rememberCoroutineScope()
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    var closing by remember { mutableStateOf(false) }
    var enteringQuickly by remember { mutableStateOf(quickEntrance && !reduceMotion) }
    var contentHeightPx by remember { mutableStateOf<Int?>(null) }
    val onContentHeightChanged = remember { { pixels: Int? ->
        contentHeightPx = pixels?.takeIf { it > 0 }
    } }
    val openingOffset = sheetOpeningOffset(initiallyExpanded)
    val offset = remember { Animatable(if (reduceMotion) openingOffset else 1f) }
    var visibleMinOffset by remember { mutableStateOf(0f) }
    val animatedBound = remember { Animatable(0f) }
    var hasMeasuredContent by remember { mutableStateOf(false) }
    LaunchedEffect(reduceMotion, openingOffset) {
        try {
            if (!closing) {
                if (reduceMotion) offset.snapTo(openingOffset)
                else if (offset.value == 1f) {
                    val entrance = if (quickEntrance) {
                        tween<Float>(durationMillis = 150, easing = Easing(::quickSheetEntranceFraction))
                    } else TokiMotion.surfaceEnter()
                    offset.animateTo(openingOffset, entrance)
                }
            }
        } finally {
            enteringQuickly = false
        }
    }
    val dismissAnimated: () -> Unit = {
        if (!closing) {
            closing = true
            if (reduceMotion) currentOnDismiss()
            else scope.launch {
                offset.snapTo(offset.value.coerceAtLeast(visibleMinOffset))
                offset.animateTo(1f, TokiMotion.exitTween())
                currentOnDismiss()
            }
        }
    }
    var predictiveStart by remember { mutableStateOf<Float?>(null) }
    PredictiveBackPreview(
        onProgress = { progress, _ ->
            if (onBackToParent == null && !closing) {
                val start = predictiveStart ?: offset.value.coerceAtLeast(visibleMinOffset).also { predictiveStart = it }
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
        val left = with(density) { safe.getLeft(density, direction).toDp() } + PopupEdgeInset
        val right = with(density) { safe.getRight(density, direction).toDp() } + PopupEdgeInset
        val top = with(density) { safe.getTop(density).toDp() } + PopupEdgeInset
        val bottom = with(density) {
            maxOf(safe.getBottom(density), WindowInsets.ime.getBottom(density)).toDp()
        } + PopupEdgeInset
        val travel = (maxHeight - top - bottom).coerceAtLeast(0.dp)
        val travelPx = with(density) { travel.toPx() }.coerceAtLeast(1f)
        val measuredHeight = contentHeightPx?.let { it + with(density) { gripHeight.toPx() } }
        val measuredBound = sheetMinOffset(measuredHeight, travelPx)
        // Snap the first measurement so a short sheet doesn't flash at full height;
        // animate subsequent content changes on the same bottom anchor.
        val minOffset = if (!hasMeasuredContent || reduceMotion) measuredBound else animatedBound.value.coerceIn(0f, 1f)
        LaunchedEffect(measuredBound, measuredHeight != null, reduceMotion) {
            if (!hasMeasuredContent || reduceMotion) animatedBound.snapTo(measuredBound)
            else animatedBound.animateTo(measuredBound, TokiMotion.surfaceEnter())
            if (measuredHeight != null) hasMeasuredContent = true
        }
        SideEffect { visibleMinOffset = minOffset }
        val partialOffset = maxOf(PartialSheetOffset, minOffset)
        val progress = offset.value.coerceIn(minOffset, 1f)
        val settle: (Float) -> Unit = { velocity ->
            if (!closing) {
                val target = sheetSettleOffset(offset.value, velocity, minOffset)
                if (target == 1f) dismissAnimated()
                else scope.launch {
                    val restingOffset = sheetRestingOffset(target, minOffset)
                    if (reduceMotion) offset.snapTo(restingOffset)
                    else offset.animateTo(restingOffset, TokiMotion.surfaceEnter())
                }
            }
        }
        val latestSettle by rememberUpdatedState(settle)
        val latestMinOffset by rememberUpdatedState(minOffset)
        val latestPartialOffset by rememberUpdatedState(partialOffset)
        val moveBy: (Float) -> Float = { delta ->
            if (closing) 0f else {
                val start = offset.value.coerceIn(minOffset, 1f)
                val end = (start + delta / travelPx).coerceIn(minOffset, 1f)
                scope.launch(start = CoroutineStart.UNDISPATCHED) { offset.snapTo(end) }
                (end - start) * travelPx
            }
        }
        val currentMoveBy by rememberUpdatedState(moveBy)
        val nested = remember {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset =
                    if (source == NestedScrollSource.UserInput && available.y < 0f && offset.value > latestMinOffset + 0.001f)
                        Offset(0f, currentMoveBy(available.y)) else Offset.Zero

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset =
                    if (source == NestedScrollSource.UserInput && available.y > 0f)
                        Offset(0f, currentMoveBy(available.y)) else Offset.Zero

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (available.y < -900f && offset.value > latestMinOffset + 0.001f) {
                        latestSettle(available.y)
                        return available
                    }
                    return Velocity.Zero
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    if (offset.value > latestMinOffset + 0.001f && abs(offset.value - latestPartialOffset) > 0.001f) {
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
                Modifier.align(if (padRegion) AbsoluteAlignment.BottomRight else Alignment.BottomCenter)
                    .fillMaxWidth(if (padRegion) PadPopupWidthFraction else 1f)
                    .padding(start = if (padRegion && direction == androidx.compose.ui.unit.LayoutDirection.Ltr) PopupEdgeInset else start,
                        end = if (padRegion && direction == androidx.compose.ui.unit.LayoutDirection.Rtl) PopupEdgeInset else end,
                        bottom = bottom)
                    .height(panelHeight)
                    .tokiSolidChromeShadow(RoundedCornerShape(cornerRadius))
                    .clip(RoundedCornerShape(cornerRadius))
                    .then(background)
                    .tokiChromeRim(RoundedCornerShape(cornerRadius))
                    .nestedScroll(nested)
                    .draggable(
                        state = drag,
                        orientation = Orientation.Vertical,
                        enabled = !closing,
                        onDragStopped = { velocity -> settle(velocity) },
                    ),
            ) {
                Box(Modifier.fillMaxWidth().height(gripHeight), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.size(32.dp, SheetGripThickness).background(
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                            RoundedCornerShape(2.dp),
                        ),
                    )
                }
                CompositionLocalProvider(
                    LocalFloatingSheetContentHeight provides onContentHeightChanged,
                    // Keep the outer frost live while the viewport changes size.
                    // Cards keep their tinted glaze, but only start sampling once settled.
                    LocalSheetCardBlurEnabled provides (!enteringQuickly || reduceMotion),
                ) {
                    content()
                }
            }
        }
    }
}
