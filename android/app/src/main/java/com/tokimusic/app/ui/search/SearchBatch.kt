package com.tokimusic.app.ui.search

import com.tokimusic.app.data.model.MusicSource

internal data class SearchBatchKey(val query: String, val source: MusicSource)
internal data class SearchBatchToken(val key: SearchBatchKey, val generation: Long)

/** Only the latest submitted keyword and source can publish; retyping an old keyword
 * after clear/start still gets a fresh generation and rejects an older response. */
internal class SearchBatchGuard {
    private var generation = 0L
    var active: SearchBatchToken? = null
        private set

    /** Null means the query/source is already fetching or cached; scope selection must reuse it. */
    fun beginIfDifferent(key: SearchBatchKey): SearchBatchToken? {
        if (active?.key == key) return null
        return SearchBatchToken(key, ++generation).also { active = it }
    }
    fun clear() { active = null }
    fun accepts(token: SearchBatchToken): Boolean = active == token
}

/** Exactly the existing metadata searches. QQ has no lyrics endpoint; offline/removed
 * sources have none. Preferred scope is first without changing supported scope count. */
internal fun searchPrefetchScopes(source: MusicSource, preferred: SearchFilter): List<SearchFilter> {
    val scopes = when (source) {
        MusicSource.NETEASE -> SearchFilter.entries.toList()
        MusicSource.QQ -> SearchFilter.entries.filterNot { it == SearchFilter.Lyrics }
        else -> emptyList()
    }
    return if (preferred in scopes) listOf(preferred) + scopes.filterNot { it == preferred } else scopes
}
