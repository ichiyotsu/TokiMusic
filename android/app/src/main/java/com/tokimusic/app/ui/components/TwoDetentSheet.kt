package com.tokimusic.app.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.tokimusic.app.ui.theme.TokiMotion
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 两档底部面板（2026-12-13 第 10 项）：默认弹出 2/3 屏高，
 * 上滑（拖柄区）撑满全屏，下滑回 2/3、再下滑关闭；点遮罩 /
 * 系统返回关闭。播放器「更多」页与「我的」页共用同一形态。
 *
 * 面板本体恒为全屏高、靠 offsetY 在三锚点间移动（0 = 撑满、
 * 高/3 = 默认 2/3、高 = 关闭），内容区高度随之增减、内部滚动
 * 不受影响。拖拽只挂顶部拖柄区，内容滚动与面板拖拽不打架。
 * [background] 由调用方给（玻璃/实色），本组件只管形态与手势；
 * 玻璃从首帧就挂载（第 8 项：不再等落位才出现模糊）。
 */
@Composable
fun TokiTwoDetentSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    background: Modifier = Modifier,
    topCorner: androidx.compose.ui.unit.Dp = 28.dp,
    showHandle: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    var closing by remember { mutableStateOf(false) }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val heightPx = with(density) { maxHeight.toPx() }
        val partialPx = heightPx / 3f
        val offsetY = remember { Animatable(heightPx) }
        // 入场：从屏外弹到默认 2/3 档。
        LaunchedEffect(Unit) {
            offsetY.animateTo(partialPx, TokiMotion.surfaceEnter())
        }
        val dismissAnimated: () -> Unit = {
            if (!closing) {
                closing = true
                scope.launch {
                    offsetY.animateTo(heightPx, TokiMotion.exitTween())
                    onDismiss()
                }
            }
        }
        BackHandler { dismissAnimated() }
        // 遮罩浓度随面板露出比例走（2/3 档约 0.27、撑满 0.4）。
        val scrimAlpha = TokiMotion.SCRIM_ALPHA *
            (1f - offsetY.value / heightPx).coerceIn(0f, 1f)
        Box(
            Modifier.fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { dismissAnimated() },
        )
        val dragState = rememberDraggableState { delta ->
            scope.launch {
                offsetY.snapTo((offsetY.value + delta).coerceIn(0f, heightPx))
            }
        }
        Column(
            Modifier.fillMaxWidth().fillMaxHeight()
                .offset { IntOffset(0, offsetY.value.roundToInt()) }
                .clip(RoundedCornerShape(topStart = topCorner, topEnd = topCorner))
                .then(background),
        ) {
            // 拖柄区：整宽可拖，柄 pill 居中（32×4dp 与既有面板同规格）。
            Box(
                Modifier.fillMaxWidth().height(28.dp)
                    .draggable(
                        state = dragState,
                        orientation = Orientation.Vertical,
                        onDragStopped = { velocity ->
                            val anchors = listOf(0f, partialPx, heightPx)
                            val target = when {
                                velocity < -900f -> 0f
                                velocity > 900f ->
                                    if (offsetY.value > partialPx * 0.6f) heightPx else partialPx
                                else -> anchors.minByOrNull { abs(it - offsetY.value) } ?: partialPx
                            }
                            if (target >= heightPx) {
                                dismissAnimated()
                            } else {
                                scope.launch { offsetY.animateTo(target, TokiMotion.surfaceEnter()) }
                            }
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (showHandle) {
                    Box(
                        Modifier.size(32.dp, 4.dp).background(
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            RoundedCornerShape(2.dp),
                        ),
                    )
                }
            }
            content()
        }
    }
}
