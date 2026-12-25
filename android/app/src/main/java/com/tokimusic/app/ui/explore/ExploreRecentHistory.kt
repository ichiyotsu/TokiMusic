package com.tokimusic.app.ui.explore

import android.content.Context
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Playlist
import com.tokimusic.app.ui.home.PRIVATE_RADAR_VIRTUAL_ID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject

internal const val EXPLORE_RECENT = "recent_overview"

internal fun recentSourceVisible(source: MusicSource, neteaseEnabled: Boolean, qqEnabled: Boolean): Boolean =
    when (source) {
        MusicSource.NETEASE -> neteaseEnabled
        MusicSource.QQ -> qqEnabled
        MusicSource.LOCAL -> true
        MusicSource.YOUTUBEMUSIC -> false
    }

/** Only explicit detail visits are recorded, not recommendation prefetches. */
internal fun pushRecentPlaylist(history: List<Playlist>, playlist: Playlist): List<Playlist> =
    (listOf(if (playlist.creatorId > 0L) playlist else playlist.copy(creatorId =
        history.firstOrNull { it.source == playlist.source && it.id == playlist.id }?.creatorId ?: 0L)) +
        history.filterNot { it.source == playlist.source && it.id == playlist.id }).take(40)

internal class ExploreRecentHistory(context: Context) {
    private val prefs = context.getSharedPreferences("explore_recent_history", Context.MODE_PRIVATE)
    private val _playlists = MutableStateFlow(load())
    val playlists: StateFlow<List<Playlist>> = _playlists

    private fun load(): List<Playlist> = runCatching {
        val array = JSONArray(prefs.getString("playlists", "[]") ?: "[]")
        (0 until array.length().coerceAtMost(40)).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            val source = runCatching { MusicSource.valueOf(o.optString("source")) }.getOrNull() ?: return@mapNotNull null
            val name = o.optString("name")
            val id = o.optLong("id", 0)
            if (id == 0L || (source == MusicSource.NETEASE && id == PRIVATE_RADAR_VIRTUAL_ID) || name.isBlank()) null
            else Playlist(id, name,
                coverUrl = o.optString("cover"), trackCount = o.optInt("count"),
                creatorName = o.optString("creator"), creatorId = o.optLong("creatorId", 0L), source = source, sourceId = o.optString("sourceId"))
        }
    }.getOrDefault(emptyList())

    fun record(playlist: Playlist) {
        if (playlist.id == 0L || playlist.name.isBlank() ||
            (playlist.source == MusicSource.NETEASE && playlist.id == PRIVATE_RADAR_VIRTUAL_ID)) return
        val next = pushRecentPlaylist(_playlists.value, playlist)
        if (next == _playlists.value) return
        _playlists.value = next
        val array = JSONArray()
        next.forEach { entry -> array.put(JSONObject()
            .put("id", entry.id).put("name", entry.name).put("cover", entry.coverUrl)
            .put("count", entry.trackCount).put("creator", entry.creatorName).put("creatorId", entry.creatorId)
            .put("source", entry.source.name).put("sourceId", entry.sourceId)) }
        prefs.edit().putString("playlists", array.toString()).apply()
    }
}
