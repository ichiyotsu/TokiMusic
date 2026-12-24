package com.tokimusic.app.ui.search

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.components.TokiText
import com.tokimusic.app.ui.theme.tokiPageBackground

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
) {
    val home by vm.home.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }
    var submittedQuery by rememberSaveable { mutableStateOf("") }
    var submittedFilter by rememberSaveable { mutableStateOf(SearchFilter.Songs) }
    val history = remember(submittedQuery, submittedFilter) { vm.readSearchHistory() }
    var filter by rememberSaveable {
        mutableStateOf(history.firstOrNull()?.filter ?: SearchFilter.Songs)
    }
    var openedOnce by rememberSaveable { mutableStateOf(false) }
    val submitted = submittedQuery.takeIf { it.isNotBlank() }?.let { SearchHistoryEntry(it, submittedFilter) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val density = LocalDensity.current
    val imeVisible = searchImeVisible(WindowInsets.ime.getBottom(density), WindowInsets.navigationBars.getBottom(density))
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
    val submit: (SearchHistoryEntry) -> Unit = { entry ->
        if (entry.query.isNotBlank() && !home.localMode) {
            keyboard?.hide()
            focusManager.clearFocus()
            val clean = entry.copy(query = entry.query.trim())
            query = clean.query
            filter = clean.filter
            submittedQuery = clean.query
            submittedFilter = clean.filter
            vm.submitSearch(clean)
        }
    }
    val navigate: (() -> Unit) -> Unit = { action ->
        keyboard?.hide()
        focusManager.clearFocus()
        action()
    }
    Box(
        Modifier.fillMaxSize().background(tokiPageBackground())
            .padding(top = topPadding)
            .then(if (imeVisible) Modifier.windowInsetsPadding(WindowInsets.ime.only(WindowInsetsSides.Bottom))
                  else Modifier.padding(bottom = bottomPadding)),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            Modifier.widthIn(max = 680.dp).fillMaxSize().padding(top = 8.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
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
                if (submitted != null) {
                    SearchResultsPage(
                        vm, submitted.query, submitted.filter, 0.dp, 0.dp,
                        onEdit = { focus.requestFocus(); keyboard?.show() },
                        onOpenPlaylist = { id -> navigate { onOpenPlaylist(id) } },
                        onOpenArtist = { id -> navigate { onOpenArtist(id) } },
                        onOpenQqArtist = { mid -> navigate { onOpenQqArtist(mid) } },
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
