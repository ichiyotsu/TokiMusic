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
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Cast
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
import com.tokimusic.desktop.data.Song
import com.tokimusic.desktop.ui.theme.CoverColors
import com.tokimusic.desktop.ui.theme.LocalDarkTheme
import com.tokimusic.desktop.ui.theme.MiniPlayerGlassBackdrop
import com.tokimusic.desktop.ui.theme.fontFamilyForText
import com.tokimusic.desktop.ui.theme.TokiDarkSheetTheme
import com.tokimusic.desktop.ui.theme.TokiSheetGlassStyle
import com.tokimusic.desktop.ui.theme.sheetButtonTheme
import com.tokimusic.desktop.ui.theme.tokiPageColor
import kotlin.math.roundToInt

/**
 * 播放器「更多」面板（批次 B 第 7 项 + 批次 D Pad 5）：手机/Pad
 * 同装两档底部 sheet（本体全宽贴窗口底边、内容限宽 640dp 居中、
 * 2/3 + 撑满），黑底低模糊合成、内容恒深色系、按钮/卡片走封面
 * 主题色（深色系）。在壳根层渲染，恒关于当前歌曲。投放桌面无
 * 设施，[castActive] 恒 false、点击如实提示。
 */
@Composable
fun MoreSheet(
    state: AppState,
    song: Song,
    coverColors: CoverColors,
    castActive: Boolean,
    onPlayNext: () -> Unit,
    onCast: () -> Unit,
    onDismiss: () -> Unit,
    docked: Boolean = false,
) {
    @Suppress("UNUSED_EXPRESSION") docked
    val sheetTheme = sheetButtonTheme(coverColors)
    val backdrop = tokiPageColor()
    TokiDarkSheetTheme(
        TokiSheetGlassStyle(
            veilColor = sheetTheme.containerStrong,
            accentColor = sheetTheme.accent,
            accentOnColor = sheetTheme.accentOn,
            contentColor = sheetTheme.onContainer,
            backdrop = backdrop,
        ),
    ) {
        TwoDetentSheet(onDismiss = onDismiss, contentMaxWidth = 640.dp) {
            androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize()) {
                item { MoreSheetPanelContent(state, song, castActive, onPlayNext, onCast) }
            }
        }
    }
}

/**
 * 「更多」面板内容（Android MoreSheetPanelContent，两种形态共用一份）：
 * 拖柄 + 头部（封面 56 圆角 16 + 歌名 + 「歌手 · 专辑 · 时长」行）+
 * 操作组（Single 卡内两格：投放 / 下一首播放，中间 1dp×32dp 分隔）+
 * 歌词设定组（翻译 / 罗马音 / 逐字高亮 / 歌词模糊四开关 + 逐字时序行）。
 * 开关与滑杆直接写 AppState 的持久化状态（与设置页歌词组同一批存储
 * 值，改完立即生效——本节点把卡拉OK / 距离模糊 / 时移三参数的写入点
 * 接在这里）。头部行首的源图标桌面未移植（无来源字段与品牌图标资源，
 * 与 Home 新歌行同口径，见 0141 差异清单第 8 条）。
 */
@Composable
private fun MoreSheetPanelContent(
    state: AppState,
    song: Song,
    castActive: Boolean,
    onPlayNext: () -> Unit,
    onCast: () -> Unit,
) {
    Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
        // 封面的上边距与左边距对齐（0126 第 6 项）：左边距 = 本列 24dp；
        // 上边距 = 拖柄区 16（上）+ 4（柄高）+ 4（下）= 24dp。
        Spacer(Modifier.height(8.dp))
        // 右侧信息列顶端与封面顶端对齐（0124 第 6 项口径）。
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AsyncCover(song.picUrl, Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Crop)
            Column(Modifier.weight(1f)) {
                TokiText(song.name, fontFamily = fontFamilyForText(song.name), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                // 0128 第 4 条：文本 =「歌手 · 专辑 · 时长」；专辑为空整段
                // 省略，时长为 0 时省略（发行日期已自本行移除）。
                TokiText(
                    listOf(
                        song.artistText,
                        song.albumName,
                        if (song.durationMs > 0) formatDuration(song.durationMs) else "",
                    ).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = fontFamilyForText(song.artistText),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        // 操作组（0126 第 4 项）：一张 Single 卡内两格 + 中间细分隔线，
        // 格高 64dp（行高标准）。喜欢不在此面板（走播放器星标）。
        Spacer(Modifier.height(12.dp))
        MoreSheetCard(SegmentPosition.Single) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                MoreSheetActionCell(
                    if (castActive) Icons.Rounded.Cast else Icons.Outlined.Cast, "投放", onCast,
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
