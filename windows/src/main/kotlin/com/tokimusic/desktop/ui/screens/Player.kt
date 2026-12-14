package com.tokimusic.desktop.ui.screens
import com.tokimusic.desktop.ui.theme.LocalDesktopMotion
import com.tokimusic.desktop.ui.components.SongRowEqualizerBars

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.IconToggleButton
import androidx.compose.ui.semantics.semantics
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tokimusic.desktop.AppState
import com.tokimusic.desktop.data.Song
import com.tokimusic.desktop.player.PlayMode
import com.tokimusic.desktop.player.QueueRowState
import com.tokimusic.desktop.player.nextModeAfterTap
import com.tokimusic.desktop.player.queueModeSegment
import com.tokimusic.desktop.player.queueRowState
import com.tokimusic.desktop.ui.components.AsyncCover
import com.tokimusic.desktop.ui.components.LyricsView
import com.tokimusic.desktop.ui.components.TokiLongPressLabel
import com.tokimusic.desktop.ui.components.TokiText
import com.tokimusic.desktop.ui.components.fadingEdges
import com.tokimusic.desktop.ui.components.pressRebound
import com.tokimusic.desktop.ui.components.pressScale
import com.tokimusic.desktop.ui.components.rememberCoverColors
import com.tokimusic.desktop.ui.layout.LayoutMath
import com.tokimusic.desktop.ui.theme.CoverColors
import com.tokimusic.desktop.ui.theme.LocalDarkTheme
import com.tokimusic.desktop.ui.theme.TokiGlassBackdrop
import com.tokimusic.desktop.ui.theme.detailCoverTheme
import com.tokimusic.desktop.ui.theme.fontFamilyForText
import com.tokimusic.shared.player.PadPlayerLayout
import com.tokimusic.shared.player.PadPlayerMainLayout
import com.tokimusic.shared.player.PadPlayerQueueLayout
import com.tokimusic.shared.player.PlayerQueueStage
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Full-screen player, ported from Android ui/player/PlayerScreen.kt (0141
 * player batch). The top area flips between three views — Cover / Lyrics /
 * Queue; the control cluster below is shared. Background is the cover-color
 * gradient (not blurred artwork); all text and button colours follow the
 * cover colours.
 *
 * Pad form (0130 item 4 + 0132 item 5 + 0136 item 5): left column width =
 * padPlayerLeftWidthDp (5:5, 376 floor), cover = padPlayerCoverWidthDp
 * (inner width × 0.80, 328 floor), the control cluster sits in a container
 * exactly the cover's width, cover + cluster centred vertically in the
 * left half; the right pane holds the unframed lyrics. The wide queue keeps
 * scaled-down playback and lyrics above a two-column list.
 *
 * Desktop adaptations (0141 NOTES): Android's motionScheme specs become
 * spring(0.75/400) spatial / tween(200) effects equivalents; the volume
 * button (an Android system-panel shortcut) is omitted — no desktop
 * equivalent and the engine has no volume API; the lyrics settings
 * (translation/romaji/karaoke/distance blur/offset) read the real
 * settings store since 0141 node 3 (DesktopApiSettings keys, written by
 * the Mine lyrics section; karaoke/blur/offset writers landed with the
 * More panel in 0141 node 4); the More panel renders at the shell root
 * layer since node 4 (onShowMore is its wiring point, as in 0141 node 1
 * for the search button).
 */

/** 播放器上半区三视图（0.1.12 播放器升级）：封面 / 歌词 / 队列。 */
private enum class PlayerView { Cover, Lyrics, Queue }

@Composable
fun PlayerScreen(
    state: AppState,
    onShowMore: () -> Unit = {},
    queueStage: PlayerQueueStage = PlayerQueueStage.Closed,
    onQueueStageChange: (PlayerQueueStage) -> Unit = {},
) {
    val motion = LocalDesktopMotion.current
    @Suppress("UNUSED_EXPRESSION") state.playerTick // re-read engine fields when the tick changes
    val engine = state.engine
    val song = engine.current
    val playMode = state.playMode
    val lyrics = state.lyrics
    var pos by remember { mutableLongStateOf(0L) }
    // 0.1.12：上半区三视图（封面 / 歌词 / 队列）；歌词视图 / 队列 / 沉浸态
    // 可保存（第六轮第 29 项）。
    var playerView by rememberSaveable { mutableStateOf(PlayerView.Cover) }
    // 第五轮第 17 项：沉浸式歌词——隐藏整个控制区、仅留歌词（双击进）。
    var immersiveLyrics by rememberSaveable { mutableStateOf(false) }
    // 0.1.13 第 3 项（发热）：暂停时把 200ms 轮询降到 1000ms。
    LaunchedEffect(Unit) {
        while (true) {
            pos = engine.positionMs
            delay(if (engine.playing) 200 else 1000)
        }
    }
    val coverColors = rememberCoverColors(song?.picUrl ?: "")
    if (song == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface), contentAlignment = Alignment.Center) {
            TokiText("暂无正在播放的歌曲", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
        }
        return
    }
    // 切歌时沉浸式复位（视图不复位——第 21 项用户确认“切歌不用复位”）。
    LaunchedEffect(engine.index) { immersiveLyrics = false }
    // 切回封面视图时沉浸式同步复位。
    LaunchedEffect(playerView) { if (playerView != PlayerView.Lyrics) immersiveLyrics = false }
    val playLabel = if (engine.playing) "暂停" else "播放"
    val liked = song.id in state.likedSongIds
    // 背景是封面取色的暖渐变；文字与按钮底色全部跟随封面取色（第 12 项）。
    // 主题色加强（大改版第 5 项）：播放页全走封面莫奈主题。
    val playerTheme = detailCoverTheme(coverColors.top, coverColors.bottom, lightMode = !LocalDarkTheme.current)
    val onCover = playerTheme.title
    val onCoverDim = playerTheme.titleDim
    val buttonBg = playerTheme.containerStrong.copy(alpha = 0.55f)
    // 第五轮第 20(a) 项：封面圆角随视图切换插值（大封面 20dp ↔ 迷你 12dp）。
    val coverCorner by animateDpAsState(
        targetValue = if (playerView == PlayerView.Lyrics) 12.dp else 20.dp,
        animationSpec = motion.spring(dampingRatio = 0.75f, stiffness = 400f),
        label = "coverCorner",
    )
    // 歌词区底部淡出端色：量出面板高与歌词区高，取该位置的真实渐变色
    // （直接用 coverColors.bottom 会比身后背景深一截，露黑条）。
    // 布局量到之前先按 0.6 估算，首帧就接近正确值。
    val density = LocalDensity.current
    var panelHeightPx by remember { mutableIntStateOf(0) }
    var lyricsBottomFraction by remember { mutableStateOf(0.6f) }
    val bottomFadeColor = coverColors.colorAt(lyricsBottomFraction)
    // 第 11 项：点空白区域返回。根布局接点击；封面/歌词区与控制区各放
    // 一个无操作点击屏蔽，点它们不返回。
    val blankBack = remember { MutableInteractionSource() }
    // 第六轮第 36 项 + 0128 第 2 条：播放器页歌手名可点进歌手页。桌面
    // 单源（网易云）：歌手 id 有效（>0）才进页，其余不接（Android 对
    // YT/本地歌走 Unsupported 提示，桌面无对应歌手页空间）。
    val openPlayerArtist: (Long) -> Unit = { artistId ->
        if (artistId > 0) state.openArtist(artistId)
    }
    // Use Android's bare lyrics rail on wide windows and retain the compact
    // desktop lyrics panel and its existing interactions on narrow windows.
    val lyricsPane: @Composable (pad: Boolean, onTapAction: () -> Unit) -> Unit = { pad, onTapAction ->
        // The Android Pad surface has no heading, nested backdrop, or footer seek bar.
        Column(Modifier.fillMaxSize()) {
            if (!pad && !immersiveLyrics) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(56.dp).clip(RoundedCornerShape(12.dp))) {
                        AsyncCover(song.picUrl, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        TokiText(
                            song.name, fontFamily = fontFamilyForText(song.name),
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                            fontWeight = FontWeight.Bold, color = onCover,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                        TokiText(
                            song.artistText, fontFamily = fontFamilyForText(song.artistText),
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                            color = onCoverDim, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        if (liked) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = if (liked) "取消喜欢" else "喜欢",
                        tint = onCover,
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(percent = 50))
                            .clickable { state.toggleLikeSong(song.id) }.padding(10.dp),
                    )
                    Icon(
                        Icons.Rounded.MoreHoriz, contentDescription = "更多", tint = onCover,
                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(percent = 50))
                            .clickable { onShowMore() }.padding(10.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Box(
                        Modifier.size(56.dp).clip(RoundedCornerShape(percent = 50))
                            .background(playerTheme.accent)
                            .clickable { engine.toggle() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (engine.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = playLabel, tint = playerTheme.accentOn,
                            modifier = Modifier.size(30.dp),
                        )
                    }
                }
            }
            if (pad) {
                LyricsView(
                    lines = lyrics,
                    positionProvider = { engine.positionMs },
                    modifier = Modifier.fillMaxSize().padding(start = 24.dp, end = 8.dp).pointerInput(Unit) {
                        // Keep unused lyric space inside the player; no double-tap fullscreen on wide.
                        detectTapGestures(onTap = {})
                    },
                    showTranslation = state.showTranslation,
                    showRomaji = state.showRomaji,
                    distanceBlurEnabled = state.lyricDistanceBlur,
                    isPlaying = engine.playing,
                    coverColors = coverColors,
                    textColorOverride = onCover,
                    dimColorOverride = onCoverDim,
                    immersive = false,
                    animateEntrance = true,
                    tabletStyle = true,
                    bottomFadeColor = bottomFadeColor,
                    onSeek = { engine.seekTo(it) },
                    actions = { canLocate, locate ->
                        var copied by remember { mutableStateOf(false) }
                        LaunchedEffect(copied) { if (copied) { delay(2000); copied = false } }
                        Column(Modifier.width(PadPlayerLayout.LYRICS_ACTIONS_WIDTH_DP.dp).verticalScroll(rememberScrollState())) {
                            WideLyricAction(if (copied) "已复制" else "分享歌词", Icons.Rounded.Share, onCover) {
                                val line = lyrics.lastOrNull { it.startMs <= engine.positionMs }
                                val text = listOfNotNull(song.name + " - " + song.artistText, line?.text, line?.translation)
                                    .joinToString("\n")
                                copied = runCatching {
                                    java.awt.Toolkit.getDefaultToolkit().systemClipboard
                                        .setContents(java.awt.datatransfer.StringSelection(text), null)
                                }.isSuccess
                            }
                            WideLyricAction("翻译", Icons.Rounded.Translate, onCover,
                                lyrics.any { !it.translation.isNullOrBlank() }, state.showTranslation, playerTheme.accent) {
                                state.showTranslation = !state.showTranslation
                            }
                            WideLyricAction("罗马音", Icons.Rounded.TextFields, onCover,
                                lyrics.any { !it.romaji.isNullOrBlank() }, state.showRomaji, playerTheme.accent) {
                                state.showRomaji = !state.showRomaji
                            }
                            WideLyricAction("回到当前行", Icons.Rounded.MyLocation, onCover, canLocate, onClick = locate)
                        }
                    },
                )
            } else {
                // 面板底色：主题 container 向封面底色混 35%。
                val panelBg = lerp(playerTheme.container, coverColors.bottom, 0.35f)
                val panelText = if (!LocalDarkTheme.current) playerTheme.onContainer else playerTheme.title
                val panelDim = if (!LocalDarkTheme.current) playerTheme.onContainer.copy(alpha = 0.7f) else playerTheme.titleDim
                val panelCorner by animateDpAsState(
                    targetValue = if (immersiveLyrics) 0.dp else 28.dp,
                    animationSpec = motion.spring(dampingRatio = 0.8f, stiffness = 420f),
                    label = "lyricsPanelCorner",
                )
                val panelShape = if (pad && !immersiveLyrics) {
                    RoundedCornerShape(panelCorner)
                } else {
                    RoundedCornerShape(topStart = panelCorner, topEnd = panelCorner)
                }
                Box(
                    Modifier.weight(1f).fillMaxWidth()
                        .padding(
                            start = if (pad && !immersiveLyrics) 8.dp else 0.dp,
                            end = if (pad && !immersiveLyrics) 24.dp else 0.dp,
                            bottom = if (pad && !immersiveLyrics) 24.dp else 0.dp,
                        )
                        .clip(panelShape)
                        .background(panelBg)
                        .pointerInput(immersiveLyrics) {
                            detectTapGestures(
                                onTap = { onTapAction() },
                                onDoubleTap = { immersiveLyrics = !immersiveLyrics },
                            )
                        },
                ) {
                    Column(Modifier.fillMaxSize()) {
                        Box(
                            Modifier.fillMaxWidth().padding(top = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier.width(32.dp).height(4.dp)
                                    .clip(RoundedCornerShape(percent = 50))
                                    .background(panelText.copy(alpha = 0.4f)),
                            )
                        }
                        if (!pad && !immersiveLyrics) {
                            Row(
                                Modifier.fillMaxWidth().padding(start = 24.dp, end = 12.dp, top = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TokiText(
                                    "歌词", style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold, color = panelText,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(
                                    Modifier.size(44.dp).clip(RoundedCornerShape(percent = 50))
                                        .clickable { playerView = PlayerView.Cover },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        Icons.Rounded.Close, contentDescription = "关闭歌词",
                                        tint = panelText, modifier = Modifier.size(26.dp),
                                    )
                                }
                            }
                        }
                        Box(Modifier.weight(1f).fillMaxWidth()) {
                            LyricsView(
                                lines = lyrics,
                                positionProvider = { engine.positionMs },
                                modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                                showTranslation = state.showTranslation,
                                showRomaji = state.showRomaji,
                                distanceBlurEnabled = state.lyricDistanceBlur,
                                isPlaying = engine.playing,
                                coverColors = coverColors,
                                textColorOverride = panelText,
                                dimColorOverride = panelDim,
                                immersive = immersiveLyrics,
                                focusButtonBottom = if (pad) 24.dp else 84.dp,
                                animateEntrance = true,
                                bottomFadeColor = panelBg,
                                onSeek = { engine.seekTo(it) },
                            )
                            // 底部胶囊：分享恒在，翻译/罗马音有数据才出现。
                            var copied by remember { mutableStateOf(false) }
                            LaunchedEffect(copied) {
                                if (copied) { delay(2000); copied = false }
                            }
                            Row(
                                Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                LyricPill(
                                    label = if (copied) "已复制" else "分享",
                                    icon = Icons.Rounded.Share,
                                    active = false,
                                    theme = playerTheme,
                                ) {
                                    val current = lyrics.lastOrNull { it.startMs <= engine.positionMs }
                                    val text = buildString {
                                        append(song.name).append(" - ").append(song.artistText)
                                        if (current != null) {
                                            append("\n").append(current.text)
                                            if (!current.translation.isNullOrBlank()) {
                                                append("\n").append(current.translation)
                                            }
                                        }
                                    }
                                    // 桌面无系统分享面板：复制到剪贴板，
                                    // 胶囊文案如实反馈「已复制」。
                                    runCatching {
                                        java.awt.Toolkit.getDefaultToolkit().systemClipboard
                                            .setContents(java.awt.datatransfer.StringSelection(text), null)
                                    }
                                    copied = true
                                }
                                if (lyrics.any { !it.translation.isNullOrBlank() }) {
                                    LyricPill(
                                        label = if (state.showTranslation) "已翻译" else "翻译",
                                        icon = Icons.Rounded.Translate,
                                        active = state.showTranslation,
                                        theme = playerTheme,
                                    ) { state.showTranslation = !state.showTranslation }
                                }
                                if (lyrics.any { !it.romaji.isNullOrBlank() }) {
                                    LyricPill(
                                        label = "罗马音",
                                        icon = null,
                                        active = state.showRomaji,
                                        theme = playerTheme,
                                    ) { state.showRomaji = !state.showRomaji }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    val queuePane: @Composable (Boolean) -> Unit = { wide ->
        QueueView(
            queue = engine.queue,
            wide = wide,
            currentIndex = engine.index,
            isPlaying = engine.playing,
            sourceName = state.queueSourceName,
            playMode = playMode,
            onModeTap = { state.playMode = nextModeAfterTap(playMode, it) },
            coverColors = coverColors,
            onJump = { engine.playAt(it) },
            onLongPressSong = { state.openSongActions(it) },
        )
    }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        // Captured here: layout scopes are DSL-marked, so maxWidth is not
        // implicitly reachable from inside the nested content lambdas.
        val windowWidth = maxWidth
        val windowHeight = maxHeight
        val pad = isWidePlayerLayout(windowWidth.value, windowHeight.value)
        LaunchedEffect(pad) {
            if (pad) {
                immersiveLyrics = false
                if (playerView == PlayerView.Queue) {
                    playerView = PlayerView.Cover
                    onQueueStageChange(PlayerQueueStage.Reveal)
                }
            } else if (queueStage != PlayerQueueStage.Closed) {
                playerView = PlayerView.Queue
                onQueueStageChange(PlayerQueueStage.Closed)
            }
        }
        Box(
            Modifier.fillMaxSize()
                .onPreviewKeyEvent {
                    if (pad && queueStage != PlayerQueueStage.Closed &&
                        it.type == KeyEventType.KeyDown && it.key == Key.Escape
                    ) {
                        onQueueStageChange(queueStage.collapse())
                        true
                    } else false
                }
                .clickable(interactionSource = blankBack, indication = null) {
                    if (pad && queueStage != PlayerQueueStage.Closed) {
                        onQueueStageChange(queueStage.collapse())
                    } else state.closePlayer()
                },
        ) {
            Box(Modifier.fillMaxSize().background(coverColors.toBrush()).onSizeChanged { panelHeightPx = it.height })
            if (pad) {
                val queueOpen = queueStage != PlayerQueueStage.Closed
                val reveal by animateFloatAsState(
                    if (queueOpen) 1f else 0f,
                    motion.spring(dampingRatio = 0.8f, stiffness = 420f), label = "padQueueReveal",
                )
                val full by animateFloatAsState(
                    if (queueStage == PlayerQueueStage.Full) 1f else 0f,
                    motion.spring(dampingRatio = 0.8f, stiffness = 420f), label = "padQueueFull",
                )
                val queueFraction = if (motion.enabled) reveal.coerceIn(0f, 1f) else if (queueOpen) 1f else 0f
                val fullFraction = if (motion.enabled) full.coerceIn(0f, 1f) else if (queueStage == PlayerQueueStage.Full) 1f else 0f
                val queueHeight = PadPlayerLayout.queueViewportDp(
                    availableHeightDp = windowHeight.value,
                    shortControls = windowHeight.value < PadPlayerLayout.COMPACT_HEIGHT_DP,
                    revealFraction = queueFraction,
                    fullscreenFraction = fullFraction,
                    compactHeaderDp = PadPlayerLayout.queuePlaybackReserveDp(windowHeight.value, density.fontScale),
                ).dp
                val backdropStrength = queueFraction * (1f - fullFraction)
                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                        if (backdropStrength > 0f) DesktopQueueArtwork(song, backdropStrength, coverColors.bottom)
                        if (queueFraction > 0f) {
                            PadPlayerQueueLayout(
                                playback = {
                                    Column(
                                        Modifier.fillMaxWidth().graphicsLayer {
                                            alpha = queueFraction
                                            translationY = (1f - queueFraction) * 12.dp.toPx()
                                        },
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            AsyncCover(
                                                song.picUrl,
                                                Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                                                    .clickable(role = Role.Button, onClickLabel = "收起播放列表") {
                                                        onQueueStageChange(queueStage.collapse())
                                                    },
                                                contentScale = ContentScale.Crop,
                                            )
                                            DesktopCompactTrackText(song, onCover, onCoverDim, Modifier.weight(1f))
                                        }
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            TitleActions(
                                                liked, { state.toggleLikeSong(song.id) },
                                                buttonTint = playerTheme.onContainer, buttonBg = buttonBg,
                                                onMore = onShowMore,
                                            )
                                            TokiLongPressLabel(playLabel) {
                                                CircleArtButton(
                                                    if (engine.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                                    tint = playerTheme.accentOn, bgColor = playerTheme.accent,
                                                    label = playLabel,
                                                ) { engine.toggle() }
                                            }
                                        }
                                    }
                                },
                                lyrics = { lyricsPane(true) {} },
                            )
                        } else {
                            PadPlayerMainLayout(
                                width = windowWidth,
                                height = windowHeight,
                                artwork = { artModifier ->
                                    PlayerCoverArt(
                                        song, 20.dp,
                                        onClick = { playerView = PlayerView.Lyrics },
                                        modifier = artModifier,
                                        tabletStyle = true,
                                        playing = engine.playing,
                                    )
                                },
                                controls = { compactControls ->
                                    PlayerControlCluster(
                                        state = state, song = song, liked = liked, playLabel = playLabel,
                                        onCover = onCover, onCoverDim = onCoverDim, buttonBg = buttonBg,
                                        theme = playerTheme, playerView = playerView,
                                        onPlayerViewChange = { playerView = it },
                                        openPlayerArtist = openPlayerArtist, onShowMore = onShowMore,
                                        pos = pos, onSeekCommitted = { pos = it },
                                        tabletStyle = true, compactControls = compactControls,
                                        onOpenQueue = { onQueueStageChange(PlayerQueueStage.Reveal) },
                                    )
                                },
                                lyrics = { lyricsPane(true) {} },
                            )
                        }
                    }
                    if (queueHeight > 0.dp) {
                        QueueView(
                            queue = engine.queue,
                            wide = true,
                            currentIndex = engine.index,
                            isPlaying = engine.playing,
                            sourceName = state.queueSourceName,
                            playMode = playMode,
                            onModeTap = {},
                            coverColors = coverColors,
                            onJump = { if (queueOpen) engine.playAt(it) },
                            onLongPressSong = { if (queueOpen) state.openSongActions(it) },
                            modifier = Modifier.fillMaxWidth().height(queueHeight),
                            stage = queueStage,
                            onStageChange = onQueueStageChange,
                        )
                    }
                }
            } else {
                Column(Modifier.fillMaxSize().padding(top = 8.dp)) {
                    Box(
                        Modifier.weight(1f).fillMaxWidth()
                            // 0.1.12：左右滑动只切封面视图 ↔ 歌词视图（队列
                            // 视图不参与滑动，由底部三钮进出）。只认横滑；
                            // 点按仍走点击。滑动只做切换触发，不跟手。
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
                                if (!motion.enabled) {
                                    return@AnimatedContent (EnterTransition.None togetherWith ExitTransition.None).using(null)
                                }
                                // 0.1.13 第 13 项：共享元素已删——大封面退出时
                                // 淡出 + 缩到 0.94，歌词/队列淡入上移。
                                // 第 14 项：封面↔歌词线性过渡（320ms
                                // 短淡入淡出+缩放；桌面无
                                // 共享元素测量，封面飞行以线性缩放
                                // 近似，顶部小封面行同步淡入）。
                                if (targetState == PlayerView.Cover) {
                                    (fadeIn(motion.tween(220)) + scaleIn(motion.tween(220), initialScale = 0.9f)) togetherWith
                                        fadeOut(motion.tween(220))
                                } else if (initialState == PlayerView.Cover) {
                                    fadeIn(motion.tween(220)) togetherWith
                                        (fadeOut(motion.tween(220)) + scaleOut(motion.tween(220), targetScale = 0.9f))
                                } else {
                                    (fadeIn(motion.tween(200)) + slideInVertically(motion.spring(dampingRatio = 0.75f, stiffness = 400f)) { it / 12 }) togetherWith
                                        fadeOut(motion.tween(200))
                                }
                            },
                            label = "coverLyricsQueue",
                            modifier = Modifier.fillMaxSize(),
                        ) { view ->
                            if (view == PlayerView.Lyrics) {
                                // 手机版单击回封面视图、沉浸式下单击先退沉浸。
                                lyricsPane(false) {
                                    if (immersiveLyrics) immersiveLyrics = false
                                    else playerView = PlayerView.Cover
                                }
                            } else if (view == PlayerView.Queue) {
                                queuePane(false)
                            } else {
                                // 第五轮第 21 项：点封面进歌词视图。
                                PlayerCoverArt(
                                    song, coverCorner,
                                    onClick = { playerView = PlayerView.Lyrics },
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp),
                                )
                            }
                        }
                    }
                    // 第五轮第 17 项：沉浸式歌词——整个控制区淡出并纵向
                    // 收起，歌词区 weight(1f) 自动撑满全屏。
                    // 第 14 项：紧凑形态歌词视图隐藏控制簇（顶部
                    // 小封面行带播放钮，关闭钮回封面）。
                    AnimatedVisibility(
                        visible = !immersiveLyrics && playerView != PlayerView.Lyrics,
                        enter = fadeIn(motion.tween(200)) + expandVertically(motion.spring(dampingRatio = 0.75f, stiffness = 400f)),
                        exit = fadeOut(motion.tween(200)) + shrinkVertically(motion.spring(dampingRatio = 0.75f, stiffness = 400f)),
                        modifier = Modifier.padding(horizontal = 24.dp).padding(top = 8.dp, bottom = 8.dp),
                    ) {
                        PlayerControlCluster(
                            state = state,
                            song = song,
                            liked = liked,
                            playLabel = playLabel,
                            onCover = onCover,
                            onCoverDim = onCoverDim,
                            buttonBg = buttonBg,
                            theme = playerTheme,
                            playerView = playerView,
                            onPlayerViewChange = { playerView = it },
                            openPlayerArtist = openPlayerArtist,
                            onShowMore = onShowMore,
                            pos = pos,
                            onSeekCommitted = { pos = it },
                        )
                    }
                }
            }
        }
    }
}


/**
 * 播放器大封面（Android PlayerCoverArt，0130 第 4 条抽出共用）：手机版
 * 在上半区居中显示、点按进歌词视图；Pad 版常驻左列顶部。同深色垫底
 * （0.1.13 第 9 项白边修复）、同 pressScale 按压反馈。
 */
@Composable
private fun PlayerCoverArt(
    song: Song, coverCorner: Dp, onClick: () -> Unit, modifier: Modifier = Modifier,
    tabletStyle: Boolean = false, playing: Boolean = true,
) {
    val motion = LocalDesktopMotion.current
    val pauseScale by animateFloatAsState(
        if (tabletStyle && !playing) 0.95f else 1f,
        motion.spring(dampingRatio = 0.8f, stiffness = 420f), label = "padCoverPause",
    )
    // 第五轮第 21 项：封面点按的独立按压源（与控制区 shield 分开）。
    val coverPress = remember { MutableInteractionSource() }
    Box(
        modifier.clickable(interactionSource = coverPress, indication = null) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        // 0.1.13 第 9 项：封面背后垫一块同尺寸深色底——封面圆角抗锯齿
        // 边缘在浅色渐变上会透出一条白边，深色底让边缘向深色过渡。
        Box(
            Modifier.fillMaxWidth().aspectRatio(1f)
                .graphicsLayer { scaleX = pauseScale; scaleY = pauseScale }
                .shadow(24.dp, RoundedCornerShape(coverCorner), clip = false)
                .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(coverCorner))
                .clip(RoundedCornerShape(coverCorner))
                .pressScale(coverPress),
        ) {
            AsyncCover(
                song.picUrl,
                Modifier.matchParentSize(),
                contentScale = if (tabletStyle) ContentScale.Fit else ContentScale.Crop,
            )
        }
    }
}

/**
 * 播放器控制簇（Android PlayerControlCluster，0130 第 4 条抽出共用）：
 * 标题行（大标题 / 迷你条）+ 进度条 + 播放控制行 + 底部三钮（桌面两钮，
 * 见文件头平台差异）。手机版在控制区 AnimatedVisibility 里用它（沉浸
 * 歌词时整簇收起）；Pad 版放左列封面下方同宽容器。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlayerControlCluster(
    state: AppState,
    song: Song,
    liked: Boolean,
    playLabel: String,
    onCover: Color,
    onCoverDim: Color,
    buttonBg: Color,
    theme: com.tokimusic.desktop.ui.theme.DetailCoverTheme,
    playerView: PlayerView,
    onPlayerViewChange: (PlayerView) -> Unit,
    openPlayerArtist: (Long) -> Unit,
    onShowMore: () -> Unit,
    pos: Long,
    onSeekCommitted: (Long) -> Unit,
    compactTrackHeader: Boolean = playerView != PlayerView.Cover,
    tabletStyle: Boolean = false,
    compactControls: Boolean = false,
    onOpenQueue: (() -> Unit)? = null,
) {
    val motion = LocalDesktopMotion.current
    val engine = state.engine
    val shield = remember { MutableInteractionSource() }
    // 第 13 项：播放键圆角随播放态做动画——播放时全圆角胶囊（42dp），暂停时 28dp。
    val playCorner by animateDpAsState(
        targetValue = if (engine.playing) 60.dp else 26.dp,
        animationSpec = motion.spring(dampingRatio = 0.75f, stiffness = 400f),
        label = "playKeyCorner",
    )
    val onLyrics: (() -> Unit)? = if (tabletStyle) ({
        onPlayerViewChange(if (playerView == PlayerView.Lyrics) PlayerView.Cover else PlayerView.Lyrics)
    }) else null
    Column(
        Modifier.clickable(interactionSource = shield, indication = null) {},
        verticalArrangement = Arrangement.spacedBy(if (compactControls) 4.dp else 10.dp),
    ) {
        // 0.1.13 第 13 项：标题行（迷你条 / 大标题）用 AnimatedContent
        // 切换——迷你条淡入 + 从 0.94 放大，大标题反向。
        AnimatedContent(
            targetState = compactTrackHeader,
            transitionSpec = {
                if (!motion.enabled) {
                    return@AnimatedContent (EnterTransition.None togetherWith ExitTransition.None).using(null)
                }
                (fadeIn(motion.tween(200)) + scaleIn(motion.spring(dampingRatio = 0.75f, stiffness = 400f), initialScale = 0.94f)) togetherWith
                    (fadeOut(motion.tween(200)) + scaleOut(motion.spring(dampingRatio = 0.75f, stiffness = 400f), targetScale = 0.94f))
            },
            label = "titleRow",
        ) { mini ->
            if (mini) {
                // 0.1.12：歌词与队列视图下标题行收成迷你条（小封面 +
                // 歌名/歌手 + 喜欢/更多）。
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // 第五轮第 20(a)/21 项：迷你封面，点它回封面视图。
                    AsyncCover(
                        song.picUrl,
                        Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onPlayerViewChange(PlayerView.Cover) },
                        contentScale = ContentScale.Crop,
                    )
                    Spacer(Modifier.width(12.dp))
                    SongTitleBlock(
                        song,
                        Modifier.weight(1f),
                        textColor = onCover, dimColor = onCoverDim,
                        onOpenArtist = openPlayerArtist,
                        onOpenQueue = onOpenQueue,
                    )
                    TitleActions(
                        liked, { state.toggleLikeSong(song.id) },
                        buttonTint = if (tabletStyle) theme.onContainer else onCover, buttonBg = buttonBg,
                        onLyrics = onLyrics, lyricsSelected = playerView == PlayerView.Lyrics,
                        lyricsTint = theme.accentOn, lyricsBg = theme.accent, onMore = onShowMore,
                    )
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SongTitleBlock(
                        song,
                        Modifier.weight(1f),
                        textColor = onCover, dimColor = onCoverDim,
                        onOpenArtist = openPlayerArtist,
                        onOpenQueue = onOpenQueue,
                    )
                    TitleActions(
                        liked, { state.toggleLikeSong(song.id) },
                        buttonTint = if (tabletStyle) theme.onContainer else onCover, buttonBg = buttonBg,
                        onLyrics = onLyrics, lyricsSelected = playerView == PlayerView.Lyrics,
                        lyricsTint = theme.accentOn, lyricsBg = theme.accent, onMore = onShowMore,
                    )
                }
            }
        }
        // 进度条：T 形滑块（竖线手柄穿过横线）。SliderState 版才有 thumb
        // 插槽；拖拽中不同步播放进度，松手后恢复跟随。
        // 0128 第 15 条（不跟手根因）：拖拽期间 SliderState 是唯一真相源，
        // onValueChange 不 seek、不写 pos；时间文本拖拽中直接读
        // sliderState；松手才提交一次 seek 并回写 pos；提交后 700ms 内
        // 轮询的旧位置不回灌滑块（seek 生效守卫）。
        val durationMs = song.durationMs.coerceAtLeast(1L)
        val sliderState = remember(song.id, durationMs) {
            SliderState(value = pos.coerceIn(0L, durationMs).toFloat(), valueRange = 0f..durationMs.toFloat())
        }
        val sliderInteraction = remember(sliderState) { MutableInteractionSource() }
        val sliderDragging by sliderInteraction.collectIsDraggedAsState()
        var seekGuardUntilMs by remember(sliderState) { mutableLongStateOf(0L) }
        val finishSeek by rememberUpdatedState {
            val target = sliderState.value.toLong().coerceIn(0L, durationMs)
            seekGuardUntilMs = System.nanoTime() / 1_000_000L + 700L
            engine.seekTo(target)
            onSeekCommitted(target)
        }
        androidx.compose.runtime.SideEffect { sliderState.onValueChangeFinished = finishSeek }
        LaunchedEffect(pos, sliderDragging, seekGuardUntilMs, sliderState) {
            if (!sliderDragging) {
                val wait = seekGuardUntilMs - System.nanoTime() / 1_000_000L
                if (wait > 0L) delay(wait)
                if (!sliderState.isDragging) sliderState.value = pos.coerceIn(0L, durationMs).toFloat()
            }
        }
        val thumbLift by animateFloatAsState(
            if (sliderDragging) 1.5f else 1f,
            motion.spring(dampingRatio = 0.8f, stiffness = 420f), label = "progressThumb",
        )
        Column {
            Slider(
                state = sliderState,
                enabled = song.durationMs > 0L,
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "播放进度" },
                colors = SliderDefaults.colors(
                    thumbColor = theme.accent,
                    activeTrackColor = theme.accent,
                    inactiveTrackColor = theme.accent.copy(alpha = 0.32f),
                ),
                interactionSource = sliderInteraction,
                thumb = {
                    Box(
                        Modifier.size(width = 4.dp, height = 28.dp)
                            .graphicsLayer { scaleX = thumbLift; scaleY = thumbLift }
                            .background(theme.accent, RoundedCornerShape(2.dp)),
                    )
                },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TokiText(formatClock(sliderState.value.toLong()), style = MaterialTheme.typography.labelLarge, color = onCover, maxLines = 1)
                TokiText(if (song.durationMs > 0L) formatClock(song.durationMs) else "–:–",
                    style = MaterialTheme.typography.labelLarge, color = onCoverDim, maxLines = 1)
            }
        }
        // 主三键悬浮色块（大改版第 5 项）：行高 80、三等分、间距 6；
        // 按下块权重 1→1.1、其余 0.65；跳曲药丸形 containerStrong
        // α0.78，播放键 accent α0.92、圆角播放 60 / 暂停 26 动画。
        var pressedKey by remember { mutableStateOf(-1) }
        Row(
            Modifier.fillMaxWidth().height(if (compactControls) 56.dp else 80.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val weights = (0..2).map { i ->
                val target = when {
                    pressedKey < 0 -> 1f
                    pressedKey == i -> 1.1f
                    else -> 0.65f
                }
                val w by androidx.compose.animation.core.animateFloatAsState(
                    target, motion.spring(dampingRatio = 0.8f, stiffness = 420f), label = "playerKeyWeight$i",
                )
                w
            }
            PlayerMainKey(
                icon = Icons.Rounded.SkipPrevious, label = "上一首",
                bg = theme.containerStrong.copy(alpha = 0.78f), tint = theme.onContainer,
                corner = if (tabletStyle) 50.dp else 40.dp, modifier = Modifier.weight(weights[0]),
                iconSize = if (tabletStyle) 32.dp else 36.dp,
                onPressChange = { pressedKey = if (it) 0 else -1 },
            ) { state.previousTrack() }
            PlayerMainKey(
                icon = if (engine.playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                label = playLabel,
                bg = theme.accent.copy(alpha = 0.92f), tint = theme.accentOn,
                corner = playCorner, modifier = Modifier.weight(weights[1]),
                iconSize = if (tabletStyle) 36.dp else 40.dp,
                onPressChange = { pressedKey = if (it) 1 else -1 },
            ) { engine.toggle() }
            PlayerMainKey(
                icon = Icons.Rounded.SkipNext, label = "下一首",
                bg = theme.containerStrong.copy(alpha = 0.78f), tint = theme.onContainer,
                corner = if (tabletStyle) 50.dp else 40.dp, modifier = Modifier.weight(weights[2]),
                iconSize = if (tabletStyle) 32.dp else 36.dp,
                onPressChange = { pressedKey = if (it) 2 else -1 },
            ) { state.nextTrack() }
        }
        // 底部三键（大改版第 5 项）：宽度缩窄至 74% 居中，玻璃胶囊
        // 容器内三格（歌词/一起听/队列），每格自带选中框，选中圆角
        // 16→28dp 动画、2dp accent 框，未选 1dp 淡框。
        if (tabletStyle) {
            Spacer(Modifier.height(56.dp))
            return@Column
        }
        var showListenTogetherNotice by remember { mutableStateOf(false) }
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Box(Modifier.fillMaxWidth(0.74f)) {
                // 批次 B 第 6 项：底框更透（veil 0.45→0.22）。
                TokiGlassBackdrop(
                    shape = RoundedCornerShape(percent = 50),
                    modifier = Modifier.matchParentSize(),
                    overrideColor = theme.containerStrong,
                    veilAlpha = 0.22f,
                )
                Row(
                    Modifier.fillMaxWidth().padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PlayerSegmentCell(
                        icon = Icons.Rounded.FormatQuote,
                        label = if (playerView == PlayerView.Lyrics) "返回封面" else "歌词",
                        selected = playerView == PlayerView.Lyrics,
                        position = 0,
                        theme = theme, onCover = onCover,
                        modifier = Modifier.weight(1f),
                    ) {
                        onPlayerViewChange(if (playerView == PlayerView.Lyrics) PlayerView.Cover else PlayerView.Lyrics)
                    }
                    PlayerSegmentCell(
                        icon = Icons.Rounded.Groups,
                        label = "一起听",
                        selected = false,
                        position = 1,
                        theme = theme, onCover = onCover,
                        modifier = Modifier.weight(1f),
                    ) { showListenTogetherNotice = true }
                    PlayerSegmentCell(
                        icon = Icons.Rounded.QueueMusic,
                        label = "播放队列",
                        selected = playerView == PlayerView.Queue,
                        position = 2,
                        theme = theme, onCover = onCover,
                        modifier = Modifier.weight(1f),
                    ) {
                        onPlayerViewChange(if (playerView == PlayerView.Queue) PlayerView.Cover else PlayerView.Queue)
                    }
                }
            }
        }
        if (showListenTogetherNotice) {
            com.tokimusic.desktop.ui.components.TokiDialog(
                icon = Icons.Rounded.Groups,
                title = "一起听",
                subtitle = "Windows 版尚未接入一起听房间服务，暂时无法创建或加入房间；本地与在线播放不受影响。",
                onDismiss = { showListenTogetherNotice = false },
                dismissText = null,
                confirmText = "知道了",
                onConfirm = { showListenTogetherNotice = false },
            )
        }
    }
}

/** 主三键单块：悬浮色块 + 按压权重回调。 */
@Composable
private fun PlayerMainKey(
    icon: ImageVector,
    label: String,
    bg: Color,
    tint: Color,
    corner: Dp,
    modifier: Modifier = Modifier,
    iconSize: Dp = 36.dp,
    onPressChange: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    LaunchedEffect(pressed) { onPressChange(pressed) }
    // Row weight has to be attached before the tooltip wrapper so all three
    // controls receive their intended widths and share the measured row height.
    Box(modifier.fillMaxHeight()) {
        TokiLongPressLabel(label, modifier = Modifier.fillMaxSize()) {
            Box(
                Modifier.fillMaxSize()
                    .clip(RoundedCornerShape(corner))
                    .background(bg)
                    .clickable(interactionSource = interaction, indication = ripple(), role = Role.Button, onClick = onClick),
                contentAlignment = Alignment.Center,
            ) {
                val motion = LocalDesktopMotion.current
                AnimatedContent(
                    targetState = icon,
                    transitionSpec = {
                        if (!motion.enabled) EnterTransition.None togetherWith ExitTransition.None
                        else (fadeIn(motion.tween(180)) + scaleIn(motion.tween(180), initialScale = 0.8f)) togetherWith
                            (fadeOut(motion.tween(180)) + scaleOut(motion.tween(180), targetScale = 0.8f))
                    },
                    label = "mainPlaybackIcon",
                ) { image ->
                    Icon(image, contentDescription = label, tint = tint, modifier = Modifier.size(iconSize))
                }
            }
        }
    }
}

/**
 * 底部三格单格（批次 B 第 6 项，参考 PixelMusic 分段）：未选中
 * 预设框与底框边缘对齐——框向外扩到容器内边距边缘（上下各扩
 * 6dp 贴齐容器上下缘、外侧格外缘扩 6dp、格间各扩 3dp 中线相接），
 * 边框 0.75dp、alpha 0.18；选中框收回格内、28dp 大圆角、2dp
 * accent 边框 + accent 填充。扩量/圆角/边框动画过渡。
 */
@Composable
private fun PlayerSegmentCell(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    position: Int = 1,
    theme: com.tokimusic.desktop.ui.theme.DetailCoverTheme,
    onCover: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val motion = LocalDesktopMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val active = selected || pressed
    val expandV by animateDpAsState(
        targetValue = if (active) 0.dp else 6.dp,
        animationSpec = motion.spring(dampingRatio = 0.8f, stiffness = 420f),
        label = "segmentFrameExpandV",
    )
    val expandStart by animateDpAsState(
        targetValue = if (active) 0.dp else if (position == 0) 6.dp else 3.dp,
        animationSpec = motion.spring(dampingRatio = 0.8f, stiffness = 420f),
        label = "segmentFrameExpandStart",
    )
    val expandEnd by animateDpAsState(
        targetValue = if (active) 0.dp else if (position == 2) 6.dp else 3.dp,
        animationSpec = motion.spring(dampingRatio = 0.8f, stiffness = 420f),
        label = "segmentFrameExpandEnd",
    )
    val outerCorner by animateDpAsState(
        targetValue = if (active) 28.dp else 34.dp,
        animationSpec = motion.spring(dampingRatio = 0.8f, stiffness = 420f),
        label = "segmentFrameOuterCorner",
    )
    val innerCorner by animateDpAsState(
        targetValue = if (active) 28.dp else 16.dp,
        animationSpec = motion.spring(dampingRatio = 0.8f, stiffness = 420f),
        label = "segmentFrameInnerCorner",
    )
    val borderWidth by animateDpAsState(
        targetValue = if (active) 2.dp else 0.75.dp,
        animationSpec = motion.spring(dampingRatio = 0.8f, stiffness = 420f),
        label = "segmentFrameBorderWidth",
    )
    val frameShape = RoundedCornerShape(
        topStart = if (position == 0) outerCorner else innerCorner,
        bottomStart = if (position == 0) outerCorner else innerCorner,
        topEnd = if (position == 2) outerCorner else innerCorner,
        bottomEnd = if (position == 2) outerCorner else innerCorner,
    )
    val density = LocalDensity.current
    Box(modifier.height(56.dp)) {
        TokiLongPressLabel(label) {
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
                        .background(if (active) theme.accent else Color.Transparent)
                        .border(
                            borderWidth,
                            if (active) theme.accent else onCover.copy(alpha = 0.18f),
                            frameShape,
                        ),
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
                        tint = if (active) theme.accentOn else onCover,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
    }
}

/** 选中格圆角（纯函数，单测覆盖）：选中 28、未选 16。 */
internal fun playerSegmentCornerDp(selected: Boolean): Float = if (selected) 28f else 16f

/**
 * 歌名跑马灯的左右淡边决策（Android 0127 第 14 条，纯函数）：淡出是
 * 「显示区域」的遮罩，按滚动偏移决定——不溢出都不淡；未滚动只淡右缘；
 * 滚过一段左右都淡；滚到尾只淡左缘。返回 (left, right)。
 */
internal fun marqueeEdgeFades(overflow: Boolean, offsetPx: Float, maxOffsetPx: Float): Pair<Boolean, Boolean> {
    if (!overflow || maxOffsetPx <= 0f) return false to false
    return (offsetPx > 0f) to (offsetPx < maxOffsetPx)
}

/**
 * 无缝循环跑马灯的等效偏移（Android 0128 第 6 条，纯函数）：标题渲染
 * 两份（间隔固定），偏移在一个 cycle（字宽 + 间隔）内线性增长；到
 * cycle 时第二份恰好落在第一份的原位，偏移取模回 0 视觉无跳变。
 */
internal fun marqueeWrappedOffset(offsetPx: Float, cyclePx: Float): Float {
    if (cyclePx <= 0f || offsetPx <= 0f) return 0f
    return offsetPx % cyclePx
}

// 歌名 / 歌手过长自动轮播（Android SongTitleBlock）：歌名快（60dp/s）、
// 歌手慢（30dp/s），初次延迟 1s；歌名走自维护 Animatable 偏移 + 区域
// 遮罩淡边（0127 第 14 条）+ 无缝循环双份标题（0128 第 6 条）；歌手行
// 不带淡边，保持 basicMarquee。
@Composable
private fun SongTitleBlock(
    song: Song, modifier: Modifier = Modifier,
    textColor: Color = Color.White, dimColor: Color = Color.White.copy(alpha = 0.7f),
    onOpenArtist: ((Long) -> Unit)? = null, onOpenQueue: (() -> Unit)? = null,
) {
    val motion = LocalDesktopMotion.current
    var titleTextWidthPx by remember { mutableIntStateOf(0) }
    var titleBoxWidthPx by remember { mutableIntStateOf(0) }
    val titleOverflow = titleTextWidthPx > 0 && titleBoxWidthPx > 0 && titleTextWidthPx > titleBoxWidthPx
    // 0.1.20 第 1 项：标题恒显示歌名。
    val titleText = song.name
    val titleScroll = remember { Animatable(0f) }
    val density = LocalDensity.current
    // 0128 第 6 条：无缝循环——标题渲染两份（间隔 48dp），偏移 0 → cycle
    // 匀速滚动；每轮回到首字处停 1s 再滚。不溢出时静态。
    val marqueeGapPx = with(density) { 48.dp.toPx() }
    val marqueeCyclePx = if (titleTextWidthPx > 0) titleTextWidthPx + marqueeGapPx else 0f
    LaunchedEffect(titleText, titleOverflow, marqueeCyclePx, motion) {
        titleScroll.snapTo(0f)
        if (!motion.enabled || !titleOverflow || marqueeCyclePx <= 0f) return@LaunchedEffect
        val velocityPxPerSec = with(density) { 60.dp.toPx() }
        while (true) {
            delay(1000)
            val durationMs = (marqueeCyclePx / velocityPxPerSec * 1000).toInt().coerceAtLeast(1)
            titleScroll.animateTo(marqueeCyclePx, motion.tween(durationMillis = durationMs, easing = LinearEasing))
            titleScroll.snapTo(0f)
        }
    }
    // 淡边开关只在跨越 0 / cycle 边界时变化——derivedStateOf 保证滚动
    // 动画期间不逐帧重组。lambda 内必须直接读原始状态。
    val titleFades by remember {
        derivedStateOf {
            val overflowNow = titleTextWidthPx > 0 && titleBoxWidthPx > 0 && titleTextWidthPx > titleBoxWidthPx
            val cycleNow = if (titleTextWidthPx > 0) titleTextWidthPx + marqueeGapPx else 0f
            marqueeEdgeFades(overflowNow, marqueeWrappedOffset(titleScroll.value, cycleNow), cycleNow)
        }
    }
    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().then(if (onOpenQueue != null) {
                Modifier.clickable(role = Role.Button, onClickLabel = "打开播放列表", onClick = onOpenQueue)
            } else Modifier),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f, fill = onOpenQueue == null)) {
                if (!motion.enabled) {
                    TokiText(
                        titleText,
                        modifier = if (onOpenQueue == null) Modifier.fillMaxWidth() else Modifier,
                        color = textColor,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamilyForText(titleText),
                        maxLines = if (onOpenQueue == null) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    Box(
                        (if (onOpenQueue == null) Modifier.fillMaxWidth() else Modifier)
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
                            // 0128 第 20 条：标题走 fontFamilyForText（与播放器其它表面同口径）。
                            TokiText(
                                titleText,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                fontFamily = fontFamilyForText(titleText),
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
                                    fontFamily = fontFamilyForText(titleText),
                                    color = textColor,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip,
                                )
                            }
                        }
                    }
                }
            }
            if (onOpenQueue != null) {
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = null, tint = dimColor,
                    modifier = Modifier.padding(start = 4.dp).size(20.dp),
                )
            }
        }
        // 第六轮第 36 项：歌手行可点进歌手页（多歌手时进第一个）。不传
        // onOpenArtist 时是普通文本。
        val artistModifier = if (onOpenArtist != null && song.artists.isNotEmpty()) {
            Modifier.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                song.artists.firstOrNull()?.let { onOpenArtist(it.id) }
            }
        } else {
            Modifier
        }
        TokiText(
            song.artistText,
            style = MaterialTheme.typography.titleMedium,
            fontFamily = fontFamilyForText(song.artistText),
            color = dimColor,
            maxLines = 1,
            overflow = if (motion.enabled) TextOverflow.Clip else TextOverflow.Ellipsis,
            modifier = if (motion.enabled) {
                Modifier.basicMarquee(iterations = Int.MAX_VALUE, repeatDelayMillis = 3000, initialDelayMillis = 1000, velocity = 30.dp)
                    .then(artistModifier)
            } else {
                artistModifier
            },
        )
    }
}

@Composable
private fun RowScope.TitleActions(
    liked: Boolean, onToggleLike: () -> Unit,
    buttonTint: Color = Color.White, buttonBg: Color = Color.White.copy(alpha = 0.14f),
    onLyrics: (() -> Unit)? = null, lyricsSelected: Boolean = false,
    lyricsTint: Color = buttonTint, lyricsBg: Color = buttonBg,
    onMore: () -> Unit,
) {
    val likeLabel = if (liked) "取消喜欢" else "喜欢"
    TokiLongPressLabel(likeLabel) {
        CircleArtButton(if (liked) Icons.Rounded.Star else Icons.Rounded.StarBorder, buttonTint,
            bgColor = buttonBg, label = likeLabel, onClick = onToggleLike)
    }
    if (onLyrics != null) {
        Spacer(Modifier.width(8.dp))
        val lyricsLabel = if (lyricsSelected) "返回封面" else "歌词"
        TokiLongPressLabel(lyricsLabel) {
            CircleArtButton(
                Icons.Rounded.FormatQuote, if (lyricsSelected) lyricsTint else buttonTint,
                bgColor = if (lyricsSelected) lyricsBg else buttonBg,
                label = lyricsLabel, selection = lyricsSelected, onClick = onLyrics,
            )
        }
    }
    Spacer(Modifier.width(if (onLyrics == null) 12.dp else 8.dp))
    TokiLongPressLabel("更多") {
        CircleArtButton(Icons.Rounded.MoreHoriz, buttonTint, bgColor = buttonBg, label = "更多", onClick = onMore)
    }
}

/** Round translucent button used over the artwork background (Android CircleArtButton). */
@Composable
private fun CircleArtButton(icon: ImageVector, tint: Color, size: Dp = 48.dp, iconSize: Dp = 24.dp, bgColor: Color = Color.White.copy(alpha = 0.14f), label: String? = null, selection: Boolean? = null, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier.size(size)
            .clip(RoundedCornerShape(percent = 50))
            .background(bgColor)
            .then(if (selection == null) Modifier else Modifier.semantics { selected = selection })
            .clickable(interactionSource = interaction, indication = ripple(), role = Role.Button, onClick = onClick)
            // 第六轮第 32 项：按压回弹。
            .pressRebound(interaction),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** Icon-only Android Pad action rail, with desktop hover labels. */
@Composable
private fun WideLyricAction(
    label: String, icon: ImageVector, tint: Color,
    enabled: Boolean = true, selected: Boolean? = null, accent: Color = tint,
    onClick: () -> Unit,
) {
    TokiLongPressLabel(label) {
        if (selected == null) {
            IconButton(
                onClick = onClick, enabled = enabled,
                colors = IconButtonDefaults.iconButtonColors(contentColor = tint, disabledContentColor = tint.copy(alpha = 0.38f)),
            ) { Icon(icon, contentDescription = label) }
        } else {
            IconToggleButton(
                checked = selected && enabled, onCheckedChange = { onClick() }, enabled = enabled,
                colors = IconButtonDefaults.iconToggleButtonColors(
                    contentColor = tint, checkedContentColor = accent, disabledContentColor = tint.copy(alpha = 0.38f),
                ),
            ) { Icon(icon, contentDescription = label) }
        }
    }
}

@Composable
private fun LyricPill(
    label: String,
    icon: ImageVector?,
    active: Boolean,
    theme: com.tokimusic.desktop.ui.theme.DetailCoverTheme,
    onClick: () -> Unit,
) {
    Row(
        Modifier.clip(RoundedCornerShape(percent = 50))
            .background(if (active) theme.accent else theme.containerStrong)
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val content = if (active) theme.accentOn else theme.onContainer
        if (icon != null) {
            Icon(icon, contentDescription = label, tint = content, modifier = Modifier.size(18.dp))
        }
        TokiText(label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = content)
    }
}

@Composable
private fun DesktopCompactTrackText(song: Song, title: Color, artist: Color, modifier: Modifier = Modifier) {
    val animated = LocalDesktopMotion.current.enabled
    val titleMarquee = if (animated) Modifier.basicMarquee(
        iterations = Int.MAX_VALUE, repeatDelayMillis = 1000, initialDelayMillis = 1000, velocity = 60.dp,
    ) else Modifier
    val artistMarquee = if (animated) Modifier.basicMarquee(
        iterations = Int.MAX_VALUE, repeatDelayMillis = 1000, initialDelayMillis = 1000, velocity = 30.dp,
    ) else Modifier
    Column(modifier) {
        TokiText(song.name, titleMarquee, color = title, fontFamily = fontFamilyForText(song.name),
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp, fontWeight = FontWeight.Bold),
            maxLines = 1, overflow = if (animated) TextOverflow.Clip else TextOverflow.Ellipsis)
        TokiText(song.artistText, artistMarquee, color = artist, fontFamily = fontFamilyForText(song.artistText),
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
            maxLines = 1, overflow = if (animated) TextOverflow.Clip else TextOverflow.Ellipsis)
    }
}

@Composable
private fun DesktopQueueArtwork(song: Song, strength: Float, coverTint: Color) {
    val veil = lerp(coverTint, Color.Black, 0.54f)
    AsyncCover(
        song.picUrl,
        Modifier.fillMaxSize()
            .graphicsLayer { alpha = strength * 0.92f; compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithCache {
                val scrim = Brush.verticalGradient(
                    0f to veil.copy(alpha = 0.08f), 0.40f to veil.copy(alpha = 0.43f),
                    0.72f to veil.copy(alpha = 0.78f), 1f to veil,
                )
                val edgeFade = Brush.verticalGradient(
                    0f to Color.White, 0.38f to Color.White.copy(alpha = 0.92f),
                    0.78f to Color.White.copy(alpha = 0.32f), 1f to Color.Transparent,
                )
                val sideScrim = Brush.horizontalGradient(
                    0f to Color.Transparent, 0.30f to Color.Transparent,
                    0.72f to veil.copy(alpha = 0.58f), 1f to veil.copy(alpha = 0.62f),
                )
                onDrawWithContent {
                    drawContent()
                    drawRect(scrim)
                    drawRect(sideScrim)
                    drawRect(edgeFade, blendMode = BlendMode.DstIn)
                }
            },
        contentScale = ContentScale.Crop,
    )
}

/**
 * 队列视图（Android QueueView，0.1.12 播放器升级）：与封面、歌词平级的
 * 全屏视图——顶部三个模式 pill（顺序 / 随机 / 循环，同一时间只能选一个，
 * 点已激活的回顺序播放；0135 第三段 = 单曲循环 RepeatOne）+ “继续播放”
 * + 来源副标题 + 队列列表（上下边缘淡入淡出）；底部仍是共用的控制簇。
 * 点行跳转后留在本视图。
 */
internal fun isWidePlayerLayout(widthDp: Float, heightDp: Float): Boolean =
    widthDp > heightDp && LayoutMath.isPadLayout(widthDp)

internal fun queueGridIndex(row: Int, column: Int, columns: Int): Int = row * columns + column

@Composable
private fun QueueView(
    queue: List<Song>,
    wide: Boolean,
    currentIndex: Int,
    isPlaying: Boolean,
    sourceName: String?,
    playMode: PlayMode,
    onModeTap: (PlayMode) -> Unit,
    coverColors: CoverColors,
    onJump: (Int) -> Unit,
    onLongPressSong: (Song) -> Unit = {},
    modifier: Modifier = Modifier.fillMaxSize(),
    stage: PlayerQueueStage = PlayerQueueStage.Closed,
    onStageChange: (PlayerQueueStage) -> Unit = {},
) {
    // 批次 B 第 5 项：队列视图同走封面主题色板（模式分系）。
    val queueTheme = com.tokimusic.desktop.ui.theme.detailCoverThemeFor(
        coverColors, lightMode = !LocalDarkTheme.current,
    )
    val onCover = queueTheme.title
    val onCoverDim = queueTheme.titleDim
    val columns = if (wide) 2 else 1
    val threshold = with(LocalDensity.current) { 32.dp.toPx() }
    val currentStageChange by rememberUpdatedState(onStageChange)
    val listConnection = remember(wide, stage, threshold) {
        object : NestedScrollConnection {
            private var distance = 0f
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!wide || stage != PlayerQueueStage.Reveal || source != NestedScrollSource.UserInput) return Offset.Zero
                if (available.y >= 0f) {
                    distance = 0f
                    return Offset.Zero
                }
                distance += available.y
                val next = PadPlayerLayout.queueStageAfterDrag(stage, distance, threshold)
                if (next != stage) currentStageChange(next)
                return Offset(0f, available.y)
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (!wide || stage != PlayerQueueStage.Full || source != NestedScrollSource.UserInput) return Offset.Zero
                if (available.y <= 0f || consumed.y != 0f) {
                    distance = 0f
                    return Offset.Zero
                }
                distance += available.y
                val next = PadPlayerLayout.queueStageAfterDrag(stage, distance, threshold)
                if (next == stage) return Offset.Zero
                currentStageChange(next)
                return Offset(0f, available.y)
            }
        }
    }
    Column(modifier.padding(horizontal = PadPlayerLayout.QUEUE_INSET_DP.dp).clipToBounds()) {
        if (wide) {
            val expanded = stage == PlayerQueueStage.Full
            val label = if (expanded) "收起播放列表" else "展开播放列表"
            Box(
                Modifier.fillMaxWidth().height(24.dp)
                    .then(if (stage.isOpen) Modifier.clickable(role = Role.Button, onClickLabel = label) {
                        onStageChange(if (expanded) stage.collapse() else PlayerQueueStage.Full)
                    }.semantics { contentDescription = label }.pointerInput(stage, threshold) {
                        var drag = 0f
                        detectVerticalDragGestures(
                            onDragStart = { drag = 0f },
                            onVerticalDrag = { _, amount -> drag += amount },
                            onDragEnd = {
                                val next = PadPlayerLayout.queueStageAfterDrag(stage, drag, threshold)
                                if (next != stage) currentStageChange(next)
                            },
                        )
                    } else Modifier),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(30.dp, 4.dp).background(onCoverDim.copy(alpha = 0.55f), RoundedCornerShape(50)))
            }
        }
        // 0124 第 5 项：顶部模式改分段单选控件——一个胶囊容器里三段
        // （顺序 / 随机 / 循环）；未选中段透明底 + onCover 图标，选中段
        // 实底 onCover + 深色图标。点按语义走 nextModeAfterTap。
        if (!wide) {
            val segment = queueModeSegment(playMode)
            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp).height(56.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .background(queueTheme.containerStrong.copy(alpha = 0.45f))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                QueueModeSegment(0, segment, Icons.Rounded.FormatListNumbered, "顺序播放", queueTheme.onContainer, queueTheme.accentOn, queueTheme.accent) { onModeTap(PlayMode.Sequential) }
                QueueModeSegment(1, segment, Icons.Rounded.Shuffle, "随机播放", queueTheme.onContainer, queueTheme.accentOn, queueTheme.accent) { onModeTap(PlayMode.Shuffle) }
                QueueModeSegment(2, segment, Icons.Rounded.RepeatOne, "循环", queueTheme.onContainer, queueTheme.accentOn, queueTheme.accent) { onModeTap(PlayMode.RepeatOne) }
            }
            Spacer(Modifier.height(16.dp))
        }
        TokiText("继续播放",
            style = if (wide) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold, color = onCover)
        if (!sourceName.isNullOrBlank()) {
            TokiText(
                "来自 $sourceName",
                modifier = if (wide) Modifier.fillMaxWidth().padding(start = 12.dp, bottom = 3.dp) else Modifier,
                style = if (wide) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                color = onCoverDim,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!wide) Spacer(Modifier.height(12.dp))
        // 0.1.13 第 17 项：队列列表上下边缘淡入淡出。0.1.18 第 11 项：
        // 顶部淡出只在列表已滚动时才生效；底部淡出保持原样。
        val queueListState = rememberLazyListState(
            initialFirstVisibleItemIndex = if (wide) currentIndex.coerceIn(0, queue.lastIndex.coerceAtLeast(0)) / columns else 0,
        )
        val queueScrolled = queueListState.firstVisibleItemIndex > 0 || queueListState.firstVisibleItemScrollOffset > 0
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().then(if (wide) Modifier.nestedScroll(listConnection) else Modifier)
                .fadingEdges(vertical = true, edge = if (wide) 16.dp else 32.dp, top = queueScrolled),
            state = queueListState,
            userScrollEnabled = !wide || stage.isOpen,
        ) {
            items(count = (queue.size + columns - 1) / columns) { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(PadPlayerLayout.QUEUE_GUTTER_DP.dp)) {
                    repeat(columns) { column ->
                        val i = queueGridIndex(row, column, columns)
                        Box(Modifier.weight(1f)) {
                            val song = queue.getOrNull(i)
                            if (song != null) {
                                QueueListRow(
                                    song = song,
                                    rowState = queueRowState(currentIndex, i, reverse = playMode == PlayMode.Reverse),
                                    isPlaying = isPlaying,
                                    onCover = onCover,
                                    onCoverDim = onCoverDim,
                                    highlightBg = if (wide) onCover.copy(alpha = 0.10f) else queueTheme.containerStrong.copy(alpha = 0.55f),
                                    tabletStyle = wide,
                                    onClick = { onJump(i) },
                                    onLongPress = { onLongPressSong(song) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 队列顶部分段单选的一段（Android QueueModeSegment，0124 第 5 项）：选中 = 实底 onCover + 深色图标；未选中透明底 + onCover 图标。 */
@Composable
private fun RowScope.QueueModeSegment(
    index: Int,
    selectedIndex: Int,
    icon: ImageVector,
    label: String,
    onCover: Color,
    activeIconColor: Color,
    activeBg: Color = onCover,
    onClick: () -> Unit,
) {
    val active = index == selectedIndex
    val interaction = remember { MutableInteractionSource() }
    // 0128 第 16 条（根因）：weight 必须挂在 Row 的直接子 Box（普通布局
    // 节点）上，TooltipBox（桌面 TooltipArea）只包段内容本身——挂在标签
    // 组件上会被吞，第一段吃满整行。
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
 * 队列列表行（Android QueueListRow，0.1.12）：56dp 封面 + 歌名粗体 +
 * 歌手名（不显示序号与时长）；正在播的行封面上有均衡器动画 + 圆角
 * 高亮，已播放的行变暗（queueRowState 语义）。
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
    tabletStyle: Boolean = false,
) {
    val isCurrent = rowState == QueueRowState.Current
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(if (tabletStyle) 14.dp else 28.dp))
            .background(if (isCurrent) highlightBg else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongPress)
            .alpha(if (rowState == QueueRowState.Played) 0.45f else 1f)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(if (tabletStyle) 46.dp else 56.dp).clip(RoundedCornerShape(if (tabletStyle) 12.dp else 14.dp))) {
            AsyncCover(song.picUrl, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            if (isCurrent) {
                Box(
                    Modifier.matchParentSize().background(Color.Black.copy(alpha = 0.35f)),
                    contentAlignment = Alignment.Center,
                ) { SongRowEqualizerBars(active = isPlaying) }
            }
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            TokiText(song.name, fontFamily = fontFamilyForText(song.name), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = onCover, maxLines = 1, overflow = TextOverflow.Ellipsis)
            TokiText(song.artistText, fontFamily = fontFamilyForText(song.artistText), style = MaterialTheme.typography.bodySmall, color = onCoverDim, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (tabletStyle) {
            IconButton(onClick = onLongPress) {
                Icon(Icons.Rounded.MoreHoriz, contentDescription = "更多", tint = onCoverDim)
            }
        }
    }
}

fun formatClock(ms: Long): String {
    val s = ms / 1000
    return "%02d:%02d".format(java.util.Locale.US, s / 60, s % 60)
}
