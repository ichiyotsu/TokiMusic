package com.tokimusic.app.ui.search

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import com.tokimusic.app.ui.pressGeneric
import com.tokimusic.app.ui.pressDim
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.graphicsLayer
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.theme.windowAlpha
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.components.Avatar
import com.tokimusic.app.ui.components.PlaylistCard
import com.tokimusic.app.ui.components.SongRow
import com.tokimusic.app.ui.components.isCurrentOf
import com.tokimusic.app.ui.components.SourceBadge
import androidx.compose.ui.res.stringResource
import com.tokimusic.app.ui.components.sourceBadgeBackground
import kotlinx.coroutines.delay
import com.tokimusic.app.ui.components.TokiText

/** 搜索结果类型筛选（0.1.20 第 11 项）：单曲 / 歌单 / 歌手 / 歌词。 */
enum class SearchFilter(@androidx.annotation.StringRes val labelRes: Int) {
    Songs(R.string.search_tab_songs),
    Playlists(R.string.search_tab_playlists),
    Artists(R.string.search_tab_artists),
    Lyrics(R.string.search_tab_lyrics),
}

/**
 * 搜索独立页（0.1.20 第 11 项，取代原底部弹窗 SearchSheet）：与主页 /
 * 资料库并列的一级页。搜索框 + 类型筛选 chips（单曲/歌单/歌手/歌词）；
 * 源选择器在顶栏右侧（TokiMusicApp 的 trailing 槽，双源时显示
 * [SearchSourceButton]）。搜索机制仍走 vm.search()（400ms 防抖）——
 * 各源保持自己的机制：网易云 cloudsearch（歌词走 type=1006），QQ 走
 * CGI 搜索（0.1.20 第 12 项 QIMEI 接通）；QQ 没有歌词搜索，歌词筛选
 * 下如实提示不支持，不造假结果。
 */
@Composable
fun SearchPage(
    vm: AppViewModel,
    topPadding: androidx.compose.ui.unit.Dp = 112.dp,
    bottomPadding: androidx.compose.ui.unit.Dp = 180.dp,
    onOpenPlaylist: (Long) -> Unit,
    onOpenArtist: (Long) -> Unit,
    onOpenQqArtist: (String) -> Unit = {},
) {
    val home by vm.home.collectAsState()
    val neteaseEnabled by vm.neteaseEnabled.collectAsState()
    val qqEnabled by vm.qqEnabled.collectAsState()
    // 本轮（0124）第 19 项：≥2 个在线源开启时才需要源徽标区分。
    val bothEnabled = listOf(neteaseEnabled, qqEnabled).count { it } >= 2
    val searchSource by vm.searchSource.collectAsState()
    val playerState by vm.player.state.collectAsState()
    // 0127 第 9 条：点击 lambda 里用的文案在组合作用域先解析。
    val searchResultsContext = stringResource(R.string.search_results)
    val lyricSearchContext = stringResource(R.string.search_lyric_search)
    val qqArtistUnsupportedText = stringResource(R.string.search_qq_artist_unsupported)
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(SearchFilter.Songs) }
    LaunchedEffect(query) { delay(400); vm.search(query) }
    // 入场错峰窗口（Glasmio search morph）：共享时钟 450/0 驱动，
    // 搜索框内容 0.25–0.7 淡入、筛选 chips 0.35–0.8 错峰跟上，
    // 各带小幅上移收尾。
    val enterProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { enterProgress.animateTo(1f, TokiMotion.cirroSpring(450, 0f)) }
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        delay(300)
        runCatching { focusRequester.requestFocus() }
        keyboardController?.show()
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = topPadding + 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Column(
                Modifier.padding(horizontal = 24.dp).graphicsLayer {
                    val a = windowAlpha(enterProgress.value, 0.25f, 0.7f)
                    alpha = a
                    translationY = (1f - a) * 12.dp.toPx()
                },
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    query,
                    { query = it },
                    Modifier.fillMaxWidth().focusRequester(focusRequester),
                    placeholder = { TokiText(if (home.localMode) stringResource(R.string.search_hint_local_mode) else stringResource(R.string.search_hint)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    // 大改版 Phase A：PixelMusic DockedSearchBar 式 28dp 大圆角
                    // + 容器底色（原全胶囊描边框）。
                    shape = RoundedCornerShape(28.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = com.tokimusic.app.ui.theme.TokiGlassParams.veilAlpha),
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = com.tokimusic.app.ui.theme.TokiGlassParams.veilAlpha),
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                    ),
                    enabled = !home.localMode,
                )
                Row(
                    Modifier.graphicsLayer {
                        val a = windowAlpha(enterProgress.value, 0.35f, 0.8f)
                        alpha = a
                        translationY = (1f - a) * 12.dp.toPx()
                    },
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SearchFilter.entries.forEach { f ->
                        val selected = filter == f
                        val chipInteraction = remember { MutableInteractionSource() }
                        Box(
                            Modifier.clip(RoundedCornerShape(percent = 50))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainer.copy(alpha = com.tokimusic.app.ui.theme.TokiGlassParams.veilAlpha),
                                )
                                .clickable(interactionSource = chipInteraction, indication = null) { filter = f }
                                .pressGeneric(chipInteraction)
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            TokiText(
                                stringResource(f.labelRes),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
        if (home.localMode) {
            item {
                TokiText(
                    stringResource(R.string.search_local_mode_note),
                    Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@LazyColumn
        }
        if (home.searching) {
            item {
                TokiText(
                    stringResource(R.string.search_searching),
                    Modifier.padding(horizontal = 24.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            return@LazyColumn
        }
        if (query.isBlank()) return@LazyColumn
        when (filter) {
            SearchFilter.Songs -> {
                if (home.searchResults.isEmpty()) {
                    item { EmptyResultHint() }
                } else {
                    itemsIndexed(home.searchResults) { i, song ->
                        SongRow(
                            song,
                            onOpenArtist = onOpenArtist,
                            onLongPress = { vm.openSongActions(it) },
                            showSourceBadge = bothEnabled,
                            isCurrent = song.isCurrentOf(playerState.current),
                            isPlaying = playerState.isPlaying,
                            trailingAction = {
                                Box(
                                    Modifier.size(40.dp).clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainer)
                                        .clickable { vm.play(home.searchResults, i, searchResultsContext) },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.common_play), modifier = Modifier.size(24.dp))
                                }
                            },
                        ) { vm.play(home.searchResults, i, searchResultsContext) }
                    }
                }
            }
            SearchFilter.Playlists -> {
                if (home.searchPlaylists.isEmpty()) {
                    item { EmptyResultHint() }
                } else {
                    item {
                        LazyRow(
                            Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(horizontal = 24.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(home.searchPlaylists) { playlist ->
                                PlaylistCard(playlist, showSourceBadge = bothEnabled) { onOpenPlaylist(playlist.id) }
                            }
                        }
                    }
                }
            }
            SearchFilter.Artists -> {
                if (home.searchArtists.isEmpty() && home.searchQqArtists.isEmpty()) {
                    item { EmptyResultHint() }
                }
                items(home.searchArtists) { artist ->
                    val rowInteraction = remember { MutableInteractionSource() }
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable(interactionSource = rowInteraction, indication = null) { onOpenArtist(artist.id) }
                            .pressDim(rowInteraction)
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Avatar(artist.picUrl, size = 48)
                        TokiText(artist.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(artist.name), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (bothEnabled) SourceBadge(MusicSource.NETEASE, size = 20)
                    }
                }
                items(home.searchQqArtists) { artist ->
                    val rowInteraction = remember { MutableInteractionSource() }
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable(interactionSource = rowInteraction, indication = null) {
                                if (artist.mid.isNotBlank()) onOpenQqArtist(artist.mid)
                                else vm.showMessage(qqArtistUnsupportedText)
                            }
                            .pressDim(rowInteraction)
                            .padding(horizontal = 24.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Avatar(artist.picUrl, size = 48)
                        TokiText(artist.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(artist.name), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (bothEnabled) SourceBadge(MusicSource.QQ, size = 20)
                    }
                }
            }
            SearchFilter.Lyrics -> {
                if (searchSource == MusicSource.QQ) {
                    item {
                        TokiText(
                            stringResource(R.string.search_qq_lyrics_unsupported),
                            Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else if (home.searchLyricResults.isEmpty()) {
                    item { EmptyResultHint() }
                } else {
                    itemsIndexed(home.searchLyricResults) { i, song ->
                        SongRow(
                            song,
                            onOpenArtist = onOpenArtist,
                            onLongPress = { vm.openSongActions(it) },
                            showSourceBadge = bothEnabled,
                            isCurrent = song.isCurrentOf(playerState.current),
                            isPlaying = playerState.isPlaying,
                        ) { vm.play(home.searchLyricResults, i, lyricSearchContext) }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyResultHint() {
    TokiText(
        stringResource(R.string.search_no_results),
        Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/**
 * 40dp 圆形源图标（搜索源切换）：选中 = 源品牌色实底 + 白色源标，
 * 未选 = 容器色 + 半透明源标。0.1.20 第 11 项起放在搜索页顶栏右侧
 * （TokiMusicApp trailing 槽），双源都开时才出现。
 */
@Composable
fun SearchSourceButton(source: MusicSource, selected: Boolean, onClick: () -> Unit) {
    val tint = sourceBadgeBackground(source)
    val iconRes = when (source) {
        MusicSource.NETEASE -> R.drawable.ic_source_netease
        MusicSource.QQ -> R.drawable.ic_source_qq
        MusicSource.YOUTUBEMUSIC -> R.drawable.ic_local_music
        MusicSource.LOCAL -> R.drawable.ic_local_music
    }
    val label = when (source) {
        MusicSource.NETEASE -> "NeteaseMusic"
        MusicSource.QQ -> "QQMusic"
        MusicSource.YOUTUBEMUSIC -> "YouTubeMusic"
        MusicSource.LOCAL -> "Device"
    }
    Box(
        Modifier.size(40.dp).clip(CircleShape)
            .background(if (selected) tint else MaterialTheme.colorScheme.surfaceContainer)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(iconRes),
            contentDescription = stringResource(R.string.search_with_source, label),
            tint = if (selected) Color.White else tint.copy(alpha = 0.5f),
            modifier = Modifier.size(24.dp),
        )
    }
}
