package com.tokimusic.desktop.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tokimusic.desktop.AppState
import com.tokimusic.desktop.ui.theme.CoverColors
import com.tokimusic.desktop.ui.theme.LocalDarkTheme
import com.tokimusic.desktop.ui.theme.MiniPlayerGlassBackdrop
import com.tokimusic.desktop.ui.theme.fontFamilyForText
import com.tokimusic.desktop.ui.theme.LocalTokiSheetGlass
import com.tokimusic.desktop.ui.theme.detailCoverThemeFor
import com.tokimusic.desktop.ui.theme.compositeOver
import com.tokimusic.desktop.ui.theme.TokiSheetGlassStyle
import com.tokimusic.desktop.ui.theme.sheetButtonTheme
import com.tokimusic.desktop.ui.theme.tokiPageColor
import kotlin.math.roundToInt

/** Current-song actions and lyric settings follow the Android Pad floating-panel layout. */
@Composable
fun MoreSheet(
    state: AppState,
    coverColors: CoverColors,
    onPlayNext: () -> Unit,
    onListenTogether: () -> Unit,
    onDismiss: () -> Unit,
    docked: Boolean = false,
) {
    val theme = detailCoverThemeFor(coverColors, lightMode = !LocalDarkTheme.current)
    val backdrop = tokiPageColor()
    val panelColor = compositeOver(theme.container.copy(alpha = 0.88f), backdrop)
    val scheme = MaterialTheme.colorScheme.copy(
        primary = theme.accent,
        onPrimary = theme.accentOn,
        primaryContainer = theme.containerStrong,
        onPrimaryContainer = theme.onContainer,
        surface = panelColor,
        onSurface = theme.onContainer,
        onSurfaceVariant = theme.onContainer.copy(alpha = 0.80f),
        surfaceContainerHighest = theme.containerStrong,
    )
    MaterialTheme(colorScheme = scheme) {
        CompositionLocalProvider(
            LocalTokiSheetGlass provides TokiSheetGlassStyle(
                veilColor = theme.containerStrong,
                accentColor = theme.accent,
                accentOnColor = theme.accentOn,
                contentColor = theme.onContainer,
                backdrop = panelColor,
            ),
        ) {
            TwoDetentSheet(
                onDismiss = onDismiss,
                contentMaxWidth = 640.dp,
                initiallyExpanded = docked,
                panelColor = panelColor,
            ) {
                androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize()) {
                    item { MoreSheetPanelContent(state, onPlayNext, onListenTogether) }
                }
            }
        }
    }
}

/** Do not repeat the song title or art already shown on the player under the panel. */
@Composable
private fun MoreSheetPanelContent(
    state: AppState,
    onPlayNext: () -> Unit,
    onListenTogether: () -> Unit,
) {
    Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
        MoreSheetCard(SegmentPosition.Single) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                MoreSheetActionCell(
                    Icons.Rounded.Groups, "一起听", onListenTogether,
                    Modifier.weight(1f),
                )
                Box(
                    Modifier.width(1.dp).height(32.dp)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)),
                )
                MoreSheetActionCell(
                    Icons.Rounded.PlaylistAdd, "下一首播放", onPlayNext,
                    Modifier.weight(1f).padding(start = 16.dp),
                )
            }
        }
        // 歌词设定组：四个开关 + 逐字时序（行 + 滑杆 + 说明同属末项）。
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            MoreSheetCard(SegmentPosition.First, onClick = { state.showTranslation = !state.showTranslation }) {
                MoreSheetSwitchRow(Icons.Rounded.Translate, "翻译", state.showTranslation) { state.showTranslation = it }
            }
            MoreSheetCard(SegmentPosition.Middle, onClick = { state.showRomaji = !state.showRomaji }) {
                MoreSheetSwitchRow(Icons.Rounded.TextFields, "罗马音", state.showRomaji) { state.showRomaji = it }
            }
            MoreSheetCard(SegmentPosition.Last, onClick = { state.lyricDistanceBlur = !state.lyricDistanceBlur }) {
                // 关时只关距离模糊，淡化与动画不受影响（接线在 LyricsView）。
                MoreSheetSwitchRow(Icons.Rounded.BlurOn, "歌词模糊", state.lyricDistanceBlur) { state.lyricDistanceBlur = it }
            }
        }
    }
}

/**
 * 「更多」面板的分组卡（Android MoreSheetCard）：与「我的」页同组件
 * TokiSettingsCard，横向边距 0（面板列已留 24dp）。
 */
@Composable
private fun MoreSheetCard(
    position: SegmentPosition,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    // 批次 B 第 7 项：不传 containerColor——面板内自动走封面
    // 主题色玻璃合成底（TokiSettingsCard 自动口径）。
    TokiSettingsCard(
        position = position,
        onClick = onClick,
        horizontalMargin = 0.dp,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
        content = content,
    )
}

/** 「更多」面板两列动作格：64dp 高、24dp 图标、titleMedium；整格可点。 */
@Composable
private fun MoreSheetActionCell(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.height(64.dp).clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
        TokiText(label, style = MaterialTheme.typography.titleMedium)
    }
}

/**
 * 「更多」面板开关行：64dp 高、24dp 图标、titleMedium + 行尾 Switch。
 * 整行点按由卡片层（MoreSheetCard 的 onClick）承担（0128 第 17 条），
 * 行本身不挂 clickable；点 Switch 走它自己的 onCheckedChange。
 */
@Composable
private fun MoreSheetSwitchRow(icon: ImageVector, label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(64.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
        TokiText(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        TokiSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
