package com.tokimusic.app.ui.player

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.tokimusic.app.R
import com.tokimusic.app.data.SettingsStore
import com.tokimusic.app.ui.AppViewModel

internal enum class PlayerLayoutSection(@StringRes val title: Int, @StringRes val alternative: Int) {
    Cover(R.string.player_layout_cover, R.string.player_layout_ins),
    Controls(R.string.player_layout_controls, R.string.player_layout_ins),
    Lyrics(R.string.player_layout_lyrics, R.string.player_layout_ins);

    fun current(store: SettingsStore): Int = when (this) {
        Cover -> store.playerCoverLayout
        Controls -> store.playerControlsLayout
        Lyrics -> store.playerLyricsLayout
    }

    fun apply(store: SettingsStore, page: Int) {
        if (page == current(store)) return
        when (this) {
            Cover -> store.playerCoverLayout = page
            Controls -> store.playerControlsLayout = page
            Lyrics -> store.playerLyricsLayout = page
        }
    }
}

@Composable
internal fun PlayerLayoutEntryGroup(vm: AppViewModel) {
    var open by rememberSaveable { mutableStateOf<PlayerLayoutSection?>(null) }
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column {
            PlayerLayoutSection.entries.forEach { section ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).clickable { open = section }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(stringResource(section.title), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Text(if (section.current(vm.store) == 0) "TokiUI" else stringResource(section.alternative),
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
    open?.let { section ->
        key(section) { PlayerLayoutEditorDialog(vm, { open = null }, initialSection = section, showSections = false) }
    }
}

/** The active layout is never written until Apply; swipes and section changes edit only a draft. */
internal data class PlayerLayoutDraft(val cover: Int, val controls: Int, val lyrics: Int) {
    fun preset(section: PlayerLayoutSection): Int = when (section) {
        PlayerLayoutSection.Cover -> cover
        PlayerLayoutSection.Controls -> controls
        PlayerLayoutSection.Lyrics -> lyrics
    }

    fun withPreset(section: PlayerLayoutSection, preset: Int): PlayerLayoutDraft = when (section) {
        PlayerLayoutSection.Cover -> copy(cover = preset)
        PlayerLayoutSection.Controls -> copy(controls = preset)
        PlayerLayoutSection.Lyrics -> copy(lyrics = preset)
    }
}

@Composable
internal fun PlayerLayoutEditorDialog(
    vm: AppViewModel,
    onDismiss: () -> Unit,
    initialSection: PlayerLayoutSection = PlayerLayoutSection.Cover,
    showSections: Boolean = true,
) {
    var section by rememberSaveable { mutableStateOf(initialSection) }
    var cover by rememberSaveable { mutableIntStateOf(vm.store.playerCoverLayout) }
    var controls by rememberSaveable { mutableIntStateOf(vm.store.playerControlsLayout) }
    var lyrics by rememberSaveable { mutableIntStateOf(vm.store.playerLyricsLayout) }
    val draft = PlayerLayoutDraft(cover, controls, lyrics)
    val nowPlaying by vm.player.state.collectAsState()
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            key(section) {
                val pager = rememberPagerState(initialPage = draft.preset(section)) { 2 }
                Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(if (showSections) R.string.player_layout_page_title else section.title),
                            Modifier.weight(1f), style = MaterialTheme.typography.titleLarge,
                        )
                        IconButton(onClick = {
                            val chosen = draft.withPreset(section, pager.settledPage)
                            PlayerLayoutSection.entries.forEach { field -> field.apply(vm.store, chosen.preset(field)) }
                            onDismiss()
                        }, enabled = !pager.isScrollInProgress) {
                            Icon(Icons.Rounded.Check, stringResource(R.string.player_layout_apply))
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, stringResource(R.string.common_cancel))
                        }
                    }
                    if (showSections) {
                        TabRow(selectedTabIndex = section.ordinal) {
                            PlayerLayoutSection.entries.forEach { field ->
                                Tab(
                                    selected = field == section,
                                    onClick = {
                                        if (field != section) {
                                            val chosen = draft.withPreset(section, pager.settledPage)
                                            cover = chosen.cover
                                            controls = chosen.controls
                                            lyrics = chosen.lyrics
                                            section = field
                                        }
                                    },
                                    text = { Text(stringResource(field.title)) },
                                )
                            }
                        }
                    }
                    HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
                        val preview = draft.withPreset(section, page)
                        Box(Modifier.fillMaxSize()) {
                            PlayerLayoutDiagram(
                                preview.cover, preview.controls, preview.lyrics, section,
                                nowPlaying.current?.picUrl, nowPlaying.current?.name, nowPlaying.current?.artistText,
                                Modifier.align(Alignment.Center).widthIn(max = 420.dp).fillMaxWidth(.8f).fillMaxHeight(.8f),
                            )
                            Text(
                                if (page == 0) "TokiUI" else stringResource(section.alternative),
                                Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 12.dp),
                                style = MaterialTheme.typography.headlineSmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerLayoutDiagram(
    cover: Int, controls: Int, lyrics: Int, section: PlayerLayoutSection,
    image: String?, title: String?, artist: String?, modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    Box(modifier.clip(RoundedCornerShape(28.dp)).background(colors.surfaceContainerHigh)) {
        if (section == PlayerLayoutSection.Lyrics) {
            if (lyrics == 1) Box(Modifier.fillMaxSize().background(
                Brush.verticalGradient(listOf(colors.primaryContainer, colors.surfaceContainerHigh, colors.tertiaryContainer)),
            ))
            Column(
                Modifier.fillMaxSize().padding(if (lyrics == 1) 24.dp else 32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.Start,
            ) {
                listOf(0.63f, 0.79f, 0.94f, 0.69f, 0.76f).forEachIndexed { index, width ->
                    Box(Modifier.padding(vertical = 8.dp).fillMaxWidth(width).height(if (index == 2) 18.dp else 12.dp)
                        .clip(RoundedCornerShape(50)).background(colors.primary.copy(alpha = if (index == 2) 1f else .35f)))
                }
            }
        } else {
            if (cover == 1) {
                Box(Modifier.fillMaxWidth().fillMaxHeight(.5f).insCoverArtworkFade()
                    .background(Brush.linearGradient(listOf(colors.primary, colors.tertiaryContainer)))) {
                    AsyncImage(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
            }
            Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (cover == 0) {
                        Box(Modifier.fillMaxWidth(.78f).aspectRatio(1f).clip(RoundedCornerShape(20.dp))
                            .background(Brush.linearGradient(listOf(colors.primary, colors.tertiaryContainer)))) {
                            AsyncImage(image, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                    }
                }
                val songTitle = title ?: stringResource(R.string.player_layout_demo)
                Text(
                    if (controls == 1) stringResource(R.string.player_layout_demo_lyric) else songTitle,
                    Modifier.align(Alignment.Start), maxLines = 1, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleLarge,
                )
                if (controls == 1) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 32.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            insPlayerQueueTitle(songTitle, artist ?: "TokiMusic"),
                            Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.onSurfaceVariant,
                        )
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                Box(Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(50)).background(colors.primary.copy(alpha = .48f)))
                Spacer(Modifier.height(12.dp))
                BoxWithConstraints(Modifier.fillMaxWidth()) {
                val ins = insTransportDimensions(maxWidth.value / .8f, compact = false)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                    (0..2).forEach { i ->
                        val width = Modifier.weight(if (i == 1) 1.34f else 1f)
                        Box(width.height(if (controls == 1) (ins.height * .8f).dp else 64.dp).clip(RoundedCornerShape(if (i == 1) 22.dp else 100.dp))
                            .background(if (controls == 1) Color.Transparent else if (i == 1) colors.primary else colors.secondaryContainer),
                            contentAlignment = Alignment.Center) {
                            if (controls == 1) {
                            Icon(
                                when (i) { 0 -> Icons.Rounded.SkipPrevious; 1 -> Icons.Rounded.PlayArrow; else -> Icons.Rounded.SkipNext },
                                contentDescription = null,
                                tint = colors.onSurface,
                                modifier = Modifier.size((if (i == 1) ins.playIcon else ins.skipIcon).dp * .8f),
                            )
                        } else {
                            Text(listOf("‹", "▶", "›")[i], color = if (i == 1) colors.onPrimary else colors.onSecondaryContainer)
                        }
                        }
                    }
                }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

/** A broad alpha mask lets Ins artwork disappear before its own edge, revealing the local background. */
internal fun Modifier.insCoverArtworkFade(): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithCache {
        val fade = Brush.verticalGradient(
            0f to Color.White,
            .36f to Color.White,
            .51f to Color.White.copy(alpha = .90f),
            .66f to Color.White.copy(alpha = .56f),
            .80f to Color.White.copy(alpha = .19f),
            .93f to Color.Transparent,
            1f to Color.Transparent,
        )
        onDrawWithContent { drawContent(); drawRect(fade, blendMode = BlendMode.DstIn) }
    }
