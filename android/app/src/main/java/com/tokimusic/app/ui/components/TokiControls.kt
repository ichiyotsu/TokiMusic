package com.tokimusic.app.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.tokimusic.app.ui.theme.LocalTokiSheetGlass
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.theme.thumbVelocityDeform
import kotlinx.coroutines.delay

/**
 * Switch / Slider thumb 定制（Phase C 第 3 步，Glasmio 控件按压）：
 * thumb 按下放大 1.5×、lift 最短保持 220ms、速度形变横拉纵压
 * ±20% 封顶（thumbVelocityDeform）。仍是 M3 组件本体，只定制
 * thumb 槽——轨道/手势/无障碍语义不动。
 */

/** lift 状态机：按下浮起，松开不足 220ms 先等满再落下。返回当前 scale。 */
@Composable
private fun rememberThumbLiftScale(active: Boolean): Float {
    var held by remember { mutableStateOf(false) }
    var startMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(active) {
        if (active) {
            startMs = System.currentTimeMillis()
            held = true
        } else if (held) {
            val remain = TokiMotion.THUMB_LIFT_MIN_HOLD_MS - (System.currentTimeMillis() - startMs)
            if (remain > 0) delay(remain)
            held = false
        }
    }
    val scale by animateFloatAsState(
        targetValue = if (held) TokiMotion.THUMB_PRESS_SCALE else 1f,
        animationSpec = TokiMotion.thumbLift(),
        label = "thumbLift",
    )
    return scale
}

/**
 * M3 Switch + 定制 thumb：thumbContent 画一颗与 M3 默认 thumb 同色
 * 同径的圆（checked 24dp primary / unchecked 16dp outline），按下
 * 1.5× 浮起；切换行程中按剩余进度近似速度做横拉纵压形变。
 */
@Composable
fun TokiSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val liftScale = rememberThumbLiftScale(pressed)
    val progress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = TokiMotion.standard(),
        label = "switchThumbProgress",
    )
    val thumbSize by animateDpAsState(
        targetValue = if (checked) 24.dp else 16.dp,
        animationSpec = TokiMotion.standard(),
        label = "switchThumbSize",
    )
    val deform = thumbVelocityDeform(((if (checked) 1f else 0f) - progress) * 2f)
    // 2026-12-13 第 9 项：开态分辨不清的根源——定制 thumb 开态
    // 画 primary，与 M3 默认开态轨道（同为 primary 浅米色）同色，
    // thumb 融进轨道只剩一坨浅色。显式配色：开态轨道 primary +
    // thumb onPrimary（深棕），关态轨道 surfaceContainerHighest
    // + thumb onSurfaceVariant + outline 描边，深浅模式都分明。
    val scheme = MaterialTheme.colorScheme
    // 批次 B 第 7 项：两档面板内开态轨道走封面主题 accent（与
    // 按钮底同源），thumb 用成对 accentOn；面板外口径不变。
    val sheetGlass = LocalTokiSheetGlass.current
    val checkedTrack = sheetGlass?.accentColor ?: scheme.primary
    val checkedThumb = sheetGlass?.accentOnColor ?: scheme.onPrimary
    val thumbColor = if (checked) checkedThumb else scheme.onSurfaceVariant
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
        interactionSource = interaction,
        colors = androidx.compose.material3.SwitchDefaults.colors(
            checkedThumbColor = checkedThumb,
            checkedTrackColor = checkedTrack,
            checkedBorderColor = checkedTrack,
            uncheckedThumbColor = scheme.onSurfaceVariant,
            uncheckedTrackColor = scheme.surfaceContainerHighest,
            uncheckedBorderColor = scheme.outline,
        ),
        thumbContent = {
            Box(
                Modifier
                    .size(thumbSize)
                    .graphicsLayer {
                        scaleX = liftScale * deform.first
                        scaleY = liftScale * deform.second
                    }
                    .clip(CircleShape)
                    .background(if (enabled) thumbColor else thumbColor.copy(alpha = 0.38f)),
            )
        },
    )
}

/**
 * M3 Slider + 定制 thumb：竖 pill（4×28dp，与播放器进度条同形），
 * 按下/拖动 1.5× 浮起（最短 220ms），拖动速度驱动横拉纵压形变。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TokiSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    onValueChangeFinished: (() -> Unit)? = null,
    colors: SliderColors? = null,
    thumbColor: Color? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val dragged by interaction.collectIsDraggedAsState()
    val liftScale = rememberThumbLiftScale(pressed || dragged)
    // 拖动速度（归一到量程/秒）：onValueChange 里差分，形变随速度。
    var velocityFraction by remember { mutableFloatStateOf(0f) }
    var lastValue by remember { mutableFloatStateOf(value) }
    var lastTimeMs by remember { mutableLongStateOf(0L) }
    val deform = thumbVelocityDeform(velocityFraction)
    // M3 1.5 的 value 版 Slider 无 thumb 槽，只有 state 版有——
    // 内部持 SliderState 并与外部 value 同步（拖动中不回灌）。
    val sliderState = remember(valueRange, steps) { SliderState(value, steps, valueRange) }
    LaunchedEffect(value, dragged) {
        if (!dragged && sliderState.value != value) sliderState.value = value
    }
    Slider(
        state = sliderState,
        onValueChange = { v: Float ->
            val now = System.currentTimeMillis()
            val range = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
            if (lastTimeMs > 0L && now > lastTimeMs) {
                val perSec = ((v - lastValue) / range) / ((now - lastTimeMs) / 1000f)
                velocityFraction = (perSec / 2f).coerceIn(-1f, 1f)
            }
            lastValue = v
            lastTimeMs = now
            onValueChange(v)
        },
        modifier = modifier,
        enabled = enabled,
        onValueChangeFinished = {
            velocityFraction = 0f
            onValueChangeFinished?.invoke()
        },
        colors = colors ?: LocalTokiSheetGlass.current?.let { sheet ->
            SliderDefaults.colors(
                thumbColor = sheet.accentColor,
                activeTrackColor = sheet.accentColor,
                inactiveTrackColor = sheet.accentColor.copy(alpha = 0.32f),
            )
        } ?: SliderDefaults.colors(),
        interactionSource = interaction,
        thumb = {
            Box(
                Modifier
                    .size(width = 4.dp, height = 28.dp)
                    .graphicsLayer {
                        scaleX = liftScale * deform.first
                        scaleY = liftScale * deform.second
                    }
                    .background(thumbColor ?: LocalTokiSheetGlass.current?.accentColor ?: MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp)),
            )
        },
    )
}

/** 播放器进度条 thumb 的 lift scale（state 版 Slider 共用同一状态机）。 */
@Composable
fun rememberPlayerThumbLiftScale(active: Boolean): Float = rememberThumbLiftScale(active)
