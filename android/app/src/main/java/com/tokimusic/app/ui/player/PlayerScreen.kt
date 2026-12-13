package com.tokimusic.app.ui.player

import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Highlight
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.outlined.Cast
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProgressIndicatorDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.tokimusic.app.data.lyric.LyricLine
import androidx.compose.ui.res.stringResource
import com.tokimusic.app.R
import com.tokimusic.app.data.lyric.YrcParser
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Song
import com.tokimusic.app.player.LiveLyricLine
import com.tokimusic.app.player.PlayMode
import com.tokimusic.app.player.PlayerState
import com.tokimusic.app.player.nextModeAfterTap
import com.tokimusic.app.player.queueModeSegment
import com.tokimusic.app.player.queueRowState
import com.tokimusic.app.player.QueueRowState
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.components.SegmentPosition
import com.tokimusic.app.ui.components.predictiveBackTransform
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.theme.coverTrajectoryRect
import com.tokimusic.app.ui.components.EqualizerBars
import com.tokimusic.app.ui.components.TokiSlider
import com.tokimusic.app.ui.components.TokiSwitch
import com.tokimusic.app.ui.components.rememberPlayerThumbLiftScale
import com.tokimusic.app.ui.components.SongRow
import com.tokimusic.app.ui.components.ArtistTapTarget
import com.tokimusic.app.ui.components.SourceIcon
import com.tokimusic.app.ui.components.artistTapTarget
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.moreSheetGlassVeil
import com.tokimusic.app.ui.theme.TokiDarkSheetTheme
import com.tokimusic.app.ui.theme.TokiSheetGlassStyle
import com.tokimusic.app.ui.theme.detailCoverThemeFor
import com.tokimusic.app.ui.theme.sheetButtonTheme
import com.tokimusic.app.ui.theme.tokiContentGlassMiniPlayer
import com.tokimusic.app.ui.theme.tokiSheetGlassModifier
import com.tokimusic.app.ui.components.fadingEdges
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import com.tokimusic.app.ui.components.TokiLongPressLabel
import com.tokimusic.app.ui.components.formatDuration
import com.tokimusic.app.ui.pressRebound
import com.tokimusic.app.ui.pressScale
import com.tokimusic.app.ui.theme.TokiPlayKey
import com.tokimusic.app.ui.components.TokiGlassIconButton
import com.tokimusic.app.ui.theme.TokiPlayKeyIcon
import com.tokimusic.app.ui.theme.CoverColors
import com.tokimusic.app.ui.theme.TokiScrollChipBackdrop
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.roundToInt
import com.tokimusic.app.ui.components.TokiText

/**
 * TokiMusic 迷你播放器：深灰胶囊（#2C2C2E），16dp 边距，小封面 + 歌名/歌手 +
 * 播放/下一曲两钮，底部 2dp 细进度线。悬浮在导航胶囊上方。
 *
 * 第二轮第 1 项：迷你播放器之前是纯色卡片、完全没有模糊，亮背景下显透。
 * 曾与导航胶囊同配方（加强档磨砂 32dp + 45% veil）。
 * 0.1.18 第 25 项：拆出自己的玻璃（调用方传 tokiContentGlassMiniPlayer）——
 * 85dp 强模糊、不上色（无 tint、无 veil），纯模糊背后内容；玻璃关闭时
 * 回退纯色 #2C2C2E（[glass] 只在 glassOn 时才被套用）。
 * 0.1.19 第 5 项：纯模糊在纯黑背景上看不见——调用方在模糊之上叠一层
 * 动态底（25% 深灰基准、按封面亮度提亮/加深，见 miniPlayerGlassVeil），
 * 本组件的形状/布局不变。
 * 0.1.21 第 4 项：玻璃关的实色回退已删，glass 恒套用，glassOn 参数删除。
 */
/**
 * 本轮（0127）第 11 条：MiniPlayer 第一行的实时歌词文本（纯函数）。
 * 当前行按 [YrcParser.activeLineIndex] 判定（与实时歌词通知 / 悬浮
 * 歌词同一口径）；无歌词、位置在首行之前、当前行文本为空（间奏
 * 空行）时回退歌名——第一行永不留空。
 */
fun miniPlayerLyricText(lines: List<LyricLine>, positionMs: Long, fallbackTitle: String): String {
    val idx = YrcParser.activeLineIndex(lines, positionMs)
    if (idx < 0) return fallbackTitle
    return lines[idx].text.trim().ifEmpty { fallbackTitle }
}

/**
 * 本轮（0127）第 12 条：MiniPlayer Pro 的长按触发时长（毫秒）。
 * 初版 3 秒，0.1.25 真机反馈后改 1.5 秒（用户 2026-11-28 定）。
 * 纯值，单测锁定。
 */
internal const val MINI_PRO_LONG_PRESS_MS = 1_500L

@Composable
fun MiniPlayer(
    state: PlayerState,
    vm: AppViewModel,
    onOpen: () -> Unit,
    glass: Modifier = Modifier,
    coverColors: CoverColors? = null,
    onProTrigger: () -> Unit = {},
    // Phase C 第 2 步：sheet 的 collapsed 内容层形态——几何/玻璃/圆角
    // 归 PlayerSheet 容器，本组件只画内容（去自带横边距与玻璃）；
    // 封面由 sheet 的单封面 overlay 绘制（coverHidden 时本处隐形、
    // 占位保留）；pressInteraction 供 sheet 做按压膨胀+高光连续性。
    sheetContent: Boolean = false,
    coverHidden: Boolean = false,
    // 2026-12-12 第 2a 项：自绘封面透明度（绘制期读，sheet 转场
    // 初段与 overlay 交叉淡入用）；默认恒 1。
    coverAlpha: () -> Float = { 1f },
    pressInteraction: MutableInteractionSource? = null,
    // 2026-12-11 第 1 项：详情页封面主题色——非空时内容色（歌词行/
    // 歌名行/播放图标/进度条）走主题 on 色，与根层换好的主题底配对；
    // 空 = 现状（主题 onSurface + #D9D9D9 副行 + 歌曲封面进度色）。
    theme: com.tokimusic.app.ui.theme.DetailCoverTheme? = null,
    // 2026-12-13 批次 A 第 4 项：详情页内极淡阴影边缘（Pad 本体
    // 形态用；手机 sheetContent 形态阴影在 PlayerSheet 容器上）。
    faintShadow: Boolean = false,
) {
    val song = state.current ?: return
    var pos by remember { mutableLongStateOf(0L) }
    // 0.1.13 第 3 项（发热）：暂停时把 500ms 轮询降到 2000ms（暂停态
    // 进度不动，轮询只是为了暂停中 seek 后同步一次）。
    LaunchedEffect(state.index, state.isPlaying) {
        while (true) {
            pos = vm.player.currentPosition()
            delay(if (state.isPlaying) 500 else 2000)
        }
    }
    // 本轮（0127）第 11 条：第一行实时歌词（随 pos 轮询更新，与位置
    // 同一节拍）；第二行「歌名 · 歌手」。
    val lyrics by vm.lyrics.collectAsState()
    val lyricLine = miniPlayerLyricText(lyrics, pos, song.name)
    // 本轮（0127）第 12 条：长按满 1.5 秒触发 MiniPlayer Pro 的时间戳
    // （墙钟），onOpen 据此吞掉触发后紧跟的那次点按。
    var proFiredWallMs by remember { mutableLongStateOf(0L) }
    val playLabel = if (state.isPlaying) stringResource(R.string.common_pause) else stringResource(R.string.common_play)
    // 0.1.21：左右划切歌的累计位移（pointerInput 里累加，松手按
    // 72dp 阈值判定；点按打开播放页不受影响——拖动成立后 click
    // 会被手势消费取消）。
    var swipeTotalPx by remember { mutableFloatStateOf(0f) }
    val scheme = MaterialTheme.colorScheme
    // 0.1.18 第 6 项：播放/暂停 icon 切换补淡入淡出 + 缩放（之前瞬切）。
    val shape = RoundedCornerShape(percent = 50)
    Box(
        (if (sheetContent) {
            Modifier.fillMaxSize()
        } else {
            Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                .then(if (faintShadow) Modifier.then(com.tokimusic.app.ui.theme.tokiFaintShadowModifier(1f, shape)) else Modifier)
                .clip(shape).then(glass)
        })
            // 本轮（0127）第 12 条：长按触发 Pro 后 600ms 内的点按吞掉
            // （松手时观察者已 consume 抬手事件，这里是双保险）。
            .clickable(
                interactionSource = pressInteraction,
                indication = if (pressInteraction != null) null else ripple(),
            ) {
                if (System.currentTimeMillis() - proFiredWallMs > 600) onOpen()
            }
            // 本轮（0127）第 12 条：长按满 1.5 秒触发 MiniPlayer Pro——
            // Initial 阶段被动观察（不打扰点按/横滑/钮的既有手势）：
            // 按住不放、位移不超 touchSlop 满 1.5 秒即触发；触发后
            // consume 该指针的后续事件（抬手不再算点按、拖动不再切歌）。
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val first = awaitPointerEvent(PointerEventPass.Initial)
                        val down = first.changes.firstOrNull { it.changedToDown() } ?: continue
                        val downId = down.id
                        val downPos = down.position
                        val deadline = down.uptimeMillis + MINI_PRO_LONG_PRESS_MS
                        var lastUptime = down.uptimeMillis
                        var fired = false
                        var done = false
                        while (!done && !fired) {
                            val remaining = deadline - lastUptime
                            if (remaining <= 0) {
                                fired = true
                                proFiredWallMs = System.currentTimeMillis()
                                onProTrigger()
                                break
                            }
                            val ev = withTimeoutOrNull(remaining) {
                                awaitPointerEvent(PointerEventPass.Initial)
                            }
                            if (ev == null) {
                                fired = true
                                proFiredWallMs = System.currentTimeMillis()
                                onProTrigger()
                            } else {
                                val ch = ev.changes.firstOrNull { it.id == downId } ?: continue
                                lastUptime = ch.uptimeMillis
                                if ((ch.previousPressed && !ch.pressed)) {
                                    done = true
                                } else if ((ch.position - downPos).getDistance() > viewConfiguration.touchSlop) {
                                    done = true
                                }
                            }
                        }
                        while (fired && !done) {
                            val ev = awaitPointerEvent(PointerEventPass.Initial)
                            val ch = ev.changes.firstOrNull { it.id == downId } ?: continue
                            ch.consume()
                            if ((ch.previousPressed && !ch.pressed)) done = true
                        }
                    }
                }
            }
            // 0.1.21：左右划切歌——左划下一首、右划上一首（72dp
            // 阈值触发）；进度条是纯展示（不可交互），不与手势冲突。
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { swipeTotalPx = 0f },
                    onHorizontalDrag = { _, dragAmount -> swipeTotalPx += dragAmount },
                    onDragEnd = {
                        val thresholdPx = 72.dp.toPx()
                        when {
                            swipeTotalPx <= -thresholdPx -> vm.player.next()
                            swipeTotalPx >= thresholdPx -> vm.player.previous()
                        }
                        swipeTotalPx = 0f
                    },
                    onDragCancel = { swipeTotalPx = 0f },
                )
            },
    ) {
        Column {
            // 本轮（0132）第 6 条：播放钮距右与距底等距——钮右缘到胶囊
            // 右缘 = Row 右 padding；钮下缘到胶囊下缘 = Row 下 padding
            // 6dp + 进度条 2dp = 8dp。旧值右 padding 9dp（差 1dp 且是
            // 唯一不对称处，手机/Pad 共用本组件、一处修两端）。改右
            // padding 为 8dp，两距同为 8dp；左侧 9dp 不动（封面中线
            // 与进度条 38dp 锚点按左侧几何算，不受影响），总高不变。
            Row(Modifier.padding(start = 9.dp, end = 8.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // 0.1.13 第 9 项：迷你封面 48dp → 56dp。
                // 0.1.18 第 7 项：封面圆角改回 0.1.16 的 14dp（0.1.17 第 5 项
                // 改成的 percent 50 近圆形撤回；外层 shape 本就是 0.1.16 的
                // percent 50，未动）；高度降 10%：封面 56dp → 50dp、Row
                // padding 10dp → 9dp，总高 78dp → 70dp（-10.3%）。
                // 0.1.18 第 19 项：播放钮 48dp → 56dp、图标 28dp → 32dp；
                // Row 纵向 padding 9dp → 6dp（横向仍 9dp），总高仍 70dp
                //（6+56+6+2）；下一首钮 offset x -6dp 左移（与播放钮间距
                // 10dp → 4dp 视觉），封面/歌名区不动。
                // 0.1.21 第 3 项：封面再往右挪一点——offset x +4dp（仅
                // 视觉位移，不动 Row 布局与歌名/按钮位置）；封面竖直中
                // 线随之从 34dp 移到 38dp，进度条两端跟着改（见下）。
                // Phase C 第 2 步：0144 T1 共享元素退役——sheet 形态下
                // 封面所有权归单封面 overlay，本处只留 50dp 占位
                // （coverHidden 时隐形）；Pad 形态照常自绘。
                Box(
                    Modifier.offset(x = 4.dp).size(50.dp)
                        .graphicsLayer { alpha = if (coverHidden) 0f else coverAlpha() }
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.Black.copy(alpha = 0.3f)),
                ) {
                    AsyncImage(song.picUrl, song.name, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                }
                Column(Modifier.weight(1f)) {
                    // 本轮（0127）第 11 条：第一行 = 实时歌词行（无歌词
                    // 回退歌名，见 miniPlayerLyricText），长行走跑马灯；
                    // 第二行 =「歌名 · 歌手」。
                    // 0.1.17 第 5 项：第二行颜色 #d9d9d9。
                    ConditionalFadeMarqueeText(
                        lyricLine,
                        fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(lyricLine),
                        style = MaterialTheme.typography.titleMedium,
                        color = theme?.onContainer ?: Color.Unspecified,
                    )
                    TokiText("${song.name} · ${song.artistText}", fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(song.artistText), maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall, color = theme?.onContainer?.copy(alpha = 0.72f) ?: Color(0xFFD9D9D9))
                }
                // 第六轮第 32 项：迷你播放器的播放 / 下一曲钮也按压回弹（计划里
                // 写的“星标/更多”在 MiniPlayer 里不存在——这里只有播放与下一曲
                // 两个圆钮；星标/更多在播放器标题行，走 CircleArtButton）。
                TokiLongPressLabel(playLabel) {
                    val playInteraction = remember { MutableInteractionSource() }
                    // 2026-12-13 第 1 项：播放钮不要底色——去掉白色
                    // 圆底与描边，只留图标（主题色/主题 on 色），
                    // 按压回弹保留。
                    Box(
                        Modifier.size(56.dp).clip(RoundedCornerShape(percent = 50))
                            .clickable(interactionSource = playInteraction, indication = null) { vm.player.toggle() }
                            .pressRebound(playInteraction),
                        contentAlignment = Alignment.Center,
                    ) {
                        AnimatedContent(
                            targetState = state.isPlaying,
                            transitionSpec = {
                                (fadeIn(TokiMotion.fade()) + scaleIn(TokiMotion.standard(), initialScale = 0.8f)) togetherWith
                                    (fadeOut(TokiMotion.fade()) + scaleOut(TokiMotion.standard(), targetScale = 0.8f))
                            },
                            label = "miniPlayIcon",
                        ) { playing ->
                            Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, contentDescription = playLabel, tint = theme?.onContainer ?: scheme.onSurface, modifier = Modifier.size(32.dp))
                        }
                    }
                }
                // 0.1.21：下一首按钮移除（左右划切歌替代）；播放 /
                // 暂停钮成为控制区最右端的唯一按钮。
            }
            // 第五轮第 9 项：细进度线用当前播放歌曲的封面取色（与播放器页
            // 滑杆同款逻辑）；没传取色时走默认主题色。
            // 0.1.19 第 2 项：改前进度条 fillMaxWidth 通栏——胶囊两端是
            // 半圆弧，条的两端伸进弧区、视觉上漏出胶囊轮廓（玻璃开时
            // 85dp 无色模糊下更明显）。改成横向内收：start 34dp = Row
            // 横向 padding 9dp + 封面 50dp 的一半，即 0% 正对封面竖直
            // 中线（也正好是胶囊左半圆的弧心 x≈35dp 处，条从胶囊全高
            // 位置起步）；end 9dp 与 Row 右侧 padding 一致，100% 停在
            // 内容内侧右缘。条高 2dp 与颜色不动，外层 Box 的 clip 兜底。
            // 0.1.21 第 2+3 项：封面 offset +4dp 后中线移到 38dp，start
            // 跟到 38dp；end 按用户要求与 0% 等距缩进，同为 38dp（不再
            // 用 Row 右侧 padding 的 9dp）。
            LinearProgressIndicator(
                progress = { if (song.durationMs > 0) (pos.toFloat() / song.durationMs).coerceIn(0f, 1f) else 0f },
                Modifier.fillMaxWidth().padding(start = 38.dp, end = 38.dp).height(2.dp),
                color = theme?.accent ?: coverColors?.onCoverText() ?: ProgressIndicatorDefaults.linearColor,
                trackColor = theme?.onContainer?.copy(alpha = 0.3f) ?: coverColors?.onCoverText()?.copy(alpha = 0.3f) ?: ProgressIndicatorDefaults.linearTrackColor,
            )
        }
    }
}

/**
 * 歌词区底边在面板渐变中的高度比例（纯函数，单测覆盖）：面板渐变
 * 画满整个面板高，歌词区底边在面板底边上方 [bottomInsetPx] 处，
 * 底部淡出端色应取该位置的真实渐变色（与播放器页 0.1.7 的量法
 * 同理）；面板高未知（首帧未量到）时回退 1f。
 */
internal fun miniProBottomFadeFraction(panelHeightPx: Int, bottomInsetPx: Float): Float =
    if (panelHeightPx <= 0) 1f else (1f - bottomInsetPx / panelHeightPx).coerceIn(0f, 1f)

/**
 * 本轮（0127）第 12 条：MiniPlayer Pro——长按 MiniPlayer 满 1.5 秒
 * 触发，在当前页面顶部半屏展开的播放器面板（由 TokiMusicApp 画在
 * 根层）。面板全幅只有歌词：24dp 边距内 LyricsView 复用播放页实现
 * （居左、距离/边缘淡入淡出、字号与逐字/翻译/时序偏移等设置全同
 * 播放页），可滚动、点行跳播；本轮（0132）第 9 条起面板内无任何
 * 控件（原右下播放/暂停键已删）。背景 = 当前歌曲封面取色渐变
 * （coverColors.toBrush()，与播放页同源）；Pad 形态另在右半幅
 * 叠模糊封面背景层（见函数内注释）。
 * 关闭：面板外（下半屏）点按、系统返回键；无当前歌曲时自关。
 *
 * 初版（0.1.25）是横向 1:2 分布：左列封面/歌名/歌手/收藏钮 + 整列
 * 横滑切歌，歌词在右 2/3。0.1.25 真机反馈修复 + 改版（2026-11-28，
 * 用户定）：左列整体删除、歌词全幅；同时修三处缺陷——
 * - 播放键位置：初版把 align(BottomEnd) 放在 TokiLongPressLabel
 *   （TooltipBox）内部的 Box 上——TooltipBox 自身是外层 Box 的子
 *   元素、无 align 时按默认 TopStart 落位，内部 align 是给
 *   TooltipBox 内部布局的 parent data、被吞，键实际落在右列左上
 *   角（截图实证）。0.1.15 第 9 项在歌词区「回到当前行」钮上修过
 *   同款问题：align 必须落在作为目标 Box 直接子元素的普通 Box
 *   上，TooltipBox 只包键本身。本函数按此先例改。
 * - 歌词上下磨砂带伪影（截图顶部黑带 + 底部白色模糊块）：LyricsView
 *   的 tokiGlassFade 用 HazeInput.Backdrop 采样 hazeSource 记录的
 *   窗口内容；本面板画在根层、面板渐变不在 hazeSource 内容树
 *   （TokiMusicApp Scaffold 内容）内，磨砂带采样到的是面板背后的
 *   页面——顶部是页面黑底（黑带）、底部是亮色歌单卡（白块，内含
 *   被糊的封面形状）。播放页同款带正常，是因为播放页在 hazeSource
 *   树内、采样到的正是自己的渐变。本面板传 hazeState = null 关掉
 *   磨砂带，只保留与面板渐变同源的颜色渐变淡出（恒正确）。
 * - 底部淡出端色：初版 colorAt(1f) 取面板最底边色，但歌词区底边
 *   在面板底边上方 24dp 处，端色偏深一截（同播放器页 0.1.7 修过
 *   的错位）；改按量到的面板高取真实位置色
 *   （miniProBottomFadeFraction）。
 * 本轮（0132）第 9 条：① 播放/暂停键整体删除（所有形态）——0128
 * 记录的「回到当前行钮与播放键右下重叠」随之消失，面板内不再有
 * 任何控件，点歌词行跳播保留；② Pad 形态：面板右半幅（50%）铺
 * 当前歌曲封面的模糊化背景层（大半径模糊 + 轻微放大藏边，左缘
 * 以面板渐变底色渐隐衔接），歌词只占左半幅；手机保持整幅歌词。
 * 本轮（0132）第 12 条：① 面板改「更多」页同款设计——玻璃底
 * （tokiContentGlassMiniPlayer + moreSheetGlassVeil，与 MoreSheet
 * 同配方）+ 同款 0.32 黑遮罩 + 同款自绘拖柄（32×4dp），不再是
 * 独立的实色渐变弹窗；LyricsView 内部仍传 hazeState = null
 * （根层采样问题与底材无关，见上）。② Pad 形态改右下停靠面板
 * （0130 第 6 条的停靠形态推广）：宽 560dp（歌词比「更多」页的
 * 操作列表需要更宽，形态同、宽度自定）、高 72%，第 9 条的模糊
 * 封面右半幅层保留在面板内。
 */
@Composable
fun MiniPlayerPro(vm: AppViewModel, coverColors: CoverColors, onClose: () -> Unit, pad: Boolean = false, hazeState: HazeState) {
    val state by vm.player.state.collectAsState()
    val song = state.current
    if (song == null) {
        LaunchedEffect(Unit) { onClose() }
        return
    }
    val lyrics by vm.lyrics.collectAsState()
    // 2026-12-13 第 13 项预测性返回：面板缩放/位移/圆角预览，
    // 确认关闭、取消回弹（transform 挂根 Box）。
    val predictiveState = com.tokimusic.app.ui.components.rememberPredictiveBackState()
    com.tokimusic.app.ui.components.PredictiveBackPreview(state = predictiveState) { onClose() }
    // 底部淡出端色按歌词区底边的真实渐变位置取（见类注释）；布局
    // 量到之前 fraction 回退 1f，首帧即接近正确值（同播放器页口径）。
    val density = LocalDensity.current
    var panelHeightPx by remember { mutableIntStateOf(0) }
    val bottomFadeColor = coverColors.colorAt(
        miniProBottomFadeFraction(panelHeightPx, with(density) { 24.dp.toPx() }),
    )
    Box(Modifier.fillMaxSize().then(Modifier.predictiveBackTransform(predictiveState))) {
        // 本轮（0132）第 12 条：遮罩改「更多」页同款 0.32 黑（原为
        // 全透明点按层）；点按关闭不变，面板画在它之后、面板内触摸
        // 由面板先接。
        Box(
            Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.32f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClose() },
        )
        // 歌词内容抽成 lambda：手机整幅、Pad 左半幅共用一份参数。
        val proLyrics: @Composable () -> Unit = {
            LyricsView(
                lines = lyrics,
                positionProvider = { vm.player.currentPosition() },
                modifier = Modifier.fillMaxSize(),
                showTranslation = vm.store.showTranslation,
                showRomaji = vm.store.showRomaji,
                distanceBlurEnabled = vm.store.lyricDistanceBlur,
                timingOffsetMs = vm.store.lyricTimingOffsetMs,
                isPlaying = state.isPlaying,
                coverColors = coverColors,
                // 根层覆盖层不传 hazeState：面板渐变不在 haze 采样
                // 源内，磨砂淡出带会采样到面板背后的页面（见类注释）。
                hazeState = null,
                bottomFadeColor = bottomFadeColor,
                onSeek = { vm.player.seekTo(it) },
            )
        }
        // 本轮（0132）第 12 条：面板底改「更多」页同款玻璃（配方同
        // MoreSheet：moreSheetGlassVeil 按封面取色 + 深浅模式）。
        val proVeil = moreSheetGlassVeil(coverColors.top, coverColors.bottom, lightMode = !LocalDarkTheme.current)
        // 拖柄 + 歌词的组合（两种形态共用）：拖柄规格与
        // MoreSheetPanelContent 的自绘柄一致（32×4dp、
        // onSurfaceVariant 40%、柄区上 16 下 4）。
        val proContent: @Composable () -> Unit = {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(32.dp, 4.dp).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(2.dp)))
                }
                Box(Modifier.fillMaxSize().padding(24.dp)) {
                    if (pad) {
                        Row(Modifier.fillMaxSize()) {
                            Box(Modifier.weight(1f).fillMaxHeight()) { proLyrics() }
                            Spacer(Modifier.weight(1f))
                        }
                    } else {
                        proLyrics()
                    }
                }
            }
        }
        if (pad) {
            // 本轮（0132）第 12 条 (2)：Pad 右下停靠面板（0130 第 6 条
            // 停靠形态推广到全部弹出面板）；第 9 条的模糊封面右半幅
            // 层保留在面板内（玻璃之上、歌词内容之下）。
            Box(
                Modifier.align(Alignment.BottomEnd)
                    .padding(end = 24.dp, bottom = 24.dp)
                    .navigationBarsPadding()
                    .width(MiniProDockedWidthDp.dp).fillMaxHeight(0.72f)
                    .clip(RoundedCornerShape(28.dp))
                    .tokiContentGlassMiniPlayer(hazeState, proVeil)
                    .onSizeChanged { panelHeightPx = it.height },
            ) {
                // 本轮（0132）第 9 条 (2)：右半幅模糊封面背景层——封面
                // 大半径模糊、放大 1.25 藏模糊边缘；左缘叠一层从面板
                // 底色到透明的横向渐隐，与左半幅衔接，不留硬边。歌词
                // 只占左半幅、不压图，可读性不受影响。
                Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.5f).fillMaxHeight()) {
                    AsyncImage(
                        song.picUrl, song.name,
                        Modifier.fillMaxSize().scale(1.25f).blur(48.dp),
                        contentScale = ContentScale.Crop,
                    )
                    Box(
                        Modifier.fillMaxSize().background(
                            Brush.horizontalGradient(
                                listOf(coverColors.bottom, coverColors.bottom.copy(alpha = 0.45f), Color.Transparent),
                            ),
                        ),
                    )
                }
                proContent()
            }
        } else {
            // 手机：顶部半屏面板形态不变（0128），仅换同款玻璃底 + 拖柄。
            Box(
                Modifier.fillMaxWidth().fillMaxHeight(0.5f).align(Alignment.TopCenter)
                    .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
                    .tokiContentGlassMiniPlayer(hazeState, proVeil)
                    .onSizeChanged { panelHeightPx = it.height },
            ) {
                proContent()
            }
        }
    }
}

/**
 * Immersive full-screen player (a second-level page: no top bar, no bottom bar —
 * the app chrome hides while it is open). The top area flips between the large
 * cover and the full-screen lyrics; the control cluster below is shared.
 * Background is the cover-color warm gradient, not blurred artwork.
 *
 * 第二轮：圆角面板形态（面板在 TokiMusicApp 里包，顶部圆角 32dp、高度略低
 * 于全屏）；左上返回按钮已删，点空白区域返回（封面/歌词区与控制区有
 * 无操作点击屏蔽，不会误触）；逐字高亮固定开启，麦克风按钮已删；
 * 文字与按钮底色全部跟随封面取色。
 * 第三轮第 8 项：封面↔歌词切换按方向区分（进歌词：封面缩小淡出、歌词
 * 淡入上移；回封面反向），歌词行切页时 stagger 入场（只触发一次）。
 */
/**
 * 播放器上半区三视图（0.1.12 播放器升级）：封面 / 歌词 / 队列。
 * 第六轮第 29 项的歌词视图 / 队列可保存要求由它继承（rememberSaveable，
 * 枚举可直接保存）；队列以前是底部弹窗，现在是与封面、歌词平级的全屏视图。
 */
private enum class PlayerView { Cover, Lyrics, Queue }

/**
 * Phase C 第 2 步：展开态封面锚点（PlayerScreen 回报给 PlayerSheet，
 * 决定单封面 overlay 的轨迹终点）——封面视图 = 大封面、歌词/队列
 * 视图 = 控制簇标题行 48dp 迷你封面、沉浸歌词 = 无封面（overlay
 * 末段淡出）。
 */
// 2026-12-13 第 14 项：LyricsTop = 歌词页顶部行 56dp 小封面
// （图一形态），sheet overlay 展开终点随之改到顶部行。
enum class PlayerCoverAnchor { Big, Mini, LyricsTop, Hidden }

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalAnimationApi::class)
@Composable
fun PlayerScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    hazeState: HazeState,
    coverColors: CoverColors,
    onOpenArtist: (Long) -> Unit = {},
    onOpenQqArtist: (String) -> Unit = {},
    pad: Boolean = false,
    onShowMore: () -> Unit = {},
    // Phase C 第 2 步 sheet 接线（仅手机 PlayerSheet 传，Pad 全默认）：
    // coverOverlayActive = 单封面 overlay 正在绘制封面，本页真封面
    // （大封面 + 标题行迷你封面）隐形让位；onCoverAnchor 回报展开态
    // 封面锚点、onControlClusterHeightPx 回报控制簇（含上下 8dp
    // padding）布局高、onBigCoverSizePx 回报大封面布局边长——三者
    // 供 sheet 解析计算 overlay 轨迹终点（量测缓存，见 PlayerSheet）。
    coverOverlayActive: Boolean = false,
    // sheet 形态在 hazeSource 子树外：歌词磨砂带采样到的会是底层
    // 页而非本页渐变（MiniPlayerPro 同款伪影，见其注释），故 sheet
    // 形态关磨砂带、只留颜色渐变淡出；Pad 页面形态照常。
    sheetMode: Boolean = false,
    onCoverAnchor: ((PlayerCoverAnchor) -> Unit)? = null,
    onControlClusterHeightPx: ((Int) -> Unit)? = null,
    onBigCoverSizePx: ((Int) -> Unit)? = null,
) {
    val state by vm.player.state.collectAsState()
    val playMode by vm.player.playMode.collectAsState()
    val lyrics by vm.lyrics.collectAsState()
    val likedIds by vm.likedIds.collectAsState()
    val song = state.current
    var pos by remember { mutableLongStateOf(0L) }
    // 0.1.12：上半区三视图（封面 / 歌词 / 队列），底部三钮切换；
    // 歌词视图 / 队列 / 更多 / 沉浸态可保存——从通知栏媒体卡片点进或
    // 进程重建后，回到播放器页时视图状态保留（第六轮第 29 项）。
    var playerView by rememberSaveable { mutableStateOf(PlayerView.Cover) }
    // 本轮（0132）第 12 条：「更多」页状态提升到 TokiMusicApp 根层
    // （遮罩要盖满状态栏），本页只经 onShowMore 发请求，不再自持
    // showMore / castActive。
    // 第五轮第 17 项：沉浸式歌词——隐藏整个控制区、仅留歌词（双击进，
    // 见第 22 项）。仅在歌词视图有意义，切回封面或切歌时复位。
    var immersiveLyrics by rememberSaveable { mutableStateOf(false) }
    // 本轮（0146）：一起听面板开关（本页自持，面板内容在
    // ListenTogetherPanel；根 Box 末尾渲染，Pad 走停靠形态）。
    var showListenTogether by remember { mutableStateOf(false) }
    val context = LocalContext.current
    LaunchedEffect(state.index) {
        song?.let { vm.loadLyrics(it) }
        // 切歌时沉浸式复位（视图不复位——第 21 项用户确认“切歌不用复位”）。
        immersiveLyrics = false
    }
    // 切回封面视图时沉浸式同步复位。
    LaunchedEffect(playerView) { if (playerView != PlayerView.Lyrics) immersiveLyrics = false }
    // 0.1.13 第 5 项：逐字高亮默认开（设置里的 karaokeHighlight），
    // 话筒开关按钮已删，不留本地 karaokeOn 状态。
    // 0.1.13 第 3 项（发热）：暂停时把 200ms 轮询降到 1000ms（暂停中
    // seek 后同步一次即可）。
    LaunchedEffect(state.isPlaying, state.index) {
        while (true) {
            pos = vm.player.currentPosition()
            delay(if (state.isPlaying) 200 else 1000)
        }
    }
    if (song == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
            TokiText(stringResource(R.string.player_no_current_song), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
        }
        return
    }
    val playLabel = if (state.isPlaying) stringResource(R.string.common_pause) else stringResource(R.string.common_play)
    val liked = song.id in likedIds
    // Phase C 第 2 步：0144 T1 共享元素退役，大封面所有权在转场期间
    // 归 PlayerSheet 的单封面 overlay（coverOverlayActive 时隐形）。
    val coverAnchor = when {
        immersiveLyrics -> PlayerCoverAnchor.Hidden
        playerView == PlayerView.Cover -> PlayerCoverAnchor.Big
        playerView == PlayerView.Lyrics -> PlayerCoverAnchor.LyricsTop
        else -> PlayerCoverAnchor.Mini
    }
    LaunchedEffect(coverAnchor) { onCoverAnchor?.invoke(coverAnchor) }
    // 背景是封面取色的暖渐变（不是模糊封面 + 黑罩）。取色由
    // TokiMusicApp 传入（第三轮第 21 项：外层满屏 Box 共用同一份取色）。
    // 第 12 项：播放器页文字与按钮底色全部跟随封面取色。
    // 批次 B 第 5 项：播放页主题色恒取当前歌曲封面（队列源自歌单
    // 时也不切歌单封面——队列状态只带来源名/键、无歌单封面，且
    // 切歌单色会在进出详情页时跳变；当前封面与背景渐变同源）。
    // 明度档严格按应用模式分系（深色深色系/浅色浅色系，与批次 A
    // 详情页同口径）：标题/副行走色板 title，操作钮底走容器强档，
    // 不再按封面亮度二值黑/白。背景渐变仍是封面取色渐变本身。
    val playerTheme = detailCoverThemeFor(coverColors, lightMode = !LocalDarkTheme.current)
    val onCover = playerTheme.title
    val onCoverDim = playerTheme.titleDim
    val buttonBg = playerTheme.containerStrong.copy(alpha = 0.55f)
    // 第 13 项的播放键圆角动画已随控制簇搬进 PlayerControlCluster。
    // 第五轮第 20(a) 项：封面圆角随视图切换插值（大封面 20dp ↔ 迷你 12dp，
    // 与视图切换同 spec；0.1.18 第 6 项：之前手写 tween(300)，改 spatial spec）。
    val coverCorner by animateDpAsState(
        targetValue = if (playerView == PlayerView.Lyrics) 12.dp else 20.dp,
        // Phase C 第 2 步：歌词态封面变形时钟统一走 TokiMotion.standard。
        animationSpec = TokiMotion.standard(),
        label = "coverCorner",
    )
    // 第五轮第 21 项的封面点按按压源已随封面搬进 PlayerCoverArt。
    // 歌词区底部淡出端色（0.1.7 真机反馈的黑条）：面板渐变从面板顶画到底，
    // 淡出层却只到歌词区底部（约 60% 高），直接用 coverColors.bottom 会比
    // 身后背景深一截。量出面板高与歌词区高，取该位置的真实渐变色。
    // 布局量到之前先按 0.6 估算，首帧就接近正确值。
    val density = LocalDensity.current
    var panelHeightPx by remember { mutableIntStateOf(0) }
    var lyricsBottomFraction by remember { mutableFloatStateOf(0.6f) }
    val bottomFadeColor = coverColors.colorAt(lyricsBottomFraction)
    // 第 11 项：点空白区域返回。根布局接点击；封面/歌词区与控制区各放
    // 一个无操作点击屏蔽，点它们不返回（按钮/滑块/歌词滚动照常）。
    val blankBack = remember { MutableInteractionSource() }
    // 控制区的点击屏蔽（shield）已随控制簇搬进 PlayerControlCluster。
    // 第六轮第 36 项：播放器页歌手名可点进歌手页；QQ 歌的歌手按 mid
    // 进 QQ 歌手页（0.1.15 第 2 项，之前是“暂不支持”提示）；QQ 歌
    // 没有歌手 mid 时仍提示（不进网易云页，id 不是同一空间）。
    // 本轮（0128）第 2 条：分流改走 artistTapTarget——YT/本地歌的
    // 歌手 id=0 旧实现也送进网易云歌手页、必然「载入失败」；现在
    // Unsupported 弹提示（QQ 无 mid 沿用 QQ 专用文案）。
    val openPlayerArtist: (Long) -> Unit = { artistId ->
        when (val target = artistTapTarget(song, artistId)) {
            is ArtistTapTarget.Netease -> onOpenArtist(target.id)
            is ArtistTapTarget.Qq -> onOpenQqArtist(target.mid)
            ArtistTapTarget.Unsupported -> Toast.makeText(
                context,
                context.getString(
                    if (song.source == MusicSource.QQ) R.string.player_qq_artist_unsupported
                    else R.string.player_artist_unsupported,
                ),
                Toast.LENGTH_SHORT,
            ).show()
        }
    }
    // 本轮（0130）第 4 条：歌词 / 队列两个 pane 抽成组合 lambda——手机版
    // 在上半区 AnimatedContent 里按 playerView 切换，Pad 版常驻右列
    // （队列时切队列），内容与手势只有一份实现。单击动作两端不同
    // （手机回封面视图、Pad 只退沉浸），由调用方以 onTapAction 传入；
    // 双击进/出沉浸两端一致，在 lambda 内处理。
    // 第 14 项：面板形态传入文字色 override 与面板底色（底部淡出
    // 端色）；null = 原渐变口径。
    val lyricsPane: @Composable (
        onTapAction: () -> Unit,
        textOverride: Color?,
        dimOverride: Color?,
        panelBg: Color?,
    ) -> Unit = { onTapAction, textOverride, dimOverride, panelBg ->
        // 第五轮第 22 项：歌词区空白手势——单击动作见上；沉浸式下单击
        // 逐级退回普通歌词视图。行点击与“回到当前行”按钮是子级，优先
        // 消费点击；滚动手势不被 detectTapGestures 消费。固有代价：
        // onTap 要等约 300ms 双击超时确认不是双击才触发，单击体感约
        // 慢半秒；若真机觉得拖沓，退路是取消双击、改回单击进沉浸
        // （第 17 项原方案）。
        Box(
            Modifier.fillMaxSize()
                .pointerInput(immersiveLyrics) {
                    detectTapGestures(
                        onTap = { onTapAction() },
                        onDoubleTap = { immersiveLyrics = !immersiveLyrics },
                    )
                },
        ) {
            LyricsView(
                lyrics,
                positionProvider = { vm.player.currentPosition() },
                Modifier.fillMaxSize().padding(horizontal = 24.dp),
                showTranslation = vm.store.showTranslation,
                // 第五轮第 26 项：罗马音显示（设置 → 歌词，默认关）。
                showRomaji = vm.store.showRomaji,
                // 0.1.13 第 5 项：逐字高亮默认开（设置里的
                // karaokeHighlight），话筒开关按钮已删。
                // 本轮（0124）第 17 项：歌词距离模糊开关。
                distanceBlurEnabled = vm.store.lyricDistanceBlur,
                // 0.1.15 第 6 项：逐字时序偏移（更多页可调，
                // -500..+500ms，0 = 跟随原时间轴）。
                timingOffsetMs = vm.store.lyricTimingOffsetMs,
                // 0.1.13 第 3 项：暂停时逐字轮询降频。
                isPlaying = state.isPlaying,
                coverColors = coverColors,
                textColorOverride = textOverride,
                dimColorOverride = dimOverride,
                // 面板实色底时关磨砂带（采样源是渐变、与面板底对
                // 不上，同 sheetMode 口径）；沉浸全屏无面板照常。
                hazeState = if (sheetMode || panelBg != null) null else hazeState,
                // 第五轮第 17 项：沉浸式下歌词区撑满，“回到当前行”
                // 按钮一并弹到最底（LyricsView 内按 immersive 调整）。
                immersive = immersiveLyrics,
                // 本轮（0132）第 5 条：Pad 时按钮底距钉 24dp，与右距
                // （歌词区横向边距 24dp + 按钮 end 0dp）相等。
                focusButtonBottom = if (pad) 24.dp else null,
                // 第三轮第 8 项：切页时行 stagger 入场。
                animateEntrance = true,
                // 0.1.17 第 8 项：歌词字体功能删除——歌词默认
                // Inter（LyricsView 的 fontFamily 默认值）。
                // 底部淡出端色取歌词区底部位置的真实背景色（黑条修复）；
                // 面板形态取面板底色。
                bottomFadeColor = panelBg ?: bottomFadeColor,
                // 第五轮第 6 项：点歌词行跳到该行开头；暂停时只
                // 跳转、不自动播放（seekTo 在暂停态同样有效）。
                onSeek = { vm.player.seekTo(it) },
            )
        }
    }
    val queuePane: @Composable () -> Unit = {
        // 0.1.12：队列是与封面、歌词平级的视图（参考图同款：顶部三个
        // 模式 pill + “继续播放” + 队列列表，底部仍是迷你信息 + 进度
        // 条 + 播放控制 + 底部三钮）。
        QueueView(
            state = state,
            playMode = playMode,
            onModeTap = { vm.player.setPlayMode(nextModeAfterTap(playMode, it)) },
            coverColors = coverColors,
            onJump = { vm.player.jumpTo(it) },
            onLongPressSong = { vm.openSongActions(it) },
        )
    }
    // 本轮（0144）T2：封面 ↔ 歌词/队列的形态变形——自研 bounds 飞行。
    // 不复用官方共享元素：0.1.13 第 13 项删掉的正是官方共享元素在
    // 这条路径上的实现（飞行闪烁）。Phase C 第 2 步起时钟换统一
    // spring（TokiMotion.standard）、轨迹借 coverTrajectoryRect 的
    // 分量异曲线（与 sheet overlay 同一纯函数）。本段在本页内自研：
    // playerView 在 Cover 与非 Cover 间切换时，把量到的大封面 /
    // 标题行迷你封面边界（以播放器根 Box 为原点）之间用覆盖层画一张
    // 封面飞过去，飞行期间两处真封面
    // 都隐形，圆角借现有的 coverCorner 动画（20↔12dp 同步插值）。
    // 仅手机形态；Pad 分栏（封面常驻左列）保持现状、无飞行。
    var playerRootTopLeft by remember { mutableStateOf(Offset.Zero) }
    var bigCoverRect by remember { mutableStateOf<Rect?>(null) }
    var miniCoverRect by remember { mutableStateOf<Rect?>(null) }
    // 2026-12-13 第 14 项：歌词页顶部行小封面/标题与控制簇标题
    // 的边界（歌名同步上移飞行用），口径同上（根 Box 原点）。
    var lyricsTopCoverRect by remember { mutableStateOf<Rect?>(null) }
    var lyricsTitleRect by remember { mutableStateOf<Rect?>(null) }
    var controlTitleRect by remember { mutableStateOf<Rect?>(null) }
    val coverFlight = remember { Animatable(1f) }
    var flightFromRect by remember { mutableStateOf<Rect?>(null) }
    var flightToRect by remember { mutableStateOf<Rect?>(null) }
    var titleFromRect by remember { mutableStateOf<Rect?>(null) }
    var titleToRect by remember { mutableStateOf<Rect?>(null) }
    var coverFlightActive by remember { mutableStateOf(false) }
    // 本趟飞行是否 Cover↔Lyrics 线性档（轨迹线性 lerp + 线性
    // 时钟 + 歌名飞行 + 面板淡入）；Cover↔Queue 保持原弹簧档。
    var flightLinear by remember { mutableStateOf(false) }
    var flightToLyrics by remember { mutableStateOf(false) }
    var prevPlayerView by remember { mutableStateOf(playerView) }
    LaunchedEffect(playerView) {
        val prev = prevPlayerView
        prevPlayerView = playerView
        if (pad || prev == playerView) return@LaunchedEffect
        // 只处理 Cover ↔ 非 Cover；歌词 ↔ 队列之间不飞（仍走原淡入淡出）。
        if (prev != PlayerView.Cover && playerView != PlayerView.Cover) return@LaunchedEffect
        val toLyrics = playerView == PlayerView.Lyrics
        val fromLyrics = prev == PlayerView.Lyrics
        val linear = toLyrics || fromLyrics
        val fromRect = when {
            prev == PlayerView.Cover -> bigCoverRect
            fromLyrics -> lyricsTopCoverRect
            else -> miniCoverRect
        }
        // 目标边界随新视图刚组合、可能还没量到：短等一会儿；量不到就
        // 放弃本趟飞行、回退到原有的淡入淡出过渡（不阻塞切换）。
        val toRect = when {
            playerView == PlayerView.Cover -> bigCoverRect
            toLyrics -> withTimeoutOrNull(150) {
                snapshotFlow { lyricsTopCoverRect }.first { it != null }
            }
            else -> withTimeoutOrNull(150) {
                snapshotFlow { miniCoverRect }.first { it != null }
            }
        }
        if (fromRect == null || toRect == null) return@LaunchedEffect
        flightFromRect = fromRect
        flightToRect = toRect
        flightLinear = linear
        flightToLyrics = toLyrics
        // 歌名飞行（仅线性档）：控制簇大标题 ↔ 顶部行标题。
        titleFromRect = if (linear) {
            if (toLyrics) controlTitleRect else lyricsTitleRect
        } else {
            null
        }
        titleToRect = if (linear) {
            if (toLyrics) {
                withTimeoutOrNull(150) { snapshotFlow { lyricsTitleRect }.first { it != null } }
            } else {
                controlTitleRect
            }
        } else {
            null
        }
        try {
            coverFlightActive = true
            coverFlight.snapTo(0f)
            if (linear) {
                // 第 14 项：封面居左直接向上缩小、歌名同步上移，
                // 进出均线性动画（320ms LinearEasing）。
                coverFlight.animateTo(1f, tween(durationMillis = 320, easing = LinearEasing))
            } else {
                coverFlight.animateTo(1f, TokiMotion.standard())
            }
        } finally {
            coverFlightActive = false
        }
    }
    // 2026-12-13 第 14 项歌词页重设（参考图一）：顶部行（小封面
    // + 歌名/歌手 + 收藏/更多/播放暂停）+ 下方歌词面板（拖柄、
    // 「歌词」标题左、关闭钮右、三行式歌词、底部悬浮胶囊：分享/
    // 翻译开关/罗马音开关，无数据不显示对应钮）。面板底色走封面
    // 主题色深浅色系（container 混渐变底色），面板文字深色系浅
    // 字、浅色系深字。沉浸（双击）时顶部行与面板框收起、歌词
    // 撑满。Pad 右列复用面板部分（无顶部行/关闭钮，左列已有
    // 封面歌名、队列切换走底部三格）。
    val panelLightMode = !LocalDarkTheme.current
    val panelBg = androidx.compose.ui.graphics.lerp(playerTheme.container, coverColors.bottom, 0.35f)
    val panelText = if (panelLightMode) playerTheme.onContainer else playerTheme.title
    val panelTextDim = if (panelLightMode) {
        playerTheme.onContainer.copy(alpha = 0.7f)
    } else {
        playerTheme.titleDim
    }
    val hasTranslation = lyrics.any { !it.translation.isNullOrBlank() }
    val hasRomaji = lyrics.any { !it.romaji.isNullOrBlank() }
    val shareLyrics: () -> Unit = {
        val idx = YrcParser.activeLineIndex(lyrics, vm.player.currentPosition())
        val line = lyrics.getOrNull(idx)
        val text = buildString {
            append(song.name)
            if (song.artistText.isNotBlank()) append(" - ").append(song.artistText)
            if (line != null) {
                append("\n").append(line.text)
                if (!line.translation.isNullOrBlank()) append("\n").append(line.translation)
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, null)) }
    }
    val lyricsPanel: @Composable (showClose: Boolean, modifier: Modifier) -> Unit =
        { showClose, panelModifier ->
            val panelCorner by animateDpAsState(
                targetValue = if (immersiveLyrics) 0.dp else 28.dp,
                animationSpec = TokiMotion.standard(),
                label = "lyricsPanelCorner",
            )
            Box(
                panelModifier
                    .graphicsLayer {
                        // 面板随封面线性飞行同步淡入上移（进）/淡出
                        // 下移（出）；非飞行期恒定。绘制期读进度。
                        if (coverFlightActive && flightLinear) {
                            val p = coverFlight.value
                            val enterP = if (flightToLyrics) p else 1f - p
                            alpha = enterP.coerceIn(0f, 1f)
                            translationY = (1f - enterP) * 32.dp.toPx()
                        }
                    }
                    .clip(
                        if (showClose) {
                            RoundedCornerShape(topStart = panelCorner, topEnd = panelCorner)
                        } else {
                            RoundedCornerShape(panelCorner)
                        },
                    )
                    .background(panelBg),
            ) {
                Column(Modifier.fillMaxSize()) {
                    if (!immersiveLyrics) {
                        // 拖柄 + 标题行：整行竖拖下滑关闭（手机）；
                        // Pad 无关闭语义不挂手势。
                        Column(
                            Modifier.fillMaxWidth()
                                .then(
                                    if (showClose) {
                                        Modifier.pointerInput(Unit) {
                                            var totalY = 0f
                                            detectVerticalDragGestures(
                                                onDragStart = { totalY = 0f },
                                                onVerticalDrag = { _, dragAmount -> totalY += dragAmount },
                                                onDragEnd = {
                                                    if (totalY > 80.dp.toPx()) {
                                                        playerView = PlayerView.Cover
                                                    }
                                                },
                                            )
                                        }
                                    } else {
                                        Modifier
                                    },
                                ),
                        ) {
                            Box(
                                Modifier.fillMaxWidth().padding(top = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    Modifier.size(32.dp, 4.dp).background(
                                        panelText.copy(alpha = 0.4f),
                                        RoundedCornerShape(2.dp),
                                    ),
                                )
                            }
                            Row(
                                Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TokiText(
                                    stringResource(R.string.player_lyrics_label),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = panelText,
                                    modifier = Modifier.weight(1f),
                                )
                                if (showClose) {
                                    TokiLongPressLabel(stringResource(R.string.player_back_to_cover)) {
                                        Box(
                                            Modifier.size(44.dp)
                                                .clip(RoundedCornerShape(percent = 50))
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null,
                                                ) { playerView = PlayerView.Cover },
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = stringResource(R.string.player_back_to_cover),
                                                tint = panelText,
                                                modifier = Modifier.size(26.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        lyricsPane(
                            {
                                if (immersiveLyrics) immersiveLyrics = false
                                else if (!pad) playerView = PlayerView.Cover
                            },
                            panelText, panelTextDim, panelBg,
                        )
                        if (!immersiveLyrics) {
                            Row(
                                Modifier.align(Alignment.BottomCenter)
                                    .padding(bottom = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                LyricsPill(
                                    icon = Icons.Rounded.Share,
                                    label = stringResource(R.string.lyrics_share),
                                    active = false,
                                    container = playerTheme.containerStrong,
                                    content = playerTheme.onContainer,
                                    activeContainer = playerTheme.accent,
                                    activeContent = playerTheme.accentOn,
                                ) { shareLyrics() }
                                if (hasTranslation) {
                                    LyricsPill(
                                        icon = Icons.Rounded.Translate,
                                        label = stringResource(
                                            if (vm.store.showTranslation) {
                                                R.string.lyrics_translated
                                            } else {
                                                R.string.player_lyric_translation
                                            },
                                        ),
                                        active = vm.store.showTranslation,
                                        container = playerTheme.containerStrong,
                                        content = playerTheme.onContainer,
                                        activeContainer = playerTheme.accent,
                                        activeContent = playerTheme.accentOn,
                                    ) { vm.store.showTranslation = !vm.store.showTranslation }
                                }
                                if (hasRomaji) {
                                    LyricsPill(
                                        icon = Icons.Rounded.TextFields,
                                        label = stringResource(R.string.player_lyric_romaji),
                                        active = vm.store.showRomaji,
                                        container = playerTheme.containerStrong,
                                        content = playerTheme.onContainer,
                                        activeContainer = playerTheme.accent,
                                        activeContent = playerTheme.accentOn,
                                    ) { vm.store.showRomaji = !vm.store.showRomaji }
                                }
                            }
                        }
                    }
                }
            }
        }
    val lyricsPageLayout: @Composable () -> Unit = {
        Column(
            Modifier.fillMaxSize().padding(top = 8.dp).navigationBarsPadding()
                // 右滑回封面（与封面态左滑进歌词对称；竖滚不同轴）。
                .pointerInput(Unit) {
                    var totalX = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { totalX = 0f },
                        onHorizontalDrag = { _, dragAmount -> totalX += dragAmount },
                        onDragEnd = {
                            if (totalX > 60.dp.toPx() && !immersiveLyrics) {
                                playerView = PlayerView.Cover
                            }
                        },
                    )
                },
        ) {
            AnimatedVisibility(
                visible = !immersiveLyrics,
                enter = fadeIn(TokiMotion.fade()) + expandVertically(TokiMotion.standard()),
                exit = fadeOut(TokiMotion.fade()) + shrinkVertically(TokiMotion.standard()),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    // 顶部小封面：飞行落点（居左，左缘与大封面对齐，
                    // 线性向上缩小至此）；飞行/overlay 期间隐形。
                    AsyncImage(
                        song.picUrl,
                        song.name,
                        Modifier.size(56.dp)
                            .then(
                                if (coverFlightActive || coverOverlayActive) {
                                    Modifier.alpha(0f)
                                } else {
                                    Modifier
                                },
                            )
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { playerView = PlayerView.Cover }
                            .onGloballyPositioned {
                                val raw = it.boundsInRoot()
                                lyricsTopCoverRect = Rect(
                                    raw.left - playerRootTopLeft.x, raw.top - playerRootTopLeft.y,
                                    raw.right - playerRootTopLeft.x, raw.bottom - playerRootTopLeft.y,
                                )
                            },
                        contentScale = ContentScale.Crop,
                    )
                    Spacer(Modifier.width(14.dp))
                    Column(
                        Modifier.weight(1f)
                            .then(
                                if (coverFlightActive && flightLinear) {
                                    Modifier.alpha(0f)
                                } else {
                                    Modifier
                                },
                            )
                            .onGloballyPositioned {
                                val raw = it.boundsInRoot()
                                lyricsTitleRect = Rect(
                                    raw.left - playerRootTopLeft.x, raw.top - playerRootTopLeft.y,
                                    raw.right - playerRootTopLeft.x, raw.bottom - playerRootTopLeft.y,
                                )
                            },
                    ) {
                        TokiText(
                            song.name,
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                            fontWeight = FontWeight.Bold,
                            fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(song.name),
                            color = onCover,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        TokiText(
                            song.artistText,
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                            fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(song.artistText),
                            color = onCoverDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    // 右侧操作钮（图一取舍）：收藏星（图一星形）、
                    // 更多、播放/暂停（图一最右）；投放未在顶部行
                    // 接入不放假钮（投放在「更多」面板内）。
                    TitleActions(
                        liked, { vm.toggleLike(song.id) },
                        buttonTint = playerTheme.onContainer, buttonBg = buttonBg,
                    ) { onShowMore() }
                    Spacer(Modifier.width(12.dp))
                    TokiLongPressLabel(playLabel) {
                        CircleArtButton(
                            if (state.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            tint = playerTheme.accentOn,
                            bgColor = playerTheme.accent,
                        ) { vm.player.toggle() }
                    }
                }
            }
            lyricsPanel(true, Modifier.weight(1f).fillMaxWidth())
        }
    }
    // 0.1.13 第 13 项：共享元素过渡已删——封面↔歌词切换时封面
    // 飞向左下迷你封面的共享元素飞行是闪烁的来源；改走显式淡入
    // 淡出 + 缩放（大封面退出淡出 + 缩到 0.94，迷你条淡入 + 从
    // 0.94 放大，见标题行的 AnimatedContent）。本轮（0144）T2 的
    // 自研飞行叠加在这套过渡之上：真封面隐形期间由覆盖层封面接管
    // 视觉（见根 Box 末尾的飞行覆盖层），其余元素仍走原过渡。
    Box(
        Modifier.fillMaxSize()
            .onGloballyPositioned { playerRootTopLeft = it.positionInRoot() }
            .clickable(interactionSource = blankBack, indication = null) { onBack() },
    ) {
        // 播放页本地玻璃源（第 13/15 项）：渐变背景注册 source，
        // 返回钮/底部三格容器等浮层采样它真模糊（根 hazeState
        // 采样的是 sheet 下的底层页，口径不对）。
        val playerHaze = remember { dev.chrisbanes.haze.HazeState() }
        Box(
            Modifier.fillMaxSize().background(coverColors.toBrush())
                .hazeSource(playerHaze)
                .onSizeChanged { panelHeightPx = it.height },
        )
        if (pad) {
            // 本轮（0130）第 4 条：Pad 分栏——左列封面 + 控制簇（固定），
            // 右列歌词（队列视图时切队列，与手机版共用 playerView）。
            // 本轮（0132）第 5 条：比例 4:6 → 5:5（padPlayerLeftWidthDp）；
            // 左列内封面略小（padPlayerCoverWidthDp = 内宽 87.5%）、
            // 水平居中，封面 + 控制簇整体在左半区垂直居中；沉浸歌词
            // 时左列横向收起、歌词占满整行（与手机版沉浸语义一致）。
            val padLeftWidth = padPlayerLeftWidthDp(LocalConfiguration.current.screenWidthDp.toFloat()).dp
            Row(Modifier.fillMaxSize().padding(top = 8.dp).navigationBarsPadding()) {
                AnimatedVisibility(
                    visible = !immersiveLyrics,
                    enter = fadeIn(TokiMotion.fade()) + expandHorizontally(TokiMotion.standard()),
                    exit = fadeOut(TokiMotion.fade()) + shrinkHorizontally(TokiMotion.standard()),
                    modifier = Modifier.width(padLeftWidth).fillMaxHeight(),
                ) {
                    Column(
                        Modifier.fillMaxSize().padding(horizontal = 24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // 本轮（0136）第 5 条：封面边长取一次，控制簇套
                        // 同宽容器——旧实现控制簇占满列内宽、比封面宽
                        // 一圈；现在进度条与按钮行的左右缘与封面严丝
                        // 对齐。封面宽自带 328dp 下限（控制行硬下限，
                        // 见 padPlayerCoverWidthDp），同宽容器不会裁
                        // 按钮。
                        val padCoverWidth = padPlayerCoverWidthDp(padLeftWidth.value - 48f).dp
                        PlayerCoverArt(
                            song, coverCorner,
                            onClick = { playerView = PlayerView.Lyrics },
                            modifier = Modifier.size(padCoverWidth),
                            isPlaying = state.isPlaying,
                        )
                        Spacer(Modifier.height(16.dp))
                        Box(Modifier.width(padCoverWidth)) {
                            PlayerControlCluster(
                                vm = vm,
                                state = state,
                                song = song,
                                liked = liked,
                                playLabel = playLabel,
                                onCover = onCover,
                                onCoverDim = onCoverDim,
                                buttonBg = buttonBg,
                                playerView = playerView,
                                onPlayerViewChange = { playerView = it },
                                openPlayerArtist = openPlayerArtist,
                                onShowMore = onShowMore,
                                onListenTogether = { showListenTogether = true },
                                coverColors = coverColors,
                                playerHaze = playerHaze,
                                pos = pos,
                                onSeekCommitted = { pos = it },
                            )
                        }
                    }
                }
                Box(
                    Modifier.weight(1f).fillMaxHeight()
                        .onSizeChanged {
                            if (panelHeightPx > 0 && it.height > 0) {
                                lyricsBottomFraction =
                                    ((with(density) { 8.dp.toPx() } + it.height) / panelHeightPx).coerceIn(0f, 1f)
                            }
                        },
                ) {
                    if (playerView == PlayerView.Queue) {
                        queuePane()
                    } else {
                        // 第 14 项 Pad 同步：右列歌词面板形态（拖柄 +
                        // 「歌词」标题 + 三行式 + 底部胶囊），无顶部
                        // 行/关闭钮（左列已有封面歌名）；面板四边
                        // 留距圆角，沉浸时撑满。单击只退沉浸、双击
                        // 进/出沉浸在 lyricsPane 内处理。
                        lyricsPanel(
                            false,
                            Modifier.fillMaxSize()
                                .padding(
                                    start = if (immersiveLyrics) 0.dp else 8.dp,
                                    end = if (immersiveLyrics) 0.dp else 24.dp,
                                    bottom = if (immersiveLyrics) 0.dp else 24.dp,
                                ),
                        )
                    }
                }
            }
        } else {
        // 第 14 项：歌词视图整页换图一布局（顶部行 + 面板），与
        // 封面/队列布局线性淡入淡出切换，封面/歌名飞行覆盖层叠加
        // 其上（根 Box 末尾）；封面↔队列仍在原 Column 内切换。
        AnimatedContent(
            targetState = playerView == PlayerView.Lyrics,
            transitionSpec = {
                fadeIn(tween(durationMillis = 320, easing = LinearEasing)) togetherWith
                    fadeOut(tween(durationMillis = 320, easing = LinearEasing))
            },
            label = "lyricsPageLayout",
            modifier = Modifier.fillMaxSize(),
        ) { lyricsLayout ->
        if (lyricsLayout) {
            lyricsPageLayout()
        } else {
        Column(Modifier.fillMaxSize().padding(top = 8.dp).navigationBarsPadding()) {
            Box(
                Modifier.weight(1f).fillMaxWidth()
                    // 0.1.12：左右滑动只切封面视图 ↔ 歌词视图（队列视图不参与
                    // 滑动，由底部三钮进出）。只认横滑（与歌词列表的竖滑不同
                    // 轴，不冲突）；点按仍走点击。滑动只做切换触发，不跟手——
                    // 松手后按方向切视图，走现有的 AnimatedContent 过渡；
                    // 播放器面板本身没有下滑关闭手势，无方向冲突。
                    .pointerInput(playerView) {
                        var totalX = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { totalX = 0f },
                            onHorizontalDrag = { _, dragAmount -> totalX += dragAmount },
                            onDragEnd = {
                                val threshold = with(density) { 60.dp.toPx() }
                                if (totalX < -threshold && playerView == PlayerView.Cover) playerView = PlayerView.Lyrics
                                else if (totalX > threshold && playerView == PlayerView.Lyrics) playerView = PlayerView.Cover
                            },
                        )
                    }
                    .onSizeChanged {
                    if (panelHeightPx > 0 && it.height > 0) {
                        lyricsBottomFraction =
                            ((with(density) { 8.dp.toPx() } + it.height) / panelHeightPx).coerceIn(0f, 1f)
                    }
                },
            ) {
                AnimatedContent(
                    targetState = playerView,
                    transitionSpec = {
                        // 0.1.13 第 13 项：共享元素已删——大封面退出时淡出 +
                        // 缩到 0.94（替代原来的共享元素飞行），回封面时淡入 +
                        // 从 0.94 放大；歌词/队列仍淡入上移。0.1.18 第 6 项：
                        // 缩放/位移走 spatial spec（之前手写 tween(300)）。
                        // Phase C 第 2 步：位移/缩放走 TokiMotion.standard
                        // spring、透明度走 fade tween（统一时钟量级）。
                        if (targetState == PlayerView.Cover) {
                            (fadeIn(TokiMotion.fade()) + scaleIn(TokiMotion.standard(), initialScale = 0.94f)) togetherWith
                                (fadeOut(TokiMotion.fade()) + slideOutVertically(TokiMotion.standard()) { it / 12 })
                        } else if (initialState == PlayerView.Cover) {
                            (fadeIn(TokiMotion.fade()) + slideInVertically(TokiMotion.standard()) { it / 12 }) togetherWith
                                (fadeOut(TokiMotion.fade()) + scaleOut(TokiMotion.standard(), targetScale = 0.94f))
                        } else {
                            (fadeIn(TokiMotion.fade()) + slideInVertically(TokiMotion.standard()) { it / 12 }) togetherWith
                                fadeOut(TokiMotion.fade())
                        }
                    },
                    label = "coverLyricsQueue",
                    modifier = Modifier.fillMaxSize(),
                ) { view ->
                    if (view == PlayerView.Lyrics) {
                        // 歌词 pane（本轮 0130 抽 lambda 共用）：手机版单击
                        // 回封面视图、沉浸式下单击先退沉浸。
                        lyricsPane(
                            {
                                if (immersiveLyrics) immersiveLyrics = false
                                else playerView = PlayerView.Cover
                            },
                            null, null, null,
                        )
                    } else if (view == PlayerView.Queue) {
                        queuePane()
                    } else {
                        // 第五轮第 21 项：点封面进歌词视图（轻微缩放反馈、无水波纹）。
                        // T2 飞行接线（边界回报 / 飞行期间隐形）；Phase C
                        // 第 2 步 sheet overlay 接管期间同样隐形，边长回报
                        // 给 sheet 做轨迹终点量测缓存。
                        PlayerCoverArt(
                            song, coverCorner,
                            onClick = { playerView = PlayerView.Lyrics },
                            modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                            coverHidden = coverFlightActive || coverOverlayActive,
                            isPlaying = state.isPlaying,
                            onCoverBounds = { raw ->
                                bigCoverRect = Rect(
                                    raw.left - playerRootTopLeft.x, raw.top - playerRootTopLeft.y,
                                    raw.right - playerRootTopLeft.x, raw.bottom - playerRootTopLeft.y,
                                )
                            },
                            onCoverSizePx = onBigCoverSizePx,
                        )
                    }
                }
            }
            // 第五轮第 17 项：沉浸式歌词——整个控制区（标题行 + 进度条 +
            // 播放控制 + 底部三钮）淡出并纵向收起，歌词区 weight(1f)
            // 自动撑满全屏；再点空白恢复。fade + 纵向收放同走
            // motionScheme（只 fade 会在动画结束时尺寸突变跳一下）。
            AnimatedVisibility(
                visible = !immersiveLyrics,
                enter = fadeIn(TokiMotion.fade()) + expandVertically(TokiMotion.standard()),
                exit = fadeOut(TokiMotion.fade()) + shrinkVertically(TokiMotion.standard()),
                modifier = Modifier.padding(horizontal = 24.dp).padding(top = 8.dp, bottom = 8.dp)
                    .onSizeChanged { onControlClusterHeightPx?.invoke(it.height) },
            ) {
                PlayerControlCluster(
                    vm = vm,
                    state = state,
                    song = song,
                    liked = liked,
                    playLabel = playLabel,
                    onCover = onCover,
                    onCoverDim = onCoverDim,
                    buttonBg = buttonBg,
                    playerView = playerView,
                    onPlayerViewChange = { playerView = it },
                    openPlayerArtist = openPlayerArtist,
                    onShowMore = onShowMore,
                    onListenTogether = { showListenTogether = true },
                    coverColors = coverColors,
                    playerHaze = playerHaze,
                    pos = pos,
                    onSeekCommitted = { pos = it },
                    // 本轮（0144）T2：迷你封面的飞行接线（边界回报 /
                    // 飞行期间隐形）；Pad 分支的调用不传，保持原样。
                    miniCoverHidden = coverFlightActive || coverOverlayActive,
                    // 第 14 项：歌名飞行期间控制簇标题隐形 + 边界回报。
                    titleHidden = coverFlightActive && flightLinear,
                    onTitleBounds = { raw ->
                        controlTitleRect = Rect(
                            raw.left - playerRootTopLeft.x, raw.top - playerRootTopLeft.y,
                            raw.right - playerRootTopLeft.x, raw.bottom - playerRootTopLeft.y,
                        )
                    },
                    onMiniCoverBounds = { raw ->
                        miniCoverRect = Rect(
                            raw.left - playerRootTopLeft.x, raw.top - playerRootTopLeft.y,
                            raw.right - playerRootTopLeft.x, raw.bottom - playerRootTopLeft.y,
                        )
                    },
                )
            }
        }
        }
        }
        }
        // 2026-12-13 第 7 项：播放页返回按钮删除（收起走空白
        // 点按/系统返回/下拉 sheet）。
        // 本轮（0144）T2 飞行覆盖层：根 Box 末尾（控制区之上）。飞行
        // 进行时才存在；位置/尺寸 = 大封面与迷你封面边界的插值
        // （px 按本机密度换 dp），圆角跟 coverCorner（20↔12dp 与
        // 视图切换同步插值），深色垫底与 PlayerCoverArt 同款（白边
        // 修复）。不接手势（无 pointerInput），点按穿透到下层。
        if (!pad && coverFlightActive) {
            val flightFrom = flightFromRect
            val flightTo = flightToRect
            if (flightFrom != null && flightTo != null) {
                // 第 14 项线性档：矩形四边线性 lerp（左缘对齐、
                // 直接向上缩小）；弹簧档保持分量异曲线。
                val r = if (flightLinear) {
                    val p = coverFlight.value
                    Rect(
                        flightFrom.left + (flightTo.left - flightFrom.left) * p,
                        flightFrom.top + (flightTo.top - flightFrom.top) * p,
                        flightFrom.right + (flightTo.right - flightFrom.right) * p,
                        flightFrom.bottom + (flightTo.bottom - flightFrom.bottom) * p,
                    )
                } else {
                    coverTrajectoryRect(flightFrom, flightTo, coverFlight.value)
                }
                Box(
                    Modifier.offset { IntOffset(r.left.roundToInt(), r.top.roundToInt()) }
                        .size(with(density) { r.width.toDp() }, with(density) { r.height.toDp() })
                        .clip(RoundedCornerShape(coverCorner))
                        .background(Color.Black.copy(alpha = 0.3f)),
                ) {
                    AsyncImage(song.picUrl, song.name, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                }
            }
            // 第 14 项歌名飞行覆盖层：歌名/歌手自控制簇大标题位
            // 线性上移至顶部行标题位（字号同步线性插值），与封面
            // 同一线性时钟；两处真标题飞行期间隐形。
            val titleFrom = titleFromRect
            val titleTo = titleToRect
            if (flightLinear && titleFrom != null && titleTo != null) {
                val p = coverFlight.value
                val tx = titleFrom.left + (titleTo.left - titleFrom.left) * p
                val ty = titleFrom.top + (titleTo.top - titleFrom.top) * p
                val titleSp = if (flightToLyrics) 24f + (20f - 24f) * p else 20f + (24f - 20f) * p
                val artistSp = if (flightToLyrics) 16f + (14f - 16f) * p else 14f + (16f - 14f) * p
                Column(
                    Modifier.offset { IntOffset(tx.roundToInt(), ty.roundToInt()) }
                        .width(with(density) { (titleFrom.width + (titleTo.width - titleFrom.width) * p).toDp() }),
                ) {
                    TokiText(
                        song.name,
                        style = MaterialTheme.typography.headlineSmall.copy(fontSize = titleSp.sp),
                        fontWeight = FontWeight.Bold,
                        fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(song.name),
                        color = onCover,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TokiText(
                        song.artistText,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = artistSp.sp),
                        fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(song.artistText),
                        color = onCoverDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        // 本轮（0146）：一起听面板渲染在根 Box 末尾（Pad 停靠形态
        // 需要满屏父级）。外层再套一个点击屏蔽 Box：根布局的空白
        // 点击是「返回」，面板开着时不能让点面板的空白处触发返回
        // （停靠形态的遮罩点击由面板自己处理关闭）。
        if (showListenTogether) {
            Box(
                Modifier.fillMaxSize()
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
            ) {
                ListenTogetherPanel(vm, pad, hazeState) { showListenTogether = false }
            }
        }
    }
}

/**
 * 本轮（0130）第 4 条：Pad 播放器左列宽（纯函数，JVM 单测覆盖）——
 * 名义 4:6（窗口宽 × 0.4），但控制簇的播放控制行总宽 328dp
 * （72+28+128+28+72）+ 左右 24dp 边距 = 376dp 是硬下限，低于它
 * 按钮会溢出裁切；故 0.4 倍宽不足 376 时取 376（≥940dp 窗口起恢复
 * 纯 4:6）。上限留给右列歌词至少 200dp。
 *
 * 本轮（0132）第 5 条：比例改 5:5（窗口宽 × 0.5）。376dp 下限
 * 复核：0.5 倍宽在 ≥752dp 窗口即达 376，下限只在 600–752dp
 * 窗口生效（该区间左列占比最高 62.7%@600dp，是为保控制行不被
 * 裁切的必要偏离，记入 NOTES）；上限（右列 ≥200dp）不变。
 */
internal fun padPlayerLeftWidthDp(windowWidthDp: Float): Float =
    (windowWidthDp * 0.5f).coerceAtLeast(376f).coerceAtMost((windowWidthDp - 200f).coerceAtLeast(0f))

/**
 * 本轮（0132）第 5 条：Pad 播放器封面边长（纯函数，单测覆盖）——
 * 比旧「列内宽整幅」略小：列内宽（左列宽 − 左右 24dp 边距）的
 * 87.5%，封面在左列内水平居中，封面+控制簇整体在左半区垂直居中
 * （排布在调用处）。
 *
 * 本轮（0136）第 5 条：用户真机观感「播放器再缩小一点」——系数
 * 87.5% → 80%（左列内宽 552dp 的典型机型上封面约从 483dp 缩到
 * 442dp）；控制簇宽度同步收进到与封面同宽（见调用处），两者的
 * 左右缘对齐。下限 328dp：控制行总宽 328dp 是硬下限（见
 * padPlayerLeftWidthDp），封面与控制簇同宽意味着封面也不能窄于
 * 它——窄窗口（内宽 < 410dp）时封面宽 = 328dp，缩幅让位于不裁
 * 按钮；内宽 ≥ 410dp 起 80% 系数接管。上限仍是内宽本身。
 */
internal fun padPlayerCoverWidthDp(leftColumnInnerWidthDp: Float): Float =
    (leftColumnInnerWidthDp * 0.80f).coerceAtLeast(328f)
        .coerceAtMost(leftColumnInnerWidthDp.coerceAtLeast(0f))

/**
 * 播放器大封面（本轮 0130 第 4 条从 PlayerScreen 抽出共用）：手机版在
 * 上半区居中显示、点按进歌词视图；Pad 版常驻左列顶部。视觉与抽出前
 * 一致——同尺寸（fillMaxWidth 正方形）、同深色垫底（第 9 项白边修复）、
 * 同 pressScale 按压反馈；点按动作由调用方传入。
 */
@Composable
private fun PlayerCoverArt(
    song: Song,
    coverCorner: Dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    // T2 飞行 / sheet overlay 接线——接管期间隐形（coverHidden）与
    // 边界回报（onCoverBounds，窗口坐标 px）；onCoverSizePx 回报布局
    // 边长（不受祖先 graphicsLayer 缩放影响，sheet 轨迹终点量测用）。
    coverHidden: Boolean = false,
    isPlaying: Boolean = true,
    onCoverBounds: ((Rect) -> Unit)? = null,
    onCoverSizePx: ((Int) -> Unit)? = null,
) {
    // 第五轮第 21 项：封面点按的独立按压源（与控制区 shield 分开，避免
    // 按播放键时封面也跟着缩放）。
    val coverPress = remember { MutableInteractionSource() }
    Box(
        modifier.clickable(interactionSource = coverPress, indication = null) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        // 0.1.13 第 9 项：封面背后垫一块同尺寸深色底——
        // 封面圆角抗锯齿边缘在浅色渐变上会透出一条白边，
        // 深色底让边缘像素向深色过渡，白边消失（待真机验）。
        // Phase C 第 2 步：暂停封面缩 0.95（状态即形状，260ms 量级
        // spring）；播放恢复 1。sheet overlay 同步同因子（见 PlayerSheet）。
        val pauseScale by animateFloatAsState(
            targetValue = if (isPlaying) 1f else 0.95f,
            animationSpec = TokiMotion.coverPause(),
            label = "coverPauseScale",
        )
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f)
                .then(if (coverHidden) Modifier.alpha(0f) else Modifier)
                .graphicsLayer { scaleX = pauseScale; scaleY = pauseScale }
                .shadow(24.dp, RoundedCornerShape(coverCorner), clip = false)
                .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(coverCorner))
                .clip(RoundedCornerShape(coverCorner))
                .pressScale(coverPress)
                .then(
                    if (onCoverBounds != null || onCoverSizePx != null) {
                        Modifier.onGloballyPositioned {
                            onCoverBounds?.invoke(it.boundsInRoot())
                            onCoverSizePx?.invoke(it.size.width)
                        }
                    } else {
                        Modifier
                    },
                ),
        ) {
            // Phase C 第 2 步：切歌封面 fade + scale 0.92→1、tween 400ms
            // （按 picUrl 换图；同图切歌不重播）。
            AnimatedContent(
                targetState = song.picUrl,
                transitionSpec = {
                    (fadeIn(TokiMotion.colorTween()) + scaleIn(TokiMotion.cirroSpring(400, 0.1f), initialScale = 0.92f)) togetherWith
                        fadeOut(TokiMotion.exitTween())
                },
                label = "coverCut",
            ) { picUrl ->
                AsyncImage(
                    picUrl,
                    song.name,
                    Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                )
            }
        }
    }
}

/**
 * 歌词面板底部悬浮胶囊钮（2026-12-13 第 14 项，参考图一）：
 * 图标 + 文字胶囊；开态 accent 填充（图一「已翻译」白底高亮
 * 语义），关态主题色容器底。
 */
@Composable
private fun LyricsPill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    container: Color,
    content: Color,
    activeContainer: Color,
    activeContent: Color,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Row(
        Modifier.clip(RoundedCornerShape(percent = 50))
            .background(if (active) activeContainer else container)
            .clickable(interactionSource = interaction, indication = null) { onClick() }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (active) activeContent else content,
            modifier = Modifier.size(20.dp),
        )
        TokiText(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (active) activeContent else content,
        )
    }
}

/**
 * 播放器控制簇（本轮 0130 第 4 条从 PlayerScreen 抽出共用）：标题行
 * （大标题 / 迷你条）+ 进度条 + 播放控制行 + 底部三钮。手机版在
 * 控制区 AnimatedVisibility 里用它（沉浸歌词时整簇收起）；Pad 版放
 * 左列封面下方，标题行仍按 playerView 走同一套大/迷你切换。状态
 * 回写（视图切换 / seek 提交 / 打开更多）走回调，行为与抽出前一致。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlayerControlCluster(
    vm: AppViewModel,
    state: PlayerState,
    song: Song,
    liked: Boolean,
    playLabel: String,
    onCover: Color,
    onCoverDim: Color,
    buttonBg: Color,
    playerView: PlayerView,
    onPlayerViewChange: (PlayerView) -> Unit,
    openPlayerArtist: (Long) -> Unit,
    onShowMore: () -> Unit,
    // 本轮（0146）：一起听面板开关（面板状态在 PlayerScreen）。
    onListenTogether: () -> Unit = {},
    // 大改版 Phase B：三键悬浮色块的封面主题色来源。
    coverColors: CoverColors? = null,
    playerHaze: dev.chrisbanes.haze.HazeState? = null,
    pos: Long,
    onSeekCommitted: (Long) -> Unit,
    // 本轮（0144）T2：标题行迷你封面的飞行接线（手机版由 PlayerScreen
    // 传入）——飞行期间隐形 + 边界回报（窗口坐标 px）；默认关（Pad）。
    miniCoverHidden: Boolean = false,
    onMiniCoverBounds: ((Rect) -> Unit)? = null,
    // 2026-12-13 第 14 项：歌名飞行接线（手机版）——飞行期间
    // 标题隐形 + 标题块边界回报（窗口坐标 px）；Pad 不传。
    titleHidden: Boolean = false,
    onTitleBounds: ((Rect) -> Unit)? = null,
) {
    val shield = remember { MutableInteractionSource() }
    // 大改版 Phase B（PixelMusic 状态即形状）：播放键圆角随播放态
    // 变形——播放中近胶囊 60dp、暂停 26dp，spring 过渡。
    val playCorner by animateDpAsState(
        targetValue = if (state.isPlaying) 60.dp else 26.dp,
        animationSpec = TokiMotion.playKey(),
        label = "playKeyCorner",
    )
    // 三键配色：封面主题色（详情页同款莫奈色板）+ 半透明 veil
    // 玻璃感；无取色时回退原 buttonBg/TokiPlayKey。
    // 批次 A 第 3 项：明度档严格按应用模式（深色深色系/浅色浅色
    // 系）——旧口径把封面亮度 isLight() 当 lightMode 传，亮封面在
    // 深色模式下三键串成浅色系、暗封面在浅色模式下串成深色系。
    // 键底/图标成对取色，两模式下压在封面渐变上都可读。
    val keyTheme = coverColors?.let {
        detailCoverThemeFor(it, lightMode = !LocalDarkTheme.current)
    }
    // 2026-12-12 第 7 项：主题色加强——三键底色 alpha 从 veil
    // 口径 0.45 提到跳过键 0.78 / 播放键 0.92（仍透一点渐变、
    // 不糊成实色块），配合色板色度上调，封面色相明显。
    val skipBg = keyTheme?.containerStrong?.copy(alpha = 0.78f) ?: buttonBg
    val skipTint = keyTheme?.onContainer ?: onCover
    val playBg = keyTheme?.accent?.copy(alpha = 0.92f) ?: TokiPlayKey
    val playTint = keyTheme?.accentOn ?: TokiPlayKeyIcon
    // 标题/进度条走主题色（第 7 项）：标题用色板 title（带色相
    // 浅字）、进度条 thumb/已播段用 accent，未播段 accent 淡版。
    val titleColor = keyTheme?.title ?: onCover
    val titleDimColor = keyTheme?.titleDim ?: onCoverDim
    val sliderColor = keyTheme?.accent ?: onCover
    Column(
        Modifier.clickable(interactionSource = shield, indication = null) {},
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
    // 0.1.13 第 13 项：标题行（迷你条 / 大标题）用 AnimatedContent
    // 切换——迷你条淡入 + 从 0.94 放大（封面“缩到左下”的落点），
    // 大标题反向淡出 + 缩小；共享元素已删。
    AnimatedContent(
        targetState = playerView != PlayerView.Cover,
        transitionSpec = {
            // 0.1.18 第 6 项：缩放走 spatial spec（之前手写 tween(300)）。
            (fadeIn(TokiMotion.fade()) + scaleIn(TokiMotion.standard(), initialScale = 0.94f)) togetherWith
                (fadeOut(TokiMotion.fade()) + scaleOut(TokiMotion.standard(), targetScale = 0.94f))
        },
        label = "titleRow",
    ) { mini ->
        if (mini) {
            // 0.1.12：歌词与队列视图下标题行收成迷你条（小封面 + 歌名/
            // 歌手 + 喜欢/更多），封面视图用大标题块；参考图三视图同款。
            Row(verticalAlignment = Alignment.CenterVertically) {
                // 第五轮第 20(a) 项：迷你封面（现有位置，不新增元素）；
                // 第 21 项：点它回封面视图。
                // 本轮（0144）T2：飞行期间隐形 + 边界回报（接线在
                // PlayerScreen；Pad 不传、行为不变）。
                AsyncImage(
                    song.picUrl,
                    song.name,
                    Modifier.size(48.dp)
                        .then(if (miniCoverHidden) Modifier.alpha(0f) else Modifier)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onPlayerViewChange(PlayerView.Cover) }
                        .then(
                            if (onMiniCoverBounds != null) {
                                Modifier.onGloballyPositioned { onMiniCoverBounds(it.boundsInRoot()) }
                            } else {
                                Modifier
                            },
                        ),
                    contentScale = ContentScale.Crop,
                )
                Spacer(Modifier.width(12.dp))
                SongTitleBlock(
                    song,
                    Modifier.weight(1f)
                        .then(if (titleHidden) Modifier.alpha(0f) else Modifier)
                        .then(
                            if (onTitleBounds != null) {
                                Modifier.onGloballyPositioned { onTitleBounds(it.boundsInRoot()) }
                            } else {
                                Modifier
                            },
                        ),
                    textColor = titleColor, dimColor = titleDimColor,
                    onOpenArtist = openPlayerArtist,
                )
                TitleActions(liked, { vm.toggleLike(song.id) }, buttonTint = keyTheme?.onContainer ?: onCover, buttonBg = buttonBg) { onShowMore() }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SongTitleBlock(
                    song,
                    Modifier.weight(1f)
                        .then(if (titleHidden) Modifier.alpha(0f) else Modifier)
                        .then(
                            if (onTitleBounds != null) {
                                Modifier.onGloballyPositioned { onTitleBounds(it.boundsInRoot()) }
                            } else {
                                Modifier
                            },
                        ),
                    textColor = titleColor, dimColor = titleDimColor,
                    onOpenArtist = openPlayerArtist,
                )
                TitleActions(liked, { vm.toggleLike(song.id) }, buttonTint = keyTheme?.onContainer ?: onCover, buttonBg = buttonBg) { onShowMore() }
            }
        }
    }
        // 进度条：T 形滑块（竖线手柄穿过横线）。SliderState 版才有
        // thumb 插槽；拖拽中不同步播放进度，松手后恢复跟随。
        // 本轮（0128）第 15 条（不跟手根因）：旧实现 onValueChange
        // 里逐 tick 调 seekTo 并回写 pos——seek 是异步的，200ms
        // 轮询随即把尚未生效的旧位置写回 pos，LaunchedEffect(pos)
        // 又在 isDragged 传播的空窗把滑块拽回旧位，手指与滑块
        // 互相打架。改：拖拽期间 SliderState 是唯一真相源（内部
        // 按手势 1:1 更新），onValueChange 不 seek、不写 pos；
        // 时间文本拖拽中直接读 sliderState；松手（onValueChange
        // Finished）才提交一次 seek 并回写 pos；提交后 700ms 内
        // 轮询的旧位置不回灌滑块（seek 生效守卫）。
        val sliderInteraction = remember { MutableInteractionSource() }
        val sliderDragging by sliderInteraction.collectIsDraggedAsState()
        val sliderState = remember(song.id, song.durationMs) {
            SliderState(0f, 0, 0f..song.durationMs.coerceAtLeast(1).toFloat())
        }
        var seekGuardUntilMs by remember { mutableLongStateOf(0L) }
        LaunchedEffect(pos) {
            if (!sliderDragging && System.currentTimeMillis() >= seekGuardUntilMs) {
                sliderState.value = pos.toFloat()
            }
        }
        Column {
            Slider(
                state = sliderState,
                onValueChange = { },
                onValueChangeFinished = {
                    val target = sliderState.value.toLong()
                    vm.player.seekTo(target)
                    onSeekCommitted(target)
                    seekGuardUntilMs = System.currentTimeMillis() + 700L
                },
                modifier = Modifier.fillMaxWidth(),
                colors = SliderDefaults.colors(
                    thumbColor = sliderColor,
                    activeTrackColor = sliderColor,
                    inactiveTrackColor = sliderColor.copy(alpha = 0.32f),
                ),
                interactionSource = sliderInteraction,
                thumb = {
                    // thumb 按下/拖动 1.5× 浮起（Glasmio，minHold 220ms）。
                    val thumbLift = rememberPlayerThumbLiftScale(sliderDragging)
                    Box(
                        Modifier.size(width = 4.dp, height = 28.dp)
                            .graphicsLayer { scaleX = thumbLift; scaleY = thumbLift }
                            .background(sliderColor, RoundedCornerShape(2.dp)),
                    )
                },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TokiText(
                    formatClock(if (sliderDragging) sliderState.value.toLong() else pos),
                    style = MaterialTheme.typography.labelLarge, color = titleColor,
                )
                TokiText(formatClock(song.durationMs), style = MaterialTheme.typography.labelLarge, color = titleDimColor)
            }
        }
        // 大改版 Phase B：主控制三键改 PixelMusic 式悬浮色块——
        // 三枚等权、间距 6dp、行高 80dp 悬浮于封面渐变之上；
        // 按下时被按块权重 1→1.1、其余压到 0.65，松手 spring
        // 回弹（PixelMusic 控制块权重挤压）。跳过键圆角随块宽呈
        // 胶囊（percent 50），播放键圆角随播放态变形（见 playCorner）。
        val prevInteraction = remember { MutableInteractionSource() }
        val playInteraction = remember { MutableInteractionSource() }
        val nextInteraction = remember { MutableInteractionSource() }
        val prevPressed by prevInteraction.collectIsPressedAsState()
        val playPressed by playInteraction.collectIsPressedAsState()
        val nextPressed by nextInteraction.collectIsPressedAsState()
        val anyPressed = prevPressed || playPressed || nextPressed
        fun keyWeight(pressed: Boolean): Float = when {
            pressed -> 1.1f
            anyPressed -> 0.65f
            else -> 1f
        }
        val prevWeight by animateFloatAsState(keyWeight(prevPressed), TokiMotion.playKey(), label = "prevKeyWeight")
        val playWeight by animateFloatAsState(keyWeight(playPressed), TokiMotion.playKey(), label = "playKeyWeight")
        val nextWeight by animateFloatAsState(keyWeight(nextPressed), TokiMotion.playKey(), label = "nextKeyWeight")
        Row(
            Modifier.fillMaxWidth().height(80.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(prevWeight).fillMaxHeight()) {
            TokiLongPressLabel(stringResource(R.string.player_prev), modifier = Modifier.fillMaxSize()) {
                Box(
                    Modifier.fillMaxSize()
                        .clip(RoundedCornerShape(percent = 50))
                        .background(skipBg)
                        .clickable(interactionSource = prevInteraction, indication = ripple()) { vm.player.previous() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = stringResource(R.string.player_prev), tint = skipTint, modifier = Modifier.size(32.dp))
                }
            }
            }
            Box(Modifier.weight(playWeight).fillMaxHeight()) {
            TokiLongPressLabel(playLabel, modifier = Modifier.fillMaxSize()) {
                Box(
                    Modifier.fillMaxSize()
                        .clip(RoundedCornerShape(playCorner))
                        .background(playBg)
                        .clickable(interactionSource = playInteraction, indication = ripple()) { vm.player.toggle() },
                    contentAlignment = Alignment.Center,
                ) {
                    AnimatedContent(
                        targetState = state.isPlaying,
                        transitionSpec = {
                            (fadeIn(TokiMotion.fade()) + scaleIn(TokiMotion.standard(), initialScale = 0.8f)) togetherWith
                                (fadeOut(TokiMotion.fade()) + scaleOut(TokiMotion.standard(), targetScale = 0.8f))
                        },
                        label = "playKeyIcon",
                    ) { playing ->
                        Icon(
                            if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = playLabel,
                            tint = playTint,
                            modifier = Modifier.size(36.dp),
                        )
                    }
                }
            }
            }
            Box(Modifier.weight(nextWeight).fillMaxHeight()) {
            TokiLongPressLabel(stringResource(R.string.player_next), modifier = Modifier.fillMaxSize()) {
                Box(
                    Modifier.fillMaxSize()
                        .clip(RoundedCornerShape(percent = 50))
                        .background(skipBg)
                        .clickable(interactionSource = nextInteraction, indication = ripple()) { vm.player.next() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.player_next), tint = skipTint, modifier = Modifier.size(32.dp))
                }
            }
            }
        }
        // 次级行（歌词 / 一起听 / 队列）：2026-12-11 第 15 项按
        // PixelMusic 参考图——外部圆角矩形玻璃容器，内三格分段
        // （格间 6dp、外侧格外缘全圆、内缘 16dp），激活/按下整格
        // 亮填充（莫奈 accent）+ 深色图标，未激活暗底亮图标。
        val ltState by vm.listenTogetherState.collectAsState()
        val ltGateMessage = stringResource(R.string.msg_listen_together_netease_only)
        val segActiveBg = keyTheme?.accent ?: MaterialTheme.colorScheme.primary
        val segActiveTint = keyTheme?.accentOn ?: MaterialTheme.colorScheme.onPrimary
        Row(
            // 2026-12-13 第 7 项：底部三格宽度缩窄居中（不再全宽）。
            Modifier.fillMaxWidth(0.74f).align(Alignment.CenterHorizontally)
                .clip(RoundedCornerShape(percent = 50))
                .then(
                    if (playerHaze != null) {
                        // 批次 B 第 6 项：底框底色更透（veil 0.45→0.22）。
                        com.tokimusic.app.ui.theme.tokiChromeGlassModifier(
                            playerHaze,
                            keyTheme?.containerStrong ?: buttonBg,
                            veilAlpha = 0.22f,
                        )
                    } else {
                        Modifier.background(buttonBg)
                    },
                )
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            PlayerSegmentCell(
                label = if (playerView == PlayerView.Lyrics) stringResource(R.string.player_back_to_cover) else stringResource(R.string.player_lyrics_label),
                icon = Icons.Rounded.FormatQuote,
                active = playerView == PlayerView.Lyrics,
                activeBg = segActiveBg,
                activeTint = segActiveTint,
                inactiveTint = keyTheme?.onContainer ?: onCover,
                position = 0,
                modifier = Modifier.weight(1f),
            ) {
                onPlayerViewChange(if (playerView == PlayerView.Lyrics) PlayerView.Cover else PlayerView.Lyrics)
            }
            PlayerSegmentCell(
                label = stringResource(R.string.player_listen_together),
                icon = Icons.Rounded.Groups,
                active = ltState.inRoom,
                activeBg = segActiveBg,
                activeTint = segActiveTint,
                inactiveTint = keyTheme?.onContainer ?: onCover,
                position = 1,
                modifier = Modifier.weight(1f),
            ) {
                if (!ltState.inRoom && song.source != MusicSource.NETEASE) {
                    vm.showMessage(ltGateMessage)
                } else {
                    onListenTogether()
                }
            }
            PlayerSegmentCell(
                label = stringResource(R.string.player_queue_label),
                icon = Icons.Rounded.QueueMusic,
                active = playerView == PlayerView.Queue,
                activeBg = segActiveBg,
                activeTint = segActiveTint,
                inactiveTint = keyTheme?.onContainer ?: onCover,
                position = 2,
                modifier = Modifier.weight(1f),
            ) {
                onPlayerViewChange(if (playerView == PlayerView.Queue) PlayerView.Cover else PlayerView.Queue)
            }
        }
    }
}


/** 播放页底部三格分段的单格（第 15 项）：激活/按下整格亮填充。
 * 2026-12-13 第 7 项：每格自带选中框——选中后框变大圆角
 * （28dp = 格高一半）且框色转 accent。
 * 批次 B 第 6 项（参考 PixelMusic 分段）：未选中预设框与底框
 * 边缘对齐——框向外扩到容器内边距边缘（上下各扩 6dp 贴齐
 * 容器上下缘、外侧格外缘扩 6dp 贴齐容器左右缘、格间各扩
 * 3dp 在间隙中线相接），不再悬空内缩；边框更细（1→0.75dp）
 * 更淡（alpha 0.28→0.18）。选中态保持原样：框收回格内、
 * 28dp 大圆角、2dp accent 边框 + accent 填充，一字不变；
 * 预设↔选中之间框扩量/圆角/边框走 Motion token 过渡。 */
@Composable
private fun PlayerSegmentCell(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    active: Boolean,
    activeBg: Color,
    activeTint: Color,
    inactiveTint: Color,
    // 格位 0/1/2：决定预设框外侧扩量与外侧圆角（贴容器胶囊缘）。
    position: Int = 1,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val filled = active || pressed
    val bg by androidx.compose.animation.animateColorAsState(
        targetValue = if (filled) activeBg else Color.Transparent,
        animationSpec = TokiMotion.colorTween(),
        label = "segmentCellBg",
    )
    // 预设框几何：扩量（上下 6 / 外侧 6 / 格间 3）→ 选中收回 0。
    val expandV by animateDpAsState(
        targetValue = if (active) 0.dp else 6.dp,
        animationSpec = TokiMotion.standard(),
        label = "segmentFrameExpandV",
    )
    val expandStart by animateDpAsState(
        targetValue = if (active) 0.dp else if (position == 0) 6.dp else 3.dp,
        animationSpec = TokiMotion.standard(),
        label = "segmentFrameExpandStart",
    )
    val expandEnd by animateDpAsState(
        targetValue = if (active) 0.dp else if (position == 2) 6.dp else 3.dp,
        animationSpec = TokiMotion.standard(),
        label = "segmentFrameExpandEnd",
    )
    // 预设框圆角：外侧贴容器胶囊（容器高 68dp，半径 34dp），
    // 内侧 16dp；选中全 28dp（原样）。
    val outerCorner by animateDpAsState(
        targetValue = if (active) 28.dp else 34.dp,
        animationSpec = TokiMotion.standard(),
        label = "segmentFrameOuterCorner",
    )
    val innerCorner by animateDpAsState(
        targetValue = if (active) 28.dp else 16.dp,
        animationSpec = TokiMotion.standard(),
        label = "segmentFrameInnerCorner",
    )
    val frameShape = RoundedCornerShape(
        topStart = if (position == 0) outerCorner else innerCorner,
        bottomStart = if (position == 0) outerCorner else innerCorner,
        topEnd = if (position == 2) outerCorner else innerCorner,
        bottomEnd = if (position == 2) outerCorner else innerCorner,
    )
    val borderWidth by animateDpAsState(
        targetValue = if (active) 2.dp else 0.75.dp,
        animationSpec = TokiMotion.standard(),
        label = "segmentCellBorder",
    )
    val frameColor by androidx.compose.animation.animateColorAsState(
        targetValue = if (active) activeBg else inactiveTint.copy(alpha = 0.18f),
        animationSpec = TokiMotion.colorTween(),
        label = "segmentCellFrame",
    )
    val density = LocalDensity.current
    Box(modifier.height(56.dp)) {
        TokiLongPressLabel(label, modifier = Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                // 预设/选中框：以 layout 扩量绘制，格本身布局不变。
                Box(
                    Modifier.fillMaxSize()
                        .layout { measurable, constraints ->
                            val startPx = with(density) { expandStart.roundToPx() }
                            val endPx = with(density) { expandEnd.roundToPx() }
                            val vPx = with(density) { expandV.roundToPx() }
                            val placeable = measurable.measure(
                                constraints.copy(
                                    minWidth = constraints.maxWidth + startPx + endPx,
                                    maxWidth = constraints.maxWidth + startPx + endPx,
                                    minHeight = constraints.maxHeight + vPx * 2,
                                    maxHeight = constraints.maxHeight + vPx * 2,
                                ),
                            )
                            layout(constraints.maxWidth, constraints.maxHeight) {
                                placeable.place(-startPx, -vPx)
                            }
                        }
                        .clip(frameShape)
                        .background(bg)
                        .border(borderWidth, frameColor, frameShape),
                )
                Box(
                    Modifier.fillMaxSize()
                        .clip(RoundedCornerShape(28.dp))
                        .clickable(interactionSource = interaction, indication = null) { onClick() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        icon,
                        contentDescription = label,
                        tint = if (filled) activeTint else inactiveTint,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
    }
}

/**
 * 2026-12-12 第 2c 项：条件边缘淡出的跑马灯文本——文本不溢出
 * （不需要滚动）时不挂 fadingEdges，首尾字完整；只有实测文本宽
 * 超过容器宽、marquee 真正滚动时才加左右边缘淡出。播放页标题
 * 已有同口径区域遮罩（marqueeEdgeFades），MiniPlayer 歌词行与
 * 歌手行改走本组件，全局口径一致。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConditionalFadeMarqueeText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle,
    color: Color = Color.Unspecified,
    fontFamily: FontFamily? = null,
    iterations: Int = Int.MAX_VALUE,
    repeatDelayMillis: Int = 3000,
    initialDelayMillis: Int = 1000,
    velocity: androidx.compose.ui.unit.Dp = 30.dp,
) {
    var containerWidthPx by remember { mutableIntStateOf(0) }
    val measurer = rememberTextMeasurer()
    val textWidthPx = remember(text, style, fontFamily) {
        measurer.measure(
            AnnotatedString(text),
            style = if (fontFamily != null) style.merge(fontFamily = fontFamily) else style,
            maxLines = 1,
            softWrap = false,
        ).size.width
    }
    val overflow = containerWidthPx > 0 && textWidthPx > containerWidthPx
    Box(
        modifier
            .onSizeChanged { containerWidthPx = it.width }
            .then(
                if (overflow) {
                    Modifier.fadingEdges(horizontal = true, edge = 16.dp)
                } else {
                    Modifier
                },
            ),
    ) {
        TokiText(
            text,
            modifier = Modifier.fillMaxWidth().basicMarquee(
                iterations = iterations,
                repeatDelayMillis = repeatDelayMillis,
                initialDelayMillis = initialDelayMillis,
                velocity = velocity,
            ),
            fontFamily = fontFamily,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Clip,
            style = style,
            color = color,
        )
    }
}

/**
 * 本轮（0127）第 14 条：歌名跑马灯的左右淡边决策（纯函数，JVM 单测
 * 覆盖）——淡出是「显示区域」的遮罩，按滚动偏移决定：
 * - 不溢出（或无可滚距离）：左右都不淡，纯文本；
 * - 溢出且未滚动（offset = 0）：只淡右缘（内容还在右方）；
 * - 滚过一段（0 < offset < max）：左右都淡；
 * - 滚到尾（offset = max，尾字贴齐右缘）：只淡左缘。
 * 返回 (left, right)。
 */
internal fun marqueeEdgeFades(overflow: Boolean, offsetPx: Float, maxOffsetPx: Float): Pair<Boolean, Boolean> {
    if (!overflow || maxOffsetPx <= 0f) return false to false
    return (offsetPx > 0f) to (offsetPx < maxOffsetPx)
}

/**
 * 本轮（0128）第 6 条：无缝循环跑马灯的等效偏移——标题渲染两份
 * （间隔固定），偏移在一个 cycle（字宽 + 间隔）内线性增长；到
 * cycle 时第二份恰好落在第一份的原位，偏移取模回 0 视觉无跳变。
 * 淡边判定喂取模后的等效偏移（起点 = 0：左淡关、右淡开）。
 */
internal fun marqueeWrappedOffset(offsetPx: Float, cyclePx: Float): Float {
    if (cyclePx <= 0f || offsetPx <= 0f) return 0f
    return offsetPx % cyclePx
}

// 第五轮第 20(b) 项：歌名 / 歌手过长自动轮播——歌名快（60.dp/s）、
// 歌手慢（30.dp/s，用户确认），初次延迟 1s、每轮间隔 3s；短文本不溢出
// 时自动静止；只改 SongTitleBlock（封面视图与歌词迷你条同时生效；
// MoreSheet 的标题行不动）。
// 本轮（0127）第 14 条：歌名的淡入淡出改「区域遮罩」——旧实现把
// fadingEdges 挂在 basicMarquee 之后的文本上，渐变按全文宽锚定，
// 首/尾字本身被淡掉（用户报的 bug）。basicMarquee 不暴露滚动偏移，
// 遮罩的左右开关无从决定，故歌名改自维护 Animatable 偏移，
// fadingEdges 挂在容器 Box 上（size = 区域宽），偏移经
// marqueeEdgeFades 决定左右淡边；不溢出时不挂遮罩、纯文本。
// 本轮（0128）第 6 条：时序改无缝循环——双份标题 + 偏移绕回，
// 回到首字处停 1s 再滚，不再有旧时序的「停 3s 后硬跳回」。
// 歌手行不带淡边，保持 basicMarquee 原样。
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SongTitleBlock(song: Song, modifier: Modifier = Modifier, textColor: Color = Color.White, dimColor: Color = Color.White.copy(alpha = 0.7f), onOpenArtist: ((Long) -> Unit)? = null) {
    var titleTextWidthPx by remember { mutableIntStateOf(0) }
    var titleBoxWidthPx by remember { mutableIntStateOf(0) }
    val titleOverflow = titleTextWidthPx > 0 && titleBoxWidthPx > 0 && titleTextWidthPx > titleBoxWidthPx
    // 0.1.20 第 1 项：标题恒显示歌名——0.1.18 第 16 项的「实时歌词替换
    // 歌名」已按用户要求撤掉（歌词进系统通知是另一个已搁置的想法，
    // 本轮不做；通知侧的实时歌词开关 0.1.17 第 12 项保持原样）。
    val titleText = song.name
    val titleScroll = remember { Animatable(0f) }
    val density = LocalDensity.current
    // 本轮（0128）第 6 条：无缝循环——标题渲染两份（间隔 48dp），
    // 偏移 0 → cycle（字宽 + 间隔）匀速滚动；到 cycle 时第二份与
    // 第一份原位重合，snapTo(0) 不可见。每轮回到首字处停 1s 再滚
    // （0127 第 14 条的旧时序是滚到尾停 3s 再硬跳回，跳回即突兀点，
    // 本轮按新口径改成起点停顿 + 无缝绕回）。不溢出时仍静态。
    val marqueeGapPx = with(density) { 48.dp.toPx() }
    val marqueeCyclePx = if (titleTextWidthPx > 0) titleTextWidthPx + marqueeGapPx else 0f
    LaunchedEffect(titleText, titleOverflow, marqueeCyclePx) {
        titleScroll.snapTo(0f)
        if (!titleOverflow || marqueeCyclePx <= 0f) return@LaunchedEffect
        val velocityPxPerSec = with(density) { 60.dp.toPx() }
        while (true) {
            delay(1000)
            val durationMs = (marqueeCyclePx / velocityPxPerSec * 1000).toInt().coerceAtLeast(1)
            titleScroll.animateTo(marqueeCyclePx, tween(durationMillis = durationMs, easing = LinearEasing))
            titleScroll.snapTo(0f)
        }
    }
    // 淡边开关只在跨越 0 / cycle 边界时变化——derivedStateOf 保证
    // 滚动动画期间不逐帧重组（偏移本身经 offset lambda 在布局期
    // 读取）。喂 marqueeEdgeFades 的是取模后的等效偏移 + cycle 作
    // maxOffset：起点（0）左淡关/右淡开、滚动中双开、绕回瞬间回到
    // 起点态，与 0127 第 14 条的区域遮罩语义一致。
    // 注意 lambda 内必须直接读原始状态（titleTextWidthPx 等），捕获
    // 组合期算出的 titleOverflow val 会冻在首次值上。
    val titleFades by remember {
        derivedStateOf {
            val overflowNow = titleTextWidthPx > 0 && titleBoxWidthPx > 0 && titleTextWidthPx > titleBoxWidthPx
            val cycleNow = if (titleTextWidthPx > 0) titleTextWidthPx + marqueeGapPx else 0f
            marqueeEdgeFades(overflowNow, marqueeWrappedOffset(titleScroll.value, cycleNow), cycleNow)
        }
    }
    Column(modifier) {
        Box(
            Modifier.fillMaxWidth()
                .onSizeChanged { titleBoxWidthPx = it.width }
                .then(
                    if (titleOverflow) {
                        Modifier.fadingEdges(horizontal = true, edge = 24.dp, left = titleFades.first, right = titleFades.second)
                    } else {
                        Modifier
                    },
                )
                .clipToBounds(),
        ) {
            Row(
                Modifier
                    .wrapContentWidth(align = Alignment.Start, unbounded = true)
                    .offset { IntOffset(-titleScroll.value.roundToInt(), 0) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 本轮（0128）第 20 条：这两处 Text 之前漏传
                // fontFamilyForText——播放器其它表面（迷你条/队列行/
                // 大标题）都传了，唯独 SongTitleBlock 没传，含假名的
                // 日文标题落主题链的苹方假名字形（不是 Noto JP）。
                // 补齐后韩语同经 fontFamilyForText 的 KrBoldFamily。
                TokiText(
                    titleText,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(titleText),
                    color = textColor,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Clip,
                    onTextLayout = { titleTextWidthPx = it.size.width },
                )
                if (titleOverflow) {
                    Spacer(Modifier.width(48.dp))
                    TokiText(
                        titleText,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(titleText),
                        color = textColor,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                    )
                }
            }
        }
        // 第六轮第 36 项：歌手行可点进歌手页（多歌手时进第一个；点按进页、
        // 轮播滚动不触发——basicMarquee 只是视觉滚动，不接手势）。不传
        // onOpenArtist 时是普通文本。
        val artistModifier = if (onOpenArtist != null && song.artists.isNotEmpty()) {
            Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                song.artists.firstOrNull()?.let { onOpenArtist(it.id) }
            }
        } else {
            Modifier
        }
        ConditionalFadeMarqueeText(
            song.artistText,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(song.artistText),
            color = dimColor,
            modifier = artistModifier,
        )
    }
}

@Composable
private fun RowScope.TitleActions(liked: Boolean, onToggleLike: () -> Unit, buttonTint: Color = Color.White, buttonBg: Color = Color.White.copy(alpha = 0.14f), onMore: () -> Unit) {
    TokiLongPressLabel(if (liked) stringResource(R.string.player_unlike) else stringResource(R.string.player_like)) {
        CircleArtButton(if (liked) Icons.Rounded.Star else Icons.Rounded.StarBorder, buttonTint, bgColor = buttonBg, onClick = onToggleLike)
    }
    Spacer(Modifier.width(12.dp))
    TokiLongPressLabel(stringResource(R.string.player_more)) {
        CircleArtButton(Icons.Rounded.MoreHoriz, buttonTint, bgColor = buttonBg, onClick = onMore)
    }
}

/** Round translucent button used over the artwork background. */
@Composable
private fun CircleArtButton(icon: ImageVector, tint: Color, size: androidx.compose.ui.unit.Dp = 48.dp, iconSize: androidx.compose.ui.unit.Dp = 24.dp, bgColor: Color = Color.White.copy(alpha = 0.14f), onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier.size(size)
            .clip(RoundedCornerShape(percent = 50))
            .background(bgColor)
            .clickable(interactionSource = interaction, indication = ripple()) { onClick() }
            // 第六轮第 32 项：按压回弹（上一首/下一首、标题行喜欢/更多、恢复的
            // 歌词/队列底钮都走这个共用钮；进度条拇指不动）。
            .pressRebound(interaction),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/**
 * 队列视图（0.1.12 播放器升级）：与封面、歌词平级的全屏视图（参考图
 * 同款）——顶部三个模式 pill（顺序 / 随机 / 循环，同一时间只能选一个，
 * 点已激活的回顺序播放；0.1.18 第 10 项曾把单曲循环从顶栏拿掉，
 * 本轮 0135 按用户点名恢复为第三段（循环 = RepeatOne，只能选中当前
 * 歌曲反复播放），倒序退出顶栏、枚举与 Media3 映射保留）+ “继续播放” +
 * 来源副标题 + 队列列表（上下边缘淡入淡出）；底部仍是迷你信息 + 进度条 +
 * 播放控制 + 底部三钮（控制区在 PlayerScreen 里共用）。点行跳转后留在本视图。
 * 旧的 QueueSheet 底部弹窗已删。
 */
@Composable
private fun QueueView(
    state: PlayerState,
    playMode: PlayMode,
    onModeTap: (PlayMode) -> Unit,
    coverColors: CoverColors,
    onJump: (Int) -> Unit,
    onLongPressSong: (Song) -> Unit = {},
) {
    // 批次 B 第 5 项：队列视图同走封面主题色板（模式分系）——
    // 标题/行文字 title、模式段容器强档、选中段 accent 成对。
    val queueTheme = detailCoverThemeFor(coverColors, lightMode = !LocalDarkTheme.current)
    val onCover = queueTheme.title
    val onCoverDim = queueTheme.titleDim
    Column(Modifier.fillMaxSize().padding(horizontal = 24.dp)) {
        // 本轮（0124）第 5 项：顶部模式改分段单选控件——一个胶囊容器
        // 里三段（顺序 / 随机 / 循环；本轮 0135 第三段由倒序换单曲
        // 循环），恰一段选中（queueModeSegment 把 RepeatAll/Reverse
        // 归到顺序段）；未选中段只有一种样式
        // （透明底 + onCover 图标），选中段实底 onCover + 深色图标。
        // 点按语义不变（nextModeAfterTap：点已激活段回顺序）。
        val segment = queueModeSegment(playMode)
        Row(
            Modifier.fillMaxWidth().padding(top = 8.dp).height(56.dp)
                .clip(RoundedCornerShape(percent = 50))
                .background(queueTheme.containerStrong.copy(alpha = 0.45f))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            QueueModeSegment(0, segment, Icons.Rounded.FormatListNumbered, stringResource(R.string.player_mode_sequence), queueTheme.onContainer, queueTheme.accentOn, queueTheme.accent) { onModeTap(PlayMode.Sequential) }
            QueueModeSegment(1, segment, Icons.Rounded.Shuffle, stringResource(R.string.player_mode_shuffle), queueTheme.onContainer, queueTheme.accentOn, queueTheme.accent) { onModeTap(PlayMode.Shuffle) }
            QueueModeSegment(2, segment, Icons.Rounded.RepeatOne, stringResource(R.string.player_mode_loop), queueTheme.onContainer, queueTheme.accentOn, queueTheme.accent) { onModeTap(PlayMode.RepeatOne) }
        }
        Spacer(Modifier.height(16.dp))
        TokiText(stringResource(R.string.player_queue_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = onCover)
        if (state.sourceName != null) {
            TokiText(
                stringResource(R.string.player_from_source, state.sourceName!!),
                style = MaterialTheme.typography.bodyMedium,
                color = onCoverDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(12.dp))
        // 0.1.13 第 17 项：队列列表上下边缘淡入淡出。
        // 0.1.18 第 11 项：顶部淡出只在列表已滚动（有内容滚出顶部）时
        // 才生效——停在顶部时第一行完全不透明；底部淡出保持原样。
        val queueListState = rememberLazyListState()
        val queueScrolled = queueListState.firstVisibleItemIndex > 0 || queueListState.firstVisibleItemScrollOffset > 0
        LazyColumn(
            Modifier.weight(1f).fadingEdges(vertical = true, edge = 32.dp, top = queueScrolled),
            state = queueListState,
        ) {
            itemsIndexed(state.queue) { i, song ->
                QueueListRow(
                    song = song,
                    rowState = queueRowState(state.index, i, reverse = playMode == PlayMode.Reverse),
                    isPlaying = state.isPlaying,
                    onCover = onCover,
                    onCoverDim = onCoverDim,
                    highlightBg = queueTheme.containerStrong.copy(alpha = 0.55f),
                    onClick = { onJump(i) },
                    onLongPress = { onLongPressSong(song) },
                )
            }
        }
    }
}

/** 队列顶部分段单选的一段（本轮 0124 第 5 项）：选中 = 实底 onCover + 深色图标；未选中只有一种样式（透明底 + onCover 图标）。 */
@Composable
private fun RowScope.QueueModeSegment(
    index: Int,
    selectedIndex: Int,
    icon: ImageVector,
    label: String,
    onCover: Color,
    activeIconColor: Color,
    // 批次 B 第 5 项：选中段底走主题 accent（与 activeIconColor
    // 成对），未选中图标走 onContainer。
    activeBg: Color = onCover,
    onClick: () -> Unit,
) {
    val active = index == selectedIndex
    val interaction = remember { MutableInteractionSource() }
    // 本轮（0128）第 16 条（根因）：weight 原先挂在 TokiLongPressLabel
    // （M3 TooltipBox）上——TooltipBox 的内部 Layout 不把 Row 的
    // 加权宽度正确传给内容，第一段（顺序）吃满整行、后两段被挤没，
    // 真机上只剩一个白色宽 pill（用户截图）。与 MiniPlayer Pro 播放
    // 键同类问题（0127 修复轮）：weight 改挂 Row 的直接子 Box（普通
    // 布局节点），TooltipBox 只包段内容本身。
    Box(Modifier.weight(1f).fillMaxHeight()) {
        TokiLongPressLabel(label, Modifier.fillMaxSize()) {
            Box(
                Modifier.fillMaxSize()
                    .clip(RoundedCornerShape(percent = 50))
                    .background(if (active) activeBg else Color.Transparent)
                    .clickable(interactionSource = interaction, indication = ripple()) { onClick() }
                    .pressRebound(interaction),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = label, tint = if (active) activeIconColor else onCover, modifier = Modifier.size(28.dp))
            }
        }
    }
}

/**
 * 队列列表行（0.1.12）：56dp 封面 + 歌名粗体 + 歌手名（参考图同款，
 * 不显示序号与时长）；正在播的行封面上有均衡器动画，整行直接上
 * 选中色（批次 A 第 1 项，与 SongRow 同口径，不再套圆角高亮框）；
 * 已播放的行变暗（沿用旧弹窗的 queueRowState 语义）。
 */
@Composable
private fun QueueListRow(
    song: Song,
    rowState: QueueRowState,
    isPlaying: Boolean,
    onCover: Color,
    onCoverDim: Color,
    highlightBg: Color,
    onClick: () -> Unit,
    onLongPress: () -> Unit,
) {
    val isCurrent = rowState == QueueRowState.Current
    Row(
        Modifier.fillMaxWidth()
            .background(if (isCurrent) highlightBg else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongPress)
            .alpha(if (rowState == QueueRowState.Played) 0.45f else 1f)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(56.dp).clip(RoundedCornerShape(14.dp))) {
            AsyncImage(song.picUrl, song.name, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            if (isCurrent) {
                Box(
                    Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center,
                ) { EqualizerBars(active = isPlaying) }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            TokiText(song.name, fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(song.name), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = onCover, maxLines = 1, overflow = TextOverflow.Ellipsis)
            TokiText(song.artistText, fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(song.artistText), style = MaterialTheme.typography.bodySmall, color = onCoverDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MoreSheet(
    song: Song,
    vm: AppViewModel,
    hazeState: HazeState,
    coverColors: CoverColors,
    castActive: Boolean,
    onPlayNext: () -> Unit,
    // 第 18 项：打开安卓原生投放窗（调用方先关弹窗再执行）。
    onCast: () -> Unit,
    onDismiss: () -> Unit,
    // 批次 D Pad 5：Pad 不再右下停靠——与手机同一底部弹出
    // sheet（底边贴合屏幕底边、全宽），pad 只决定内容列限宽。
    pad: Boolean = false,
) {
    // 2026-12-13 第 10 项：默认弹出 2/3 屏高、上滑撑满（两档
    // 面板 TokiTwoDetentSheet，与「我的」页同形态），不再用
    // ModalBottomSheet。第 8 项：玻璃首帧挂载。
    // 批次 B 第 7 项：面板改黑底低模糊档（16dp + 黑 veil 0.80，
    // tokiSheetGlass，滑动全程恒定）；内容恒深色系（黑底白字，
    // 深浅模式都不浅底浅字）；按钮/卡片底加同档模糊 + 封面
    // 主题色深色系容器（sheetButtonTheme → LocalTokiSheetGlass，
    // TokiSettingsCard/TokiSwitch/TokiSlider 统一消费）。
    val sheetTheme = sheetButtonTheme(coverColors)
    TokiDarkSheetTheme(
        TokiSheetGlassStyle(
            hazeState = hazeState,
            veilColor = sheetTheme.containerStrong,
            accentColor = sheetTheme.accent,
            accentOnColor = sheetTheme.accentOn,
            contentColor = sheetTheme.onContainer,
        ),
    ) {
        com.tokimusic.app.ui.components.TokiTwoDetentSheet(
            onDismiss = onDismiss,
            background = tokiSheetGlassModifier(hazeState),
        ) {
            // 批次 D Pad 5 宽度口径：sheet 本体全宽（底边穿过
            // 屏幕、无悬空边距），内容列 Pad 限宽 640dp 居中——
            // 动作行不被拉满 1280dp，比例与手机一致；手机不限宽。
            Box(
                Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    Modifier.fillMaxHeight()
                        .then(
                            if (pad) Modifier.widthIn(max = 640.dp) else Modifier,
                        )
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    MoreSheetPanelContent(song, vm, castActive, onPlayNext, onCast, showHandle = false)
                }
            }
        }
    }
}

/** MiniPlayer Pro 停靠宽（本轮 0132 第 12 条）：形态同「更多」页停靠面板，歌词需要更宽，自定 560dp。 */
internal const val MiniProDockedWidthDp = 560

/**
 * 「更多」面板内容（本轮 0130 第 6 条从 MoreSheet 抽出共用）：拖柄 +
 * 头部（封面 + 歌名 + 源图标/歌手·专辑·时长）+ 操作组 + 歌词设定组。
 * 手机/Pad 同装在两档底部 sheet 里（批次 D Pad 5）
 * 面板的同款玻璃 Box 里，内容与行为只有一份。
 */
@Composable
private fun MoreSheetPanelContent(
    song: Song,
    vm: AppViewModel,
    castActive: Boolean,
    onPlayNext: () -> Unit,
    onCast: () -> Unit,
    // 两档面板自带拖柄区时关掉内容内拖柄，避免双柄。
    showHandle: Boolean = true,
) {
    Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 24.dp)) {
        // 本轮（0126）第 6 项：封面的上边距与左边距对齐——左边距是
        // 本列的 24dp 横向 padding；上边距 = 拖柄区 16（上）+ 4
        // （柄高）+ 4（下）= 24dp，两边相等，封面在角上视觉平衡。
        if (showHandle) {
            Box(Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 4.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(32.dp, 4.dp).background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f), RoundedCornerShape(2.dp)))
            }
        } else {
            Spacer(Modifier.height(4.dp))
        }
        // 第 6 项：右侧信息列顶端与封面顶端对齐（原为居中对齐，
        // 两行文字会比封面顶低一截）。
        Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AsyncImage(song.picUrl, song.name, Modifier.size(56.dp).clip(RoundedCornerShape(16.dp)), contentScale = ContentScale.Crop)
            Column(Modifier.weight(1f)) {
                TokiText(song.name, fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(song.name), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                // 0.1.17 第 6 项：时长放歌手名后面（“歌手名 · 时长”）。
                // 本轮（0128）第 4 条：行首源图标改回 SourceIcon 的
                // 默认品牌色（不再 tint 成文字灰）；文本改「歌手 ·
                // 专辑 · 时长」——专辑取 Song.albumName（源端真实
                // 字段），为空时整段省略；发行日期自本行移除（旧
                // 0126 第 8 条并入的 publishTime 段就此退出头部）。
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SourceIcon(song.source, size = 16)
                    TokiText(
                        listOf(
                            song.artistText,
                            song.albumName,
                            if (song.durationMs > 0) formatDuration(song.durationMs) else "",
                        ).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(song.artistText),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        // 本轮（0124）第 4 项：分组改套「我的」页的组件家族——
        // TokiSettingsCard 分段卡（First/Middle/Last + 4dp 细缝）
        // + 64dp 图标行（与设置页行同规格）；容器底色仍用半透明
        // surfaceContainer 压在主题色玻璃上，保留磨砂透出感。
        // 操作组：本轮（0126）第 4 项——动作按钮改两列网格
        // （一张 Single 卡内两格 + 中间细分隔线），不再单列两行；
        // 格高与单列行同为 64dp（第 7 项行高标准）。喜欢按钮已
        // 按第 4 项整体移除（底栏随之取消），喜欢走播放器主
        // 界面的星标按钮。
        Spacer(Modifier.height(12.dp))
        MoreSheetCard(SegmentPosition.Single) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                MoreSheetActionCell(
                    if (castActive) Icons.Rounded.Cast else Icons.Outlined.Cast, stringResource(R.string.player_cast), onCast,
                    Modifier.weight(1f),
                )
                Box(
                    Modifier.width(1.dp).height(32.dp)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.2f)),
                )
                MoreSheetActionCell(
                    Icons.Rounded.PlaylistAdd, stringResource(R.string.player_play_next), onPlayNext,
                    Modifier.weight(1f).padding(start = 16.dp),
                )
            }
        }
        // 歌词设定组：翻译 / 罗马音 / 逐字高亮 / 歌词模糊四个开关
        // + 逐字时序（行 + 滑杆 + 说明同属末项）。与设置里的歌词
        // 开关同一批 store 值，改完立即生效。
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            MoreSheetCard(SegmentPosition.First, onClick = { vm.store.showTranslation = !vm.store.showTranslation }) {
                MoreSheetSwitchRow(Icons.Rounded.Translate, stringResource(R.string.player_lyric_translation), vm.store.showTranslation) { vm.store.showTranslation = it }
            }
            MoreSheetCard(SegmentPosition.Middle, onClick = { vm.store.showRomaji = !vm.store.showRomaji }) {
                MoreSheetSwitchRow(Icons.Rounded.TextFields, stringResource(R.string.player_lyric_romaji), vm.store.showRomaji) { vm.store.showRomaji = it }
            }
            MoreSheetCard(SegmentPosition.Middle, onClick = { vm.store.lyricDistanceBlur = !vm.store.lyricDistanceBlur }) {
                // 本轮（0124）第 17 项：歌词模糊开关——关时只关距离
                // 模糊，淡化与动画不受影响（接线在 LyricsView）。
                MoreSheetSwitchRow(Icons.Rounded.BlurOn, stringResource(R.string.player_lyric_blur), vm.store.lyricDistanceBlur) { vm.store.lyricDistanceBlur = it }
            }
            MoreSheetCard(SegmentPosition.Last) {
                // 本轮（0126）第 5 项：调时差（逐字时序）保持独立
                // 整行，不进两列网格；第 7 项：行高由 56dp 统一
                // 到面板/「我的」页的行高标准 64dp。
                Row(
                    Modifier.fillMaxWidth().height(64.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(24.dp))
                    TokiText(stringResource(R.string.player_lyric_timing), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    TokiText(
                        formatTimingOffset(vm.store.lyricTimingOffsetMs),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                TokiSlider(
                    value = vm.store.lyricTimingOffsetMs.toFloat(),
                    onValueChange = { vm.store.lyricTimingOffsetMs = ((it / 50f).roundToInt() * 50).coerceIn(-500, 500) },
                    valueRange = -500f..500f,
                    steps = 19,
                    modifier = Modifier.fillMaxWidth(),
                )
                TokiText(
                    stringResource(R.string.player_lyric_timing_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp, bottom = 4.dp),
                )
            }
        }
        // 本轮（0126）第 4 项：喜欢按钮与底栏已整体移除（0124
        // 时底栏只剩喜欢一颗）；面板到歌词设定组结束。
    }
}

/** 歌词时序偏移的显示值（纯函数，JVM 单测覆盖）：0 显示“0ms”，其余带正负号。 */
fun formatTimingOffset(offsetMs: Int): String =
    if (offsetMs == 0) "0ms" else "${if (offsetMs > 0) "+" else ""}$offsetMs" + "ms"

/**
 * 发行时间的显示值（0.1.21 第 8 项，纯函数，JVM 单测覆盖）：
 * "yyyy年M月d日"。按 Asia/Shanghai 格式化——网易云 publishTime 是
 * 北京时间零点的 epoch、QQ time_public 按 UTC 零点解析（见
 * qqTimePublicToMs），两种来源在本时区下都落回源端写的那一天；
 * ≤0（源端没给）返回空串，UI 不显示日期。
 */
fun formatPublishDate(epochMs: Long): String {
    if (epochMs <= 0) return ""
    val fmt = java.text.SimpleDateFormat(com.tokimusic.app.data.AppStrings.getOrFallback(com.tokimusic.app.R.string.player_date_pattern, "yyyy年M月d日"), java.util.Locale.getDefault())
    fmt.timeZone = java.util.TimeZone.getTimeZone("Asia/Shanghai")
    return fmt.format(java.util.Date(epochMs))
}

/**
 * 「更多」面板的分组卡（本轮 0124 第 4 项）：与「我的」页同组件
 * TokiSettingsCard，只是底色用半透明 surfaceContainer 压在主题色
 * 玻璃上、横向边距 0（面板列已留 24dp，与标题行同口径——第 8 项）。
 */
@Composable
private fun MoreSheetCard(
    position: SegmentPosition,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    // 批次 B 第 7 项：不传 containerColor——面板内自动走封面
    // 主题色玻璃底（LocalTokiSheetGlass），与「我的」卡片同口径。
    com.tokimusic.app.ui.components.TokiSettingsCard(
        position = position,
        onClick = onClick,
        horizontalMargin = 0.dp,
        content = content,
    )
}

/**
 * 「更多」面板两列动作格（本轮 0126 第 4 项）：与单列行同规格——
 * 64dp 高（第 7 项行高标准，与「我的」页设置行一致）、24dp 图标、
 * titleMedium；整格可点，宽度由调用方 weight 分配。
 */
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
 * 「更多」面板开关行：同上规格 + 行尾 Switch。
 * 本轮（0128）第 17 条：整行点按改由卡片层（MoreSheetCard 的
 * onClick）承担——旧实现把 clickable 挂在卡内 Row 上，按压水波
 * 只覆盖卡内边距（左右 24dp / 上下 8dp）以内的矩形、圆角对不上
 * 卡形，长按时就是截图里那块「小补丁」。行本身不再挂 clickable；
 * 点 Switch 走 Switch 自己的 onCheckedChange（子控件消费事件，
 * 不会与卡片点按双重触发）。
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

private fun formatClock(ms: Long): String {
    val s = ms / 1000
    // 大排查 B7：显式 Locale.US——与 formatDuration / formatBytes
    // 同款（S11 同类），免得数字按系统语言变形成本地数字。
    return "%02d:%02d".format(java.util.Locale.US, s / 60, s % 60)
}
