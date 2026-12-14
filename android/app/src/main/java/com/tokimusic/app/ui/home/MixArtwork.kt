package com.tokimusic.app.ui.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.data.model.Playlist
import com.tokimusic.app.data.model.Song
import com.tokimusic.app.player.DetailPlayButtonState
import com.tokimusic.app.player.PlayMode
import com.tokimusic.app.player.detailPlayButtonState
import com.tokimusic.app.player.nextModeAfterSingleButtonTap
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.MixKind
import com.tokimusic.app.ui.MixPlaylist
import com.tokimusic.app.ui.components.DetailPlayControls
import com.tokimusic.app.ui.components.DetailScaffold
import com.tokimusic.app.ui.components.DetailSongRow
import com.tokimusic.app.ui.components.DetailTitle
import com.tokimusic.app.ui.components.PlaylistCard
import com.tokimusic.app.ui.components.TokiText
import com.tokimusic.app.ui.components.formatTotalDurationMs
import com.tokimusic.app.ui.components.isCurrentOf
import com.tokimusic.app.ui.components.resolveArtistTap
import com.tokimusic.app.ui.theme.CoverColors
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.theme.detailPagePalette
import com.tokimusic.app.ui.theme.rememberCoverColors

internal enum class MixPlaylistTab { Frequent, Liked }

internal const val MIX_PLAYLIST_ROUTE = "mix-playlist"

internal fun mixPlaylistSongs(
    mixes: List<MixPlaylist>,
    liked: List<Song>,
    tab: MixPlaylistTab,
): List<Song> = when (tab) {
    MixPlaylistTab.Frequent -> mixes.firstOrNull { it.kind == MixKind.Frequent }?.songs.orEmpty()
    MixPlaylistTab.Liked -> liked
}.distinctBy { it.source to it.id }.take(30)

private fun List<Song>.mixCover(): String =
    firstOrNull { it.picUrl.isNotBlank() }?.picUrl.orEmpty()

internal fun mixPlaylistEntry(mixes: List<MixPlaylist>, liked: List<Song>, title: String): Playlist {
    val available = MixPlaylistTab.entries.flatMap { mixPlaylistSongs(mixes, liked, it) }
        .distinctBy { it.source to it.id }
    return Playlist(id = Long.MIN_VALUE, name = title, coverUrl = available.mixCover(), trackCount = available.size)
}

/** One ordinary playlist tile even if listening history is still empty. */
@Composable
internal fun MixPlaylistCard(mixes: List<MixPlaylist>, liked: List<Song>, onOpen: () -> Unit) {
    val title = stringResource(R.string.home_mix_title)
    val entry = remember(mixes, liked, title) { mixPlaylistEntry(mixes, liked, title) }
    Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp)) {
        PlaylistCard(
            playlist = entry,
            emptyArtwork = {
                Box(
                    Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.QueueMusic, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            },
            onClick = onOpen,
        )
    }
}

/** The main detail route shows these buttons only until its floating title takes over. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MixPlaylistSelector(tab: MixPlaylistTab, visible: Boolean, onChange: (MixPlaylistTab) -> Unit) {
    AnimatedVisibility(visible, enter = fadeIn(TokiMotion.fade()), exit = fadeOut(TokiMotion.fade())) {
        SingleChoiceSegmentedButtonRow {
            MixPlaylistTab.entries.forEachIndexed { index, option ->
                SegmentedButton(
                    selected = option == tab,
                    onClick = { onChange(option) },
                    shape = SegmentedButtonDefaults.itemShape(index, MixPlaylistTab.entries.size),
                    icon = {},
                ) {
                    TokiText(
                        stringResource(
                            if (option == MixPlaylistTab.Frequent) R.string.home_mix_frequent_filter
                            else R.string.home_mix_liked_filter,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal fun MixPlaylistScreen(
    vm: AppViewModel,
    tab: MixPlaylistTab,
    topPadding: Dp,
    bottomPadding: Dp,
    pad: Boolean,
    onHeaderVisible: (Boolean) -> Unit,
    onCoverColors: (CoverColors) -> Unit,
    onScrolledChange: (Boolean) -> Unit,
    onOpenArtist: (Long) -> Unit,
    onOpenQqArtist: (String) -> Unit,
) {
    val home by vm.home.collectAsState()
    // Do not use the cached Mix preview for likes: an unlike or same-count replacement
    // should update this already-open playlist and eventually reach the honest empty state.
    val likedSongs by vm.likedSongs.collectAsState()
    val likedIds by vm.likedIds.collectAsState()
    val songs = remember(home.mixes, likedSongs, tab) { mixPlaylistSongs(home.mixes, likedSongs, tab) }
    val title = stringResource(R.string.home_mix_title)
    val cover = songs.mixCover()
    val coverColors = rememberCoverColors(tab.ordinal.toLong(), cover)
    val palette = detailPagePalette(coverColors, lightMode = !LocalDarkTheme.current)
    val controls = palette.controls
    val neteaseEnabled by vm.neteaseEnabled.collectAsState()
    val qqEnabled by vm.qqEnabled.collectAsState()
    val localKeys by vm.localKeys.collectAsState()
    val blocked = remember(songs, neteaseEnabled, qqEnabled, localKeys) { songs.map(vm::songBlockedLabel) }
    val playable = remember(songs, blocked) { songs.filterIndexed { index, _ -> blocked[index] == null } }
    val playing by vm.player.state.collectAsState()
    val playMode by vm.player.playMode.collectAsState()
    val sourceKey = "mix:${tab.name.lowercase()}"
    val buttonState = detailPlayButtonState(playing.sourceKey, sourceKey, playing.isPlaying, playing.queue.isEmpty())
    LaunchedEffect(coverColors) { onCoverColors(coverColors) }
    var expandedIndex by remember(tab, songs) { mutableStateOf<Int?>(null) }

    // Starting the other tab at its cover prevents a short/empty list adopting a stale
    // scroll position and immediately hiding the selector.
    key(tab) {
        DetailScaffold(
            coverUrl = cover,
            coverName = title,
            palette = palette,
            pad = pad,
            padListTopPadding = topPadding,
            bottomFadeHeight = 32.dp,
            bottomPadding = bottomPadding,
            onHeaderVisible = onHeaderVisible,
            onScrolledChange = onScrolledChange,
            showFloatingTitleOnPad = true,
            onListScrolling = { expandedIndex = null },
            loadError = false,
            errorContent = {},
            titleBlock = {
                DetailTitle(title, controls.title)
                if (playable.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    DetailPlayControls(
                        playMode = playMode,
                        modeButtonBg = controls.containerStrong,
                        modeIconTint = controls.onContainer,
                        playButtonBg = controls.accent,
                        playIconTint = controls.accentOn,
                        buttonState = buttonState,
                        onPlayAll = {
                            if (buttonState == DetailPlayButtonState.Play) {
                                vm.player.setPlayMode(PlayMode.Sequential)
                                vm.play(playable, 0, title, sourceKey)
                            } else {
                                vm.player.toggle()
                            }
                        },
                        onToggleMode = { vm.player.setPlayMode(nextModeAfterSingleButtonTap(playMode)) },
                    )
                    Spacer(Modifier.height(12.dp))
                }
                TokiText(
                    stringResource(R.string.playlist_count_duration, songs.size, formatTotalDurationMs(songs.sumOf { it.durationMs })),
                    style = MaterialTheme.typography.bodyMedium,
                    color = controls.titleDim,
                )
            },
            listContent = {
                if (songs.isEmpty()) {
                    item {
                        TokiText(
                            stringResource(R.string.common_no_songs),
                            Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = controls.titleDim,
                        )
                    }
                }
                itemsIndexed(songs, key = { _, song -> "${song.source}:${song.id}" }) { i, song ->
                    DetailSongRow(
                        song, i, songs.size,
                        rowBackground = coverColors.onCoverButtonBg(),
                        onOpenArtist = { resolveArtistTap(listOf(song), it, onOpenArtist, onOpenQqArtist) },
                        onLongPress = { expandedIndex = if (expandedIndex == i) null else i },
                        dimmed = blocked[i] != null,
                        dimmedLabel = blocked[i],
                        expanded = expandedIndex == i,
                        liked = song.id in likedIds,
                        isCurrent = song.isCurrentOf(playing.current),
                        isPlaying = playing.isPlaying,
                        theme = controls,
                        onPlayNext = { vm.playNext(song); expandedIndex = null },
                        onToggleLike = { vm.toggleLike(song.id) },
                        onMore = { expandedIndex = null; vm.openSongActions(song) },
                        onClick = {
                            val wasExpanded = expandedIndex == i
                            expandedIndex = null
                            if (!wasExpanded) {
                                val index = playable.indexOf(song)
                                if (index >= 0) vm.play(playable, index, title, sourceKey)
                            }
                        },
                    )
                }
            },
        )
    }
}
