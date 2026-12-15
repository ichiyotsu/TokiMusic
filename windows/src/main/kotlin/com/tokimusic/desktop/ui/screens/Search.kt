package com.tokimusic.desktop.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tokimusic.desktop.AppState
import com.tokimusic.desktop.Page
import com.tokimusic.desktop.PlaylistOrigin
import com.tokimusic.desktop.data.MusicSource
import com.tokimusic.desktop.data.Song
import com.tokimusic.desktop.ui.components.Avatar
import com.tokimusic.desktop.ui.components.PlaylistCard
import com.tokimusic.desktop.ui.components.SongRow
import com.tokimusic.desktop.ui.components.TokiText
import com.tokimusic.desktop.ui.theme.TokiGlassBackdrop
import com.tokimusic.desktop.ui.theme.fontFamilyForText
import kotlinx.coroutines.delay

/** 搜索结果类型筛选（Android SearchFilter 同四档）：单曲 / 歌单 / 歌手 / 歌词。 */
private enum class SearchFilter(val label: String, val icon: ImageVector) {
    Songs("单曲", Icons.Rounded.MusicNote),
    Playlists("歌单", Icons.Rounded.QueueMusic),
    Artists("歌手", Icons.Rounded.Person),
    Lyrics("歌词", Icons.Rounded.Lyrics),
}

/**
 * 搜索独立页（第 15 项图二重排，Android SearchScreen 同口径）：
 * 底部悬浮搜索胶囊 + 独立圆形关闭钮，上方卡片区（空查询「建议」
 * 四筛选行 / 有查询 chips + 结果卡）。桌面适配：物理键盘无 IME
 * 内边距，胶囊停在底栏上方（bottomPadding + 12dp）；自动聚焦，
 * Esc 先清空、再关闭。搜索机制走 [AppState.search]（400ms 防抖）；
 * QQ 没有歌词搜索——如实提示，不造假。无语音识别，不放麦克风钮；
 * 无搜索历史记录，不造假历史。
 */
@Composable
fun SearchScreen(
    state: AppState,
    topPadding: Dp,
    bottomPadding: Dp,
) {
    val query = state.searchQuery
    var filter by remember { mutableStateOf(SearchFilter.Songs) }
    val source = state.activeSearchSource()
    LaunchedEffect(query, source) {
        delay(400)
        state.search(query)
    }
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        delay(300)
        runCatching { focusRequester.requestFocus() }
    }
    val noOnlineSource = source == null
    var lyricResults by remember { mutableStateOf<List<Song>>(emptyList()) }
    LaunchedEffect(query, filter, source) {
        lyricResults = emptyList()
        if (filter == SearchFilter.Lyrics && source == MusicSource.NETEASE) {
            delay(400)
            lyricResults = state.searchLyrics(query)
        }
    }
    val currentId = state.engine.current?.id
    val isPlaying = state.engine.playing
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = topPadding + 8.dp,
                // 胶囊 56 + 间距 12 + 底栏区，内容不被胶囊遮住。
                bottom = bottomPadding + 84.dp,
            ),
        ) {
            if (query.isBlank()) {
                item {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        TokiText(
                            "建议",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
                                .padding(horizontal = 24.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        SearchCard {
                            SearchFilter.entries.forEachIndexed { index, f ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        Modifier.padding(start = 64.dp, end = 20.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    )
                                }
                                Row(
                                    Modifier.fillMaxWidth().clickable { filter = f }
                                        .padding(horizontal = 20.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    Icon(
                                        f.icon, contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp),
                                    )
                                    TokiText(
                                        f.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (filter == f) {
                                        Icon(
                                            Icons.Rounded.Check, contentDescription = "已选",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            Modifier.widthIn(max = 640.dp).fillMaxWidth()
                                .padding(horizontal = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SearchFilter.entries.forEach { f ->
                                val selected = filter == f
                                Box(
                                    Modifier.clip(RoundedCornerShape(percent = 50))
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f),
                                        )
                                        .clickable { filter = f }
                                        .padding(horizontal = 16.dp, vertical = 8.dp),
                                ) {
                                    TokiText(
                                        f.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) MaterialTheme.colorScheme.onPrimary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }
                when {
                    noOnlineSource -> item {
                        SearchCard {
                            SearchHintText(
                                "所有在线音乐源都已关闭，搜索不可用。在「我的」里开启至少一个源后再搜索。",
                            )
                        }
                    }
                    state.searching -> item {
                        SearchCard { SearchHintText("搜索中…") }
                    }
                    filter == SearchFilter.Songs -> {
                        if (state.searchResults.isEmpty()) {
                            item { SearchCard { SearchHintText("没有找到结果") } }
                        } else {
                            item {
                                SearchCard {
                                    state.searchResults.forEachIndexed { i, song ->
                                        if (i > 0) SearchRowDivider()
                                        Box(Modifier.padding(horizontal = 16.dp)) {
                                            SongRow(
                                                song,
                                                isCurrent = song.id == currentId,
                                                isPlaying = isPlaying,
                                                onOpenArtist = if (source == MusicSource.NETEASE) {
                                                    { id -> state.openArtist(id) }
                                                } else {
                                                    null
                                                },
                                                onLongPress = { state.openSongActions(it) },
                                                trailingAction = {
                                                    Box(
                                                        Modifier.size(40.dp).clip(CircleShape)
                                                            .background(MaterialTheme.colorScheme.surfaceContainer)
                                                            .clickable { state.playSongs(state.searchResults, i) },
                                                        contentAlignment = Alignment.Center,
                                                    ) {
                                                        Icon(Icons.Rounded.PlayArrow, contentDescription = "播放", modifier = Modifier.size(24.dp))
                                                    }
                                                },
                                            ) { state.playSongs(state.searchResults, i) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    filter == SearchFilter.Playlists -> {
                        if (state.searchPlaylists.isEmpty()) {
                            item { SearchCard { SearchHintText("没有找到结果") } }
                        } else {
                            item {
                                LazyRow(
                                    Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = 24.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    items(state.searchPlaylists) { playlist ->
                                        PlaylistCard(playlist) {
                                            state.page = Page.PlaylistDetail(playlist.id, PlaylistOrigin.Other)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    filter == SearchFilter.Artists -> {
                        if (state.searchArtists.isEmpty()) {
                            item { SearchCard { SearchHintText("没有找到结果") } }
                        } else {
                            item {
                                SearchCard {
                                    state.searchArtists.forEachIndexed { i, artist ->
                                        if (i > 0) SearchRowDivider()
                                        Row(
                                            Modifier.fillMaxWidth().clickable {
                                                if (source == MusicSource.QQ) {
                                                    if (artist.mid.isNotBlank()) state.openQqArtist(artist.mid)
                                                } else {
                                                    state.openArtist(artist.id)
                                                }
                                            }.padding(horizontal = 16.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            Avatar(artist.picUrl, 48)
                                            TokiText(
                                                artist.name,
                                                Modifier.weight(1f),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontFamily = fontFamilyForText(artist.name),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    filter == SearchFilter.Lyrics -> {
                        if (source != MusicSource.NETEASE) {
                            item { SearchCard { SearchHintText("QQ 音乐没有歌词搜索。") } }
                        } else if (lyricResults.isEmpty()) {
                            item { SearchCard { SearchHintText("没有找到结果") } }
                        } else {
                            item {
                                SearchCard {
                                    lyricResults.forEachIndexed { i, song ->
                                        if (i > 0) SearchRowDivider()
                                        Box(Modifier.padding(horizontal = 16.dp)) {
                                            SongRow(
                                                song,
                                                isCurrent = song.id == currentId,
                                                isPlaying = isPlaying,
                                                onOpenArtist = { id -> state.openArtist(id) },
                                                onLongPress = { state.openSongActions(it) },
                                            ) { state.playSongs(lyricResults, i) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        // 底部悬浮胶囊 + 关闭钮（图二）：居中限宽 640，停底栏上方。
        Row(
            Modifier.align(Alignment.BottomCenter)
                .padding(bottom = bottomPadding + 12.dp, start = 16.dp, end = 16.dp)
                .widthIn(max = 640.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.weight(1f).height(56.dp)) {
                TokiGlassBackdrop(
                    shape = RoundedCornerShape(percent = 50),
                    modifier = Modifier.matchParentSize(),
                )
                Row(
                    Modifier.fillMaxSize().padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Rounded.Search, contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            TokiText(
                                if (noOnlineSource) "搜索本地音乐" else "搜索歌曲、歌手、歌单",
                                style = TextStyle(fontSize = 17.sp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = { state.searchQuery = it },
                            singleLine = true,
                            enabled = !noOnlineSource,
                            textStyle = TextStyle(
                                fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester)
                                .onPreviewKeyEvent { event ->
                                    if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                                        if (query.isNotEmpty()) state.searchQuery = ""
                                        else state.page = state.searchReturnPage
                                        true
                                    } else {
                                        false
                                    }
                                },
                        )
                    }
                    if (query.isNotEmpty()) {
                        Box(
                            Modifier.size(40.dp).clip(CircleShape)
                                .clickable { state.searchQuery = "" },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.Close, contentDescription = "清空",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
            Box(Modifier.size(56.dp)) {
                TokiGlassBackdrop(
                    shape = CircleShape,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    Modifier.fillMaxSize().clip(CircleShape)
                        .clickable { state.page = state.searchReturnPage },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Rounded.Close, contentDescription = "关闭搜索",
                        modifier = Modifier.size(28.dp),
                    )
                }
            }
        }
    }
}

/** 结果/建议卡（图二）：限宽 640 居中，28dp 圆角，surfaceContainer veil 0.45。 */
@Composable
private fun SearchCard(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.45f))
                .padding(vertical = 8.dp),
        ) { content() }
    }
}

@Composable
private fun SearchRowDivider() {
    HorizontalDivider(
        Modifier.padding(start = 84.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
    )
}

@Composable
private fun SearchHintText(text: String) {
    TokiText(
        text,
        Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
