package com.tokimusic.app.ui.player

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Card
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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

internal enum class PlayerLayoutEditorPage(@StringRes val title: Int, val sections: List<PlayerLayoutSection>) {
    Overview(R.string.player_layout_page_title, emptyList()),
    PlayerHome(R.string.player_layout_player_home, listOf(PlayerLayoutSection.Cover, PlayerLayoutSection.Controls)),
    Lyrics(R.string.player_layout_lyrics_page, listOf(PlayerLayoutSection.Lyrics));

    fun withAppliedDraft(installed: PlayerLayoutDraft, edited: PlayerLayoutDraft): PlayerLayoutDraft =
        sections.fold(installed) { result, section -> result.withPreset(section, edited.preset(section)) }
}

@Composable
internal fun PlayerLayoutEditorDialog(vm: AppViewModel, onDismiss: () -> Unit) {
    var page by rememberSaveable { mutableStateOf(PlayerLayoutEditorPage.Overview) }
    var section by rememberSaveable { mutableStateOf(PlayerLayoutSection.Cover) }
    var cover by rememberSaveable { mutableIntStateOf(vm.store.playerCoverLayout) }
    var controls by rememberSaveable { mutableIntStateOf(vm.store.playerControlsLayout) }
    var lyrics by rememberSaveable { mutableIntStateOf(vm.store.playerLyricsLayout) }
    val draft = PlayerLayoutDraft(cover, controls, lyrics)
    val installed = PlayerLayoutDraft(vm.store.playerCoverLayout, vm.store.playerControlsLayout, vm.store.playerLyricsLayout)
    val nowPlaying by vm.player.state.collectAsState()

    fun setDraft(chosen: PlayerLayoutDraft) {
        cover = chosen.cover
        controls = chosen.controls
        lyrics = chosen.lyrics
    }
    fun returnToOverview() {
        // Read preferences after Apply (or leave them untouched on Cancel/Back).
        setDraft(PlayerLayoutDraft(vm.store.playerCoverLayout, vm.store.playerControlsLayout, vm.store.playerLyricsLayout))
        page = PlayerLayoutEditorPage.Overview
    }
    fun closePage() {
        if (page == PlayerLayoutEditorPage.Overview) onDismiss() else returnToOverview()
    }

    Dialog(
        onDismissRequest = { closePage() },
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            if (page == PlayerLayoutEditorPage.Overview) {
                Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                    PlayerLayoutEditorBar(page.title, onClose = onDismiss)
                    PlayerLayoutOverview(installed, nowPlaying.current?.picUrl, Modifier.weight(1f)) { next ->
                        setDraft(installed)
                        section = next.sections.first()
                        page = next
                    }
                }
            } else {
                key(page, section) {
                    val pager = rememberPagerState(initialPage = draft.preset(section)) { 2 }
                    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                        PlayerLayoutEditorBar(
                            page.title,
                            onClose = { returnToOverview() },
                            onApply = {
                                val chosen = draft.withPreset(section, pager.settledPage)
                                val updated = page.withAppliedDraft(installed, chosen)
                                page.sections.forEach { field -> field.apply(vm.store, updated.preset(field)) }
                                returnToOverview()
                            },
                            applyEnabled = !pager.isScrollInProgress,
                        )
                        if (page.sections.size > 1) {
                            TabRow(selectedTabIndex = page.sections.indexOf(section)) {
                                page.sections.forEach { field ->
                                    Tab(
                                        selected = field == section,
                                        onClick = {
                                            if (field != section) {
                                                setDraft(draft.withPreset(section, pager.settledPage))
                                                section = field
                                            }
                                        },
                                        text = { Text(stringResource(field.title)) },
                                    )
                                }
                            }
                        }
                        HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) { preset ->
                            val preview = draft.withPreset(section, preset)
                            Box(Modifier.fillMaxSize()) {
                                PlayerLayoutDiagram(
                                    preview.cover, preview.controls, preview.lyrics, section,
                                    nowPlaying.current?.picUrl, nowPlaying.current?.name, nowPlaying.current?.artistText,
                                    Modifier.align(Alignment.Center).widthIn(max = 420.dp).fillMaxWidth(.8f).fillMaxHeight(.8f),
                                )
                                Text(
                                    if (preset == 0) "TokiUI" else stringResource(section.alternative),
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
}

@Composable
private fun PlayerLayoutEditorBar(
    @StringRes title: Int,
    onClose: () -> Unit,
    onApply: (() -> Unit)? = null,
    applyEnabled: Boolean = true,
) {
    Row(
        Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(title), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
        if (onApply != null) {
            IconButton(onClick = onApply, enabled = applyEnabled) {
                Icon(Icons.Rounded.Check, stringResource(R.string.player_layout_apply))
            }
        }
        IconButton(onClick = onClose) {
            Icon(Icons.Rounded.Close, stringResource(if (onApply == null) R.string.settings_close else R.string.common_cancel))
        }
    }
}

@Composable
private fun PlayerLayoutOverview(
    installed: PlayerLayoutDraft,
    artwork: String?,
    modifier: Modifier = Modifier,
    onOpen: (PlayerLayoutEditorPage) -> Unit,
) {
    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        val stacked = maxWidth < 350.dp || LocalDensity.current.fontScale > 1.33f
        val previewHeight = (maxHeight * (if (stacked) .36f else .53f)).coerceIn(144.dp, 360.dp)
        val previews = listOf(PlayerLayoutEditorPage.PlayerHome, PlayerLayoutEditorPage.Lyrics)
        Column(
            Modifier.widthIn(max = 680.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (stacked) {
                previews.forEach { page ->
                    PlayerLayoutOverviewCard(page, installed, artwork, previewHeight, Modifier.widthIn(max = 360.dp).fillMaxWidth()) { onOpen(page) }
                }
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    previews.forEach { page ->
                        PlayerLayoutOverviewCard(page, installed, artwork, previewHeight, Modifier.weight(1f)) { onOpen(page) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerLayoutOverviewCard(
    page: PlayerLayoutEditorPage,
    installed: PlayerLayoutDraft,
    artwork: String?,
    previewHeight: Dp,
    modifier: Modifier,
    onOpen: () -> Unit,
) {
    Card(onClick = onOpen, modifier = modifier, shape = RoundedCornerShape(22.dp)) {
        Column(Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PlayerLayoutOverviewThumbnail(page, installed, artwork, Modifier.fillMaxWidth().height(previewHeight))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(page.title), Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                )
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
            }
        }
    }
}

/** Lightweight overview thumbnails follow the installed presets, not a second editor. */
@Composable
private fun PlayerLayoutOverviewThumbnail(
    page: PlayerLayoutEditorPage,
    installed: PlayerLayoutDraft,
    artwork: String?,
    modifier: Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val cover = Brush.linearGradient(listOf(colors.primary, colors.tertiaryContainer))
    Box(modifier.clip(RoundedCornerShape(14.dp)).background(colors.surfaceContainerHigh)) {
        if (page == PlayerLayoutEditorPage.Lyrics) {
            if (installed.lyrics == 1) {
                Box(Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(colors.primaryContainer, colors.surfaceContainerHigh, colors.tertiaryContainer)),
                ))
            }
            Column(
                Modifier.fillMaxSize().padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            ) {
                listOf(.62f, .80f, .98f, .74f, .85f).forEachIndexed { index, width ->
                    Box(Modifier.fillMaxWidth(width).height(if (index == 2) 7.dp else 4.dp)
                        .clip(RoundedCornerShape(50)).background(colors.primary.copy(alpha = if (index == 2) 1f else .38f)))
                }
            }
        } else {
            if (installed.cover == 1) {
                Box(Modifier.fillMaxWidth().fillMaxHeight(.55f).insCoverArtworkFade().background(cover)) {
                    AsyncImage(artwork, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                }
            }
            Column(Modifier.fillMaxSize().padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    if (installed.cover == 0) {
                        Box(Modifier.fillMaxWidth(.72f).aspectRatio(1f).clip(RoundedCornerShape(9.dp)).background(cover)) {
                            AsyncImage(artwork, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                        }
                    }
                }
                Box(Modifier.fillMaxWidth(.66f).height(6.dp).clip(RoundedCornerShape(50)).background(colors.onSurface))
                Box(Modifier.fillMaxWidth(.45f).height(4.dp).clip(RoundedCornerShape(50)).background(colors.onSurfaceVariant))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (0..2).forEach { step ->
                        val glyph = when (step) {
                            0 -> Icons.Rounded.SkipPrevious
                            1 -> Icons.Rounded.PlayArrow
                            else -> Icons.Rounded.SkipNext
                        }
                        val ins = installed.controls == 1
                        Box(
                            Modifier.weight(if (step == 1) 1.34f else 1f).height(22.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (ins) Color.Transparent else colors.secondaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(glyph, contentDescription = null, modifier = Modifier.size(if (ins) 18.dp else 12.dp))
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
