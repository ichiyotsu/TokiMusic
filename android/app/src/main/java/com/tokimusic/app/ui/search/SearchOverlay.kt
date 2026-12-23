package com.tokimusic.app.ui.search

import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.tokimusic.app.R
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.components.PadPopupWidthFraction
import com.tokimusic.app.ui.components.PopupEdgeInset
import com.tokimusic.app.ui.components.usePadPopupRegion
import com.tokimusic.app.ui.components.TokiText
import com.tokimusic.app.ui.components.OverlayTitleHeader
import com.tokimusic.app.ui.components.TokiGlassIconButton
import com.tokimusic.app.ui.theme.LocalReduceMotion
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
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
    miniPlayer: (@Composable () -> Unit)? = null,
) {
    val home by vm.home.collectAsState()

    val reduceMotion = LocalReduceMotion.current
    val padRegion = usePadPopupRegion()
    val pageSurface = MaterialTheme.colorScheme.surface
    val pageTint = pageSurface.copy(alpha = .68f)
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
                fallbackColorEffect(HazeColorEffect.tint(pageSurface))
            },
        ).background(pageTint),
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
        var shown by remember { mutableStateOf(reduceMotion) }
        val entrance by animateFloatAsState(
            if (shown) 1f else 0f,
            animationSpec = tween(if (reduceMotion) 0 else 220),
            label = "search overlay entrance",
        )
        val keyboard = LocalSoftwareKeyboardController.current
        val density = LocalDensity.current
        val imeVisible = searchImeVisible(WindowInsets.ime.getBottom(density), WindowInsets.navigationBars.getBottom(density))
        // The platform normally consumes Back for IME first; this also handles
        // a forwarded Back while the keyboard is visible without dismissing search.
        BackHandler(enabled = imeVisible) { keyboard?.hide() }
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
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom))
                    .padding(PopupEdgeInset)
                    .pointerInput(Unit) { detectTapGestures(onTap = {}) },
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    Modifier.widthIn(max = 680.dp).fillMaxSize()
                        .graphicsLayer {
                            alpha = entrance
                            translationY = (1f - entrance) * 12.dp.toPx()
                        },
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Weight the header/filter/results region as a whole so a
                    // short landscape IME cannot measure the input down to zero.
                    Column(
                        Modifier.weight(1f).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // Reuse the same title/header and 56dp circular close as the rest of Codesign.
                        // There is only one sampled backdrop (above); these do not register another source.
                        val headerHaze = remember { HazeState() }
                        OverlayTitleHeader(
                            title = stringResource(R.string.nav_search),
                            onBack = null,
                            onHeightMeasured = {},
                            hazeState = headerHaze,
                            includeStatusBarInset = false,
                            trailing = {
                                TokiGlassIconButton(
                                    Icons.Rounded.Close, stringResource(R.string.search_close),
                                    headerHaze, onClick = onDismiss,
                                )
                            },
                        )
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            searchScopeOptions.forEach { option ->
                                val selected = option == filter
                                Surface(
                                    selected = selected,
                                    onClick = { filter = option },
                                    enabled = !home.localMode,
                                    shape = CircleShape,
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface,
                                ) {
                                    TokiText(
                                        stringResource(option.labelRes),
                                        Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }
                        Box(Modifier.fillMaxWidth().weight(1f)) {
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
                    }
                    TextField(
                        value = query,
                        onValueChange = { query = it },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(min = 56.dp)
                            .focusRequester(focus)
                            .onPreviewKeyEvent { event ->
                                if (event.key == Key.Enter) {
                                    if (event.type == KeyEventType.KeyUp) submit(SearchHistoryEntry(query, filter))
                                    true
                                } else false
                            },
                        placeholder = {
                            TokiText(stringResource(if (home.localMode) R.string.search_hint_local_mode else filter.hintRes()))
                        },
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                        ),
                        shape = CircleShape,
                        singleLine = true,
                        enabled = !home.localMode,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { submit(SearchHistoryEntry(query, filter)) }),
                    )
                    // Actual playback state remains on the shared PlayerController.
                    // Only the dialog's replica of the existing mini-player yields its
                    // layout slot to the IME; the underlying activity is never resized.
                    if (!imeVisible) miniPlayer?.invoke()
                }
            }
        }
    }
}

internal val searchScopeOptions = listOf(SearchFilter.Artists, SearchFilter.Songs, SearchFilter.Lyrics, SearchFilter.Playlists)

internal fun searchImeVisible(imeBottom: Int, navigationBottom: Int): Boolean =
    imeBottom > navigationBottom.coerceAtLeast(0)

private fun SearchFilter.hintRes() = when (this) {
    SearchFilter.Songs -> R.string.search_hint_songs
    SearchFilter.Playlists -> R.string.search_hint_playlists
    SearchFilter.Artists -> R.string.search_hint_artists
    SearchFilter.Lyrics -> R.string.search_hint_lyrics
}
