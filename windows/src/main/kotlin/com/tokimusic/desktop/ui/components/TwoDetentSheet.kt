package com.tokimusic.desktop.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.tokimusic.desktop.ui.theme.TokiGlassBackdrop
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * 两档面板（2026-12-11 大改版第 7 项；Android TwoDetentSheet 的桌面
 * 等价）：默认露出 2/3 窗高，拖手柄上滑撑满、下滑回 2/3、再下滑或
 * 点遮罩关闭。玻璃底与面板同帧挂载（无延迟门控，遮罩 alpha 随
 * 露出比例：2/3 约 0.27、撑满 0.4，与 Android 一致）。内容区自身
 * 滚动，拖拽只认手柄区，避免与内容滚动打架（桌面滚轮优先）。
 */

/** 锚点偏移（纯函数，单测覆盖）：0=撑满，h/3=2/3，h=关闭。 */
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
    containerColor: Color? = null,
    content: @Composable () -> Unit,
) {
    var heightPx by remember { mutableStateOf(0f) }
    val offset = remember { Animatable(Float.MAX_VALUE) }
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }

    fun settleTo(target: Float) {
        scope.launch {
            offset.animateTo(target, spring(dampingRatio = 0.9f, stiffness = 380f))
            if (target >= heightPx && heightPx > 0f) onDismiss()
        }
    }

    LaunchedEffect(heightPx) {
        if (heightPx > 0f && offset.value == Float.MAX_VALUE) {
            offset.snapTo(heightPx)
            offset.animateTo(heightPx / 3f, spring(dampingRatio = 0.9f, stiffness = 380f))
        }
    }

    Box(modifier.fillMaxSize().onSizeChanged { heightPx = it.height.toFloat() }) {
        val revealed = if (heightPx > 0f && offset.value != Float.MAX_VALUE) {
            (1f - offset.value / heightPx).coerceIn(0f, 1f)
        } else {
            0f
        }
        // 遮罩与玻璃同帧出现（无延迟门控）。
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
                .offset { IntOffset(0, if (offset.value == Float.MAX_VALUE) heightPx.roundToInt() else offset.value.roundToInt()) },
        ) {
            // 玻璃底：统一配方（veil 0.45）；containerColor 给定时用其作 veil 色。
            TokiGlassBackdrop(
                shape = shape,
                modifier = Modifier.fillMaxSize(),
                overrideColor = containerColor ?: MaterialTheme.colorScheme.surfaceContainerLow,
            )
            Column(Modifier.fillMaxSize()) {
                // 手柄区：唯一拖拽面。
                Box(
                    Modifier.fillMaxWidth().height(36.dp)
                        .pointerInput(heightPx) {
                            var velocity = 0f
                            var lastTime = 0L
                            detectVerticalDragGestures(
                                onDragStart = { velocity = 0f; lastTime = System.currentTimeMillis() },
                                onDragEnd = {
                                    val target = twoDetentSettle(offset.value, velocity, heightPx)
                                    if (target >= heightPx) closing = true
                                    settleTo(target)
                                },
                                onDragCancel = { settleTo(twoDetentSettle(offset.value, 0f, heightPx)) },
                            ) { change, dragAmount ->
                                change.consume()
                                val now = System.currentTimeMillis()
                                val dt = (now - lastTime).coerceAtLeast(1L)
                                velocity = dragAmount / dt * 1000f
                                lastTime = now
                                scope.launch {
                                    offset.snapTo((offset.value + dragAmount).coerceIn(0f, heightPx))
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
                Box(Modifier.fillMaxWidth().weight(1f).padding(bottom = 8.dp)) { content() }
            }
        }
    }
}
