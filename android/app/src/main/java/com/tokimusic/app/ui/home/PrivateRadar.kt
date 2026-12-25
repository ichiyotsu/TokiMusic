package com.tokimusic.app.ui.home

import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Playlist
import com.tokimusic.app.data.model.Song

/** NetEase's account-personalized "私人雷达" dynamic playlist metadata ID.
 * It is not the account's weekly listening history or the new-song feed.
 * The existing authenticated playlist-detail service is the only lookup.
 */
internal const val PRIVATE_RADAR_METADATA_ID = 3136952023L
internal const val PRIVATE_RADAR_VIRTUAL_ID = -2L

/** Null means the source did not return verifiable radar metadata. An empty
 * list means the requested radar playlist actually has no tracks.
 */
internal fun privateRadarMetadataTracks(response: Pair<Playlist, List<Song>>?): List<Song>? {
    val (playlist, tracks) = response ?: return null
    val name = playlist.name.trim()
    // The fixed dynamic ID is essential. The title may append a localized
    // description after the radar label (e.g. 私人雷达 | 根据听歌记录为你打造).
    if (playlist.id != PRIVATE_RADAR_METADATA_ID ||
        playlist.source != MusicSource.NETEASE ||
        !(name.startsWith("私人雷达") || name.startsWith("私人雷達"))
    ) return null
    val usable = tracks.filter { song ->
        song.source == MusicSource.NETEASE && song.id > 0L && song.name.isNotBlank()
    }.distinctBy { it.id }
    // A nonempty advertised playlist with no usable track metadata is an
    // incomplete response, not proof that the personalized list became empty.
    return if (usable.isEmpty() && (playlist.trackCount > 0 || tracks.isNotEmpty())) null else usable
}

internal data class PrivateRadarResult(val songs: List<Song>, val stale: Boolean)

/** Keep real previously verified metadata on a transient failure only for
 * the same account; a successful empty playlist clears the old result.
 */
internal fun resolvePrivateRadarResult(
    accountUid: Long,
    previousAccountUid: Long?,
    previousSongs: List<Song>,
    response: Pair<Playlist, List<Song>>?,
): PrivateRadarResult {
    val tracks = privateRadarMetadataTracks(response)
    if (tracks != null) return PrivateRadarResult(tracks, stale = false)
    val prior = previousSongs.takeIf { accountUid == previousAccountUid }.orEmpty()
    return PrivateRadarResult(prior, stale = prior.isNotEmpty())
}

/** An unavailable playlist still has a retry card for a verified account. */
internal fun privateRadarVisible(neteaseEnabled: Boolean, localMode: Boolean, accountUid: Long?): Boolean =
    neteaseEnabled && !localMode && accountUid != null && accountUid > 0L

/** Gate both the Home card and virtual detail against live source/identity.
 * Stale state from another account cannot become a visible song list.
 */
internal fun visiblePrivateRadarTracks(
    neteaseEnabled: Boolean,
    localMode: Boolean,
    accountUid: Long?,
    radarAccountUid: Long?,
    tracks: List<Song>,
): List<Song> =
    if (privateRadarVisible(neteaseEnabled, localMode, accountUid) && accountUid == radarAccountUid)
        tracks
    else emptyList()
