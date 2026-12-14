package com.tokimusic.desktop.ui.components
import com.tokimusic.desktop.ui.theme.LocalDesktopMotion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import com.tokimusic.shared.player.PadPlayerLayout
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tokimusic.desktop.data.lyric.LyricLine
import com.tokimusic.desktop.data.lyric.YrcParser
import com.tokimusic.desktop.ui.theme.CoverColors
import com.tokimusic.desktop.ui.theme.InterFamily
import com.tokimusic.desktop.ui.theme.LocalDarkTheme
import com.tokimusic.desktop.ui.theme.detailCoverThemeFor
import com.tokimusic.desktop.ui.theme.fontFamilyForText
import com.tokimusic.desktop.ui.theme.withInterRuns
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Immersive lyrics, ported from Android ui/player/LyricsScreen.kt (0141
 * player batch) — LEFT-ALIGNED on purpose (TokiMusic spec). Drawn over the
 * player's cover-color gradient: the active line sits anchored about 20%
 * down the viewport (with a 92dp floor), lines further away fade and blur
 * by distance. Word-by-word: sung characters are solid, unsung dimmed;
 * without YRC the whole line highlights at once. Active line 28sp Bold,
 * translation 16sp (bodyLarge) below it, romaji in between.
 *
 * Desktop adaptations (0141 NOTES platform differences):
 * - The two Haze glass fade bands (Android tokiGlassFade over the list's
 *   top/bottom) are omitted — CMP has no backdrop sampling; the colour
 *   gradient fade bands above them are ported unchanged.
 * - Android's MD3E motionScheme specs become the equivalent spring/tween:
 *   spatial = spring(dampingRatio 0.75, stiffness 400) (the values Android's
 *   own comments record for its spec), effects = tween(200). Animation
 *   specs are not layout values.
 * - The settings-backed parameters keep Android's surface; callers pass
 *   the Android store defaults until the settings batch lands.
 */
@Composable
fun LyricsView(
    lines: List<LyricLine>,
    positionProvider: () -> Long,
    modifier: Modifier = Modifier,
    showTranslation: Boolean = true,
    // 第五轮第 26 项：罗马音显示（默认关；有 romalrc 的行才显示）。
    showRomaji: Boolean = false,
    // 0124 第 17 项：歌词距离模糊开关。关时只关模糊，alpha 淡化/逐字
    // 扫光/平滑滚动不受影响（0128 第 7 条：关 = 歌词区无任何模糊）。
    distanceBlurEnabled: Boolean = true,
    coverColors: CoverColors? = null,
    // 第 14 项：歌词面板底色按深浅分系后浅色系需深字，调用方传
    // override；null = 主题色板 title（批次 B 第 5 项）。
    textColorOverride: Color? = null,
    dimColorOverride: Color? = null,
    // 第三轮第 8 项：切页时首屏行 stagger 入场（只触发一次）。
    animateEntrance: Boolean = false,
    // 第三轮第 16 项：歌词字体预设（默认 InterFamily，与主题一致）。
    fontFamily: FontFamily = InterFamily,
    /**
     * 底部淡出层的不透明端色。默认取 coverColors.bottom；调用方应传入
     * 歌词区底部位置的真实背景色（coverColors.colorAt(f)），否则淡出端
     * 比身后背景深，会露出一道黑条（0.1.7 真机反馈）。
     */
    bottomFadeColor: Color? = null,
    // 第五轮第 6 项：点歌词行跳到该行开头（行级跳转）。
    onSeek: (Long) -> Unit = {},
    // 第五轮第 17 项：沉浸式——“回到当前行”按钮弹到最底（16dp）。
    immersive: Boolean = false,
    // 0132 第 5 条：按钮底边距覆盖。Pad 播放器传 24dp——按钮右距 = 歌词
    // 区横向边距 24dp + end 0dp，底距同为 24dp，两距相等（用户口径）。
    focusButtonBottom: Dp? = null,
    // 0.1.13 第 3 项（发热）：暂停时逐字轮询降频用。
    isPlaying: Boolean = true,
    tabletStyle: Boolean = false,
    actions: (@Composable (canLocate: Boolean, follow: () -> Unit) -> Unit)? = null,
) {
    val motion = LocalDesktopMotion.current
    // 批次 B 第 5 项：歌词文字走封面主题色板 title（带色相），
    // 明度档按应用模式分系，不再按封面亮度二值黑/白。
    val lyricTheme = coverColors?.let { detailCoverThemeFor(it, lightMode = !LocalDarkTheme.current) }
    val textColor = textColorOverride ?: lyricTheme?.title ?: Color.White
    val dimColor = dimColorOverride ?: lyricTheme?.titleDim ?: Color.White.copy(alpha = 0.7f)
    if (lines.isEmpty()) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            TokiText("暂无歌词", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, fontFamily = fontFamily, color = dimColor)
            if (actions != null) Box(Modifier.align(Alignment.TopEnd)) { actions(false) {} }
        }
        return
    }
    // 逐字动画用 50ms 轮询；只有当前行读取位置状态，其他行不重组。
    // 0.1.13 第 3 项（发热）：暂停时降到 1000ms。
    val posState = remember { mutableLongStateOf(positionProvider()) }
    LaunchedEffect(isPlaying) {
        while (true) {
            posState.longValue = positionProvider()
            delay(if (isPlaying) 200 else 1000)
        }
    }
    // 第三轮第 8 项：切页入场窗口只在切入后约 700ms 内打开。
    var entranceWindow by remember { mutableStateOf(false) }
    LaunchedEffect(animateEntrance, motion) {
        if (!animateEntrance || !motion.enabled) {
            entranceWindow = false
            return@LaunchedEffect
        }
        entranceWindow = true
        delay(700)
        entranceWindow = false
    }
    // 整句定位（大改版第 5/8 项）：只判定当前行，不做逐字扫过。
    val active by remember(lines) { derivedStateOf { YrcParser.activeLineIndex(lines, posState.longValue) } }
    val listState = rememberLazyListState()
    var viewportH by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    // 第六轮第 16 项：歌词锚点 20%；0128 第 7 条：锚点加下限（64dp 淡化
    // 带 + 半行高 28dp = 92dp），短视口里当前行不落进顶部淡化带。
    val anchorMinPx = with(density) { (if (tabletStyle) 64.dp else 92.dp).toPx() }.toInt()
    val anchorPx = lyricAnchorPx(viewportH, anchorMinPx)
    val fadeEdge = if (tabletStyle && viewportH > 0) {
        minOf(36.dp, with(density) { (viewportH * 0.09f).toDp() })
    } else if (tabletStyle) 36.dp else 72.dp
    // 第六轮第 16 项：首行弹簧入场——首次播放 / 切歌时，首行从锚点下约
    // 32dp、透明起步，弹簧落到锚点；弹簧期间行进度保持 0、自动跟随暂停。
    val springOffsetY = remember { Animatable(0f) }
    val springAlpha = remember { Animatable(1f) }
    var springRunning by remember { mutableStateOf(false) }
    LaunchedEffect(lines, motion) {
        if (!motion.enabled) {
            springOffsetY.snapTo(0f)
            springAlpha.snapTo(1f)
            springRunning = false
            return@LaunchedEffect
        }
        springRunning = true
        springOffsetY.snapTo(with(density) { 32.dp.toPx() })
        springAlpha.snapTo(0f)
        launch { springOffsetY.animateTo(0f, motion.spring(dampingRatio = 0.75f, stiffness = 400f, visibilityThreshold = 0.5f)) }
        springAlpha.animateTo(1f, motion.tween(200))
        springRunning = false
    }
    // 第六轮第 26 项：按屏上位置淡化——上下渐隐带内的行模糊/变淡。
    // 顶带 64dp；0.1.15 第 1 项：下带加宽到 96dp（与上半段同观感强度）。
    val fadeBandPx = with(density) { 64.dp.toPx() }
    val bottomFadeBandPx = with(density) { 96.dp.toPx() }
    val rowFade by remember {
        derivedStateOf {
            val vh = viewportH
            if (vh <= 0) return@derivedStateOf emptyMap<Int, Pair<Float, Float>>()
            val map = mutableMapOf<Int, Pair<Float, Float>>()
            for (item in listState.layoutInfo.visibleItemsInfo) {
                val center = (item.offset + item.size / 2).toFloat()
                val topF = ((fadeBandPx - center) / fadeBandPx).coerceIn(0f, 1f)
                val bottomF = ((center - (vh - bottomFadeBandPx)) / bottomFadeBandPx).coerceIn(0f, 1f)
                val f = maxOf(topF, bottomF)
                val blur = ((f * 8f).roundToInt().coerceIn(0, 8) / 2 * 2).toFloat()
                val alpha = ((1f - f * 0.82f) * 10).roundToInt() / 10f
                map[item.index] = blur to alpha.coerceIn(0.18f, 1f)
            }
            map
        }
    }
    // 第五轮第 7 项（A）：用户手动拖动后暂停自动跟随，直到点“回到当前行”。
    var userBrowsing by remember { mutableStateOf(false) }
    val isDragged by listState.interactionSource.collectIsDraggedAsState()
    LaunchedEffect(isDragged) { if (isDragged) userBrowsing = true }
    val desktopBrowsing = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y != 0f) userBrowsing = true
                return Offset.Zero
            }
        }
    }
    var locateRequest by remember { mutableStateOf(0) }
    LaunchedEffect(active, viewportH, userBrowsing, springRunning, motion, locateRequest) {
        if (active >= 0 && viewportH > 0 && !userBrowsing && !springRunning) {
            // 0.1.21 第 6 项：跟随滚动改平滑——当前行已在视口内时用
            // animateScrollBy 按像素差走 260ms 缓动；不在视口内（切歌/
            // 大幅跳行）仍走 animateScrollToItem 直接定位。目标位置与
            // 原规则一致（当前行顶端落在锚点）。
            if (!motion.enabled) {
                listState.scrollToItem(active, scrollOffset = -anchorPx)
                return@LaunchedEffect
            }
            val visible = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == active }
            if (visible != null) {
                val target = if (tabletStyle) anchorPx + listState.layoutInfo.viewportStartOffset else anchorPx
                val delta = (visible.offset - target).toFloat()
                if (delta != 0f) {
                    listState.animateScrollBy(delta, motion.tween(260, easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)))
                }
            } else {
                listState.animateScrollToItem(active, scrollOffset = -anchorPx)
            }
        }
    }
    Box(modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize()
                .padding(end = if (actions != null) (PadPlayerLayout.LYRICS_ACTIONS_WIDTH_DP + 8).dp else 0.dp)
                .then(if (tabletStyle) Modifier.nestedScroll(desktopBrowsing) else Modifier)
                .onSizeChanged { viewportH = it.height }
                .fadingEdges(vertical = true, edge = fadeEdge),
            contentPadding = PaddingValues(
                top = if (viewportH > 0) with(density) { anchorPx.toDp() } else 120.dp,
                bottom = if (viewportH > 0) with(density) { (viewportH * 0.6f).toInt().toDp() } else 240.dp,
            ),
        ) {
            itemsIndexed(lines) { i, line ->
                val isActive = i == active
                // 距离以焦点行为准（active<0 时焦点是第 0 行，见
                // lyricFocusIndex），首行不再被算成距离 1 糊掉。
                val distance = lyricLineDistance(i, active, lines.size)
                val rawFade = if (tabletStyle) 0f to 1f else rowFade[i] ?: (0f to 1f)
                LyricLineRow(
                    line, isActive, distance, posState, showTranslation, showRomaji, textColor, dimColor,
                    // 0.1.21：原词行逐行按语言选字体。
                    fontFamily = fontFamilyForText(line.text, fontFamily) ?: fontFamily,
                    // 0.1.15 第 1 项：已播放过的行透明度 75%，未播放 0.85，当前行 1.0。
                    isPlayed = active >= 0 && i < active,
                    entranceWindow = entranceWindow,
                    // 以当前行为中心向外辐射，每行间隔 40ms（最多 6 行）。
                    entranceDelayMs = minOf(distance, 6) * 40L,
                    // 位置淡化；滚动中模糊分量归 0；0128 第 7 条：歌词
                    // 模糊关时位置淡化的模糊分量也归 0（alpha 保留）。
                    fade = if (listState.isScrollInProgress || !distanceBlurEnabled) 0f to rawFade.second else rawFade,
                    // 手动翻看期间距离模糊整体关；歌词模糊开关关时同样关。
                    suppressDistanceBlur = userBrowsing || !distanceBlurEnabled,
                    // 第六轮第 16 项：弹簧期间当前行进度保持 0。
                    freezeProgress = springRunning,
                    // 首行才接弹簧入场（其余行只走 stagger 入场）。
                    springOffset = if (i == 0) springOffsetY else null,
                    springAlpha = if (i == 0) springAlpha else null,
                    onSeek = onSeek,
                    tabletStyle = tabletStyle,
                )
            }
        }
        // 第五轮第 7 项：手动翻看后暂停跟随，右下角出“回到当前行”按钮。
        // 第六轮第 17 项：48dp 圆形图标钮——当前行在可视区上方用上箭头、
        // 下方用下箭头；长按（桌面悬停）提示“回到当前行”。
        // 0.1.18 第 4 项：按钮 end = 0dp——歌词区容器本身已有 horizontal
        // 24dp 边距，按钮右边缘贴歌词区右边缘，与标题行更多钮同竖线。
        // 0.1.15 第 9 项：align + padding 放在作为歌词区直接子元素的普通
        // Box 上（Android 的 TooltipBox 会吞 BoxScope.align；桌面
        // TokiLongPressLabel 同理只包按钮本身）。
        if (actions != null) {
            Box(Modifier.align(Alignment.TopEnd)) {
                actions(active >= 0 && (!tabletStyle || userBrowsing)) { userBrowsing = false; locateRequest++ }
            }
        } else if (userBrowsing && active >= 0) {
            val backToCurrentBottom by animateDpAsState(
                targetValue = focusButtonBottom ?: if (immersive) 16.dp else 4.dp,
                animationSpec = motion.spring(dampingRatio = 0.75f, stiffness = 400f),
                label = "backToCurrentBottom",
            )
            val arrowUp by remember {
                derivedStateOf {
                    val vh = viewportH
                    val info = listState.layoutInfo.visibleItemsInfo
                    val item = info.firstOrNull { it.index == active }
                    if (item != null) {
                        (item.offset + item.size / 2) < vh / 2
                    } else if (info.isNotEmpty()) {
                        active < info.first().index
                    } else {
                        true
                    }
                }
            }
            Box(
                Modifier.align(Alignment.BottomEnd).padding(end = 0.dp, bottom = backToCurrentBottom),
            ) {
                TokiLongPressLabel("回到当前行") {
                    Box(
                        Modifier.size(48.dp)
                            .clip(RoundedCornerShape(percent = 50))
                            .background(textColor.copy(alpha = 0.14f))
                            .clickable { userBrowsing = false },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            if (arrowUp) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "回到当前行",
                            tint = textColor,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }
}

/** 点歌词跳转的目标时间：行首（行级跳转，第五轮第 6 项）。纯函数。 */
fun lyricSeekTargetMs(line: LyricLine): Long = line.startMs

/** 一行歌词里的一个视觉行（折行后的每一段），字符偏移按原行文本计。 */
data class VisualLineSegment(val startChar: Int, val endChar: Int)

/**
 * 歌词距离模糊（0.1.21，纯函数）：以当前行为焦点，非当前行按行距分级
 * 模糊——每远一行 +3.5px、封顶 14px；当前行恒 0。
 */
internal fun lyricDistanceBlurPx(distance: Int): Float =
    if (distance <= 0) 0f else minOf(distance * 3.5f, 14f)

/**
 * 歌词焦点行（纯函数）：active 是 YrcParser.activeLineIndex 的结果，-1
 * 表示还没唱到第一行。焦点在 active<0 时落到第 0 行：首行距离 0、恒清晰。
 */
internal fun lyricFocusIndex(activeIndex: Int, lineCount: Int): Int =
    if (lineCount <= 0) 0 else activeIndex.coerceIn(0, lineCount - 1)

/** 第 [index] 行与焦点行的距离（纯函数）。 */
internal fun lyricLineDistance(index: Int, activeIndex: Int, lineCount: Int): Int =
    abs(index - lyricFocusIndex(activeIndex, lineCount))

/**
 * 歌词锚点（0128 第 7 条，纯函数）：常规取视口高的 20%，但不得低于
 * [minAnchorPx]（调用方按「带宽 64dp + 半行高约 28dp」给 92dp 的像素值）。
 */
internal fun lyricAnchorPx(viewportHeightPx: Int, minAnchorPx: Int): Int =
    maxOf((viewportHeightPx * 0.20f).toInt(), minAnchorPx)

/**
 * 折行歌词按视觉行分段扫过（第六轮第 31 项，纯函数）：每段的进度只看
 * 该段已唱字符数占段长的比例；不折行时只有一段，与整行扫过一致。
 */
fun visualLineProgresses(sungChars: Float, segments: List<VisualLineSegment>): List<Float> =
    segments.map { seg ->
        val len = (seg.endChar - seg.startChar).coerceAtLeast(1)
        ((sungChars - seg.startChar) / len).coerceIn(0f, 1f)
    }

/** Single lyric row, with stable line metrics on wide windows. */
@Composable
private fun LyricLineRow(
    line: LyricLine,
    isActive: Boolean,
    distance: Int,
    posState: State<Long>,
    showTranslation: Boolean,
    showRomaji: Boolean,
    textColor: Color,
    dimColor: Color,
    fontFamily: FontFamily = InterFamily,
    // 0.1.15 第 1 项：是否已播放过的行——非当前行时透明度 0.75（未播放 0.85）。
    isPlayed: Boolean = false,
    entranceWindow: Boolean = false,
    entranceDelayMs: Long = 0L,
    // 第六轮第 26 项：按屏上位置的（模糊 px，alpha），中间净区 (0f, 1f)。
    fade: Pair<Float, Float> = 0f to 1f,
    // 第六轮第 16 项：弹簧入场期间，当前行进度保持 0。
    freezeProgress: Boolean = false,
    // 用户手动翻看歌词时为 true——距离模糊目标恒 0。
    suppressDistanceBlur: Boolean = false,
    // 第六轮第 16 项：首行弹簧入场的位移 / 透明度（只传首行）。
    springOffset: Animatable<Float, AnimationVector1D>? = null,
    springAlpha: Animatable<Float, AnimationVector1D>? = null,
    onSeek: (Long) -> Unit = {},
    tabletStyle: Boolean = false,
) {
    val motion = LocalDesktopMotion.current
    val pos = if (isActive) posState.value else 0L
    val density = LocalDensity.current
    // 第六轮第 27 项：文本实宽（onTextLayout 量），可点区 = 实宽 + 8dp、
    // 贴向文本一侧；右侧空白不接点击，透传给父级手势。
    var textWidthPx by remember { mutableIntStateOf(0) }
    // 第六轮第 26 项：位置淡化（fade）；0.1.21 起再叠加距离模糊——两者
    // 取大。距离模糊随焦点移动用 300ms tween 平滑过渡；施加时用
    // TileMode.Clamp 避免 Decal 在行边缘切字。
    val distanceBlur by animateFloatAsState(
        targetValue = if (suppressDistanceBlur) 0f else lyricDistanceBlurPx(distance),
        animationSpec = motion.tween(300),
        label = "lyricDistanceBlur",
    )
    val blurPx = maxOf(fade.first, distanceBlur)
    val focusAlpha by animateFloatAsState(
        targetValue = if (!tabletStyle || isActive) 1f else 0.85f,
        animationSpec = motion.tween(if (isActive) 180 else 260),
        label = "lyricFocusAlpha",
    )
    val rowAlpha = fade.second * focusAlpha
    // 0.1.13 第 6 项：当前行进出时的缩放过渡——当前行 1f、非当前行约
    // 0.8f，锚点左中。0.1.14 第 11 条：缩放只做视觉，行高（排版）两态
    // 一致（两态都按 28sp 排版），行距不再变。
    val rowScale by animateFloatAsState(
        targetValue = if (tabletStyle || isActive) 1f else 0.8f,
        animationSpec = motion.spring(dampingRatio = 0.75f, stiffness = 400f),
        label = "lyricRowScale",
    )
    // 第三轮第 8 项：切页入场——窗口期内组成的行从透明 + 24px 下移逐行淡入。
    val enterAlpha = remember { Animatable(if (entranceWindow) 0f else 1f) }
    val enterOffsetY = remember { Animatable(if (entranceWindow) 24f else 0f) }
    LaunchedEffect(motion) {
        if (!motion.enabled) {
            enterAlpha.snapTo(1f)
            enterOffsetY.snapTo(0f)
            return@LaunchedEffect
        }
        if (!entranceWindow) return@LaunchedEffect
        delay(entranceDelayMs.coerceAtMost(90L))
        launch { enterAlpha.animateTo(1f, motion.tween(200)) }
        launch { enterOffsetY.animateTo(0f, motion.spring(dampingRatio = 0.75f, stiffness = 400f)) }
    }
    Box(
        Modifier.fillMaxWidth()
            .graphicsLayer {
                alpha = enterAlpha.value * (springAlpha?.value ?: 1f) * rowAlpha
                translationY = enterOffsetY.value + (springOffset?.value ?: 0f)
                scaleX = rowScale
                scaleY = rowScale
                transformOrigin = TransformOrigin(0f, 0.5f)
                renderEffect = if (blurPx > 0f) BlurEffect(blurPx, blurPx, if (distanceBlur > 0f) TileMode.Clamp else TileMode.Decal) else null
            },
    ) {
        // 第 14 项歌词三行式（图一）：有罗马音且开启时原文小字在上
        // （17sp）、罗马音大粗体居中（28sp 主行）、译文小字在下
        // （17sp）；无罗马音原文升为主行、译文小字在下，缺失行不
        // 占位。当前句三行全亮、其余弱化（主行 0.85/已播 0.75，
        // 小行 0.4/0.3）；主行恒 28sp + 外层 0.8 缩放，非当前行
        // 不折行，当前行可折行。
        val romajiShown = showRomaji && !line.romaji.isNullOrBlank()
        val translationShown = showTranslation && !line.translation.isNullOrBlank()
        val mainColor = if (isActive) textColor
            else textColor.copy(alpha = if (isPlayed) 0.75f else 0.85f)
        val smallColor = if (isActive) dimColor
            else textColor.copy(alpha = if (isPlayed) 0.3f else 0.4f)
        val alignStyle = if (tabletStyle) Modifier.padding(vertical = 10.dp) else Modifier
        val rowMaxLines = if (tabletStyle || isActive) Int.MAX_VALUE else 1
        val rowOverflow = if (tabletStyle) TextOverflow.Clip else TextOverflow.Ellipsis
        Column(
            Modifier.fillMaxWidth().then(alignStyle),
            verticalArrangement = Arrangement.spacedBy(if (tabletStyle) 2.dp else 0.dp),
        ) {
            if (romajiShown) {
                TokiText(
                    line.text,
                    textAlign = TextAlign.Start,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                    color = if (isActive) textColor else smallColor,
                    maxLines = rowMaxLines,
                    overflow = rowOverflow,
                    modifier = Modifier.fillMaxWidth().padding(top = if (tabletStyle) 0.dp else 10.dp),
                )
                TokiText(
                    line.romaji!!,
                    textAlign = TextAlign.Start,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 28.sp),
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamilyForText(line.romaji!!, InterFamily),
                    color = mainColor,
                    maxLines = rowMaxLines,
                    overflow = rowOverflow,
                    modifier = Modifier.fillMaxWidth().padding(vertical = if (tabletStyle) 0.dp else 2.dp),
                    onTextLayout = { result ->
                        textWidthPx = (0 until result.lineCount).maxOfOrNull { result.getLineRight(it) }?.toInt() ?: 0
                    },
                )
            } else {
                TokiText(
                    line.text,
                    textAlign = TextAlign.Start,
                    style = MaterialTheme.typography.headlineSmall.copy(fontSize = 28.sp),
                    fontWeight = FontWeight.Bold,
                    fontFamily = fontFamily,
                    color = mainColor,
                    maxLines = rowMaxLines,
                    overflow = rowOverflow,
                    modifier = Modifier.fillMaxWidth()
                        .padding(top = if (tabletStyle) 0.dp else 10.dp,
                            bottom = if (tabletStyle) 0.dp else if (translationShown) 2.dp else 10.dp),
                    onTextLayout = { result ->
                        textWidthPx = (0 until result.lineCount).maxOfOrNull { result.getLineRight(it) }?.toInt() ?: 0
                    },
                )
            }
            if (translationShown) TokiText(
                line.translation!!,
                textAlign = TextAlign.Start,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                fontWeight = FontWeight.Bold,
                fontFamily = fontFamilyForText(line.translation!!, InterFamily),
                color = smallColor,
                maxLines = rowMaxLines,
                overflow = rowOverflow,
                modifier = Modifier.fillMaxWidth().padding(bottom = if (tabletStyle) 0.dp else 10.dp),
            )
        }
        // 第六轮第 27 项：点歌词行跳到行首——只有文本区可点（实宽 + 8dp
        // 容差）；右侧空白留给父级手势。无水波纹。
        if (textWidthPx > 0) {
            Box(
                Modifier.matchParentSize().layout { measurable, constraints ->
                    val hitWidth = (textWidthPx + 8.dp.roundToPx()).coerceIn(0, constraints.maxWidth)
                    val placeable = measurable.measure(Constraints.fixed(hitWidth, constraints.maxHeight))
                    layout(constraints.maxWidth, constraints.maxHeight) { placeable.placeRelative(0, 0) }
                }.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                    onSeek(lyricSeekTargetMs(line))
                },
            )
        }
    }
}
