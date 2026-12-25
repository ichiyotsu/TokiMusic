package com.tokimusic.app.ui.search

import com.tokimusic.app.data.model.MusicSource

internal const val SUGGESTION_DEBOUNCE_MS = 350L
internal const val MAX_SEARCH_SUGGESTIONS = 8

internal data class SearchSuggestion(
    val entry: SearchHistoryEntry,
    val subtitle: String = "",
    val fromHistory: Boolean = false,
)

internal data class SearchSuggestionKey(val query: String, val filter: SearchFilter, val source: MusicSource)
internal data class SearchSuggestionToken(val key: SearchSuggestionKey, val generation: Long)
internal data class SearchSuggestionState(
    val key: SearchSuggestionKey? = null,
    val suggestions: List<SearchSuggestion> = emptyList(),
    val loading: Boolean = false,
)

/** Query, category or source changes invalidate older delayed/in-flight responses. */
internal class SearchSuggestionGuard {
    private var generation = 0L
    var active: SearchSuggestionToken? = null
        private set

    fun beginIfDifferent(key: SearchSuggestionKey): SearchSuggestionToken? {
        if (active?.key == key) return null
        return SearchSuggestionToken(key, ++generation).also { active = it }
    }

    fun clear() { active = null }
    fun accepts(token: SearchSuggestionToken): Boolean = active == token
}

/** Single-character queries still match local/history; avoid excessively broad provider calls. */
internal fun mayLookupSuggestions(query: String): Boolean = query.trim().length in 2..100

/** Priority: matching history, matching current/local metadata, then genuine provider matches.
 * Metadata lookup can return fuzzy/pinyin matches, so its own result ordering is preserved.
 * History priority is stable and dedup is case-insensitive per keyword/category. */
internal fun mergeSearchSuggestions(
    rawQuery: String,
    history: List<SearchHistoryEntry>,
    local: List<SearchSuggestion>,
    remote: List<SearchSuggestion> = emptyList(),
): List<SearchSuggestion> {
    val query = rawQuery.trim()
    if (query.isBlank()) return emptyList()
    fun matches(word: String) = word.contains(query, ignoreCase = true)
    val historyMatches = history.filter { matches(it.query) }
        .sortedBy { !it.query.startsWith(query, ignoreCase = true) }
        .map { SearchSuggestion(it, fromHistory = true) }
    val localMatches = local.filter { matches(it.entry.query) || matches(it.subtitle) }
        .sortedBy { !it.entry.query.startsWith(query, ignoreCase = true) }
    return (historyMatches.asSequence() + localMatches.asSequence() + remote.asSequence())
        .map { it.copy(entry = it.entry.copy(query = it.entry.query.trim())) }
        .filter { it.entry.query.isNotEmpty() }
        .distinctBy { it.entry.filter to it.entry.query.lowercase() }
        .take(MAX_SEARCH_SUGGESTIONS)
        .toList()
}
