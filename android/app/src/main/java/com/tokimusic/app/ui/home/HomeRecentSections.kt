package com.tokimusic.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.data.local.isLocalMediaUri
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Playlist
import com.tokimusic.app.data.model.Song
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.components.DiscoveryPlaylistRows
import com.tokimusic.app.ui.components.DiscoveryPlaylistRow
import com.tokimusic.app.ui.components.DiscoverySectionHeader
import com.tokimusic.app.ui.components.DiscoveryTrackRow
import com.tokimusic.app.ui.components.DiscoveryTrackTwoRows
import com.tokimusic.app.ui.components.TokiText
import com.tokimusic.app.ui.explore.recentSourceVisible
import kotlinx.coroutines.CancellationException

internal data class HomeRecentSections(
    val played: List<Song>,
    val visited: List<Playlist>,
    val added: List<Song>,
    val libraryPlaylists: List<Playlist>,
)

@Composable
internal fun rememberHomeRecentSections(vm: AppViewModel, refresh: Int): HomeRecentSections {
    val historyVersion by vm.player.playEventLog.changeCount.collectAsState()
    val localTracks by vm.localTracks.collectAsState()
    val visitedPlaylists by vm.recentExplorePlaylists.collectAsState()
    val myPlaylists by vm.myPlaylists.collectAsState()
    val qqLibrary by vm.qqLibrary.collectAsState()
    val neteaseEnabled by vm.neteaseEnabled.collectAsState()
    val qqEnabled by vm.qqEnabled.collectAsState()
    val raw by produceState<List<Song>>(emptyList(), historyVersion, localTracks, refresh, neteaseEnabled, qqEnabled) {
        value = try { vm.cachedExploreRecentSongs() }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { emptyList() }
    }
    fun visible(source: MusicSource) = recentSourceVisible(source, neteaseEnabled, qqEnabled)
    fun cleanLocalTrack(song: Song): Song = if (song.source == MusicSource.LOCAL)
        song.copy(picUrl = song.picUrl.takeIf(::isLocalMediaUri).orEmpty()) else song
    fun cleanLocalPlaylist(playlist: Playlist): Playlist = if (playlist.source == MusicSource.LOCAL)
        playlist.copy(coverUrl = playlist.coverUrl.takeIf(::isLocalMediaUri).orEmpty()) else playlist
    val added = remember(localTracks) { vm.localTrackSongs().asReversed().distinctBy { it.sourceId }.take(40).map(::cleanLocalTrack) }
    return HomeRecentSections(
        raw.filter { visible(it.source) && vm.songBlockedLabel(it) == null }.map(::cleanLocalTrack),
        visitedPlaylists.filter { visible(it.source) }.map(::cleanLocalPlaylist),
        added,
        (myPlaylists + qqLibrary?.playlists.orEmpty()).filter { visible(it.source) }
            .distinctBy { it.source to it.id }.map(::cleanLocalPlaylist),
    )
}

internal fun LazyListScope.homeRecentItems(
    recent: HomeRecentSections,
    vm: AppViewModel,
    pad: Boolean,
    showSourceBadge: Boolean,
    onOpenPlaylist: (Long) -> Unit,
) {
    item(key = "home-recent-played-songs") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val label = stringResource(R.string.explore_recent_songs)
            DiscoverySectionHeader(label)
            if (recent.played.isEmpty()) HomeRecentEmpty()
            else DiscoveryTrackTwoRows(recent.played, pad, showSourceBadge = showSourceBadge) { vm.play(recent.played, it, label) }
        }
    }
    item(key = "home-recent-opened-playlists") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            DiscoverySectionHeader(stringResource(R.string.explore_recent_playlists))
            if (recent.visited.isEmpty()) HomeRecentEmpty()
            else DiscoveryPlaylistRows(recent.visited, pad, showSourceBadge = showSourceBadge, onOpen = onOpenPlaylist)
        }
    }
    item(key = "home-recent-added-tracks") {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val label = stringResource(R.string.library_recently_added)
            DiscoverySectionHeader(label)
            if (recent.added.isEmpty()) HomeRecentEmpty()
            else DiscoveryTrackRow(recent.added, pad, showSourceBadge = false) { vm.play(recent.added, it, label) }
        }
    }
    if (recent.libraryPlaylists.isNotEmpty()) {
        item(key = "home-recent-library-playlists") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DiscoverySectionHeader(stringResource(R.string.explore_recent_saved_playlists))
                DiscoveryPlaylistRow(recent.libraryPlaylists, pad, record = false,
                    showSourceBadge = showSourceBadge, onOpen = onOpenPlaylist)
            }
        }
    }
}

@Composable
private fun HomeRecentEmpty() {
    TokiText(stringResource(R.string.explore_recent_empty), Modifier.padding(horizontal = 24.dp),
        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
