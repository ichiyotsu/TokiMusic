package com.tokimusic.app.data.playback

import com.tokimusic.app.R
import com.tokimusic.app.data.AppStrings
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Song
import kotlinx.coroutines.CancellationException

/** No protocol-specific request in this routing layer. A ready address is not evidence of successful playback. */
internal enum class PlaybackOrigin { Local, Custom, Provider }
internal class PlaybackAddress(val uri: String, val origin: PlaybackOrigin)
internal sealed interface SourcePlaybackResult {
    class Ready(val address: PlaybackAddress) : SourcePlaybackResult
    class Unavailable(val source: MusicSource) : SourcePlaybackResult
}
internal fun SourcePlaybackResult.uriOrNull(): String? = (this as? SourcePlaybackResult.Ready)?.address?.uri

internal fun interface PlaybackSourceAdapter {
    suspend fun resolve(song: Song, interactive: Boolean): PlaybackAddress?
}

internal class LocalPlaybackSource(
    private val exists: suspend (String) -> Boolean,
    private val cached: suspend (Song) -> String?,
    private val onMessage: (String) -> Unit,
) : PlaybackSourceAdapter {
    override suspend fun resolve(song: Song, interactive: Boolean): PlaybackAddress? {
        val uri = if (song.source == MusicSource.LOCAL) song.sourceId.takeIf { it.isNotBlank() && exists(it) }
        else cached(song)
        if (uri.isNullOrBlank()) {
            if (song.source == MusicSource.LOCAL && interactive) onMessage(AppStrings.getOrFallback(R.string.msg_local_file_unavailable, "本地文件不可用"))
            return null
        }
        return PlaybackAddress(uri, PlaybackOrigin.Local)
    }
}
/** Existing opt-in custom source, passed unchanged. No new fallback across online providers. */
internal class CustomPlaybackSource(private val lookup: suspend (Song) -> String?) {
    suspend fun resolve(song: Song): PlaybackAddress? = lookup(song)?.takeIf { it.isNotBlank() }?.let { PlaybackAddress(it, PlaybackOrigin.Custom) }
}

/** Always validate an actual local file first. Only the selected online source may be called. */
internal class PlaybackSourceRouter(
    private val local: PlaybackSourceAdapter,
    private val adapters: Map<MusicSource, PlaybackSourceAdapter>,
    private val blockedReason: (Song) -> String?,
    private val onMessage: (String) -> Unit,
) {
    suspend fun resolve(song: Song, interactive: Boolean): SourcePlaybackResult {
        val unavailable = SourcePlaybackResult.Unavailable(song.source)
        val localResult = local.resolve(song, interactive)
        if (localResult != null) return SourcePlaybackResult.Ready(localResult)
        if (song.source == MusicSource.LOCAL) return unavailable
        // The gate uses actual file validation, not a possibly stale library badge.
        blockedReason(song)?.let { if (interactive) onMessage(it); return unavailable }
        val adapter = adapters[song.source] ?: return unavailable
        val result = try { adapter.resolve(song, interactive) } catch (e: CancellationException) { throw e } catch (_: Exception) { null }
        // A source switched off while awaiting a response may not supply a new online item.
        if (blockedReason(song) != null) return unavailable
        return if (result == null || result.uri.isBlank()) unavailable else SourcePlaybackResult.Ready(result)
    }
}
