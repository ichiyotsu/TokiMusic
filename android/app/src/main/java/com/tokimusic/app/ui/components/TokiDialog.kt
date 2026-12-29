package com.tokimusic.app.ui.components

import com.tokimusic.app.ui.theme.tokiSolidChromeShadow
import com.tokimusic.app.ui.theme.tokiChromeRim
import android.view.WindowManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.res.stringResource
import com.tokimusic.app.R
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.tokimusic.app.ui.theme.tokiSheetGlassModifier
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.theme.LocalReduceMotion

/**
 * 全应用统一弹窗（0.1.21）：结构固定——
 * 左上角 icon → 标题 → 副标题（可省略）→ 正文 → 右下角双按钮
 * （取消 / 确认）。单按钮或带输入的弹窗也走这个组件（正文区放
 * 输入控件，按钮按需只给一个），不留旧 AlertDialog 样式孤岛。
 * 配色全走主题（surfaceContainerHigh / onSurface / error），
 * 深浅模式都成立。
 */
@Composable
fun TokiDialog(
    icon: ImageVector,
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    confirmText: String? = null,
    onConfirm: (() -> Unit)? = null,
    confirmEnabled: Boolean = true,
    dismissText: String? = stringResource(R.string.common_cancel),
    confirmDestructive: Boolean = false,
    content: @Composable () -> Unit = {},
) {
    // 小弹窗（Cirro ModalBottomDialog 量级）：内容 scale 0.92→1 +
    // fade，spring 250/-0.1 过阻尼无回弹。Dialog 窗口退场由系统
    // 即时卸载、无退场动画通道（不为此自研窗口层），进场单侧落地。
    val reduceMotion = LocalReduceMotion.current
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val padRegion = usePadPopupRegion()
    val haze = LocalPopupBackdrop.current
    val dialogContent: @Composable () -> Unit = {
      AnimatedVisibility(
        visible = visible || reduceMotion,
        enter = if (reduceMotion) EnterTransition.None else scaleIn(TokiMotion.dialog(), initialScale = 0.92f) + fadeIn(TokiMotion.scrimTween()),
        exit = fadeOut(TokiMotion.exitTween()),
      ) {
        val shape = RoundedCornerShape(PopupCornerRadius)
        Surface(
            modifier = modifier.fillMaxWidth().tokiSolidChromeShadow(shape).clip(shape)
                .then(if (haze == null) Modifier else tokiSheetGlassModifier(haze))
                .tokiChromeRim(shape)
                .pointerInput(Unit) { detectTapGestures(onTap = {}) },
            shape = shape,
            color = if (haze == null) MaterialTheme.colorScheme.surfaceContainerHigh else Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp)) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (confirmDestructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.height(16.dp))
                TokiText(title, style = MaterialTheme.typography.titleLarge)
                if (subtitle != null) {
                    Spacer(Modifier.height(4.dp))
                    TokiText(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(Modifier.height(12.dp))
                content()
                Spacer(Modifier.height(20.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    if (dismissText != null) {
                        TextButton(onClick = onDismiss) { TokiText(dismissText) }
                    }
                    if (confirmText != null && onConfirm != null) {
                        TextButton(onClick = onConfirm, enabled = confirmEnabled) {
                            TokiText(
                                confirmText,
                                color = if (confirmDestructive) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                            )
                        }
                    }
                }
            }
        }
      }
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = !padRegion,
            decorFitsSystemWindows = !padRegion,
        ),
    ) {
        val view = LocalView.current
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window
                ?.clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
        }
        if (padRegion) {
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.matchParentSize().clickable(indication = null, interactionSource = null, onClick = onDismiss))
                Box(
                    Modifier.align(AbsoluteAlignment.CenterRight)
                        .fillMaxWidth(PadPopupWidthFraction).fillMaxHeight()
                        .safeDrawingPadding().imePadding().padding(PopupEdgeInset),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(Modifier.widthIn(max = 480.dp)) { dialogContent() }
                }
            }
        } else {
            dialogContent()
        }
    }
}
