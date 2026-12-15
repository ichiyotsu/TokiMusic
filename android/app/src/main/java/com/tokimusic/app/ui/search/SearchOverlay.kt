package com.tokimusic.app.ui.search

import android.view.WindowManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.tokimusic.app.R
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.components.PadPopupWidthFraction
import com.tokimusic.app.ui.components.PopupCornerRadius
import com.tokimusic.app.ui.components.PopupEdgeInset
import com.tokimusic.app.ui.components.usePadPopupRegion
import com.tokimusic.app.ui.components.TokiGlassDropdown
import com.tokimusic.app.ui.components.dropdownRegionInWindow
import com.tokimusic.app.ui.components.TokiText
import com.tokimusic.app.ui.theme.LocalReduceMotion
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

@Composable
internal fun SearchOverlay(
    vm: AppViewModel,
    hazeState: HazeState,
    onDismiss: () -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenArtist: (Long) -> Unit,
    onOpenQqArtist: (String) -> Unit,
) {
    val home by vm.home.collectAsState()

    val reduceMotion = LocalReduceMotion.current
    val padRegion = usePadPopupRegion()
    // Keep the blur in the activity's own window, sharing its backdrop. Only
    // the separate Dialog window takes IME insets, not the playback/nav chrome.
    Box(Modifier.fillMaxSize()) {
      Box(
        Modifier.align(AbsoluteAlignment.CenterRight)
            .fillMaxHeight().fillMaxWidth(if (padRegion) PadPopupWidthFraction else 1f).hazeBlur(
            input = HazeInput.Backdrop(hazeState),
            style = HazeBlurStyle {
                blurEnabled(true)
                blurRadius(36.dp)
                backgroundColor(Color.Transparent)
                fallbackColorEffect(HazeColorEffect.tint(Color.Transparent))
            },
        ),
      )
    }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val view = LocalView.current
        SideEffect {
            (view.parent as? DialogWindowProvider)?.window?.apply {
                clearFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            }
        }
        var submitted by remember { mutableStateOf<SearchHistoryEntry?>(null) }
        val history = remember(submitted) { vm.readSearchHistory() }
        var query by rememberSaveable { mutableStateOf("") }
        var filter by rememberSaveable {
            mutableStateOf(history.firstOrNull()?.filter ?: SearchFilter.Songs)
        }
        var optionsOpen by remember { mutableStateOf(false) }
        var dropdownRegion by remember { mutableStateOf<IntRect?>(null) }
        val menuHaze = rememberHazeState()
        var shown by remember { mutableStateOf(reduceMotion) }
        val entrance by animateFloatAsState(
            if (shown) 1f else 0f,
            animationSpec = tween(if (reduceMotion) 0 else 220),
            label = "search overlay entrance",
        )
        val filterRotation by animateFloatAsState(
            if (optionsOpen) 180f else 0f,
            animationSpec = tween(if (reduceMotion) 0 else 180),
            label = "search filter chevron",
        )
        val keyboard = LocalSoftwareKeyboardController.current
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            shown = true
            if (!home.localMode) {
                androidx.compose.runtime.withFrameNanos { }
                focus.requestFocus()
                keyboard?.show()
            }
        }
        val submit: (SearchHistoryEntry) -> Unit = { entry ->
            if (entry.query.isNotBlank() && !home.localMode) {
                keyboard?.hide()
                val clean = entry.copy(query = entry.query.trim())
                query = clean.query
                filter = clean.filter
                submitted = clean
                vm.submitSearch(clean)
            }
        }

        Box(Modifier.fillMaxSize()) {
            Box(Modifier.matchParentSize().clickable(indication = null, interactionSource = null, onClick = onDismiss))
            Box(
                Modifier.align(AbsoluteAlignment.TopRight)
                    .fillMaxHeight().fillMaxWidth(if (padRegion) PadPopupWidthFraction else 1f)
                    .safeDrawingPadding().imePadding().padding(PopupEdgeInset)
                    .onGloballyPositioned { dropdownRegion = it.dropdownRegionInWindow() },
                contentAlignment = Alignment.TopCenter,
            ) {
                val shape = RoundedCornerShape(PopupCornerRadius)
                Column(
                    Modifier.widthIn(max = 680.dp).fillMaxSize()
                        .graphicsLayer {
                            alpha = entrance
                            translationY = (1f - entrance) * 12.dp.toPx()
                        }
                        .hazeSource(menuHaze),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        TokiText(
                            stringResource(R.string.nav_search),
                            Modifier.align(Alignment.Center)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                .padding(horizontal = 24.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        FilledTonalIconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.CenterEnd)) {
                            Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.search_close))
                        }
                    }
                    Box(
                        Modifier.fillMaxWidth().weight(1f).clip(shape)
                            .background(MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f))
                            .pointerInput(Unit) { detectTapGestures(onTap = {}) },
                    ) {
                        val request = submitted
                        if (request != null) {
                            SearchResultsPage(
                                vm, request.query, request.filter, 0.dp, 0.dp,
                                onEdit = { focus.requestFocus(); keyboard?.show() },
                                onOpenPlaylist = onOpenPlaylist,
                                onOpenArtist = onOpenArtist,
                                onOpenQqArtist = onOpenQqArtist,
                                showQueryHeader = false,
                            )
                        } else if (history.isNotEmpty()) {
                            Column(Modifier.verticalScroll(rememberScrollState()).padding(12.dp)) {
                                TokiText(
                                    stringResource(R.string.search_history),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                )
                                history.forEach { entry ->
                                    Row(
                                        Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                                            .clickable(enabled = !home.localMode) { submit(entry) }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    ) {
                                        Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(20.dp))
                                        TokiText(entry.query, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        TokiText(stringResource(entry.filter.labelRes), style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                    Row(
                        Modifier.fillMaxWidth().clip(shape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            modifier = Modifier.weight(1f).focusRequester(focus),
                            leadingIcon = { Icon(filter.icon(), contentDescription = stringResource(filter.labelRes)) },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(onClick = { query = "" }) {
                                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.search_clear))
                                    }
                                }
                            },
                            placeholder = {
                                TokiText(stringResource(if (home.localMode) R.string.search_hint_local_mode else filter.hintRes()))
                            },
                            shape = RoundedCornerShape(28.dp),
                            singleLine = true,
                            enabled = !home.localMode,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { submit(SearchHistoryEntry(query, filter)) }),
                        )
                        IconButton(onClick = { submit(SearchHistoryEntry(query, filter)) }, enabled = query.isNotBlank() && !home.localMode) {
                            Icon(Icons.Rounded.Search, contentDescription = stringResource(R.string.nav_search))
                        }
                        Box {
                            IconButton(onClick = { optionsOpen = true }, enabled = !home.localMode) {
                                Icon(
                                    Icons.Rounded.ExpandMore,
                                    contentDescription = stringResource(R.string.search_options),
                                    modifier = Modifier.graphicsLayer { rotationZ = filterRotation },
                                )
                            }
                            TokiGlassDropdown(
                                expanded = optionsOpen,
                                onDismiss = { optionsOpen = false },
                                options = listOf(SearchFilter.Artists, SearchFilter.Songs, SearchFilter.Lyrics, SearchFilter.Playlists),
                                selected = filter,
                                optionLabel = { stringResource(it.labelRes) },
                                onSelect = { filter = it },
                                region = dropdownRegion,
                                hazeState = menuHaze,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun SearchFilter.hintRes() = when (this) {
    SearchFilter.Songs -> R.string.search_hint_songs
    SearchFilter.Playlists -> R.string.search_hint_playlists
    SearchFilter.Artists -> R.string.search_hint_artists
    SearchFilter.Lyrics -> R.string.search_hint_lyrics
}
