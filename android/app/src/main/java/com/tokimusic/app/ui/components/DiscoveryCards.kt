package com.tokimusic.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tokimusic.app.R
import com.tokimusic.app.data.formatPlaylistCardDuration
import com.tokimusic.app.data.model.Playlist
import com.tokimusic.app.data.model.Song
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.detailCoverThemeFor
import com.tokimusic.app.ui.theme.rememberCoverColors

/** Content-area headings use the existing typography; only real actions get circular buttons. */
@Composable
internal fun DiscoverySectionHeader(title: String, onOpen: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalAlignment = Alignment.CenterVertically) {
        TokiText(title, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        if (onOpen != null) {
            FilledTonalIconButton(onClick = onOpen) {
                Icon(Icons.Rounded.ArrowForward, contentDescription = title)
            }
        }
    }
}

@Composable
internal fun DiscoveryArtwork(url: String, modifier: Modifier = Modifier, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
    Box(modifier.clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest), contentAlignment = Alignment.Center) {
        if (url.isBlank()) Icon(Icons.Rounded.MusicNote, null, tint = tint)
        else AsyncImage(url, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
    }
}

/** Wide horizontally scrolling real-track cards with a separate round play action. */
@Composable
internal fun DiscoveryTrackRow(songs: List<Song>, pad: Boolean, showSourceBadge: Boolean = false, onPlay: (Int) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        itemsIndexed(songs) { index, song ->
            DiscoveryTrackCard(song, if (pad) 190.dp else 160.dp, showSourceBadge, onPlay = { onPlay(index) })
        }
    }
}

@Composable
private fun DiscoveryTrackCard(song: Song, width: Dp, showSourceBadge: Boolean, onPlay: () -> Unit) {
    val palette = detailCoverThemeFor(rememberCoverColors(song.id, song.picUrl), lightMode = !LocalDarkTheme.current)
    Card(onClick = onPlay, modifier = Modifier.width(width), shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = palette.containerStrong, contentColor = palette.onContainer)) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                DiscoveryArtwork(song.picUrl, Modifier.fillMaxSize(), tint = palette.onContainer)
                if (showSourceBadge) SourceBadge(song.source, size = 20, modifier = Modifier.align(Alignment.TopStart).padding(6.dp))
            }
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 5.dp, end = 2.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Column(Modifier.weight(1f)) {
                    TokiText(song.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                        color = palette.onContainer, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    TokiText(song.artistText, style = MaterialTheme.typography.bodySmall, color = palette.onContainer.copy(alpha = .78f),
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Surface(onClick = onPlay, shape = CircleShape, color = palette.accent, contentColor = palette.accentOn) {
                    Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = stringResource(R.string.common_play))
                    }
                }
            }
        }
    }
}

/** A large card followed by two stacked small cards, using only remembered real songs. */
@Composable
internal fun DiscoverySpeedDial(songs: List<Song>, pad: Boolean, onPlay: (Int) -> Unit) {
    val groups = songs.chunked(3)
    LazyRow(contentPadding = PaddingValues(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        itemsIndexed(groups) { groupIndex, group ->
            val cardWidth = if (pad) 190.dp else 158.dp
            val cardHeight = if (pad) 190.dp else 166.dp
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                group.firstOrNull()?.let { song ->
                    val palette = detailCoverThemeFor(rememberCoverColors(song.id, song.picUrl), lightMode = !LocalDarkTheme.current)
                    Card(onClick = { onPlay(groupIndex * 3) }, modifier = Modifier.width(cardWidth).height(cardHeight),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.containerStrong, contentColor = palette.onContainer)) {
                        Column(Modifier.fillMaxSize()) {
                            DiscoveryArtwork(song.picUrl, Modifier.fillMaxWidth().weight(1f), palette.onContainer)
                            Column(Modifier.padding(10.dp)) {
                                TokiText(song.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis, color = palette.onContainer)
                                TokiText(song.artistText, style = MaterialTheme.typography.bodySmall, maxLines = 1,
                                    overflow = TextOverflow.Ellipsis, color = palette.onContainer.copy(alpha = .78f))
                            }
                        }
                    }
                }
                if (group.size > 1) {
                    Column(Modifier.width(cardWidth).height(cardHeight), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        group.drop(1).forEachIndexed { offset, song ->
                            val palette = detailCoverThemeFor(rememberCoverColors(song.id, song.picUrl), lightMode = !LocalDarkTheme.current)
                            Card(onClick = { onPlay(groupIndex * 3 + offset + 1) }, modifier = Modifier.weight(1f).fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = palette.containerStrong)) {
                                Row(Modifier.fillMaxSize().padding(6.dp), verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DiscoveryArtwork(song.picUrl, Modifier.size(58.dp), palette.onContainer)
                                    Column(Modifier.weight(1f)) {
                                        TokiText(song.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis, color = palette.onContainer)
                                        TokiText(song.artistText, style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1, overflow = TextOverflow.Ellipsis, color = palette.onContainer.copy(alpha = .78f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Playlist artwork plus an original graphic record; this is decoration, not invented metadata or radio. */
@Composable
internal fun DiscoveryPlaylistRow(playlists: List<Playlist>, pad: Boolean, record: Boolean, showSourceBadge: Boolean = false,
    durationProvider: (suspend (Playlist) -> Long?)? = null, onOpen: (Long) -> Unit) {
    LazyRow(contentPadding = PaddingValues(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        itemsIndexed(playlists) { _, playlist ->
            val palette = detailCoverThemeFor(rememberCoverColors(playlist.id, playlist.coverUrl), lightMode = !LocalDarkTheme.current)
            val width = if (pad) 200.dp else 174.dp
            val totalDuration by produceState<Long?>(null, playlist.id, playlist.source, playlist.trackCount) {
                value = null
                if (durationProvider != null) {
                    kotlinx.coroutines.delay(350)
                    value = durationProvider(playlist)
                }
            }
            Card(onClick = { onOpen(playlist.id) }, modifier = Modifier.width(width), shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = palette.containerStrong, contentColor = palette.onContainer)) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (record) {
                        Box(Modifier.fillMaxWidth().aspectRatio(1.32f)) {
                            Canvas(Modifier.align(Alignment.CenterEnd).fillMaxHeight(.84f).aspectRatio(1f)) {
                                drawCircle(Color(0xFF242424))
                                repeat(7) { i ->
                                    drawCircle(Color.White.copy(alpha = .13f), radius = size.minDimension * (.19f + i * .044f), style = Stroke(width = 1.dp.toPx()))
                                }
                                drawCircle(palette.accent, radius = size.minDimension * .14f)
                            }
                            DiscoveryArtwork(playlist.coverUrl, Modifier.align(Alignment.CenterStart).fillMaxHeight().aspectRatio(1f), palette.onContainer)
                            if (showSourceBadge) SourceBadge(playlist.source, size = 20, modifier = Modifier.align(Alignment.TopStart).padding(6.dp))
                        }
                    } else Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                        DiscoveryArtwork(playlist.coverUrl, Modifier.fillMaxSize(), palette.onContainer)
                        if (showSourceBadge) SourceBadge(playlist.source, size = 20, modifier = Modifier.align(Alignment.TopStart).padding(6.dp))
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    TokiText(playlist.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, color = palette.onContainer)
                    val metadata = totalDuration?.let { stringResource(R.string.playlist_count_duration, playlist.trackCount, formatPlaylistCardDuration(it)) }
                        ?: stringResource(R.string.common_song_count, playlist.trackCount)
                    TokiText(listOf(playlist.creatorName, metadata).filter { it.isNotBlank() }.joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                        maxLines = 1, overflow = TextOverflow.Ellipsis, color = palette.onContainer.copy(alpha = .8f))
                    }
                }
            }
        }
    }
}

/** Actual source playlist artwork with a readable gradient caption; no fabricated Mix names. */
@Composable
internal fun DiscoveryRelaxMixRow(
    playlists: List<Playlist>, details: Map<Long, List<Song>>, pad: Boolean,
    showSourceBadge: Boolean, onOpen: (Long) -> Unit,
) {
    LazyRow(contentPadding = PaddingValues(horizontal = 24.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        itemsIndexed(playlists) { _, playlist ->
            val artists = details[playlist.id].orEmpty().map { it.artistText }
                .filter { it.isNotBlank() }.distinct().take(3).joinToString(" · ")
            Card(onClick = { onOpen(playlist.id) }, shape = RoundedCornerShape(24.dp),
                modifier = Modifier.width(if (pad) 200.dp else 174.dp)) {
                Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                    DiscoveryArtwork(playlist.coverUrl, Modifier.fillMaxSize())
                    Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(.62f)
                        .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = .9f)))))
                    Column(Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        TokiText(playlist.name, style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, color = Color.White)
                        TokiText(artists.ifBlank { playlist.creatorName.ifBlank {
                            stringResource(R.string.common_song_count, playlist.trackCount)
                        } }, style = MaterialTheme.typography.bodySmall, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, color = Color.White.copy(alpha = .9f))
                    }
                    if (showSourceBadge) SourceBadge(playlist.source, size = 20, modifier = Modifier.padding(6.dp))
                }
            }
        }
    }
}
