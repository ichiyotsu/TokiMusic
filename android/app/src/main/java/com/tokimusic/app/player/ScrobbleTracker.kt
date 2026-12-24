package com.tokimusic.app.player

import com.tokimusic.app.data.model.MusicSource

/** Reporting is opt-in through the existing switch; a verified account and network are required. */
internal fun eligibleScrobbleAccount(
    enabled: Boolean, sourceEnabled: Boolean, loggedIn: Boolean,
    accountId: Long?, hasLoginCookie: Boolean, online: Boolean,
): Long? = accountId?.takeIf { it > 0 && enabled && sourceEnabled && loggedIn && hasLoginCookie && online }

internal data class ScrobbleSample(
    val songId: Long, val source: MusicSource, val queueIndex: Int,
    val generation: Long, val discontinuity: Long, val positionMs: Long,
    val durationMs: Long, val playing: Boolean, val ended: Boolean,
)
internal data class ScrobbleSubmission(val accountId: Long, val songId: Long, val seconds: Int)

/** Conservative elapsed-position accounting. Never infer listening from a seek or autoplay request. */
internal class ScrobbleTracker {
    private var accountId: Long? = null
    private var previous: ScrobbleSample? = null
    private var previousAtMs = 0L
    private var playedMs = 0L
    private var attempted = false

    fun reset() {
        accountId = null
        previous = null
        playedMs = 0L
        attempted = false
    }

    fun update(eligibleAccount: Long?, sample: ScrobbleSample?, nowMs: Long): List<ScrobbleSubmission> {
        if (eligibleAccount == null) {
            reset()
            return emptyList()
        }
        if (accountId != eligibleAccount) {
            reset()
            accountId = eligibleAccount
        }
        // A controller/metadata transition may briefly lack a snapshot; do not falsely
        // interpret it as an end or start a duplicate episode.
        if (sample == null) {
            previous = previous?.copy(playing = false)
            previousAtMs = nowMs
            return emptyList()
        }
        val current = sample.takeIf { it.source == MusicSource.NETEASE && it.songId > 0 }
        val prev = previous
        val reports = mutableListOf<ScrobbleSubmission>()
        fun offer(song: ScrobbleSample, ended: Boolean) {
            val seconds = com.tokimusic.app.ui.scrobbleReportSeconds(
                playedMs, song.durationMs, attempted, ended,
            ) ?: return
            if (seconds <= 0) return
            // An uncertain response must not cause duplicated platform records.
            attempted = true
            reports += ScrobbleSubmission(eligibleAccount, song.songId, seconds)
        }
        val same = current != null && prev != null &&
            current.songId == prev.songId && current.source == prev.source &&
            current.queueIndex == prev.queueIndex && current.generation == prev.generation
        if (!same) {
            prev?.let { offer(it, ended = true) }
            playedMs = 0L
            attempted = false
        } else if (prev != null && current != null) {
            val elapsed = nowMs - previousAtMs
            val advanced = current.positionMs - prev.positionMs
            // Both endpoints must be actual playing, except natural terminal playback.
            // Discontinuity prevents even small forward seeks from inflating the count.
            if (prev.playing && (current.playing || current.ended) &&
                current.discontinuity == prev.discontinuity && elapsed in 1..1_500 &&
                advanced in 1..(elapsed + 150)
            ) playedMs += minOf(advanced, elapsed)
        }
        if (current != null) {
            offer(current, ended = current.ended)
        }
        previous = current
        previousAtMs = nowMs
        return reports
    }
}
