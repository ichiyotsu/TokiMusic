package com.tokimusic.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.data.qqskill.QqDailyTrack
import com.tokimusic.app.ui.components.TokiDialog
import com.tokimusic.app.ui.components.TokiText

/** Lists only official track metadata; explicit tap opens the provider detail page. */
@Composable
internal fun QqOfficialDailyDialog(tracks: List<QqDailyTrack>, stale: Boolean, onDismiss: () -> Unit) {
    val uri = LocalUriHandler.current
    TokiDialog(
        icon = Icons.Rounded.MusicNote,
        title = stringResource(R.string.qq_official_daily_title),
        subtitle = stringResource(if (stale) R.string.qq_official_stale else R.string.qq_official_daily_hint),
        dismissText = stringResource(R.string.settings_close),
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            tracks.forEachIndexed { index, track ->
                Card(
                    onClick = { runCatching { uri.openUri(track.detailUrl) } },
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                ) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TokiText((index + 1).toString(), style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Column(Modifier.weight(1f)) {
                            TokiText(track.title, style = MaterialTheme.typography.bodyLarge)
                            TokiText(track.artist, style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Rounded.NorthEast, contentDescription = stringResource(R.string.qq_official_open_detail),
                            modifier = Modifier.size(24.dp))
                    }
                }
            }
        }
    }
}
