package com.tokimusic.desktop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tokimusic.desktop.AppState
import com.tokimusic.desktop.Page
import com.tokimusic.desktop.PlaylistOrigin
import com.tokimusic.desktop.data.Playlist
import com.tokimusic.desktop.data.Song
import com.tokimusic.desktop.ui.components.PlaylistCard
import com.tokimusic.desktop.ui.components.SmallRoundPlayButton
import com.tokimusic.desktop.ui.components.SongRow
import com.tokimusic.desktop.ui.components.TokiText
import com.tokimusic.desktop.ui.theme.tokiPageColor

/**
 * 探索页（2026-12-11 大改版第 1 项；Android ExploreScreen 同结构）：
 * 推荐歌单（网易云 + QQ 交错，2 行横向网格）→ 推荐新歌（分源
 * NeteaseMusic / QQMusic 两块）→ 最近添加（横排歌单卡，诚实
 * 空态）。数据源为 Windows 既有接口（personalized / QQ 推荐 /
 * myPlaylists），无数据不造假。
 */
@Composable
fun ExploreScreen(
    state: AppState,
    topPadding: Dp,
    bottomPadding: Dp,
    pad: Boolean,
) {
    LaunchedEffect(Unit) { state.loadExploreData() }
    val playlists = interleavePlaylists(
        if (state.neteaseEnabled) state.recommend else emptyList(),
        if (state.qqEnabled) state.qqRecommendPlaylists else emptyList(),
    )
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = topPadding + 8.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            item {
                Column {
                    ExploreSectionTitle("推荐歌单")
                    if (playlists.isEmpty()) {
                        ExploreEmpty("暂无推荐歌单")
                    } else {
                        LazyHorizontalGrid(
                            rows = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxWidth().height(432.dp),
                            contentPadding = PaddingValues(horizontal = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            gridItems(playlists, key = { "${it.source}:${it.id}" }) { playlist ->
                                PlaylistCard(playlist, cardWidth = 140.dp) {
                                    state.page = Page.PlaylistDetail(playlist.id, PlaylistOrigin.Other)
                                }
                            }
                        }
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ExploreSectionTitle("推荐新歌")
                    if (state.neteaseEnabled && state.newSongs.isNotEmpty()) {
                        NewSongsBlock("NeteaseMusic", state.newSongs, state)
                    }
                    if (state.qqEnabled && state.qqNewSongs.isNotEmpty()) {
                        NewSongsBlock("QQMusic", state.qqNewSongs, state)
                    }
                    if ((!state.neteaseEnabled || state.newSongs.isEmpty()) &&
                        (!state.qqEnabled || state.qqNewSongs.isEmpty())
                    ) {
                        ExploreEmpty("暂无推荐新歌")
                    }
                }
            }
            item {
                Column {
                    ExploreSectionTitle("最近添加")
                    val recent = state.myPlaylists
                    when {
                        state.profile == null -> ExploreEmpty("登录后查看最近添加的歌单")
                        recent.isEmpty() -> ExploreEmpty("暂无最近添加的歌单")
                        else -> LazyRow(
                            contentPadding = PaddingValues(horizontal = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            items(recent, key = { it.id }) { playlist ->
                                PlaylistCard(playlist, cardWidth = 140.dp) {
                                    state.page = Page.PlaylistDetail(playlist.id, PlaylistOrigin.LibraryRecent)
                                }
                            }
                        }
                    }
                }
            }
        }
        Box(
            Modifier.fillMaxWidth().height(32.dp).align(Alignment.TopCenter).background(
                Brush.verticalGradient(listOf(tokiPageColor(), Color.Transparent)),
            ),
        )
        Box(
            Modifier.fillMaxWidth().height(32.dp).align(Alignment.BottomCenter).background(
                Brush.verticalGradient(listOf(Color.Transparent, tokiPageColor())),
            ),
        )
    }
}

/** 两源歌单交错（纯函数，单测覆盖）：逐个轮取，余下整段接尾。 */
fun interleavePlaylists(a: List<Playlist>, b: List<Playlist>): List<Playlist> {
    val out = ArrayList<Playlist>(a.size + b.size)
    var i = 0
    while (i < a.size || i < b.size) {
        if (i < a.size) out.add(a[i])
        if (i < b.size) out.add(b[i])
        i++
    }
    return out
}

@Composable
private fun ExploreSectionTitle(title: String) {
    TokiText(
        title,
        Modifier.padding(horizontal = 24.dp),
        style = MaterialTheme.typography.titleLarge,
    )
    SpacerHeight(14.dp)
}

@Composable
private fun SpacerHeight(height: Dp) {
    Box(Modifier.height(height))
}

@Composable
private fun ExploreEmpty(text: String) {
    TokiText(
        text,
        Modifier.padding(horizontal = 24.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun NewSongsBlock(label: String, songs: List<Song>, state: AppState) {
    Column {
        TokiText(
            label,
            Modifier.padding(horizontal = 24.dp),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        songs.take(10).forEachIndexed { index, song ->
            SongRow(
                song,
                onOpenArtist = { id -> state.openArtist(id) },
                onLongPress = { state.openSongActions(it) },
                isCurrent = song.id == state.engine.current?.id,
                isPlaying = state.engine.playing,
                trailingAction = {
                    SmallRoundPlayButton { state.playSongs(songs, index, null, "推荐新歌") }
                },
            ) { state.playSongs(songs, index, null, "推荐新歌") }
        }
    }
}

