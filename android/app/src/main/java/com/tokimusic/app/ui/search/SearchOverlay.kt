package com.tokimusic.app.ui.search

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key as composeKey
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.pressDim
import com.tokimusic.app.ui.components.InlineSongActionSpec
import com.tokimusic.app.ui.components.SharedInlineSongActions
import com.tokimusic.app.ui.components.animateSongRowSelection
import com.tokimusic.app.ui.components.detailListRowFrame
import com.tokimusic.app.ui.components.positionOf
import com.tokimusic.app.ui.theme.LocalReduceMotion
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.components.TokiText
import com.tokimusic.app.ui.components.TokiFloatingFilterChip
import com.tokimusic.app.ui.theme.ProvideCodesignBackdrop
import com.tokimusic.app.ui.theme.recordCodesignPage
import com.tokimusic.app.ui.theme.TokiChromeProgressiveTopBar
import io.github.ichiyotsu.codesign.blur.rememberCodesignBackdrop
import com.tokimusic.app.ui.theme.tokiPageBackground
import com.tokimusic.app.ui.theme.tokiChromeGlass
import com.tokimusic.app.ui.theme.tokiSolidChromeShadow
import com.tokimusic.app.ui.theme.tokiChromeRim
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/** Search is a real page within the root Codesign navigation, not a Dialog.
 * The root owns its title bar, player, predictive navigation and keyboard-aware
 * bottom chrome. State survives a trip into a playlist/artist detail page. */
@Composable
internal fun SearchPage(
    vm: AppViewModel,
    topPadding: Dp,
    bottomPadding: Dp,
    onOpenPlaylist: (Long) -> Unit,
    onOpenArtist: (Long) -> Unit,
    onOpenQqArtist: (String) -> Unit,
    onFloatingChromeBottom: (Dp) -> Unit = {},
) {
    val home by vm.home.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var submittedQuery by rememberSaveable { mutableStateOf("") }
    var submittedFilter by rememberSaveable { mutableStateOf(SearchFilter.Songs) }
    var history by remember { mutableStateOf(vm.readSearchHistory()) }
    var expandedHistory by remember { mutableStateOf<SearchHistoryEntry?>(null) }
    val suggestionState by vm.searchSuggestions.collectAsState()
    val searchSource by vm.searchSource.collectAsState()
    val neteaseEnabled by vm.neteaseEnabled.collectAsState()
    val qqEnabled by vm.qqEnabled.collectAsState()
    var filter by rememberSaveable {
        mutableStateOf(history.firstOrNull()?.filter ?: SearchFilter.Songs)
    }
    var openedOnce by rememberSaveable { mutableStateOf(false) }
    val submitted = submittedQuery.takeIf { it.isNotBlank() }?.let { SearchHistoryEntry(it, submittedFilter) }
    val editingQuery = query.trim().takeIf { it.isNotBlank() && submitted == null && !home.localMode }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val imeBottom = WindowInsets.ime.getBottom(density)
    val imeVisible = searchImeVisible(imeBottom, WindowInsets.navigationBars.getBottom(density))
    val bottomAnchor = searchBottomAnchor(imeVisible, with(density) { imeBottom.toDp() }, bottomPadding)
    var filterHeight by remember { mutableStateOf(48.dp) }
    LaunchedEffect(topPadding, filterHeight) { onFloatingChromeBottom(topPadding + com.tokimusic.app.ui.components.FloatingHeaderGeometry.secondaryGapDp.dp + filterHeight) }
    var editorHeight by remember { mutableStateOf(56.dp) }
    val searchHaze = rememberHazeState()
    val searchBackdrop = rememberCodesignBackdrop()
    BackHandler(enabled = imeVisible) { keyboard?.hide(); focusManager.clearFocus() }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (!openedOnce && !home.localMode) {
            openedOnce = true
            androidx.compose.runtime.withFrameNanos { }
            focus.requestFocus()
            keyboard?.show()
        } else if (submitted != null && !home.localMode) {
            vm.ensureSearchResults(submitted)
        }
    }
    // Only unsubmitted edits request hints; a submitted query owns its four caches.
    // VM token checks and the visible key below prevent stale suggestions from flashing.
    LaunchedEffect(editingQuery, filter, searchSource, home.localMode, neteaseEnabled, qqEnabled) {
        if (editingQuery != null) vm.requestSearchSuggestions(editingQuery, filter)
        else vm.cancelSearchSuggestions()
    }
    DisposableEffect(vm) { onDispose { vm.cancelSearchSuggestions() } }
    val submit: (SearchHistoryEntry) -> Unit = { entry ->
        if (entry.query.isNotBlank() && !home.localMode) {
            keyboard?.hide()
            focusManager.clearFocus()
            val clean = entry.copy(query = entry.query.trim())
            query = clean.query
            filter = clean.filter
            submittedQuery = clean.query
            submittedFilter = clean.filter
            expandedHistory = null
            vm.submitSearch(clean)
            history = vm.readSearchHistory()
        }
    }
    val navigate: (() -> Unit) -> Unit = { action ->
        keyboard?.hide()
        focusManager.clearFocus()
        vm.cancelSearchSuggestions()
        action()
    }
    // The scrolling body fills the page. Start/end content padding gives
    // the controls space without clipping the scroll viewport: results can
    // pass behind the real glass title, scope chips, input and MiniPlayer.
    ProvideCodesignBackdrop(searchHaze, searchBackdrop) {
    Box(Modifier.fillMaxSize().background(tokiPageBackground()), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = 680.dp).fillMaxSize()) {
            val topContentInset = topPadding + com.tokimusic.app.ui.components.FloatingHeaderGeometry.secondaryGapDp.dp + filterHeight
            val bottomContentInset = bottomAnchor + 8.dp + editorHeight
            // An independent source samples the body only. Do not sample the
            // ancestor Haze source containing the controls themselves.
            Box(Modifier.fillMaxSize().hazeSource(searchHaze).recordCodesignPage(searchBackdrop).background(tokiPageBackground())) {
                if (editingQuery != null) {
                    val visible = suggestionState.takeIf { state ->
                        state.key?.let { it.query == editingQuery && it.filter == filter && it.source == searchSource } == true
                    }
                    composeKey(editingQuery, filter) {
                        SearchSuggestionsBody(
                            suggestions = visible?.suggestions.orEmpty(),
                            loading = visible == null || visible.loading,
                            topContentInset = topContentInset,
                            bottomContentInset = bottomContentInset,
                            onSubmit = submit,
                        )
                    }
                } else if (submitted != null) {
                    composeKey(submitted.query, submitted.filter) {
                        SearchResultsPage(
                            vm, submitted.query, submitted.filter, topContentInset, bottomContentInset,
                            onEdit = { focus.requestFocus(); keyboard?.show() },
                            onOpenPlaylist = { id -> navigate { onOpenPlaylist(id) } },
                            onOpenArtist = { id -> navigate { onOpenArtist(id) } },
                            onOpenQqArtist = { mid -> navigate { onOpenQqArtist(mid) } },
                            showQueryHeader = false,
                        )
                    }
                } else if (history.isNotEmpty()) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                        .padding(top = topContentInset + 12.dp, bottom = bottomContentInset + 16.dp)) {
                        TokiText(
                            stringResource(R.string.search_history),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                        )
                        history.forEachIndexed { index, entry ->
                            composeKey(entry.query, entry.filter) {
                                SearchHistoryRow(
                                    entry = entry,
                                    index = index,
                                    count = history.size,
                                    expanded = expandedHistory == entry,
                                    canSearch = !home.localMode,
                                    onExpand = { expandedHistory = if (expandedHistory == entry) null else entry },
                                    onSearch = { submit(entry) },
                                    onDelete = {
                                        vm.deleteSearchHistory(entry)
                                        history = vm.readSearchHistory()
                                        expandedHistory = null
                                    },
                                )
                            }
                        }
                    }
                }
            }
            // The body is the one source; scope labels stay above the full-strength mask.
            TokiChromeProgressiveTopBar(
                state = searchHaze, occupiedHeight = topContentInset,
                modifier = Modifier.align(Alignment.TopCenter),
            )
            Row(
                Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(top = topPadding + com.tokimusic.app.ui.components.FloatingHeaderGeometry.secondaryGapDp.dp)
                    .padding(horizontal = 16.dp).horizontalScroll(rememberScrollState())
                    .onSizeChanged { filterHeight = with(density) { it.height.toDp() } },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                searchScopeOptions.forEach { option ->
                    TokiFloatingFilterChip(
                        label = stringResource(option.labelRes),
                        selected = option == filter,
                        hazeState = searchHaze,
                        enabled = !home.localMode,
                        onClick = {
                            if (filter != option) {
                                filter = option
                                expandedHistory = null
                                vm.cancelSearchSuggestions()
                                // Switch the visible category of the last submitted
                                // keyword. This never adds history or reissues an
                                // already active four-scope batch.
                                if (submittedQuery.isNotBlank()) {
                                    submittedFilter = option
                                    vm.ensureSearchResults(SearchHistoryEntry(submittedQuery, option))
                                }
                            }
                        },
                    )
                }
            }
            Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, bottom = bottomAnchor + 8.dp)) {
                TextField(
                    value = query,
                    onValueChange = {
                        val keywordChanged = query.trim() != it.trim()
                        query = it
                        expandedHistory = null
                        // Whitespace-only edits keep the same normalized request key.
                        if (keywordChanged) vm.cancelSearchSuggestions()
                        if (submittedQuery.isNotBlank() && it.trim() != submittedQuery) {
                            submittedQuery = ""
                            // An edited keyword is not the previous submitted search.
                            // Stop outstanding metadata requests before showing hints.
                            vm.closeSearchResults()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                        .onSizeChanged { editorHeight = with(density) { it.height.toDp() } }
                        .tokiSolidChromeShadow(CircleShape).clip(CircleShape).tokiChromeGlass(searchHaze).tokiChromeRim(CircleShape)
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
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        disabledContainerColor = Color.Transparent,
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
            }
        }
    }
    }
}

/** Same segmented card, expansion motion and reusable action buttons as playlist rows. */
@Composable
private fun SearchHistoryRow(
    entry: SearchHistoryEntry,
    index: Int,
    count: Int,
    expanded: Boolean,
    canSearch: Boolean,
    onExpand: () -> Unit,
    onSearch: () -> Unit,
    onDelete: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val selectProgress = animateSongRowSelection(expanded)
    val container by animateColorAsState(
        if (expanded) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = if (LocalReduceMotion.current) snap() else TokiMotion.colorTween(),
        label = "historySelectionTint",
    )
    Column(Modifier.detailListRowFrame(positionOf(index, count), selectProgress).background(container).pressDim(interaction)) {
        Row(
            Modifier.fillMaxWidth().combinedClickable(
                interactionSource = interaction,
                indication = null,
                onClick = { if (canSearch) onSearch() else onExpand() },
                onLongClick = onExpand,
            ).padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(20.dp))
            TokiText(entry.query, Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            TokiText(stringResource(entry.filter.labelRes), style = MaterialTheme.typography.labelMedium)
        }
        val reduceMotion = LocalReduceMotion.current
        AnimatedVisibility(
            visible = expanded,
            enter = if (reduceMotion) EnterTransition.None else expandVertically(TokiMotion.standard()) + fadeIn(TokiMotion.fade()),
            exit = if (reduceMotion) ExitTransition.None else shrinkVertically(TokiMotion.exitTween()) + fadeOut(TokiMotion.exitTween()),
        ) {
            SharedInlineSongActions(theme = null, actions = listOf(
                InlineSongActionSpec(stringResource(R.string.nav_search), Icons.Rounded.Search, enabled = canSearch, onClick = onSearch),
                InlineSongActionSpec(stringResource(R.string.sheet_delete), Icons.Rounded.Delete, onClick = onDelete),
            ))
        }
    }
}

@Composable
private fun SearchSuggestionsBody(
    suggestions: List<SearchSuggestion>,
    loading: Boolean,
    topContentInset: Dp,
    bottomContentInset: Dp,
    onSubmit: (SearchHistoryEntry) -> Unit,
) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())
        .padding(top = topContentInset + 12.dp, bottom = bottomContentInset + 16.dp)) {
        TokiText(
            stringResource(R.string.search_suggestions),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
        suggestions.forEachIndexed { index, suggestion ->
            val entry = suggestion.entry
            Row(
                Modifier.detailListRowFrame(positionOf(index, suggestions.size))
                    .background(MaterialTheme.colorScheme.surfaceContainer)
                    .clickable { onSubmit(entry) }.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(if (suggestion.fromHistory) Icons.Rounded.History else Icons.Rounded.Search,
                    contentDescription = null, modifier = Modifier.size(20.dp))
                Column(Modifier.weight(1f)) {
                    TokiText(entry.query, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (suggestion.subtitle.isNotBlank()) TokiText(suggestion.subtitle,
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                TokiText(stringResource(entry.filter.labelRes), style = MaterialTheme.typography.labelMedium)
            }
        }
        if (suggestions.isEmpty() && !loading) TokiText(
            stringResource(R.string.search_no_suggestions),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
        )
        if (loading) Row(Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            TokiText(stringResource(R.string.search_searching), style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

internal val searchScopeOptions = listOf(SearchFilter.Artists, SearchFilter.Songs, SearchFilter.Lyrics, SearchFilter.Playlists)

internal fun searchImeVisible(imeBottom: Int, navigationBottom: Int): Boolean =
    imeBottom > navigationBottom.coerceAtLeast(0)

/** IME takes precedence; its full bottom inset already includes system navigation. */
internal fun searchBottomAnchor(imeVisible: Boolean, imeBottom: Dp, chromeBottom: Dp): Dp =
    if (imeVisible) imeBottom.coerceAtLeast(0.dp) else chromeBottom.coerceAtLeast(0.dp)

private fun SearchFilter.hintRes() = when (this) {
    SearchFilter.Songs -> R.string.search_hint_songs
    SearchFilter.Playlists -> R.string.search_hint_playlists
    SearchFilter.Artists -> R.string.search_hint_artists
    SearchFilter.Lyrics -> R.string.search_hint_lyrics
}
