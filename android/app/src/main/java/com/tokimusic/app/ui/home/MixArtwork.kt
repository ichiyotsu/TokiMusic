package com.tokimusic.app.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tokimusic.app.R
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.MixKind
import com.tokimusic.app.ui.MixPlaylist
import com.tokimusic.app.ui.components.TokiText
import com.tokimusic.app.ui.theme.LocalDarkTheme

/** Prefer one cover from each group before filling gaps from the remaining real tracks. */
internal fun mixHeroCovers(mixes: List<MixPlaylist>): List<String> {
    val first = mixes.mapNotNull { mix ->
        mix.songs.firstOrNull { it.picUrl.isNotBlank() }?.picUrl
    }
    return (first + mixes.flatMap { it.songs }.map { it.picUrl })
        .filter { it.isNotBlank() }.distinct().take(3)
}

/** The home entry is a single illustrated poster, not three individual carousels. */
@Composable
internal fun MixHeroCard(mixes: List<MixPlaylist>, onOpen: () -> Unit) {
    val dark = LocalDarkTheme.current
    val colors = MaterialTheme.colorScheme
    val surface = if (dark) Color(0xFF070808) else colors.surfaceContainerLow
    val titleColor = if (dark) Color.White else colors.onSurface
    val blankArt = if (dark) Color(0xFF064C59) else Color(0xFF9FDDE5)
    val button = if (dark) Color(0xFF747878) else colors.surfaceContainerHighest
    val arrow = if (dark) Color.White else colors.onSurface
    val covers = mixHeroCovers(mixes)
    val title = stringResource(R.string.home_mix_title)
    Box(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        BoxWithConstraints(
            Modifier.widthIn(max = 520.dp).fillMaxWidth().aspectRatio(1.10f)
                .clip(RoundedCornerShape(28.dp))
                .background(surface)
                .clickable(role = Role.Button, onClick = onOpen),
        ) {
            val w = maxWidth
            val h = maxHeight
            MixArtworkLayer(
                covers.getOrNull(0), blankArt, surface, RoundedCornerShape(16),
                Modifier.offset(x = w * 0.12f, y = h * 0.28f)
                    .size(width = w * 0.53f, height = h * 0.57f)
                    .graphicsLayer { rotationZ = -22f },
            )
            MixArtworkLayer(
                covers.getOrNull(1), blankArt, surface, RoundedCornerShape(percent = 45),
                Modifier.offset(x = w * 0.45f, y = h * 0.22f)
                    .size(width = w * 0.47f, height = h * 0.44f)
                    .graphicsLayer { rotationZ = 7f },
            )
            MixArtworkLayer(
                covers.getOrNull(2), blankArt, surface, CircleShape,
                Modifier.offset(x = w * 0.47f, y = h * 0.46f).size(w * 0.36f),
            )
            TokiText(
                title,
                modifier = Modifier.align(Alignment.TopStart)
                    .padding(start = w * 0.06f, end = w * 0.06f, top = h * 0.11f),
                style = MaterialTheme.typography.headlineMedium,
                color = titleColor,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Box(
                Modifier.align(Alignment.BottomEnd)
                    .padding(end = w * 0.085f, bottom = h * 0.12f)
                    .width((w * 0.18f).coerceAtLeast(48.dp))
                    .height((h * 0.17f).coerceAtLeast(46.dp))
                    .clip(CircleShape)
                    .background(button)
                    .border(2.dp, surface, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = arrow)
            }
        }
    }
}

@Composable
private fun MixArtworkLayer(
    cover: String?,
    placeholder: Color,
    edge: Color,
    shape: Shape,
    modifier: Modifier,
) {
    Box(modifier.clip(shape).background(placeholder).border(2.5.dp, edge, shape)) {
        if (cover != null) {
            AsyncImage(cover, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        }
    }
}

@Composable
internal fun MixOverviewScreen(vm: AppViewModel, topPadding: Dp, bottomPadding: Dp) {
    val home by vm.home.collectAsState()
    val colors = MaterialTheme.colorScheme
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 24.dp, end = 24.dp, top = topPadding + 12.dp, bottom = bottomPadding + 16.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(home.mixes, key = { it.kind }) { mix ->
                val title = stringResource(
                    when (mix.kind) {
                        MixKind.Frequent -> R.string.home_mix_frequent
                        MixKind.Recent -> R.string.home_mix_recent
                        MixKind.Liked -> R.string.home_mix_liked
                    },
                )
                val playable = mix.songs.isNotEmpty()
                val label = if (playable) stringResource(R.string.common_song_count, mix.songs.size)
                    else stringResource(R.string.home_mix_preview)
                val play: () -> Unit = { vm.play(mix.songs, 0, title) }
                val cover = mix.songs.firstOrNull { it.picUrl.isNotBlank() }?.picUrl
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                        .background(colors.surfaceContainerLow)
                        .then(if (playable) Modifier.clickable(role = Role.Button, onClick = play) else Modifier)
                        .padding(start = 12.dp, top = 12.dp, end = 14.dp, bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Box(
                        Modifier.size(57.dp).clip(RoundedCornerShape(14.dp))
                            .background(colors.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (cover == null) {
                            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = colors.onPrimaryContainer)
                        } else {
                            AsyncImage(cover, contentDescription = null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                    }
                    Column(Modifier.weight(1f)) {
                        TokiText(title, style = MaterialTheme.typography.titleMedium)
                        TokiText(label, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
                    }
                    if (playable) Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = colors.primary)
                }
            }
        }
    }
}
