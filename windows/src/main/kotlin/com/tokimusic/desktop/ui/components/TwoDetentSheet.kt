package com.tokimusic.desktop.ui.components
import com.tokimusic.desktop.ui.theme.LocalDesktopMotion

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import com.tokimusic.desktop.ui.layout.LayoutMath
import androidx.compose.ui.unit.dp
import com.tokimusic.desktop.ui.theme.LocalTokiSheetGlass
import com.tokimusic.desktop.ui.theme.sheetGlassColor
import com.tokimusic.desktop.ui.theme.tokiPageColor
import kotlinx.coroutines.launch

/** 锚点偏移（纯函数，单测覆盖）：0=撑满（窗口顶边），h/3=2/3，h=关闭。 */
fun twoDetentAnchors(heightPx: Float): Triple<Float, Float, Float> =
    Triple(0f, heightPx / 3f, heightPx)

/** 松手落点（纯函数）：按位置就近吸附，快速下滑（速度大）直接关闭。 */
fun twoDetentSettle(offsetPx: Float, velocityPxPerSec: Float, heightPx: Float): Float {
    val (full, twoThirds, closed) = twoDetentAnchors(heightPx)
    if (velocityPxPerSec > 1200f) return closed
    if (velocityPxPerSec < -1200f) return full
    return listOf(full, twoThirds, closed).minByOrNull { kotlin.math.abs(it - offsetPx) } ?: twoThirds
}

internal val PopupInset = 12.dp
internal val PopupRadius = 28.dp
internal const val PopupWidthFraction = 0.5f

internal fun useWidePopup(width: Float, height: Float): Boolean =
    width > height && LayoutMath.isPadLayout(width)

@Composable
fun TwoDetentSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    contentMaxWidth: Dp = 640.dp,
    initiallyExpanded: Boolean = false,
    panelColor: Color? = null,
    content: @Composable () -> Unit,
) {
    val motion = LocalDesktopMotion.current
    val targetOffset = if (initiallyExpanded) 0f else 1f / 3f
    val offset = remember { Animatable(if (motion.enabled) 1f else targetOffset) }
    val scope = rememberCoroutineScope()
    val dismiss by androidx.compose.runtime.rememberUpdatedState(onDismiss)
    var closing by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val backdrop = LocalTokiSheetGlass.current?.backdrop ?: tokiPageColor()

    fun settleTo(target: Float) {
        if (closing) return
        if (target >= 1f) closing = true
        scope.launch {
            if (closing) offset.animateTo(1f, motion.tween(150))
            else offset.animateTo(target, motion.spring(dampingRatio = 0.9f, stiffness = 380f))
            if (target >= 1f) dismiss()
        }
    }

    LaunchedEffect(motion) {
        if (!closing) {
            if (!motion.enabled) offset.snapTo(targetOffset)
            else if (offset.value == 1f) offset.animateTo(targetOffset, motion.spring(0.9f, 380f))
        }
    }
    LaunchedEffect(Unit) { focus.requestFocus() }

    BoxWithConstraints(
        modifier.fillMaxSize().onPreviewKeyEvent { event ->
            if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                settleTo(1f)
                true
            } else false
        }.focusRequester(focus).focusable(),
    ) {
        val wide = useWidePopup(maxWidth.value, maxHeight.value)
        val travel = (maxHeight - PopupInset * 2).coerceAtLeast(0.dp)
        val travelPx = with(LocalDensity.current) { travel.toPx() }.coerceAtLeast(1f)
        val height = travel * (1f - offset.value.coerceIn(0f, 1f))
        Box(
            Modifier.fillMaxSize().clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { settleTo(1f) },
        )
        if (height > 0.dp) {
            Box(
                Modifier.align(if (wide) AbsoluteAlignment.BottomRight else Alignment.BottomCenter)
                    .fillMaxWidth(if (wide) PopupWidthFraction else 1f)
                    .padding(start = PopupInset, end = PopupInset, bottom = PopupInset)
                    .height(height)
                    .clip(RoundedCornerShape(PopupRadius))
                    .background(panelColor ?: sheetGlassColor(backdrop))
                    // Consume blank panel clicks rather than dismissing via the backdrop.
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = {})
                    },
            ) {
                Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier.fillMaxWidth().height(36.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClickLabel = "展开或收起面板",
                            ) { settleTo(if (offset.value < 1f / 6f) 1f / 3f else 0f) }
                            .pointerInput(travelPx, motion) {
                                var velocity = 0f
                                var lastTime = 0L
                                detectVerticalDragGestures(
                                    onDragStart = { velocity = 0f; lastTime = System.currentTimeMillis() },
                                    onDragEnd = {
                                        settleTo(twoDetentSettle(offset.value * travelPx, velocity, travelPx) / travelPx)
                                    },
                                    onDragCancel = {
                                        settleTo(twoDetentSettle(offset.value * travelPx, 0f, travelPx) / travelPx)
                                    },
                                ) { change, dragAmount ->
                                    if (!closing) {
                                        change.consume()
                                        val now = System.currentTimeMillis()
                                        velocity = dragAmount * 1000f / (now - lastTime).coerceAtLeast(1L)
                                        lastTime = now
                                        scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                                            offset.snapTo((offset.value + dragAmount / travelPx).coerceIn(0f, 1f))
                                        }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier.size(width = 32.dp, height = 4.dp)
                                .clip(RoundedCornerShape(percent = 50))
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)),
                        )
                    }
                    Box(
                        Modifier.widthIn(max = contentMaxWidth).fillMaxWidth()
                            .weight(1f).padding(bottom = 8.dp),
                    ) { content() }
                }
            }
        }
    }
}
