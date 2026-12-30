package com.tokimusic.app.ui.explore

import com.tokimusic.app.ui.components.OverflowFadeRow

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
import kotlinx.coroutines.delay
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import kotlinx.coroutines.CancellationException
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.tokimusic.app.ui.theme.TokiChromeProgressiveBar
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
    onOpenRecentPlaylist: (Long) -> Unit,
    heroSharedScope: SharedTransitionScope? = null,
    heroVisibilityScope: AnimatedVisibilityScope? = null,
    onOpenArtist: (Long) -> Unit = {},
    onOpenQqArtist: (String) -> Unit = {},
    pad: Boolean = false,
    onFloatingChromeBottom: (Dp) -> Unit = {},
) {
    val home by vm.home.collectAsState()
    val profile by vm.profile.collectAsState()
    val myPlaylists by vm.myPlaylists.collectAsState()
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
    val rewind = home.retrospectives.filter { it.second.isNotEmpty() }
    val seasonal = allPlaylists.filter { matchesPlaylistTheme(it, listOf("Christmas", "クリスマス", "圣诞", "聖誕")) }
    val options = buildList<Pair<String, Int>> {
        add(EXPLORE_RECENT to R.string.explore_filter_recent)
        ExploreMood.entries.forEach { mood ->
            if (allPlaylists.any { matchesPlaylistTheme(it, mood.keywords) }) add(mood.key to mood.label)
        }
        if (quickTracks.isNotEmpty()) add("tracks" to R.string.home_recommend_songs)
        if (neteaseRecommendations.isNotEmpty() || qqRecommendations.isNotEmpty()) add("playlists" to R.string.home_recommend_playlists)
        if (rewind.isNotEmpty()) add("memory" to R.string.home_music_memory)
        if (seasonal.isNotEmpty()) add("seasonal" to R.string.explore_christmas)
        if (myPlaylists.isNotEmpty()) add("recent" to R.string.library_recently_added)
    }
    var selection by rememberSaveable { mutableStateOf(EXPLORE_RECENT) }
    LaunchedEffect(options) {
        if (options.none { it.first == selection }) selection = EXPLORE_RECENT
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
    val historyVersion by vm.player.playEventLog.changeCount.collectAsState()
    val localTracks by vm.localTracks.collectAsState()
    val visitedPlaylists by vm.recentExplorePlaylists.collectAsState()
    var recentRefresh by remember { mutableStateOf(0) }
    val recentSongsRaw by produceState<List<Song>>(emptyList(), historyVersion, localTracks, recentRefresh, selection, neteaseEnabled, qqEnabled) {
        value = if (selection == EXPLORE_RECENT) try {
            vm.cachedExploreRecentSongs()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) { emptyList() } else emptyList()
    }
    // Gate during composition too, so a source switch never renders stale
    // disabled-provider metadata while an asynchronous history read completes.
    val recentSongs = recentSongsRaw.filter {
        recentSourceVisible(it.source, neteaseEnabled, qqEnabled) && vm.songBlockedLabel(it) == null
    }.map { if (it.source == MusicSource.LOCAL)
        it.copy(picUrl = it.picUrl.takeIf { uri -> com.tokimusic.app.data.local.isLocalMediaUri(uri) }.orEmpty()) else it }
    // The registry preserves insertion order. Reversing it gives newest additions
    // without guessing dates from media names or arbitrary remote playlist order.
    val recentAdded = remember(localTracks) {
        vm.localTrackSongs().asReversed().distinctBy { it.sourceId }.take(40)
            .map { it.copy(picUrl = it.picUrl.takeIf { uri -> com.tokimusic.app.data.local.isLocalMediaUri(uri) }.orEmpty()) }
    }
    val recentPlaylists = visitedPlaylists.filter { recentSourceVisible(it.source, neteaseEnabled, qqEnabled) }
        .map { if (it.source == MusicSource.LOCAL)
            it.copy(coverUrl = it.coverUrl.takeIf { uri -> com.tokimusic.app.data.local.isLocalMediaUri(uri) }.orEmpty()) else it }
    val recentSelected = selection == EXPLORE_RECENT
    val pullState = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = !recentSelected && home.isPullRefreshing,
        onRefresh = { if (recentSelected) recentRefresh++ else vm.refreshHome() }, state = pullState,
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(Modifier.fillMaxSize()) {
            // The filters occupy a stable floating band under the existing safe-area title.
            // Reserve their measured height only at the top of the scrolling list; subsequent
            // content is allowed to travel beneath the individual Codesign glass capsules.
            val density = LocalDensity.current
            var filterHeight by remember { mutableStateOf(48.dp) }
            LaunchedEffect(topPadding, filterHeight) { onFloatingChromeBottom(topPadding + 8.dp + filterHeight) }
            // Sample only the sibling scrolling list: the root's hazeSource also
            // contains this filter row and therefore cannot frost its own descendants.
            val filterHaze = rememberHazeState()
            val filterBackdrop = rememberCodesignBackdrop()
            ProvideCodesignBackdrop(filterHaze, filterBackdrop) {
            val listState = rememberLazyListState()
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
            LazyColumn(
                modifier = Modifier.fillMaxSize().hazeSource(filterHaze).recordCodesignPage(filterBackdrop).background(tokiPageColor()),
                state = listState,
                contentPadding = PaddingValues(top = topPadding + 8.dp + filterHeight + 26.dp, bottom = bottomPadding),
                verticalArrangement = Arrangement.spacedBy(26.dp),
            ) {
                    val hasContent = quickTracks.isNotEmpty() || allPlaylists.isNotEmpty() ||
                        rewind.isNotEmpty() || myPlaylists.isNotEmpty()
                    if (!recentSelected && home.loading && !hasContent) {
                        item { Box(Modifier.fillMaxWidth().padding(vertical = 32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
                    } else if (!recentSelected && home.error && !hasContent) {
                        item {
                            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                TokiText(stringResource(R.string.common_check_network_retry), style = MaterialTheme.typography.bodyMedium)
                                FilledTonalButton(onClick = { vm.refreshHome() }) { TokiText(stringResource(R.string.common_retry)) }
                            }
                        }
                    }
                    if (recentSelected) {
                        item(key = "recent-played-songs") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                val label = stringResource(R.string.explore_recent_songs)
                                DiscoverySectionHeader(label)
                                if (recentSongs.isEmpty()) RecentEmpty()
                                else DiscoveryTrackTwoRows(recentSongs, pad, showSourceBadge = bothEnabled) {
                                    vm.play(recentSongs, it, label)
                                }
                            }
                        }
                        item(key = "recent-opened-playlists") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                DiscoverySectionHeader(stringResource(R.string.explore_recent_playlists))
                                if (recentPlaylists.isEmpty()) RecentEmpty()
                                else DiscoveryPlaylistRows(recentPlaylists, pad, showSourceBadge = bothEnabled, onOpen = onOpenRecentPlaylist)
                            }
                        }
                        item(key = "recent-added-tracks") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                val label = stringResource(R.string.library_recently_added)
                                DiscoverySectionHeader(label)
                                if (recentAdded.isEmpty()) RecentEmpty()
                                else DiscoveryTrackRow(recentAdded, pad, showSourceBadge = false) {
                                    vm.play(recentAdded, it, label)
                                }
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
                    if ((selection == "tracks") && quickTracks.isNotEmpty()) {
                        item(key = "explore-quick") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                DiscoverySectionHeader(stringResource(R.string.explore_quick_picks))
                                DiscoveryTrackRow(quickTracks, pad, showSourceBadge = bothEnabled) { vm.play(quickTracks, it, playContext) }
                            }
                        }
                        // Full filtered view retains the existing per-source song rows and artist links.
                        if (selection == "tracks") item(key = "explore-track-detail") {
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
                    if (((selection == "playlists") &&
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
                                        DiscoveryPlaylistRows(neteaseRecommendations, pad, rows = 4,
                                            durationProvider = { vm.recommendedPlaylistDurationMs(it) }, onOpen = onOpenPlaylist)
                                    }
                                    if (qqRecommendations.isNotEmpty()) {
                                        NewSongsSourceLabel("QQMusic")
                                        DiscoveryPlaylistRows(qqRecommendations, pad, rows = 4,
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
                    if ((selection == "memory") && rewind.isNotEmpty()) {
                        item(key = "explore-rewind") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                DiscoverySectionHeader(stringResource(R.string.home_music_memory))
                                OverflowFadeRow(contentPadding = PaddingValues(horizontal = 24.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                                    items(rewind, key = { it.first }) { (month, tracks) ->
                                        MemoryFeatureCard(
                                            monthCoverTitle(month),
                                            Retrospective.coverColors(month, com.tokimusic.app.ui.theme.LocalDarkTheme.current),
                                            tracks.size, { onOpenPlaylist(Retrospective.playlistId(month)) },
                                            description = stringResource(R.string.msg_retrospective_name, Retrospective.monthOf(month)),
                                            cardWidth = if (pad) 200.dp else 174.dp,
                                            duration = tracks.takeIf { it.all { song -> song.durationMs > 0 } }?.sumOf { it.durationMs },
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (selection == "recent") {
                        item(key = "explore-recent") {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                DiscoverySectionHeader(stringResource(R.string.library_recently_added))
                                if (myPlaylists.isEmpty()) {
                                    TokiText(stringResource(if (profile == null) R.string.common_login_to_view else R.string.explore_no_recent),
                                        Modifier.padding(horizontal = 24.dp), style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else DiscoveryPlaylistRow(myPlaylists, pad, record = false, showSourceBadge = bothEnabled, onOpen = onOpenRecentPlaylist)
                            }
                        }
                    }
            }
            // Frost only the scrolling body, below the readable floating filter controls.
            val occupied = topPadding + 8.dp + filterHeight
            TokiChromeProgressiveBar(
                state = filterHaze, occupiedHeight = occupied, fadeFromTop = true,
                modifier = Modifier.align(Alignment.TopCenter),
            )
            Box(
                Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(top = topPadding + 8.dp),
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
                            onClick = { selection = key },
                        )
                    }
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
