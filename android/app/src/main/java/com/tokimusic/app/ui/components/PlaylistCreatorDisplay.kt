package com.tokimusic.app.ui.components

import androidx.compose.runtime.staticCompositionLocalOf
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Playlist

internal data class PlaylistCreatorContext(
    val neteaseId: Long? = null,
    val neteaseName: String? = null,
    val qqId: Long? = null,
    val qqName: String? = null,
    val localName: String? = null,
    val recent: List<Playlist> = emptyList(),
)

internal val LocalPlaylistCreatorContext = staticCompositionLocalOf { PlaylistCreatorContext() }

/** Same author resolution for small cards and detail headings; no account ID
 * is converted into display text, and no provider requests occur here. */
internal fun playlistCreatorDisplayName(playlist: Playlist, context: PlaylistCreatorContext): String? {
    fun displayName(value: String?): String? = value?.trim()?.takeIf { it.isNotEmpty() && !it.all(Char::isDigit) }
    val detail = context.recent.firstOrNull { it.source == playlist.source && it.id == playlist.id }
    val creatorId = playlist.creatorId.takeIf { it > 0L } ?: detail?.creatorId ?: 0L
    val ownName = when (playlist.source) {
        MusicSource.NETEASE -> context.neteaseName.takeIf { creatorId > 0L && creatorId == context.neteaseId }
        MusicSource.QQ -> context.qqName.takeIf { creatorId > 0L && creatorId == context.qqId }
        MusicSource.LOCAL -> null
        else -> null
    }
    return displayName(ownName) ?: displayName(detail?.creatorName) ?: displayName(playlist.creatorName)
        ?: displayName(context.localName).takeIf { playlist.source == MusicSource.LOCAL }
}
