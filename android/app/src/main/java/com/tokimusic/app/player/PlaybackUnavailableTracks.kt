package com.tokimusic.app.player

/** Prevent automatic loops around unavailable items, but allow a new explicit user attempt. */
internal class PlaybackUnavailableTracks {
    private val items = mutableSetOf<Long>()
    operator fun contains(id: Long): Boolean = id in items
    fun mark(id: Long) { items.add(id) }
    fun allowExplicitRetry(id: Long) { items.remove(id) }
    fun clear() { items.clear() }
}
