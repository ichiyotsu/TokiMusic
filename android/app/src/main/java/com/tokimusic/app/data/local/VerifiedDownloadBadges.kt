package com.tokimusic.app.data.local

import android.net.Uri
import java.io.File

/** Only an actual, nonempty app download may advertise the download badge. */
internal fun verifiedDownloadBadgeKeys(downloadDir: File, tracks: List<LocalTrack>): Set<String> = buildSet {
    val root = runCatching { downloadDir.canonicalFile }.getOrNull() ?: return@buildSet
    for (track in tracks) {
        val source = track.originSource
        if (source !in setOf("NETEASE", "QQ") || track.originId.isBlank()) continue
        val uri = Uri.parse(track.uri)
        if (uri.scheme != "file") continue
        val path = uri.path ?: continue
        val file = runCatching { File(path).canonicalFile }.getOrNull() ?: continue
        if (file.parentFile != root || !file.name.startsWith("dl_") ||
            !file.isFile || !file.canRead() || file.length() <= 0L) continue
        add("LOCAL:${track.uri}")
        add("$source:${track.originId}")
    }
}
