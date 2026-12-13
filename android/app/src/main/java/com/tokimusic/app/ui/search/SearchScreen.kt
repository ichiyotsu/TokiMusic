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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.theme.windowAlpha
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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

private fun SearchFilter.icon(): ImageVector = when (this) {
    SearchFilter.Songs -> Icons.Rounded.MusicNote
    SearchFilter.Playlists -> Icons.Rounded.QueueMusic
    SearchFilter.Artists -> Icons.Rounded.Person
    SearchFilter.Lyrics -> Icons.Rounded.Lyrics
}

/**
 * 搜索独立页（0.1.20 第 11 项，取代原底部弹窗 SearchSheet）：与主页 /
 * 资料库并列的一级页。源选择器在顶栏右侧（TokiMusicApp 的 trailing
 * 槽，双源时显示 [SearchSourceButton]）。搜索机制仍走 vm.search()
 * （400ms 防抖）——各源保持自己的机制：网易云 cloudsearch（歌词走
 * type=1006），QQ 走 CGI 搜索（0.1.20 第 12 项 QIMEI 接通）；QQ 没有
 * 歌词搜索，歌词筛选下如实提示不支持，不造假结果。
 *
 * 2026-12-13 第 15 项按图二排版重设：底部悬浮搜索胶囊输入框
 * （放大镜 + 输入 + 右侧清除钮，无语音识别不放麦克风）+ 胶囊
 * 右侧独立圆形关闭钮，悬浮跟随键盘（ime 上方 / 底栏上方取高）；
 * 上方卡片区（圆角卡、分组行、分隔线）：空输入时「建议」卡
 * （四类筛选分组行，点选切换——无搜索历史数据不造历史行），
 * 有输入时筛选 chips + 结果卡。玻璃走底栏同款配方（调用方传
 * barGlass），Pad 内容宽封顶 640dp 居中。
 */
@Composable
fun SearchPage(
    vm: AppViewModel,
    topPadding: androidx.compose.ui.unit.Dp = 112.dp,
    bottomPadding: androidx.compose.ui.unit.Dp = 180.dp,
    glass: Modifier = Modifier,
    onClose: () -> Unit = {},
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
    // 搜索胶囊内容 0.25–0.7 淡入、筛选 chips 0.35–0.8 错峰跟上，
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
    val density = LocalDensity.current
    val imeBottomDp = with(density) { WindowInsets.ime.getBottom(density).toDp() }
    // 胶囊悬浮位：键盘打开贴键盘上方，关闭时停底栏/占位上方。
    val capsuleBottom = maxOf(imeBottomDp, bottomPadding) + 12.dp
    val cardColor = MaterialTheme.colorScheme.surfaceContainer
        .copy(alpha = com.tokimusic.app.ui.theme.TokiGlassParams.veilAlpha)
    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = topPadding + 12.dp,
                bottom = capsuleBottom + 72.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (query.isNotBlank() && !home.localMode) {
                item {
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Row(
                            Modifier.widthIn(max = 640.dp).fillMaxWidth()
                                .padding(horizontal = 24.dp)
                                .graphicsLayer {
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
                                            else cardColor,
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
            }
            when {
                home.localMode -> item {
                    SearchCard(cardColor) {
                        TokiText(
                            stringResource(R.string.search_local_mode_note),
                            Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                query.isBlank() -> item {
                    Column(
                        Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        TokiText(
                            stringResource(R.string.search_suggestions),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
                                .padding(horizontal = 24.dp),
                        )
                        Spacer(Modifier.height(12.dp))
                        SearchCard(cardColor) {
                            SearchFilter.entries.forEachIndexed { index, f ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        Modifier.padding(start = 64.dp, end = 20.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                    )
                                }
                                val rowInteraction = remember { MutableInteractionSource() }
                                Row(
                                    Modifier.fillMaxWidth()
                                        .clickable(interactionSource = rowInteraction, indication = null) { filter = f }
                                        .pressDim(rowInteraction)
                                        .padding(horizontal = 20.dp, vertical = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    Icon(
                                        f.icon(),
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(28.dp),
                                    )
                                    TokiText(
                                        stringResource(f.labelRes),
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (filter == f) {
                                        Icon(
                                            Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(24.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                home.searching -> item {
                    SearchCard(cardColor) {
                        TokiText(
                            stringResource(R.string.search_searching),
                            Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                filter == SearchFilter.Songs -> {
                    if (home.searchResults.isEmpty()) {
                        item { SearchCard(cardColor) { EmptyResultHint() } }
                    } else {
                        item {
                            SearchCard(cardColor) {
                                home.searchResults.forEachIndexed { i, song ->
                                    if (i > 0) {
                                        HorizontalDivider(
                                            Modifier.padding(start = 84.dp, end = 16.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        )
                                    }
                                    SongRow(
                                        song,
                                        horizontalPadding = 16.dp,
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
                    }
                }
                filter == SearchFilter.Playlists -> {
                    if (home.searchPlaylists.isEmpty()) {
                        item { SearchCard(cardColor) { EmptyResultHint() } }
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
                filter == SearchFilter.Artists -> {
                    if (home.searchArtists.isEmpty() && home.searchQqArtists.isEmpty()) {
                        item { SearchCard(cardColor) { EmptyResultHint() } }
                    } else {
                        item {
                            SearchCard(cardColor) {
                                var rowIndex = 0
                                home.searchArtists.forEach { artist ->
                                    if (rowIndex > 0) {
                                        HorizontalDivider(
                                            Modifier.padding(start = 84.dp, end = 16.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        )
                                    }
                                    rowIndex++
                                    val rowInteraction = remember { MutableInteractionSource() }
                                    Row(
                                        Modifier.fillMaxWidth()
                                            .clickable(interactionSource = rowInteraction, indication = null) { onOpenArtist(artist.id) }
                                            .pressDim(rowInteraction)
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Avatar(artist.picUrl, size = 48)
                                        TokiText(artist.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(artist.name), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (bothEnabled) SourceBadge(MusicSource.NETEASE, size = 20)
                                    }
                                }
                                home.searchQqArtists.forEach { artist ->
                                    if (rowIndex > 0) {
                                        HorizontalDivider(
                                            Modifier.padding(start = 84.dp, end = 16.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        )
                                    }
                                    rowIndex++
                                    val rowInteraction = remember { MutableInteractionSource() }
                                    Row(
                                        Modifier.fillMaxWidth()
                                            .clickable(interactionSource = rowInteraction, indication = null) {
                                                if (artist.mid.isNotBlank()) onOpenQqArtist(artist.mid)
                                                else vm.showMessage(qqArtistUnsupportedText)
                                            }
                                            .pressDim(rowInteraction)
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Avatar(artist.picUrl, size = 48)
                                        TokiText(artist.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium, fontFamily = com.tokimusic.app.ui.theme.fontFamilyForText(artist.name), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        if (bothEnabled) SourceBadge(MusicSource.QQ, size = 20)
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (searchSource == MusicSource.QQ) {
                        item {
                            SearchCard(cardColor) {
                                TokiText(
                                    stringResource(R.string.search_qq_lyrics_unsupported),
                                    Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else if (home.searchLyricResults.isEmpty()) {
                        item { SearchCard(cardColor) { EmptyResultHint() } }
                    } else {
                        item {
                            SearchCard(cardColor) {
                                home.searchLyricResults.forEachIndexed { i, song ->
                                    if (i > 0) {
                                        HorizontalDivider(
                                            Modifier.padding(start = 84.dp, end = 16.dp),
                                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                        )
                                    }
                                    SongRow(
                                        song,
                                        horizontalPadding = 16.dp,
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
        }
        // 底部悬浮搜索胶囊 + 独立圆形关闭钮（图二）：玻璃底
        // matchParentSize sibling、内容行定尺寸（底栏同纪律）。
        Box(
            Modifier.align(Alignment.BottomCenter)
                .padding(bottom = capsuleBottom)
                .graphicsLayer {
                    val a = windowAlpha(enterProgress.value, 0.25f, 0.7f)
                    alpha = a
                    translationY = (1f - a) * 12.dp.toPx()
                },
            contentAlignment = Alignment.Center,
        ) {
            Row(
                Modifier.widthIn(max = 640.dp).fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(Modifier.weight(1f)) {
                    Box(
                        Modifier.matchParentSize()
                            .clip(RoundedCornerShape(percent = 50))
                            .then(glass),
                    )
                    Row(
                        Modifier.fillMaxWidth().height(56.dp)
                            .padding(start = 20.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(24.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Box(Modifier.weight(1f)) {
                            if (query.isEmpty()) {
                                TokiText(
                                    stringResource(
                                        if (home.localMode) R.string.search_hint_local_mode
                                        else R.string.search_hint,
                                    ),
                                    style = TextStyle(fontSize = 17.sp),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                                singleLine = true,
                                enabled = !home.localMode,
                                textStyle = TextStyle(
                                    fontSize = 17.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            )
                        }
                        if (query.isNotEmpty()) {
                            Box(
                                Modifier.size(40.dp).clip(CircleShape)
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null,
                                    ) { query = "" },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.search_clear),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
                Box(Modifier.size(56.dp)) {
                    Box(
                        Modifier.matchParentSize()
                            .clip(CircleShape)
                            .then(glass),
                    )
                    Box(
                        Modifier.size(56.dp).clip(CircleShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                            ) { onClose() },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.search_close),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(28.dp),
                        )
                    }
                }
            }
        }
    }
}

/** 图二卡片区：圆角大卡（宽封顶居中、veil 底），内部分组行 + 分隔线。 */
@Composable
private fun SearchCard(color: Color, content: @Composable () -> Unit) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 640.dp).fillMaxWidth()
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(color)
                .padding(vertical = 8.dp),
        ) {
            content()
        }
    }
}

@Composable
private fun EmptyResultHint() {
    TokiText(
        stringResource(R.string.search_no_results),
        Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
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
