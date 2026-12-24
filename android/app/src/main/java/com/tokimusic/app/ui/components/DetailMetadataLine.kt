package com.tokimusic.app.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import com.tokimusic.app.R

/** Always use cumulative minutes:seconds, even when longer than an hour. */
internal fun detailMetadataDuration(ms: Long): String? {
    if (ms <= 0) return null
    val seconds = ms / 1000
    return "${seconds / 60}:${(seconds % 60).toString().padStart(2, '0')}"
}

/** Keep the exact same label order and separator on all detail surfaces. */
@Composable
internal fun DetailMetadataLine(
    songCount: Int?,
    albumCount: Int? = null,
    durationMs: Long = 0L,
    durationComplete: Boolean = true,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    modifier: Modifier = Modifier,
) {
    val items = listOfNotNull(
        songCount?.takeIf { it >= 0 }?.let { stringResource(R.string.detail_metadata_songs, it) },
        albumCount?.takeIf { it >= 0 }?.let { stringResource(R.string.detail_metadata_albums, it) },
        detailMetadataDuration(durationMs)?.let {
            stringResource(if (durationComplete) R.string.detail_metadata_duration
                else R.string.artist_loaded_duration, it)
        },
    )
    if (items.isNotEmpty()) {
        TokiText(
            items.joinToString("丨"),
            modifier = modifier,
            style = MaterialTheme.typography.bodyMedium,
            color = color,
        )
    }
}
