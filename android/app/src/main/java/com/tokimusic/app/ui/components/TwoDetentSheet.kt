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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.tokimusic.app.ui.theme.TokiMotion
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 两档底部面板（2026-12-13 第 10 项；批次 B 第 7/8 项改版）：
 * 默认弹出 2/3 屏高，二次上滑撑满，下滑回 2/3、再下滑关闭；
 * 点遮罩 / 系统返回关闭。播放器「更多」页与「我的」页共用。
 *
 * 批次 B 口径：
 * - 撑满锚点停在状态栏下方（offset = 状态栏高），不盖状态栏；
 *   面板高 = 屏高 − 状态栏高，2/3 档露出量仍是整屏 2/3。
 * - 二次上滑在面板区域内任意处可触发：可滚动内容经嵌套滚动
 *   仲裁（未撑满时上滑先撑满、撑满后内容才滚；下滑先滚内容
 *   回顶、余量才拖面板），非滚动区（头部/按钮/空白）经面板
 *   本体 draggable。拖柄只是视觉提示，不再是唯一拖拽区。
 * - [background] 由调用方给（黑底低模糊玻璃，见
 *   tokiSheetGlass），参数不随 offset 变化，滑动全程模糊恒定。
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
        // 撑满锚点 = 状态栏高（顶部停在状态栏下方）。
        val fullPx = WindowInsets.statusBars.getTop(density).toFloat()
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
        // 松手/甩动落锚：速度优先（上甩撑满、下甩按位置回 2/3 或关），
        // 慢拖按最近锚点。draggable 与嵌套滚动共用同一口径。
        val settle: (Float) -> Unit = { velocity ->
            val anchors = listOf(fullPx, partialPx, heightPx)
            val target = when {
                velocity < -900f -> fullPx
                velocity > 900f ->
                    if (offsetY.value > partialPx * 0.6f) heightPx else partialPx
                else -> anchors.minByOrNull { abs(it - offsetY.value) } ?: partialPx
            }
            if (target >= heightPx) {
                dismissAnimated()
            } else if (abs(target - offsetY.value) > 0.5f) {
                scope.launch { offsetY.animateTo(target, TokiMotion.surfaceEnter()) }
            }
        }
        // 2026-12-13 第 13 项预测性返回：手势进度驱动面板下移
        // 预览（自手势起点锚向屏外走 60% 行程），取消 spring 回
        // 锚、确认走 dismissAnimated 下滑关闭。
        var predictiveStartOffset by remember { mutableStateOf<Float?>(null) }
        PredictiveBackPreview(
            onProgress = { p, _ ->
                val start = predictiveStartOffset ?: offsetY.value.also { predictiveStartOffset = it }
                scope.launch {
                    offsetY.snapTo(start + p * (heightPx - start) * 0.6f)
                }
            },
            onCancel = {
                val start = predictiveStartOffset
                predictiveStartOffset = null
                if (start != null) {
                    scope.launch { offsetY.animateTo(start, TokiMotion.surfaceEnter()) }
                }
            },
            onBack = {
                predictiveStartOffset = null
                dismissAnimated()
            },
        )
        // 遮罩浓度随面板露出比例走（2/3 档约 0.27、撑满约 0.4）。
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
                offsetY.snapTo((offsetY.value + delta).coerceIn(fullPx, heightPx))
            }
        }
        // 内容滚动与面板拖拽的仲裁（批次 B 第 7 项）：
        // - 上滑（delta.y<0）且未撑满：先消费给面板撑满，内容不滚；
        // - 下滑（delta.y>0）：不预消费，内容先滚回顶，余量
        //   （onPostScroll 的 available）才拖面板下行；
        // - 甩动：未撑满时上甩直接撑满并吞速度；面板已被拖离
        //   锚点时按 settle 落锚。撑满且内容正常滚动时不干预。
        val nestedConnection = remember(fullPx, partialPx, heightPx) {
            object : NestedScrollConnection {
                override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                    if (available.y < 0f && offsetY.value > fullPx + 0.5f) {
                        val consumed = maxOf(available.y, fullPx - offsetY.value)
                        scope.launch { offsetY.snapTo(offsetY.value + consumed) }
                        return Offset(0f, consumed)
                    }
                    return Offset.Zero
                }

                override fun onPostScroll(
                    consumed: Offset,
                    available: Offset,
                    source: NestedScrollSource,
                ): Offset {
                    if (available.y > 0f && offsetY.value < heightPx) {
                        val used = minOf(available.y, heightPx - offsetY.value)
                        scope.launch { offsetY.snapTo(offsetY.value + used) }
                        return Offset(0f, used)
                    }
                    return Offset.Zero
                }

                override suspend fun onPreFling(available: Velocity): Velocity {
                    if (available.y < -900f && offsetY.value > fullPx + 0.5f) {
                        scope.launch { offsetY.animateTo(fullPx, TokiMotion.surfaceEnter()) }
                        return available
                    }
                    return Velocity.Zero
                }

                override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                    val atAnchor = listOf(fullPx, partialPx).any { abs(it - offsetY.value) <= 0.5f }
                    if (!atAnchor) {
                        settle(available.y)
                        return available
                    }
                    return Velocity.Zero
                }
            }
        }
        Column(
            Modifier.fillMaxWidth()
                .height(with(density) { (heightPx - fullPx).toDp() })
                .offset { IntOffset(0, offsetY.value.roundToInt()) }
                .clip(RoundedCornerShape(topStart = topCorner, topEnd = topCorner))
                .then(background)
                .nestedScroll(nestedConnection)
                // 非滚动区拖拽：整面板可拖（内容滚动区由嵌套滚动
                // 先行消费，子控件点按不受影响）。
                .draggable(
                    state = dragState,
                    orientation = Orientation.Vertical,
                    onDragStopped = { velocity -> settle(velocity) },
                ),
        ) {
            // 拖柄区：整宽视觉提示，柄 pill 居中（32×4dp 既有规格）。
            Box(
                Modifier.fillMaxWidth().height(28.dp),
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
