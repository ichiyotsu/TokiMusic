package com.tokimusic.app.ui.explore

import com.tokimusic.app.ui.components.OverflowFadeRow
import com.tokimusic.app.ui.components.FloatingHeaderGeometry
import com.tokimusic.app.ui.components.SongRow
import com.tokimusic.app.ui.components.resolveArtistTapAt
import com.tokimusic.app.ui.home.MixPlaylistCard
import com.tokimusic.app.ui.home.memoryArtworkUrls

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.snapshotFlow
import com.tokimusic.app.ui.theme.LocalReduceMotion
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import io.github.ichiyotsu.codesign.blur.CodesignPullToRefresh
import com.tokimusic.app.ui.components.tokiRefreshLabels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.data.model.Playlist
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Song
import com.tokimusic.app.player.Retrospective
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.components.DiscoveryPlaylistRow
import com.tokimusic.app.ui.components.DiscoveryPlaylistRows
import com.tokimusic.app.ui.components.DiscoveryRelaxMixRow
import com.tokimusic.app.ui.components.DiscoverySectionHeader
import com.tokimusic.app.ui.components.DiscoveryTrackRow
import com.tokimusic.app.ui.components.DiscoveryTrackTwoRows
import com.tokimusic.app.ui.components.TokiFloatingFilterChip
import com.tokimusic.app.ui.theme.ProvideCodesignBackdrop
import com.tokimusic.app.ui.theme.recordCodesignPage
import com.tokimusic.app.ui.theme.TokiChromeProgressiveTopBar
import io.github.ichiyotsu.codesign.blur.rememberCodesignBackdrop
import com.tokimusic.app.ui.components.TokiText
import com.tokimusic.app.ui.home.MemoryFeatureCard
import com.tokimusic.app.ui.home.monthCoverTitle
import com.tokimusic.app.ui.home.NewSongsGrid
import com.tokimusic.app.ui.home.NewSongsSourceLabel
import com.tokimusic.app.ui.home.interleavePlaylists
import com.tokimusic.app.ui.theme.tokiPageColor
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

internal enum class ExploreMood(val key: String, val label: Int, val keywords: List<String>) {
    Commute("commute", R.string.explore_mood_commute, listOf("通勤", "commute", "commuting")),
    Energy("energy", R.string.explore_mood_energy, listOf("焕活能量", "煥活能量", "运动", "運動", "workout", "energy")),
    Relax("relax", R.string.explore_mood_relax, listOf("休闲放松", "休閒放鬆", "放松", "放鬆", "relax", "chill out", "chill mix", "chillout")),
}

/** Never guess mood from an artist, genre, country or cover. Only explicit playlist metadata. */
internal fun matchesPlaylistTheme(playlist: Playlist, keywords: List<String>): Boolean {
    val label = playlist.name + " " + playlist.description
    return keywords.any { label.contains(it, ignoreCase = true) }
}

/** Standard recommendations follow the same source partition as new songs.
 * Never duplicate an upstream item, display a disabled provider, or relabel a foreign source. */
internal fun recommendedPlaylistsForSource(
    playlists: List<Playlist>, source: MusicSource, enabled: Boolean,
): List<Playlist> = if (enabled) playlists.filter { it.source == source }.distinctBy { it.id } else emptyList()

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun ExploreScreen(
    vm: AppViewModel,
    topPadding: Dp,
    bottomPadding: Dp,
    onOpenPlaylist: (Long) -> Unit,
    onOpenMix: () -> Unit,
    savedSelection: String,
    onSelectFilter: (String) -> Unit,
    heroSharedScope: SharedTransitionScope? = null,
    heroVisibilityScope: AnimatedVisibilityScope? = null,
    onOpenArtist: (Long) -> Unit = {},
    onOpenQqArtist: (String) -> Unit = {},
    pad: Boolean = false,
    onFloatingChromeBottom: (Dp) -> Unit = {},
) {
    val home by vm.home.collectAsState()
    val neteaseEnabled by vm.neteaseEnabled.collectAsState()
    val qqEnabled by vm.qqEnabled.collectAsState()
    val bothEnabled = neteaseEnabled && qqEnabled
    val allPlaylists = interleavePlaylists(
        if (neteaseEnabled) home.playlistsFull.ifEmpty { home.playlists } else emptyList(),
        if (qqEnabled) home.qqPlaylists else emptyList(),
    )
    val neteaseRecommendations = recommendedPlaylistsForSource(
        home.playlistsFull.ifEmpty { home.playlists }, MusicSource.NETEASE, neteaseEnabled,
    )
    val qqRecommendations = recommendedPlaylistsForSource(home.qqPlaylists, MusicSource.QQ, qqEnabled)
    val neteaseTracks = if (neteaseEnabled) home.newSongs else emptyList()
    val qqTracks = if (qqEnabled) home.qqNewSongs else emptyList()
    val quickTracks = (neteaseTracks + qqTracks).distinctBy { it.source to it.id }
    val seasonal = allPlaylists.filter { matchesPlaylistTheme(it, listOf("Christmas", "クリスマス", "圣诞", "聖誕")) }
    val options = buildList<Pair<String, Int>> {
        if (neteaseEnabled || qqEnabled) add("music" to R.string.explore_music)
        add("memory" to R.string.home_music_memory)
        ExploreMood.entries.forEach { mood ->
            if (allPlaylists.any { matchesPlaylistTheme(it, mood.keywords) }) add(mood.key to mood.label)
        }
        if (seasonal.isNotEmpty()) add("seasonal" to R.string.explore_christmas)
    }
    val selection = savedSelection.takeIf { chosen -> options.any { it.first == chosen } } ?: options.first().first
    LaunchedEffect(selection, savedSelection) {
        if (selection != savedSelection) onSelectFilter(selection)
    }
    val playContext = stringResource(R.string.explore_quick_picks)
    val selectedMood = ExploreMood.entries.firstOrNull { it.key == selection }
    val filteredPlaylists = selectedMood?.let { mood -> allPlaylists.filter { matchesPlaylistTheme(it, mood.keywords) } } ?: allPlaylists
    // Only tracks returned by explicitly matched source playlists are eligible.
    // Bound preview requests, and cancel immediately when the filter changes.
    val relaxSeeds = if (selectedMood == ExploreMood.Relax) filteredPlaylists.take(3) else emptyList()
    val relaxDetails by produceState<Map<Long, List<Song>>>(emptyMap(), relaxSeeds) {
        value = emptyMap()
        for (playlist in relaxSeeds) {
            val tracks = try {
                vm.playlistDetail(playlist.id).second.filter { it.source == playlist.source }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                emptyList()
            }
            value = value + (playlist.id to tracks)
        }
    }
    val relaxTracks = relaxSeeds.flatMap { relaxDetails[it.id].orEmpty() }.distinctBy { it.source to it.id }.take(20)
    var rankRefresh by remember { mutableStateOf(0) }
    val memorySelected = selection == "memory"
    val memories = rememberMemorySections(vm, memorySelected, rankRefresh)
    Box(Modifier.fillMaxSize()) {
            // The filters occupy a stable floating band under the existing safe-area title.
            // Reserve their measured height only at the top of the scrolling list; subsequent
            // content is allowed to travel beneath the individual Codesign glass capsules.
            val density = LocalDensity.current
            var filterHeight by remember { mutableStateOf(48.dp) }
            LaunchedEffect(topPadding, filterHeight) { onFloatingChromeBottom(topPadding + FloatingHeaderGeometry.secondaryGapDp.dp + filterHeight) }
            // Sample only the sibling scrolling list: the root's hazeSource also
            // contains this filter row and therefore cannot frost its own descendants.
            val filterHaze = rememberHazeState()
            val filterBackdrop = rememberCodesignBackdrop()
            ProvideCodesignBackdrop(filterHaze, filterBackdrop) {
            val listState = rememberLazyListState()
            LaunchedEffect(selection) { listState.scrollToItem(0) }
            val reduceMotion = LocalReduceMotion.current
            var filterVisible by remember { mutableStateOf(true) }
            LaunchedEffect(listState, reduceMotion) {
                filterVisible = true
                if (!reduceMotion) snapshotFlow {
                    listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
                }.drop(1).collectLatest {
                    // Actual vertical displacement only; pointer down or horizontal rows do not hide it.
                    filterVisible = false
                    delay(160L)
                    filterVisible = true
                }
            }
            val occupied = topPadding + FloatingHeaderGeometry.secondaryGapDp.dp + filterHeight
            val bodyTop = occupied + 26.dp
            // Only the scrolling body moves. Native refresh gestures never
            // consume normal list scroll while an operation is in flight.
            // Memory and music use distinct gesture instances across a tab change.
            androidx.compose.runtime.key(memorySelected) {
            CodesignPullToRefresh(
                isRefreshing = if (memorySelected) memories.rankingRefreshing
                    else home.isPullRefreshing,
                onRefresh = {
                    if (memorySelected) {
                        if (!memories.rankingRefreshing) rankRefresh++
                    } else if (!vm.home.value.isPullRefreshing) {
                        vm.refreshHome()
                    }
                },
                labels = tokiRefreshLabels(),
                bodyContentTop = bodyTop,
                chromeBottom = occupied,
                reduceMotion = reduceMotion,
                modifier = Modifier.fillMaxSize(),
            ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize().hazeSource(filterHaze).recordCodesignPage(filterBackdrop).background(tokiPageColor()),
                state = listState,
                contentPadding = PaddingValues(top = bodyTop, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(26.dp),
            ) {
                    val hasContent = quickTracks.isNotEmpty() || allPlaylists.isNotEmpty()
                    if (!memorySelected && home.loading && !hasContent) {
                        item { Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
                    } else if (!memorySelected && home.error && !hasContent) {
                        item {
                            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                TokiText(stringResource(R.string.common_check_network_retry), style = MaterialTheme.typography.bodyMedium)
                                FilledTonalButton(onClick = { vm.refreshHome() }) { TokiText(stringResource(R.string.common_retry)) }
                            }
                        }
                    }
                    if (selectedMood == ExploreMood.Relax && relaxTracks.isNotEmpty()) {
                        item(key = "relax-quick") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                DiscoverySectionHeader(stringResource(R.string.explore_quick_picks))
                                DiscoveryTrackRow(relaxTracks, pad, showSourceBadge = bothEnabled) {
                                    vm.play(relaxTracks, it, playContext)
                                }
                            }
                        }
                    }
                    if ((selection == "music") && quickTracks.isNotEmpty()) {
                        item(key = "explore-quick") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                DiscoverySectionHeader(stringResource(R.string.explore_quick_picks))
                                DiscoveryTrackRow(quickTracks, pad, showSourceBadge = bothEnabled) { vm.play(quickTracks, it, playContext) }
                            }
                        }
                        // Full filtered view retains the existing per-source song rows and artist links.
                        item(key = "explore-track-detail") {
                          Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            DiscoverySectionHeader(stringResource(R.string.home_recommend_songs))
                            if (neteaseTracks.isNotEmpty()) {
                                NewSongsSourceLabel("NeteaseMusic"); Spacer(Modifier.height(8.dp))
                                NewSongsGrid(neteaseTracks, vm, onOpenArtist, onOpenQqArtist)
                            }
                            if (qqTracks.isNotEmpty()) {
                                Spacer(Modifier.height(12.dp)); NewSongsSourceLabel("QQMusic"); Spacer(Modifier.height(8.dp))
                                NewSongsGrid(qqTracks, vm, onOpenArtist, onOpenQqArtist)
                            }
                          }
                        }
                    }
                    if (((selection == "music") &&
                        (neteaseRecommendations.isNotEmpty() || qqRecommendations.isNotEmpty())) ||
                        (selectedMood != null && filteredPlaylists.isNotEmpty())) {
                        item(key = "explore-playlists") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                DiscoverySectionHeader(stringResource(selectedMood?.label ?: R.string.home_recommend_playlists))
                                if (selectedMood == ExploreMood.Relax) {
                                    DiscoveryRelaxMixRow(filteredPlaylists, relaxDetails, pad, bothEnabled, onOpenPlaylist)
                                } else if (selectedMood != null) {
                                    DiscoveryPlaylistRow(filteredPlaylists, pad, record = true, showSourceBadge = bothEnabled,
                                        durationProvider = { vm.recommendedPlaylistDurationMs(it) }, onOpen = onOpenPlaylist)
                                } else {
                                    if (neteaseRecommendations.isNotEmpty()) {
                                        NewSongsSourceLabel("NeteaseMusic")
                                        DiscoveryPlaylistRows(neteaseRecommendations, pad, rows = 5, fadeEdge = 24.dp,
                                            durationProvider = { vm.recommendedPlaylistDurationMs(it) }, onOpen = onOpenPlaylist)
                                    }
                                    if (qqRecommendations.isNotEmpty()) {
                                        NewSongsSourceLabel("QQMusic")
                                        DiscoveryPlaylistRows(qqRecommendations, pad, rows = 5, fadeEdge = 24.dp,
                                            durationProvider = { vm.recommendedPlaylistDurationMs(it) }, onOpen = onOpenPlaylist)
                                    }
                                }
                            }
                        }
                    }
                    if ((selection == "seasonal") && seasonal.isNotEmpty()) {
                        item(key = "explore-seasonal") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                DiscoverySectionHeader(stringResource(R.string.explore_christmas))
                                DiscoveryPlaylistRow(seasonal, pad, record = false, showSourceBadge = bothEnabled, onOpen = onOpenPlaylist)
                            }
                        }
                    }
                    if (memorySelected) memoryItems(memories, vm, pad, bothEnabled,
                        onOpenPlaylist, onOpenMix, onOpenArtist, onOpenQqArtist)
                    if (selection == "music" && !home.loading && !home.error && !hasContent) item {
                        TokiText(stringResource(R.string.explore_music_empty), Modifier.padding(horizontal = 24.dp),
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
            }
            }
            }
            // Frost only the scrolling body, below the readable floating filter controls.
            TokiChromeProgressiveTopBar(
                state = filterHaze, occupiedHeight = occupied,
                modifier = Modifier.align(Alignment.TopCenter),
            )
            Box(
                Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(top = topPadding + FloatingHeaderGeometry.secondaryGapDp.dp),
            ) {
                AnimatedVisibility(
                    visible = filterVisible,
                    enter = if (reduceMotion) EnterTransition.None else fadeIn(tween(220)),
                    exit = if (reduceMotion) ExitTransition.None else fadeOut(tween(120)),
                ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp)
                        .horizontalScroll(rememberScrollState())
                        .onSizeChanged { filterHeight = with(density) { it.height.toDp() } },
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    options.forEach { (key, label) ->
                        TokiFloatingFilterChip(
                            label = stringResource(label),
                            selected = key == selection,
                            hazeState = filterHaze,
                            onClick = { onSelectFilter(key) },
                        )
                    }
                }
                }
            }
            }
        }
}

@Composable
private fun RecentEmpty() {
    TokiText(stringResource(R.string.explore_recent_empty), Modifier.padding(horizontal = 24.dp),
        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

internal data class MemorySections(
    val rewind: List<Pair<Int, List<Song>>>,
    val mixSongs: List<Song>,
    val ranked: List<Pair<Song, Retrospective.PlayCount>>,
    val rankingRefreshing: Boolean = false,
)

/** Local-only users retain the same memory and Mix controls without any
 * network-facing Explore tab or search affordance. */
@Composable
internal fun rememberMemorySections(vm: AppViewModel, active: Boolean, rankRefresh: Int): MemorySections {
    val home by vm.home.collectAsState()
    val neteaseEnabled by vm.neteaseEnabled.collectAsState()
    val qqEnabled by vm.qqEnabled.collectAsState()
    val rewind = home.retrospectives.map { (month, songs) ->
        month to songs.filter { recentSourceVisible(it.source, neteaseEnabled, qqEnabled) }
            .map { if (it.source == MusicSource.LOCAL) it.copy(picUrl = it.picUrl.takeIf { uri -> com.tokimusic.app.data.local.isLocalMediaUri(uri) }.orEmpty()) else it }
    }.filter { it.second.isNotEmpty() }.sortedByDescending { it.first }
    val mixSongs = home.favoriteMix.songs.filter { recentSourceVisible(it.source, neteaseEnabled, qqEnabled) }
        .map { if (it.source == MusicSource.LOCAL) it.copy(picUrl = it.picUrl.takeIf { uri -> com.tokimusic.app.data.local.isLocalMediaUri(uri) }.orEmpty()) else it }

    val historyVersion by vm.player.playEventLog.changeCount.collectAsState()
    val localTracks by vm.localTracks.collectAsState()
    var timedOutRankRefresh by remember { mutableStateOf(-1) }
    val rankedResult by produceState<Pair<Int, List<Pair<Song, Retrospective.PlayCount>>>>(-1 to emptyList(),
        historyVersion, localTracks, rankRefresh, active, neteaseEnabled, qqEnabled) {
        if (!active) {
            value = rankRefresh to emptyList()
        } else try {
            value = rankRefresh to vm.cachedLifetimeRanking()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // A query error does not prove the user's playback history vanished.
            if (rankRefresh > 0 && value.first != rankRefresh && timedOutRankRefresh != rankRefresh) {
                vm.showMessage(com.tokimusic.app.data.AppStrings.getOrFallback(R.string.msg_refresh_failed, "刷新失败，请重试"))
            }
            value = rankRefresh to value.second
        }
    }
    // Independent UI deadline: a blocked local database/ContentResolver must
    // not trap the pull indicator. A later generation cancels its predecessor.
    LaunchedEffect(active, rankRefresh) {
        if (active && rankRefresh > 0 && timedOutRankRefresh != rankRefresh) {
            val completed = withTimeoutOrNull(8_000) {
                snapshotFlow { rankedResult.first }.first { it == rankRefresh }
                true
            } ?: false
            if (!completed) {
                timedOutRankRefresh = rankRefresh
                vm.showMessage(com.tokimusic.app.data.AppStrings.getOrFallback(R.string.msg_refresh_failed, "刷新失败，请重试"))
            }
        }
    }
    val ranked = rankedResult.second.filter { (song, _) ->
        recentSourceVisible(song.source, neteaseEnabled, qqEnabled) && vm.songBlockedLabel(song) == null
    }
    return MemorySections(rewind, mixSongs, ranked,
        rankingRefreshing = active && rankRefresh > 0 &&
            rankedResult.first != rankRefresh && timedOutRankRefresh != rankRefresh)
}

internal fun LazyListScope.memoryItems(
    memories: MemorySections,
    vm: AppViewModel,
    pad: Boolean,
    bothEnabled: Boolean,
    onOpenPlaylist: (Long) -> Unit,
    onOpenMix: () -> Unit,
    onOpenArtist: (Long) -> Unit,
    onOpenQqArtist: (String) -> Unit,
) {
    val (rewind, mixSongs, ranked) = memories
    item(key = "explore-memory") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DiscoverySectionHeader(stringResource(R.string.home_music_memory))
            // Mix and monthly memories share one RecordPlaylistCard geometry.
            OverflowFadeRow(contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                item(key = "mix") {
                    MixPlaylistCard(mixSongs.size, onOpenMix, pad,
                        artworkUrls = memoryArtworkUrls(mixSongs))
                }
                items(rewind, key = { it.first }) { (month, tracks) ->
                    MemoryFeatureCard(
                        monthCoverTitle(month),
                        Retrospective.coverColors(month, com.tokimusic.app.ui.theme.LocalDarkTheme.current),
                        tracks.size, { onOpenPlaylist(Retrospective.playlistId(month)) },
                        description = stringResource(R.string.msg_retrospective_name, Retrospective.monthOf(month)),
                        cardWidth = if (pad) 200.dp else 174.dp,
                        duration = tracks.takeIf { it.all { song -> song.durationMs > 0 } }?.sumOf { it.durationMs },
                        artworkUrls = memoryArtworkUrls(tracks),
                    )
                }
            }
            if (rewind.isEmpty()) TokiText(stringResource(R.string.home_music_memory_empty),
                Modifier.padding(horizontal = 24.dp), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    item(key = "explore-ranked-heading") {
        DiscoverySectionHeader(stringResource(R.string.explore_rank_top10))
    }
    if (ranked.isEmpty()) item(key = "explore-rank-empty") {
        RecentEmpty()
    } else items(ranked, key = { (song, _) -> "${song.source}:${song.id}" }) { (song, count) ->
        val label = stringResource(R.string.explore_rank_top10)
        val index = ranked.indexOfFirst { it.first.source == song.source && it.first.id == song.id }
        SongRow(song, index = index,
            trailingText = stringResource(R.string.stats_play_times, count.plays),
            showSourceBadge = bothEnabled,
            onOpenArtistAt = { resolveArtistTapAt(song, it, onOpenArtist, onOpenQqArtist) },
            onLongPress = { vm.openSongActions(it) }) {
            if (index >= 0) vm.play(ranked.map { it.first }, index, label)
        }
    }
}
