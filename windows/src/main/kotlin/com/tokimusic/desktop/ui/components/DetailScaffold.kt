package com.tokimusic.desktop.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tokimusic.desktop.data.Song
import com.tokimusic.desktop.player.DetailPlayButtonState
import com.tokimusic.desktop.player.PlayMode
import com.tokimusic.desktop.ui.layout.LayoutMath
import com.tokimusic.desktop.ui.theme.CoverColors
import com.tokimusic.desktop.ui.theme.DetailCoverTheme
import com.tokimusic.desktop.ui.theme.TokiGlassBackdrop
import com.tokimusic.desktop.ui.theme.TokiGlassParams
import com.tokimusic.desktop.ui.theme.detailGradientColorAt
import com.tokimusic.desktop.ui.theme.LocalDarkTheme
import com.tokimusic.desktop.ui.theme.padDetailPalette
import com.tokimusic.desktop.ui.theme.fontFamilyForText
import com.tokimusic.desktop.ui.theme.glassVeilColor
import com.tokimusic.desktop.ui.theme.tokiFaintShadowModifier

/**
 * Detail-page scaffold, ported from Android ui/components/DetailScaffold.kt
 * + ui/components/HeaderScroll.kt (0141 detail batch). One scaffold shared
 * by the playlist detail and (later) the artist page: cover-gradient page
 * background, collapsing cover (phone) or fixed cover column (Pad), title
 * block, bottom fade, and the floating-title / floating-header linkages.
 * Values are Android's; the per-page differences stay parameters.
 */

/** 折叠封面占视口的比例（Android 第五轮第 9 项：1/3）。 */
const val COLLAPSING_COVER_FRACTION = 1f / 3f

/**
 * 折叠封面本体（Android CollapsingCover）：满宽、固定高度、图片裁剪铺满；
 * 下缘向页面背景渐隐融合——淡出集中在封面下部约 45%（上部保持原样），
 * 终点色 [fadeTo] 是整页渐变在封面底边高度处的真实颜色，不留硬分割线。
 */
@Composable
fun CollapsingCover(
    coverUrl: String,
    name: String,
    height: Dp,
    fadeTo: Color,
    landscape: Boolean = false,
    coverArtwork: (@Composable () -> Unit)? = null,
) {
    Box(Modifier.fillMaxWidth().height(height).clip(androidx.compose.ui.graphics.RectangleShape).background(fadeTo)) {
        if (coverArtwork != null) coverArtwork() else AsyncCover(coverUrl, Modifier.matchParentSize(), contentScale = ContentScale.Crop,
            alignment = if (landscape) Alignment.TopCenter else Alignment.Center)
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    colorStops = if (landscape) arrayOf(
                        0f to fadeTo.copy(alpha = 0f),
                        0.48f to fadeTo.copy(alpha = 0f),
                        0.57f to fadeTo.copy(alpha = 0.10f),
                        0.66f to fadeTo.copy(alpha = 0.35f),
                        0.75f to fadeTo.copy(alpha = 0.65f),
                        0.84f to fadeTo.copy(alpha = 0.90f),
                        0.93f to fadeTo,
                        1f to fadeTo,
                    ) else arrayOf(0f to Color.Transparent, 0.55f to Color.Transparent, 1f to fadeTo),
                ),
            ),
        )
    }
}

/** 封面作为 LazyColumn 第 0 项（Android collapsingCoverItem）。 */
fun LazyListScope.collapsingCoverItem(coverUrl: String, name: String, height: Dp, fadeTo: Color) {
    item {
        CollapsingCover(coverUrl, name, height, fadeTo)
    }
}

/**
 * 折叠封面页的悬浮标题触发条件（Android isTitleScrolledOut）：标题行
 * （第 1 项，封面之后）完全滑出可视区后。
 */
fun LazyListState.isTitleScrolledOut(): Boolean = firstVisibleItemIndex > 1

@Composable
fun DetailScaffold(
    coverUrl: String,
    coverName: String,
    coverColors: CoverColors,
    gradientBottom: Color,
    bottomFadeTo: Color,
    bottomFadeHeight: Dp,
    bottomPadding: Dp,
    onHeaderVisible: (Boolean) -> Unit,
    loadError: Boolean,
    errorContent: @Composable () -> Unit,
    titleBlock: @Composable ColumnScope.(titleFraction: Float) -> Unit,
    listContent: LazyListScope.() -> Unit,
    // Android 0130 第 3 条：Pad 布局——左列固定放封面 + 标题块，右列放
    // 歌曲列表独立滚动；手机（false）走单列折叠封面。
    // 批次 D Pad 4：Pad 详情统一 4:6 一套（废除 1:4:5 / 2:3:5 /
    // 歌手 5:5）——顶部全宽封面区固定，封面下左 4 标题按钮区固定、
    // 右 6 列表独立滚动并可上滑穿越封面；紧凑形态走单列折叠封面。
    pad: Boolean = false,
    // 批次 D Pad 4：列表板块上滑停靠顶 = 悬浮顶栏高（调用方传
    // topPadding），板块穿越封面后停在顶栏下方。
    padListTopPadding: Dp = 0.dp,
    // Android 0136 第 7 条：列表首项的悬浮替身——列表滚过首项后，同一
    // 内容以悬浮层形式钉在列表区顶部，位置由 floatingHeaderTopPadding
    // 给（= 它在流内时的停靠位置）。null 时整个机制不启用（歌单页不传）。
    floatingHeader: (@Composable () -> Unit)? = null,
    floatingHeaderTopPadding: Dp = 0.dp,
    // 批次 A 第 4 项：列表是否已离开顶部（首项滚出或偏移 >24dp），
    // 根层据此给顶栏悬浮件淡入淡阴影；回顶报 false。
    onScrolledChange: (Boolean) -> Unit = {},
    showFloatingTitleOnPad: Boolean = false,
    coverArtwork: (@Composable () -> Unit)? = null,
) {
    val listState = rememberLazyListState()
    val titleScrollThresholdPx = with(LocalDensity.current) { 24.dp.roundToPx() }
    val showFloatingTitle by remember(pad, showFloatingTitleOnPad, titleScrollThresholdPx) {
        derivedStateOf {
            if (pad) showFloatingTitleOnPad &&
                (listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > titleScrollThresholdPx)
            else listState.isTitleScrolledOut()
        }
    }
    // Android 0136 第 7 条：悬浮替身的出没判据（纯函数 floatingHeader
    // Visible）——首个可见项下标越过首项下标才显示。
    val showFloatingHeader by remember(pad, floatingHeader != null) {
        derivedStateOf {
            floatingHeader != null && LayoutMath.floatingHeaderVisible(
                listState.firstVisibleItemIndex,
                LayoutMath.detailFloatingHeaderIndex(pad),
            )
        }
    }
    LaunchedEffect(showFloatingTitle) { onHeaderVisible(showFloatingTitle) }
    val scrolledFromTop by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 72
        }
    }
    LaunchedEffect(scrolledFromTop) { onScrolledChange(scrolledFromTop) }
    val dark = LocalDarkTheme.current
    val padPalette = if (pad) padDetailPalette(coverColors, lightMode = !dark) else null
    BoxWithConstraints(
        Modifier.fillMaxSize().then(
            if (padPalette != null) Modifier.background(padPalette.background)
            else Modifier.background(Brush.verticalGradient(listOf(coverColors.top, coverColors.bottom, gradientBottom))),
        ),
    ) {
        val coverHeight = maxHeight * COLLAPSING_COVER_FRACTION
        // Android 本轮第 10 条：封面下缘淡出终点 = 整页渐变在封面底边
        // 高度（COLLAPSING_COVER_FRACTION）处的真实颜色，两页统一。
        val coverFadeTo = detailGradientColorAt(
            coverColors.top, coverColors.bottom, gradientBottom, COLLAPSING_COVER_FRACTION,
        )
        // 标题块中心约在封面底边下方 82dp 处，标题取色按该高度的渐变色算。
        val titleFraction = (coverHeight + 82.dp) / maxHeight
        if (loadError) {
            // 错误态版式按页不同（各页原样传入），脚手架不统一。
            errorContent()
        } else if (pad) {
            // Android 0.2.0: the title and list start above the end of the fixed artwork.
            val density = LocalDensity.current
            val palette = checkNotNull(padPalette)
            val padCoverHeight = maxHeight * 0.5f
            val landscapeArtwork = maxWidth > maxHeight
            val contentStart = maxHeight / 3f
            val padTitleFraction = (contentStart + 82.dp) / maxHeight
            val padTheme = palette.controls
            val coverHeightPx = with(density) { contentStart.toPx() }.coerceAtLeast(1f)
            val panelMinTopPx = maxOf(
                with(density) { padListTopPadding.toPx() },
                with(density) { 16.dp.toPx() },
            ).coerceAtMost(coverHeightPx)
            val panelInset = 8.dp
            val panelBottom = 16.dp
            val panelRadius = 28.dp
            val panelShape = RoundedCornerShape(panelRadius)
            val panelInsetPx = with(density) { panelInset.toPx() }
            val panelBottomPx = with(density) { panelBottom.toPx() }
            val panelRadiusPx = with(density) { panelRadius.toPx() }
            val listScrollPx = remember(listState, coverHeightPx) {
                derivedStateOf {
                    val first = listState.layoutInfo.visibleItemsInfo.firstOrNull()
                    when {
                        first == null -> 0f
                        // Item offsets are content-relative: zero at rest even with top padding.
                        first.index == 0 -> (-first.offset.toFloat()).coerceAtLeast(0f)
                        else -> coverHeightPx
                    }
                }
            }
            Box(Modifier.fillMaxSize()) {
                Box(Modifier.fillMaxWidth().height(padCoverHeight)) {
                    CollapsingCover(coverUrl, coverName, padCoverHeight, palette.background,
                        landscape = landscapeArtwork, coverArtwork = coverArtwork)
                }
                Row(Modifier.fillMaxSize().padding(top = contentStart)) {
                    Column(
                        Modifier.weight(4f).fillMaxHeight()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 16.dp),
                    ) {
                        titleBlock(padTitleFraction)
                    }
                    Spacer(Modifier.weight(6f))
                }
                Box(Modifier.align(Alignment.CenterEnd).fillMaxWidth(0.6f).fillMaxHeight()) {
                    Box(
                        Modifier.fillMaxSize()
                            .padding(
                                start = panelInset, end = panelInset,
                                top = with(density) { panelMinTopPx.toDp() },
                                bottom = panelBottom,
                            )
                            .graphicsLayer {
                                val progress = (listScrollPx.value / coverHeightPx).coerceIn(0f, 1f)
                                translationY = (1f - progress) * (coverHeightPx - panelMinTopPx)
                                alpha = ((progress - 0.02f) / 0.16f).coerceIn(0f, 1f)
                            }
                            .then(tokiFaintShadowModifier(1f, panelShape))
                            .clip(panelShape)
                            .background(
                                glassVeilColor(dark, palette.background, padTheme.container, veilAlpha = 0.50f),
                            )
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                                panelShape,
                            ),
                    )
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize().graphicsLayer {
                            val progress = (listScrollPx.value / coverHeightPx).coerceIn(0f, 1f)
                            val panelTop = coverHeightPx -
                                progress * (coverHeightPx - panelMinTopPx)
                            clip = true
                            shape = PadDetailPanelClipShape(
                                topPx = panelTop,
                                insetPx = panelInsetPx,
                                bottomInsetPx = panelBottomPx,
                                radiusPx = panelRadiusPx,
                            )
                        },
                        contentPadding = PaddingValues(
                            top = contentStart + 16.dp,
                            bottom = bottomPadding,
                        ),
                        content = listContent,
                    )
                    Box(
                        Modifier.fillMaxWidth().height(panelRadius)
                            .padding(horizontal = panelInset)
                            .graphicsLayer {
                                val progress = (listScrollPx.value / coverHeightPx).coerceIn(0f, 1f)
                                translationY = coverHeightPx -
                                    progress * (coverHeightPx - panelMinTopPx)
                                alpha = ((progress - 0.02f) / 0.16f).coerceIn(0f, 1f)
                            }
                            .clip(RoundedCornerShape(topStart = panelRadius, topEnd = panelRadius))
                            .background(
                                Brush.verticalGradient(
                                    listOf(padTheme.container.copy(alpha = 0.55f), Color.Transparent),
                                ),
                            ),
                    )
                    Box(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                            .height(bottomFadeHeight)
                            .graphicsLayer {
                                val progress = (listScrollPx.value / coverHeightPx).coerceIn(0f, 1f)
                                alpha = 1f - ((progress - 0.02f) / 0.16f).coerceIn(0f, 1f)
                            }
                            .background(
                                Brush.verticalGradient(listOf(Color.Transparent, palette.background)),
                            ),
                    )
                    if (showFloatingHeader && floatingHeader != null) {
                        Box(
                            Modifier.align(Alignment.TopStart).fillMaxWidth()
                                .graphicsLayer {
                                    val progress = (listScrollPx.value / coverHeightPx).coerceIn(0f, 1f)
                                    translationY = coverHeightPx -
                                        progress * (coverHeightPx - panelMinTopPx) +
                                        with(density) { 4.dp.toPx() }
                                },
                        ) {
                            floatingHeader()
                        }
                    }
                }
            }
        } else {
            Box(Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPadding),
                ) {
                    item { CollapsingCover(coverUrl, coverName, coverHeight, coverFadeTo, coverArtwork = coverArtwork) }
                    item {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp)) {
                            titleBlock(titleFraction)
                        }
                    }
                    listContent()
                }
                Box(
                    Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(bottomFadeHeight)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, bottomFadeTo))),
                )
                // Android 0136 第 7 条：手机悬浮替身钉在整页顶部、悬浮
                // 标题栏下方（top 由调用方按顶栏高传）。
                if (showFloatingHeader && floatingHeader != null) {
                    Box(Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(top = floatingHeaderTopPadding)) {
                        floatingHeader()
                    }
                }
            }
        }
    }
}

/** The wide info slot keeps metadata left and the 56dp action capsules alongside it. */
@Composable
internal fun DetailInfoHeader(
    wide: Boolean,
    info: @Composable ColumnScope.() -> Unit,
    controls: (@Composable () -> Unit)?,
    metadata: @Composable ColumnScope.() -> Unit,
    phoneMetadataInline: Boolean = false,
) {
    if (wide) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            Column(Modifier.weight(1f)) {
                info()
                Spacer(Modifier.height(8.dp))
                metadata()
            }
            controls?.invoke()
        }
    } else {
        Column(Modifier.fillMaxWidth()) {
            info()
            Spacer(Modifier.height(16.dp))
            if (phoneMetadataInline) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (controls != null) {
                        controls()
                        Spacer(Modifier.width(16.dp))
                    }
                    Column { metadata() }
                }
            } else {
                if (controls != null) {
                    controls()
                    Spacer(Modifier.height(12.dp))
                }
                metadata()
            }
        }
    }
}

internal fun detailTrackColumnCount(trackCount: Int, column: Int): Int =
    trackCount / 2 + if (column == 0) trackCount % 2 else 0

/** Keep playback indices global but round each visual column's ends independently. */
internal fun LazyListScope.detailTrackItems(
    tracks: List<Song>,
    wide: Boolean,
    content: @Composable (Song, index: Int, segmentIndex: Int, segmentSize: Int) -> Unit,
) {
    if (!wide) {
        itemsIndexed(tracks) { index, song -> content(song, index, index, tracks.size) }
    } else {
        items(detailTrackColumnCount(tracks.size, 0)) { row ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                repeat(2) { column ->
                    val index = row * 2 + column
                    Box(Modifier.weight(1f)) {
                        val song = tracks.getOrNull(index)
                        if (song != null) content(song, index, row, detailTrackColumnCount(tracks.size, column))
                    }
                }
            }
        }
    }
}

/** 详情页标题（Android DetailTitle）：headlineMedium 加粗、完整换行显示。 */
@Composable
fun DetailTitle(text: String, color: Color) {
    TokiText(
        text, fontFamily = fontFamilyForText(text),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = color,
        maxLines = Int.MAX_VALUE,
        modifier = Modifier.fillMaxWidth(),
    )
}

/**
 * 详情页歌曲行（统一模板，2026-12-11 第 4 项）：分段圆角（大 20dp /
 * 小 8dp）；有封面主题时行底 = 主题色 container veil α0.26 的更透
 * 磨砂（全局玻璃的唯一例外档），行内标题/歌手/序号/时长走主题
 * onContainer；无主题回落调用方行底色 + 中性文字。
 */
@Composable
fun DetailSongRow(
    song: Song,
    index: Int,
    size: Int,
    rowBackground: Color,
    onOpenArtist: (Long) -> Unit,
    onLongPress: ((Song) -> Unit)? = null,
    theme: DetailCoverTheme? = null,
    isCurrent: Boolean = false,
    isPlaying: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = segmentedCorners(positionOf(index, size), 20.dp, small = 8.dp)
    Box(
        Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(shape),
    ) {
        if (theme != null) {
            TokiGlassBackdrop(
                shape = shape,
                modifier = Modifier.matchParentSize(),
                overrideColor = theme.container,
                veilAlpha = TokiGlassParams.detailListVeilAlpha,
            )
        } else {
            Box(Modifier.matchParentSize().background(rowBackground))
        }
        SongRow(
            song, index,
            onOpenArtist = onOpenArtist,
            horizontalPadding = 16.dp,
            onLongPress = onLongPress,
            themedContentColor = theme?.onContainer,
            isCurrent = isCurrent,
            isPlaying = isPlaying,
            // 批次 A 第 1 项：当前行整栏上主题选中色（强档实色）。
            selectedColor = theme?.containerStrong,
            selectedContentColor = theme?.onContainer,
        ) { onClick() }
    }
}

/**
 * 详情页播放控制组（统一模板）：播放 pill（主题 accent/accentOn，
 * 无主题走 inverseSurface 对）+ 顺序钮 + 下载钮（主题色玻璃）。
 * 三钮都有 hover 指示文本（桌面等价 Android 长按指示）：播放全部/
 * 暂停/继续播放、切换播放顺序、下载歌单。下载钮恒可点——点击后
 * 查看状态（Windows 无整单下载管线时由调用方如实说明，不造假）。
 */
@Composable
fun DetailPlayControls(
    playMode: PlayMode,
    modeButtonBg: Color,
    modeIconTint: Color,
    onPlayAll: () -> Unit,
    onToggleMode: () -> Unit,
    buttonState: DetailPlayButtonState = DetailPlayButtonState.Play,
    onDownload: (() -> Unit)? = null,
    downloadIcon: ImageVector = Icons.Rounded.Download,
    downloadInProgress: Boolean = false,
    theme: DetailCoverTheme? = null,
) {
    val modeInteraction = remember { MutableInteractionSource() }
    val downloadInteraction = remember { MutableInteractionSource() }
    val playLabel = when (buttonState) {
        DetailPlayButtonState.Pause -> "暂停"
        DetailPlayButtonState.Resume -> "继续播放"
        DetailPlayButtonState.Play -> "播放全部"
    }
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TokiLongPressLabel(playLabel) {
            Box(
                // 批次 A 第 2 项：播放钮主题 accent veil 0.72（合成玻璃，
                // 仍透一点渐变）；无主题回退 inverseSurface 同浓度。
                Modifier.height(56.dp).clip(RoundedCornerShape(percent = 50))
                    .clickable { onPlayAll() }
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) {
                TokiGlassBackdrop(
                    shape = RoundedCornerShape(percent = 50),
                    modifier = Modifier.matchParentSize(),
                    overrideColor = theme?.accent ?: MaterialTheme.colorScheme.inverseSurface,
                    veilAlpha = 0.72f,
                )
                Icon(
                    if (buttonState == DetailPlayButtonState.Pause) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    playLabel,
                    tint = theme?.accentOn ?: MaterialTheme.colorScheme.inverseOnSurface,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        TokiLongPressLabel("切换播放顺序") {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(16.dp))
                    .clickable(interactionSource = modeInteraction, indication = ripple()) { onToggleMode() }
                    .pressRebound(modeInteraction),
                contentAlignment = Alignment.Center,
            ) {
                if (theme != null) {
                    // 批次 A 第 2 项：顺序/下载钮主题强档 veil 0.58。
                    TokiGlassBackdrop(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.matchParentSize(),
                        overrideColor = theme.containerStrong,
                        veilAlpha = 0.58f,
                    )
                } else {
                    Box(Modifier.matchParentSize().background(modeButtonBg))
                }
                Icon(
                    when (playMode) {
                        PlayMode.Sequential -> Icons.Rounded.FormatListNumbered
                        PlayMode.Shuffle -> Icons.Rounded.Shuffle
                        PlayMode.RepeatAll -> Icons.Rounded.Repeat
                        PlayMode.RepeatOne -> Icons.Rounded.RepeatOne
                        PlayMode.Reverse -> Icons.Rounded.SwapVert
                    },
                    "切换播放顺序",
                    tint = theme?.onContainer ?: modeIconTint,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        if (onDownload != null) {
            TokiLongPressLabel(if (downloadInProgress) "下载状态" else "下载歌单") {
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(16.dp))
                        .clickable(interactionSource = downloadInteraction, indication = ripple()) { onDownload() }
                        .pressRebound(downloadInteraction),
                    contentAlignment = Alignment.Center,
                ) {
                    if (theme != null) {
                        TokiGlassBackdrop(
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.matchParentSize(),
                            overrideColor = theme.containerStrong,
                        )
                    } else {
                        Box(Modifier.matchParentSize().background(modeButtonBg))
                    }
                    Icon(
                        downloadIcon,
                        "下载歌单",
                        tint = theme?.onContainer ?: modeIconTint,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

/**
 * 下载状态对话框（等价形态）：Windows 无整单下载管线，状态如实
 * 显示「未下载 / 不可用」，不伪造进度、完成数或失败数。管线落地
 * 后在此接真实进度（Android DownloadStatusDialog 同位）。
 */
@Composable
fun DownloadStatusDialog(playlistName: String, trackCount: Int, onDismiss: () -> Unit) {
    TokiDialog(
        icon = Icons.Rounded.Download,
        title = "下载歌单",
        subtitle = "「$playlistName」共 $trackCount 首。Windows 版暂无整单下载管线，尚未开始下载；" +
            "歌曲可在线播放，本地导入的音乐在媒体库「本地」中管理。",
        onDismiss = onDismiss,
        dismissText = null,
        confirmText = "知道了",
        onConfirm = onDismiss,
    )
}

/** Pad 详情列表板块裁剪形（Android PadDetailPanelClipShape）：圆角
 * 矩形，顶边随滚动上移、左右/底边距恒定。 */
private class PadDetailPanelClipShape(
    private val topPx: Float,
    private val insetPx: Float,
    private val bottomInsetPx: Float,
    private val radiusPx: Float,
) : Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val rect = androidx.compose.ui.geometry.Rect(
            left = insetPx,
            top = topPx,
            right = size.width - insetPx,
            bottom = size.height - bottomInsetPx,
        )
        return Outline.Rounded(
            RoundRect(rect, CornerRadius(radiusPx, radiusPx)),
        )
    }
}
