package com.tokimusic.desktop.ui.screens

import androidx.compose.foundation.background
import com.tokimusic.desktop.data.MusicSource
import com.tokimusic.desktop.ui.theme.CoverColors
import com.tokimusic.desktop.player.Retrospective
import com.tokimusic.desktop.player.FAVORITE_MIX_PLAYLIST_ID
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tokimusic.desktop.AppState
import com.tokimusic.desktop.Page
import com.tokimusic.desktop.PlaylistOrigin
import com.tokimusic.desktop.data.DemoData
import com.tokimusic.desktop.data.Playlist
import com.tokimusic.desktop.data.Song
import com.tokimusic.desktop.player.DetailPlayButtonState
import com.tokimusic.desktop.player.detailPlayButtonState
import com.tokimusic.desktop.player.nextModeAfterSingleButtonTap
import com.tokimusic.desktop.ui.components.DetailPlayControls
import com.tokimusic.desktop.ui.components.detailTrackItems
import com.tokimusic.desktop.ui.components.DetailInfoHeader
import com.tokimusic.desktop.ui.components.DetailScaffold
import com.tokimusic.desktop.ui.components.DetailSongRow
import com.tokimusic.desktop.ui.components.TrackDownloadDialog
import com.tokimusic.desktop.ui.components.TokiText
import com.tokimusic.desktop.ui.components.formatTotalDurationMs
import com.tokimusic.desktop.ui.components.rememberCoverColors
import com.tokimusic.desktop.ui.theme.LocalDarkTheme
import com.tokimusic.desktop.ui.theme.padDetailPalette
import com.tokimusic.desktop.ui.theme.detailCoverThemeFor
import com.tokimusic.desktop.ui.theme.fontFamilyForText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 歌单详情（Android PlaylistsScreen 移植）：批次 D Pad 4 起 Pad
 * 统一 4:6（顶部全宽封面固定、左 4 标题按钮、右 6 列表穿越），
 * 进入来源不再决定几何；紧凑形态单列折叠封面。下载入口恒在，
 * 点击查看状态（Windows 无整单管线，如实说明）。
 */
@Composable
fun PlaylistDetailRoute(
    state: AppState,
    page: Page.PlaylistDetail,
    topPadding: Dp,
    bottomPadding: Dp,
    pad: Boolean,
    onTitle: (String) -> Unit,
    onHeaderVisible: (Boolean) -> Unit,
    onScrolledChange: (Boolean) -> Unit = {},
    onFavoriteAction: (Pair<Boolean, () -> Unit>?) -> Unit,
) {
    // 批次 D Pad 4：Pad 歌单详情只保留统一 4:6 一套——旧 1:4:5
    // 封面栏与 2:3:5 主栏形态废除，进入来源不再决定几何。
    PlaylistDetailScreen(
        state, page, bottomPadding, topPadding,
        pad = pad,
        onTitle = onTitle, onHeaderVisible = onHeaderVisible,
        onScrolledChange = onScrolledChange,
        onFavoriteAction = onFavoriteAction,
        onOpenArtist = { state.openArtist(it) },
    )
}

/**
 * 歌单页大标题（Android 0.1.20 第 10 项）：与 DetailTitle 同排版；文本
 * 溢出（被省略号截断）时可点——点一下展开全文（不限行数），再点收回
 * 单行。不溢出时点按无反应；没有任何提示文字、图标或引导元素。
 */
@Composable
private fun ExpandableDetailTitle(text: String, color: androidx.compose.ui.graphics.Color) {
    var expanded by remember(text) { mutableStateOf(false) }
    var overflowed by remember(text) { mutableStateOf(false) }
    TokiText(
        text, fontFamily = fontFamilyForText(text),
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Bold,
        color = color,
        maxLines = if (expanded) Int.MAX_VALUE else 1,
        overflow = TextOverflow.Ellipsis,
        onTextLayout = { if (!expanded) overflowed = it.hasVisualOverflow },
        modifier = if (overflowed || expanded) {
            Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
            ) { expanded = !expanded }
        } else {
            Modifier
        },
    )
}

@Composable
fun PlaylistDetailScreen(
    state: AppState,
    page: Page.PlaylistDetail,
    bottomPadding: Dp,
    topPadding: Dp,
    pad: Boolean = false,
    onTitle: (String) -> Unit,
    onHeaderVisible: (Boolean) -> Unit,
    onScrolledChange: (Boolean) -> Unit = {},
    onFavoriteAction: (Pair<Boolean, () -> Unit>?) -> Unit,
    onOpenArtist: (Long) -> Unit,
) {
    val isMix = page.id == FAVORITE_MIX_PLAYLIST_ID
    val memoryMonth = Retrospective.monthKeyOfPlaylist(page.id)
    var detail by remember(page.id) { mutableStateOf<Pair<Playlist, List<Song>>?>(null) }
    var loadError by remember(page.id) { mutableStateOf(false) }
    var reloadKey by remember(page.id) { mutableStateOf(0) }
    LaunchedEffect(page.id, reloadKey) {
        loadError = false
        if (isMix) return@LaunchedEffect
        // 0148：先分流虚拟/异源歌单（回顾月度歌单 + QQ 歌单/排行榜），
        // 它们不在网易云 id 空间里，不能走 client.playlistDetail。
        val retroMonth = com.tokimusic.desktop.player.Retrospective.monthKeyOfPlaylist(page.id)
        val known = state.playlistById(page.id)
        val virtual = state.virtualPlaylist(page.id)
        when {
            virtual != null -> detail = virtual
            retroMonth != null -> {
                val songs = withContext(Dispatchers.IO) { state.retrospectiveSongs(retroMonth) }
                val retroPlaylist = com.tokimusic.desktop.data.Playlist(
                    id = page.id,
                    name = "音乐回忆 · ${Retrospective.monthOf(retroMonth)}月",
                    trackCount = songs.size,
                    source = MusicSource.LOCAL,
                )
                detail = retroPlaylist to songs
            }
            known?.source == com.tokimusic.desktop.data.MusicSource.QQ -> {
                val fetched = withContext(Dispatchers.IO) {
                    runCatching {
                        val topId = com.tokimusic.desktop.data.QqPlaylistIds.topIdOf(page.id)
                        if (topId != null) {
                            val (title, songs) = state.qqClient.toplistDetail(topId)
                            com.tokimusic.desktop.data.Playlist(
                                id = page.id,
                                name = title.ifBlank { known.name },
                                coverUrl = known.coverUrl,
                                trackCount = songs.size,
                                source = com.tokimusic.desktop.data.MusicSource.QQ,
                                sourceId = topId.toString(),
                            ) to songs
                        } else {
                            state.qqClient.playlistDetail(known.sourceId.toLongOrNull() ?: 0L)
                        }
                    }
                }
                fetched.onSuccess { detail = it }.onFailure { loadError = true }
            }
            state.demoMode -> {
                val p = known ?: DemoData.playlists.first()
                detail = p to DemoData.songs
            }
            else -> {
                val fetched = withContext(Dispatchers.IO) {
                    runCatching { state.client.playlistDetail(page.id) }
                }
                fetched.onSuccess { detail = it }.onFailure { loadError = true }
            }
        }
    }
    // 未加载完前的信息来源：已加载列表里的同一歌单（封面/名字已知），
    // 否则用 Android 同款占位（「加载中」+ 空列表）。
    val initial = remember(page.id) { state.playlistById(page.id) ?: Playlist(page.id, "加载中") }
    val shownDetail = if (isMix) state.virtualPlaylist(page.id) else detail
    val tracks = shownDetail?.second ?: emptyList()
    val generated = isMix || memoryMonth != null
    val pl = (shownDetail?.first ?: initial).let { playlist ->
        if (generated || playlist.coverUrl.isNotBlank()) playlist else playlist.copy(
            coverUrl = initial.coverUrl.ifBlank {
                tracks.firstOrNull { it.picUrl.isNotBlank() }?.picUrl.orEmpty()
            },
        )
    }
    // 0.1.21 播放门控的展示侧在桌面不存在（单源、无源开关）：全部曲目可播。
    val detailButtonState = detailPlayButtonState(
        state.queueSourceKey, "playlist:${page.id}", state.engine.playing, state.engine.queue.isEmpty(),
    )
    LaunchedEffect(pl.name) { onTitle(pl.name) }
    val artworkColors = when {
        isMix -> mixArtworkColors()
        memoryMonth != null -> monthArtworkColors(memoryMonth)
        else -> null
    }
    val imageColors = rememberCoverColors(pl.coverUrl)
    val coverColors = artworkColors?.let { CoverColors(it.first(), it.last()) } ?: imageColors
    // 封面莫奈主题（统一模板）：标题/播放行/行底/顶栏/MiniPlayer 共用。
    // 批次 A 第 3 项：恒有主题色（无封面/回退色同源生成），恒上报。
    val lightMode = !LocalDarkTheme.current
    val detailTheme = if (pad) padDetailPalette(coverColors, lightMode).controls
        else detailCoverThemeFor(coverColors, lightMode)
    LaunchedEffect(detailTheme) { state.detailHeaderTheme = detailTheme }
    var showDownloadStatus by remember(page.id) { mutableStateOf(false) }
    val totalMs = tracks.sumOf { it.durationMs }
    val count = if (tracks.isNotEmpty()) tracks.size else pl.trackCount
    val playMode = state.playMode
    // 0.1.13 第 25 项 + 0.1.17 第 3 项：收藏移到顶栏——详情加载完后向
    // 外层报告 (是否已收藏, 切换)；收藏态 = 本地收藏 || 服务端已订阅
    // （AppState.isFavoritePlaylist）。
    val isFavDetail = shownDetail?.let { state.isFavoritePlaylist(it.first) } ?: false
    LaunchedEffect(shownDetail, isFavDetail) {
        onFavoriteAction(if (generated || shownDetail == null) null else isFavDetail to { state.toggleFavoritePlaylist(pl) })
    }
    DetailScaffold(
        coverUrl = pl.coverUrl,
        coverName = pl.name,
        coverArtwork = if (artworkColors != null) {
            { Box(Modifier.fillMaxSize().background(artworkColors.first())) }
        } else null,
        showFloatingTitleOnPad = isMix,
        coverColors = coverColors,
        gradientBottom = coverColors.bottom,
        pad = pad,
        padListTopPadding = topPadding,
        onScrolledChange = onScrolledChange,
        // 封面下缘淡出色由脚手架统一计算（整页渐变在封面底边处的真实色）。
        bottomFadeTo = coverColors.bottom,
        bottomFadeHeight = 32.dp,
        bottomPadding = bottomPadding,
        onHeaderVisible = onHeaderVisible,
        loadError = loadError && detail == null,
        errorContent = {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                TokiText("加载失败", style = MaterialTheme.typography.titleMedium)
                TokiText("请检查网络后重试", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FilledTonalButton(onClick = { reloadKey++ }, Modifier.height(56.dp)) { TokiText("重试") }
            }
        },
        titleBlock = { titleFraction ->
            DetailInfoHeader(
                wide = pad,
                info = {
                    if (pl.creatorName.isNotBlank()) {
                        TokiText(
                            pl.creatorName,
                            style = MaterialTheme.typography.titleSmall,
                            fontFamily = fontFamilyForText(pl.creatorName),
                            color = detailTheme.titleDim ?: coverColors.onCoverTextDimAt(titleFraction),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    // 0.1.20 第 10 项：标题过长被截断时，点标题展开全文。
                    if (pad) com.tokimusic.desktop.ui.components.DetailTitle(pl.name, detailTheme.title)
                    else ExpandableDetailTitle(pl.name, detailTheme.title)
                },
                controls = if (tracks.isNotEmpty()) {
                    {
                        DetailPlayControls(
                            playMode = playMode,
                            modeButtonBg = coverColors.onCoverButtonBg(),
                            modeIconTint = if (pad) detailTheme.onContainer else coverColors.onCoverTextAt(titleFraction),
                            buttonState = detailButtonState,
                            onPlayAll = {
                                if (detailButtonState == DetailPlayButtonState.Play) {
                                    state.playSongs(tracks, 0, "playlist:${page.id}", pl.name)
                                } else {
                                    state.engine.toggle()
                                }
                            },
                            onToggleMode = { state.playMode = nextModeAfterSingleButtonTap(playMode) },
                            onDownload = if (generated) null else ({ showDownloadStatus = true }),
                            theme = detailTheme,
                        )
                    }
                } else null,
                metadata = {
                    TokiText(
                        "$count 首 · ${formatTotalDurationMs(totalMs)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = detailTheme.titleDim ?: coverColors.onCoverTextDimAt(titleFraction),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (pl.description.isNotBlank()) {
                        Spacer(Modifier.height(4.dp))
                        TokiText(
                            pl.description,
                            style = MaterialTheme.typography.bodyMedium,
                            fontFamily = fontFamilyForText(pl.description),
                            color = detailTheme.titleDim ?: coverColors.onCoverTextDimAt(titleFraction),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
            )
        },
        listContent = {
            if (shownDetail != null && tracks.isEmpty()) {
                item {
                    TokiText(
                        if (memoryMonth != null) "本月有播放记录，但歌曲详情已不可用。" else "暂无歌曲",
                        Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = detailTheme.titleDim ?: coverColors.onCoverTextDim(),
                    )
                }
            }
            detailTrackItems(tracks, wide = pad) { song, i, segmentIndex, segmentSize ->
                DetailSongRow(
                    song, segmentIndex, segmentSize,
                    rowBackground = coverColors.onCoverButtonBg(),
                    theme = detailTheme,
                    isCurrent = song.id == state.engine.current?.id,
                    isPlaying = state.engine.playing,
                    onOpenArtist = onOpenArtist,
                    // 长按开歌曲操作面板，带歌单上下文（Android
                    // openSongActions(song, playlistId, isOwnPlaylist)；
                    // 「我喜欢的音乐」不算可删歌单）。
                    onLongPress = {
                        val isOwnPlaylist = pl.creatorId != 0L && pl.creatorId == state.profile?.uid &&
                            !pl.name.contains("喜欢的音乐")
                        state.openSongActions(it, page.id, isOwnPlaylist)
                    },
                    onClick = {
                        state.playSongs(tracks, i, "playlist:${page.id}", pl.name)
                    },
                )
            }
        },
    )
    if (showDownloadStatus) {
        TrackDownloadDialog(state, pl.name, tracks) { showDownloadStatus = false }
    }
}
