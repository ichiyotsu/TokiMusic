package com.tokimusic.desktop.ui.components
import com.tokimusic.desktop.ui.theme.LocalDesktopMotion

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.tokimusic.desktop.ui.theme.LocalTokiSheetGlass
import com.tokimusic.desktop.ui.theme.sheetGlassColor
import com.tokimusic.desktop.ui.theme.tokiPageColor
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * 两档底部面板（批次 B 第 7/8 项 + 批次 D Pad 5/6 的桌面形态）：
 * 本体全宽、底边贴窗口底边，默认露出 2/3 窗高，撑满停在窗口顶边
 * （Android 状态栏锚点的桌面等价）；内容列限宽居中（[contentMaxWidth]，
 * 「更多」640dp /「我的」720dp，Android Pad 同值），sheet 本体不
 * 悬空、无侧边距。底色 = 黑底低模糊档合成（16dp 模糊标识 + 黑
 * veil 0.80，见 sheetGlassColor），参数不随 offset 变化。
 *
 * 桌面取舍：内容区滚轮滚动优先，不做 Android 的嵌套滚动仲裁与
 * 整面板拖拽——拖手柄区上下拖、点手柄在 2/3 ↔ 撑满间切换、点遮罩
 * 关闭，等价可达两档与关闭。预测性返回桌面无对应手势，不搬。
 */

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

@Composable
fun TwoDetentSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    contentMaxWidth: Dp = 640.dp,
    content: @Composable () -> Unit,
) {
    val motion = LocalDesktopMotion.current
    val offset = remember { Animatable(if (motion.enabled) 1f else 1f / 3f) }
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    // 合成背板：面板主题给的打开前页面底色；无主题时取当前页色。
    val backdrop = LocalTokiSheetGlass.current?.backdrop ?: tokiPageColor()

    // Derive geometry in the same layout pass as the panel. Offset is a window
    // fraction so initial placement and resize never depend on a stale pixel height.
    BoxWithConstraints(modifier.fillMaxSize()) {
        val heightPx = with(LocalDensity.current) { maxHeight.toPx() }
        fun settleTo(targetPx: Float) {
            if (heightPx <= 0f) return
            val target = (targetPx / heightPx).coerceIn(0f, 1f)
            scope.launch {
                if (motion.enabled) {
                    offset.animateTo(target, motion.spring(dampingRatio = 0.9f, stiffness = 380f))
                } else {
                    offset.snapTo(target)
                }
                if (target == 1f) onDismiss()
            }
        }
        LaunchedEffect(Unit) {
            if (motion.enabled) {
                offset.animateTo(1f / 3f, motion.spring(dampingRatio = 0.9f, stiffness = 380f))
            }
        }
        val revealed = (1f - offset.value).coerceIn(0f, 1f)
        // 遮罩与面板同帧出现（无延迟门控）；浓度随露出比例
        // （2/3 档约 0.27、撑满 0.4，与 Android 一致）。
        Box(
            Modifier.fillMaxSize()
                .background(Color.Black.copy(alpha = 0.4f * revealed))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    if (!closing) {
                        closing = true
                        settleTo(heightPx)
                    }
                },
        )
        val shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)
        Box(
            Modifier.fillMaxSize()
                .offset { IntOffset(0, (offset.value * heightPx).roundToInt()) }
                .clip(shape)
                .background(sheetGlassColor(backdrop)),
        ) {
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                // 手柄区：拖拽面 + 点按切换两档（桌面等价手势撑满）。
                Box(
                    Modifier.fillMaxWidth().height(36.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            if (!closing && heightPx > 0f) {
                                settleTo(if (offset.value < 1f / 6f) heightPx / 3f else 0f)
                            }
                        }
                        .pointerInput(heightPx, motion) {
                            var velocity = 0f
                            var lastTime = 0L
                            detectVerticalDragGestures(
                                onDragStart = { velocity = 0f; lastTime = System.currentTimeMillis() },
                                onDragEnd = {
                                    val target = twoDetentSettle(offset.value * heightPx, velocity, heightPx)
                                    if (target >= heightPx) closing = true
                                    settleTo(target)
                                },
                                onDragCancel = { settleTo(twoDetentSettle(offset.value * heightPx, 0f, heightPx)) },
                            ) { change, dragAmount ->
                                change.consume()
                                val now = System.currentTimeMillis()
                                val dt = (now - lastTime).coerceAtLeast(1L)
                                velocity = dragAmount / dt * 1000f
                                lastTime = now
                                scope.launch {
                                    if (heightPx > 0f) offset.snapTo((offset.value + dragAmount / heightPx).coerceIn(0f, 1f))
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.size(width = 32.dp, height = 4.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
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
