package com.tokimusic.app.ui.explore

import com.tokimusic.app.ui.theme.tokiSolidChromeShadow
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ColorScheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.data.GlassVisualization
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
import com.tokimusic.app.ui.components.TokiText
import com.tokimusic.app.ui.home.MemoryFeatureCard
import com.tokimusic.app.ui.home.monthCoverTitle
import com.tokimusic.app.ui.home.NewSongsGrid
import com.tokimusic.app.ui.home.NewSongsSourceLabel
import com.tokimusic.app.ui.home.interleavePlaylists
import com.tokimusic.app.ui.theme.tokiPageColor
import com.tokimusic.app.ui.theme.TokiScrollChipBackdrop
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.LocalGlassVisualization
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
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

/** The floating filter's palette is independent of the cover artwork.
 * Keep its four global blur/veil presets unchanged. For thin dark glass,
 * keep pale ink; at the two stronger levels, the light-gray selected tone
 * instead takes charcoal ink. Text shadows are optional for frost only:
 * they help retain a local edge as artwork travels under the chip.
 */
internal data class ExploreFilterColors(
    val veil: Color?,
    val edge: Color?,
    val ink: Color,
    val inkShadow: Color? = null,
)

internal fun exploreFilterColors(
    scheme: ColorScheme,
    dark: Boolean,
    visualization: GlassVisualization,
    selected: Boolean,
): ExploreFilterColors {
    if (dark) {
        if (!selected) {
            return ExploreFilterColors(
                veil = Color(0xFF54545A),
                edge = null,
                ink = Color(0xFFE2E2E6),
                inkShadow = if (visualization.samplesBlur) Color.Black.copy(alpha = 0.85f) else null,
            )
        }
        val lightGlass = visualization == GlassVisualization.P25 || visualization == GlassVisualization.P50
        val veil = if (lightGlass) Color(0xFFB0B0B6) else Color(0xFFCDCDD3)
        return ExploreFilterColors(
            veil = veil,
            edge = veil,
            ink = if (lightGlass) Color(0xFFF7F7F9) else Color(0xFF24242A),
            inkShadow = when {
                !visualization.samplesBlur -> null
                lightGlass -> Color.Black.copy(alpha = 0.85f)
                else -> Color.White.copy(alpha = 0.70f)
            },
        )
    }
    // Retain the light theme's established accent selection and text roles.
    if (!selected) return ExploreFilterColors(null, null, scheme.onSurfaceVariant)
    val selectedSurface = scheme.primary.copy(alpha = visualization.veilAlpha).compositeOver(scheme.surfaceContainer)
    fun contrast(ink: Color): Float = (maxOf(ink.luminance(), selectedSurface.luminance()) + 0.05f) /
        (minOf(ink.luminance(), selectedSurface.luminance()) + 0.05f)
    val ink = listOf(scheme.onPrimary, scheme.onSurface, Color.Black, Color.White).maxBy { contrast(it) }
    return ExploreFilterColors(scheme.primary, scheme.primary, ink)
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
            // Sample only the sibling scrolling list: the root's hazeSource also
            // contains this filter row and therefore cannot frost its own descendants.
            val filterHaze = rememberHazeState()
            LazyColumn(
                Modifier.fillMaxSize().hazeSource(filterHaze).background(tokiPageColor()),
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
                                LazyRow(contentPadding = PaddingValues(horizontal = 24.dp),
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
            Box(Modifier.fillMaxWidth().height(32.dp).background(Brush.verticalGradient(listOf(tokiPageColor(), Color.Transparent))))
            Box(
                Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(top = topPadding + 8.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp)
                        .horizontalScroll(rememberScrollState())
                        .onSizeChanged { filterHeight = with(density) { it.height.toDp() } },
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    options.forEach { (key, label) ->
                        val selected = key == selection
                        val colors = exploreFilterColors(
                            MaterialTheme.colorScheme, LocalDarkTheme.current,
                            LocalGlassVisualization.current, selected,
                        )
                        val labelStyle = MaterialTheme.typography.titleSmall
                        val inkShadow = colors.inkShadow?.let {
                            Shadow(color = it, blurRadius = with(density) { 1.5.dp.toPx() })
                        }
                        Box(
                            Modifier.heightIn(min = 48.dp)
                                .tokiSolidChromeShadow(CircleShape)
                                .clip(CircleShape)
                                .clickable(role = Role.Tab) { selection = key }
                                .semantics { this.selected = selected },
                            contentAlignment = Alignment.Center,
                        ) {
                            // Both states follow the same preset; hue, edge and ink distinguish selection.
                            TokiScrollChipBackdrop(
                                shape = CircleShape,
                                hazeState = filterHaze,
                                strong = true,
                                modifier = Modifier.matchParentSize(),
                                overrideColor = colors.veil,
                                detailEdgeColor = colors.edge,
                                detailChrome = false,
                            )
                            TokiText(
                                stringResource(label),
                                Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                color = colors.ink,
                                style = if (inkShadow != null) labelStyle.copy(shadow = inkShadow) else labelStyle,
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
