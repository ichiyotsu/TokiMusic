package com.tokimusic.app.ui.search

import com.tokimusic.app.data.model.MusicSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchSuggestionsTest {
    private fun hint(text: String, filter: SearchFilter = SearchFilter.Songs, subtitle: String = "") =
        SearchSuggestion(SearchHistoryEntry(text, filter), subtitle)

    @Test fun historyThenLocalThenProviderMatchesDeduplicateByKeywordAndCategory() {
        val history = listOf(SearchHistoryEntry("Orbit", SearchFilter.Songs), SearchHistoryEntry("not matching", SearchFilter.Songs),
            SearchHistoryEntry("Orbit", SearchFilter.Artists))
        val local = listOf(hint("orbit"), hint("Orbital note"), hint("local unrelated"), hint("Title", subtitle = "Orbit artist"))
        val remote = listOf(hint("ORBIT"), hint("Provider fuzzy match"), hint("", SearchFilter.Songs))
        val items = mergeSearchSuggestions("  orbi  ", history, local, remote)
        assertEquals(listOf("Orbit", "Orbit", "Orbital note", "Title", "Provider fuzzy match"), items.map { it.entry.query })
        assertTrue(items.take(2).all { it.fromHistory })
        assertEquals(SearchFilter.Artists, items[1].entry.filter)
    }

    @Test fun boundedAndNoRemoteLookupOnEmptyOrSingleCharacterOrExcessivelyLongQueries() {
        val remote = (1..30).map { hint("result $it") }
        assertEquals(MAX_SEARCH_SUGGESTIONS, mergeSearchSuggestions("ok", emptyList(), emptyList(), remote).size)
        assertTrue(mergeSearchSuggestions("   ", emptyList(), emptyList(), remote).isEmpty())
        assertFalse(mayLookupSuggestions(" x "))
        assertFalse(mayLookupSuggestions("x".repeat(101)))
        assertTrue(mayLookupSuggestions("東京"))
        assertTrue(mayLookupSuggestions("xy"))
        assertEquals(350L, SUGGESTION_DEBOUNCE_MS)
    }

    @Test fun clearNewQuerySourceOrCategoryNeverAcceptOldHintResponse() {
        val guard = SearchSuggestionGuard()
        val firstKey = SearchSuggestionKey("one", SearchFilter.Songs, MusicSource.NETEASE)
        val first = guard.beginIfDifferent(firstKey)!!
        assertNull(guard.beginIfDifferent(firstKey))
        assertTrue(guard.accepts(first))
        val second = guard.beginIfDifferent(firstKey.copy(query = "two"))!!
        assertFalse(guard.accepts(first))
        val category = guard.beginIfDifferent(second.key.copy(filter = SearchFilter.Artists))!!
        assertFalse(guard.accepts(second))
        val source = guard.beginIfDifferent(category.key.copy(source = MusicSource.QQ))!!
        assertFalse(guard.accepts(category)); assertTrue(guard.accepts(source))
        guard.clear(); assertFalse(guard.accepts(source))
        assertFalse(guard.accepts(first)); assertTrue(guard.accepts(guard.beginIfDifferent(firstKey)!!))
    }
}
