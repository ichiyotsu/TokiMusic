package com.tokimusic.app.player

import androidx.media3.common.ForwardingSimpleBasePlayer
import androidx.media3.common.Player
import androidx.media3.common.SimpleBasePlayer
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture

internal data class SystemMediaLyricTitle(val songKey: String, val line: String)

private val systemMediaLyricSpaces = Regex("\\s+")

internal fun systemMediaLyricTitle(
    enabled: Boolean, isPlaying: Boolean, songKey: String?, line: String?,
): SystemMediaLyricTitle? {
    if (!enabled || !isPlaying || songKey.isNullOrBlank() || line.isNullOrBlank()) return null
    val text = line.trim().replace(systemMediaLyricSpaces, " ")
    if (text.isEmpty()) return null
    val clipped = if (text.codePointCount(0, text.length) > 120) {
        text.substring(0, text.offsetByCodePoints(0, 119)).trimEnd() + "…"
    } else text
    return SystemMediaLyricTitle(songKey, clipped)
}

/** Shuffle and one-track repeat use the same directional semantics across media buttons. */
internal fun sessionDirectionalSeekTarget(
    mode: PlayMode, queueSize: Int, index: Int, seekCommand: Int, shuffleOrder: List<Int> = emptyList(),
): Int? {
    if (index !in 0 until queueSize) return null
    val next = when (seekCommand) {
        Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM -> true
        Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM -> false
        else -> return null
    }
    return when (mode) {
        PlayMode.Shuffle -> (if (next) shuffleNextIndex(shuffleOrder, index) else shufflePreviousIndex(shuffleOrder, index))
            ?.takeIf { it in 0 until queueSize }
        PlayMode.RepeatOne -> index
        else -> null
    }
}

private val directionalSeekCommands = listOf(
    Player.COMMAND_SEEK_TO_NEXT, Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM,
    Player.COMMAND_SEEK_TO_PREVIOUS, Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM,
)

/**
 * Project the media session's current title and map direction-specific commands.
 * The timeline and the engine's
 * MediaItems are never replaced, so audio, media IDs and queue/progress stay intact.
 */
@UnstableApi
internal class SystemLyricSessionPlayer(private val engine: Player) : ForwardingSimpleBasePlayer(engine) {
    private var title: SystemMediaLyricTitle? = null
    private var playMode = PlayMode.Sequential
    private var shuffleOrder = emptyList<Int>()

    fun updatePlayMode(next: PlayMode, order: List<Int>) {
        if (playMode == next && shuffleOrder == order) return
        playMode = next
        shuffleOrder = order
        invalidateState()
    }

    private fun controlsDirection() = playMode == PlayMode.Shuffle || playMode == PlayMode.RepeatOne

    override fun handleSeek(mediaItemIndex: Int, positionMs: Long, seekCommand: Int): ListenableFuture<*> {
        if (!controlsDirection() || seekCommand !in directionalSeekCommands) {
            return super.handleSeek(mediaItemIndex, positionMs, seekCommand)
        }
        val target = sessionDirectionalSeekTarget(playMode, engine.mediaItemCount, engine.currentMediaItemIndex, seekCommand, shuffleOrder)
            ?: return Futures.immediateFuture(Unit)
        return super.handleSeek(target, 0L, Player.COMMAND_SEEK_TO_MEDIA_ITEM)
    }

    fun updateLyricTitle(next: SystemMediaLyricTitle?) {
        if (title == next) return
        title = next
        invalidateState()
    }

    override fun getState(): SimpleBasePlayer.State {
        var normal = super.getState()
        if (controlsDirection() && normal.availableCommands.contains(Player.COMMAND_SEEK_TO_MEDIA_ITEM) &&
            normal.availableCommands.contains(Player.COMMAND_GET_TIMELINE)
        ) {
            val commands = normal.availableCommands.buildUpon()
            for (command in directionalSeekCommands) {
                val target = sessionDirectionalSeekTarget(playMode, engine.mediaItemCount, engine.currentMediaItemIndex, command, shuffleOrder)
                if (target == null) commands.remove(command) else commands.add(command)
            }
            normal = normal.buildUpon().setAvailableCommands(commands.build()).build()
        }
        val projected = title ?: return normal
        if (!engine.isPlaying ||
            !engine.isCommandAvailable(Player.COMMAND_GET_CURRENT_MEDIA_ITEM) ||
            !engine.isCommandAvailable(Player.COMMAND_GET_METADATA) ||
            !engine.isCommandAvailable(Player.COMMAND_GET_TIMELINE)
        ) return normal
        val songKey = engine.currentMediaItem?.mediaMetadata?.extras?.getString(SESSION_LYRIC_KEY)
        if (songKey != projected.songKey) return normal
        val metadata = engine.mediaMetadata.buildUpon()
            .setTitle(projected.line)
            .setDisplayTitle(projected.line)
            .build()
        val tracks = if (engine.isCommandAvailable(Player.COMMAND_GET_TRACKS)) engine.currentTracks else Tracks.EMPTY
        return normal.buildUpon().setPlaylist(engine.currentTimeline, tracks, metadata).build()
    }
}
