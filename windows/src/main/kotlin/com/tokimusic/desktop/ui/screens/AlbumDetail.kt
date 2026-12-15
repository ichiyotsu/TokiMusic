package com.tokimusic.desktop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tokimusic.desktop.AppState
import com.tokimusic.desktop.Page
import com.tokimusic.desktop.data.Album
import com.tokimusic.desktop.data.DemoData
import com.tokimusic.desktop.data.Song
import com.tokimusic.desktop.ui.components.AsyncCover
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
import com.tokimusic.desktop.ui.theme.detailGradientColorAt
import com.tokimusic.desktop.ui.theme.fontFamilyForText
import com.tokimusic.desktop.ui.theme.tokiPageColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 专辑详情页（Android AlbumDetailScreen 移植）：批次 D Pad 4 起与
 * 歌单/歌手同走统一 DetailScaffold——Pad 4:6（顶部全宽封面固定、
 * 左 4 标题按钮、右 6 列表穿越），紧凑形态单列折叠封面；恒主题
 * 色（批次 A 第 3 项）。下载点击查看状态（无整单管线，如实说明）。
 */
@Composable
fun AlbumDetailScreen(
    state: AppState,
    page: Page.AlbumDetail,
    topPadding: Dp,
    bottomPadding: Dp,
    pad: Boolean,
    onTitle: (String) -> Unit,
    onHeaderVisible: (Boolean) -> Unit,
    onScrolledChange: (Boolean) -> Unit = {},
) {
    val albumId = page.id
    var detail by remember(albumId) { mutableStateOf<Pair<Album, List<Song>>?>(null) }
    var loadError by remember(albumId) { mutableStateOf(false) }
    var reloadKey by remember(albumId) { mutableStateOf(0) }
    LaunchedEffect(albumId, reloadKey) {
        loadError = false
        if (state.demoMode) {
            // 桌面专有离线回退：按 demo 歌曲自带的专辑名组装（专辑名
            // 取自被点开的 id 对应条目不可得时用第一张 demo 专辑）。
            val albumSongs = DemoData.songs.filter { it.albumName.isNotBlank() }
            val name = albumSongs.firstOrNull()?.albumName ?: ""
            detail = Album(albumId, name, artistText = DemoData.artistA.name, trackCount = albumSongs.size) to albumSongs
            return@LaunchedEffect
        }
        // 本页源已关闭时不加载——零联网，停在错误页（可返回）。
        if (state.profile != null && !state.neteaseEnabled) {
            loadError = true
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            // 加载失败是带重试的错误页，绝不回退 Demo 数据（Android 口径）。
            detail = runCatching { state.client.albumDetail(albumId) }
                .onFailure { loadError = true }.getOrNull()
        }
    }
    val (album, tracks) = detail ?: (Album(albumId, "加载中…") to emptyList())
    LaunchedEffect(album.name) { onTitle(album.name) }
    val coverColors = rememberCoverColors(album.coverUrl)
    val lightMode = !LocalDarkTheme.current
    val detailTheme = if (pad) padDetailPalette(coverColors, lightMode).controls
        else detailCoverThemeFor(coverColors, lightMode)
    LaunchedEffect(detailTheme) { state.detailHeaderTheme = detailTheme }
    var showDownloadStatus by remember(albumId) { mutableStateOf(false) }
    val totalMs = tracks.sumOf { it.durationMs }
    val count = if (tracks.isNotEmpty()) tracks.size else album.trackCount
    DetailScaffold(
        coverUrl = album.coverUrl,
        coverName = album.name,
        coverColors = coverColors,
        gradientBottom = tokiPageColor(),
        pad = pad,
        padListTopPadding = topPadding,
        onScrolledChange = onScrolledChange,
        bottomFadeTo = tokiPageColor(),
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
                TokiText("专辑加载失败", style = MaterialTheme.typography.titleMedium)
                TokiText(
                    "请检查网络后重试",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilledTonalButton(onClick = { reloadKey++ }, Modifier.height(56.dp)) { TokiText("重试") }
            }
        },
        titleBlock = {
            DetailInfoHeader(
                wide = pad,
                phoneMetadataInline = true,
                info = {
                    val albumArtistId = tracks.firstOrNull()?.artists?.firstOrNull()?.id
                    if (album.artistText.isNotBlank()) {
                        TokiText(
                            album.artistText,
                            style = MaterialTheme.typography.titleSmall,
                            color = detailTheme.titleDim,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = if (albumArtistId != null) {
                                Modifier.clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) { state.openArtist(albumArtistId) }
                            } else {
                                Modifier
                            },
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    TokiText(
                        album.name,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        fontFamily = fontFamilyForText(album.name),
                        color = detailTheme.title,
                        maxLines = Int.MAX_VALUE,
                    )
                },
                controls = if (tracks.isNotEmpty()) {
                    {
                        DetailPlayControls(
                            playMode = state.playMode,
                            modeButtonBg = coverColors.onCoverButtonBg(),
                            modeIconTint = detailTheme.onContainer,
                            onPlayAll = { state.playSongs(tracks, 0, "album:$albumId", album.name) },
                            onToggleMode = {
                                state.playMode = com.tokimusic.desktop.player.nextModeAfterSingleButtonTap(state.playMode)
                            },
                            onDownload = { showDownloadStatus = true },
                            theme = detailTheme,
                        )
                    }
                } else null,
                metadata = {
                    TokiText(
                        "$count 首 · ${formatTotalDurationMs(totalMs)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = detailTheme.titleDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        },
        listContent = {
            detailTrackItems(tracks, wide = pad) { song, i, segmentIndex, segmentSize ->
                DetailSongRow(
                    song, segmentIndex, segmentSize,
                    rowBackground = coverColors.onCoverButtonBg(),
                    theme = detailTheme,
                    isCurrent = song.id == state.engine.current?.id,
                    isPlaying = state.engine.playing,
                    onOpenArtist = { id -> state.openArtist(id) },
                    onLongPress = { state.openSongActions(it) },
                ) { state.playSongs(tracks, i, "album:$albumId", album.name) }
            }
            if (detail != null && tracks.isEmpty()) {
                item {
                    TokiText(
                        "暂无歌曲",
                        Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = detailTheme.titleDim,
                    )
                }
            }
        },
    )
    if (showDownloadStatus) {
        TrackDownloadDialog(state, album.name, tracks) { showDownloadStatus = false }
    }
}
