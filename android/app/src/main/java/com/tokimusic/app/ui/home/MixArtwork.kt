package com.tokimusic.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.material3.Card
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.player.DetailPlayButtonState
import com.tokimusic.app.player.PlayMode
import com.tokimusic.app.player.detailPlayButtonState
import com.tokimusic.app.player.nextModeAfterSingleButtonTap
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.components.DetailPlayControls
import com.tokimusic.app.ui.components.DetailScaffold
import com.tokimusic.app.ui.components.DetailSongRow
import com.tokimusic.app.ui.components.DetailTitle
import com.tokimusic.app.ui.components.TokiText
import com.tokimusic.app.ui.components.formatTotalDurationMs
import com.tokimusic.app.ui.components.isCurrentOf
import com.tokimusic.app.ui.components.resolveArtistTap
import com.tokimusic.app.ui.theme.CoverColors
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.detailPagePalette

internal const val MIX_PLAYLIST_ROUTE = "mix-playlist"

@Composable
internal fun MemoryCoverCount(count: Int, modifier: Modifier = Modifier) {
    TokiText(
        count.toString(),
        modifier.clip(RoundedCornerShape(10.dp)).background(Color.Black.copy(alpha = 0.48f))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        style = MaterialTheme.typography.labelMedium,
        color = Color.White,
    )
}

@Composable
internal fun MixPlaylistCard(count: Int, onOpen: () -> Unit) {
    val title = stringResource(R.string.home_mix_title)
    val palette = rememberMixCoverColors()
    Card(
        onClick = onOpen,
        modifier = Modifier.size(140.dp).semantics { contentDescription = title },
        shape = RoundedCornerShape(20.dp),
    ) {
        Box(Modifier.fillMaxSize().background(palette.toBrush())) {
            TokiText("MIX", Modifier.align(Alignment.Center), style = MaterialTheme.typography.displaySmall, color = Color.White)
            MemoryCoverCount(count, Modifier.align(Alignment.BottomEnd).padding(12.dp))
        }
    }
}

@Composable
private fun rememberMixCoverColors(): CoverColors =
    if (LocalDarkTheme.current) CoverColors(Color(0xFF6954A0), Color(0xFF2A2048))
    else CoverColors(Color(0xFF8072B8), Color(0xFF49356F))

@Composable
internal fun MixPlaylistScreen(
    vm: AppViewModel,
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
    val likedIds by vm.likedIds.collectAsState()
    val mix = home.favoriteMix
    val songs = mix.songs
    val title = stringResource(R.string.home_mix_title)
    val coverColors = rememberMixCoverColors()
    val coverUrl = "android.resource://${LocalContext.current.packageName}/${R.drawable.toki_mix_cover}"
    val palette = detailPagePalette(coverColors, lightMode = !LocalDarkTheme.current)
    val controls = palette.controls
    val neteaseEnabled by vm.neteaseEnabled.collectAsState()
    val qqEnabled by vm.qqEnabled.collectAsState()
    val localKeys by vm.localKeys.collectAsState()
    val blocked = remember(songs, neteaseEnabled, qqEnabled, localKeys) { songs.map(vm::songBlockedLabel) }
    val playable = remember(songs, blocked) { songs.filterIndexed { index, _ -> blocked[index] == null } }
    val playing by vm.player.state.collectAsState()
    val playMode by vm.player.playMode.collectAsState()
    val sourceKey = "mix:liked"
    val buttonState = detailPlayButtonState(playing.sourceKey, sourceKey, playing.isPlaying, playing.queue.isEmpty())
    LaunchedEffect(coverColors) { onCoverColors(coverColors) }
    var expandedIndex by remember(songs) { mutableStateOf<Int?>(null) }

        DetailScaffold(
            coverUrl = coverUrl,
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
                if (songs.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    val basis = when (mix.basis) {
                        FavoriteMixBasis.Genre -> stringResource(R.string.home_mix_genre_basis, mix.genre.orEmpty())
                        FavoriteMixBasis.Artist -> stringResource(R.string.home_mix_artist_basis)
                        FavoriteMixBasis.Track -> stringResource(R.string.home_mix_track_basis)
                    }
                    TokiText(basis, style = MaterialTheme.typography.bodyMedium, color = controls.titleDim)
                }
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
