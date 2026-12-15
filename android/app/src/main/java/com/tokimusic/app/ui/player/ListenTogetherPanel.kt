package com.tokimusic.app.ui.player

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.tokimusic.app.R
import com.tokimusic.app.data.api.buildLtShareLink
import com.tokimusic.app.data.api.parseLtInvite
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.components.ExpressiveActionHeight
import com.tokimusic.app.ui.components.ExpressiveActionShape
import com.tokimusic.app.ui.components.TokiFloatingGlassSheet
import com.tokimusic.app.ui.components.reportFloatingSheetContentHeight
import com.tokimusic.app.ui.components.TokiSettingsCard
import com.tokimusic.app.ui.components.TokiText
import com.tokimusic.app.ui.theme.CoverColors
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.detailCoverThemeFor
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.flow.first

/** The host invites through Android's recipient chooser; guests paste the complete invite. */
private fun showInviteChooser(context: Context, link: String) {
    val invite = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, link)
    }
    runCatching {
        context.startActivity(Intent.createChooser(invite, context.getString(R.string.lt_invite_friend)))
    }.onFailure {
        Toast.makeText(context, R.string.lt_share_unavailable, Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun ListenTogetherPanel(
    vm: AppViewModel,
    pad: Boolean,
    hazeState: HazeState? = null,
    coverColors: CoverColors? = null,
    onDismiss: () -> Unit,
) {
    val lt by vm.listenTogetherState.collectAsState()
    val profile by vm.profile.collectAsState()
    val playerState by vm.player.state.collectAsState()
    val context = LocalContext.current
    val lightMode = !LocalDarkTheme.current
    var inviteAfterCreate by remember { mutableStateOf(false) }
    var invitation by rememberSaveable { mutableStateOf("") }
    val currentSong = playerState.queue.getOrNull(playerState.index)
    val shareSongId = if (currentSong?.source == MusicSource.NETEASE) currentSong.id else 0L
    LaunchedEffect(inviteAfterCreate) {
        if (inviteAfterCreate) {
            val result = vm.listenTogetherState.first { !it.busy }
            inviteAfterCreate = false
            if (result.inRoom && result.isHost && result.roomId.isNotBlank() && result.inviterId > 0) {
                showInviteChooser(context, buildLtShareLink(shareSongId, result.roomId, result.inviterId))
            }
        }
    }
    TokiFloatingGlassSheet(
        onDismiss = onDismiss,
        hazeState = hazeState,
        coverColors = coverColors,
        pageTint = coverColors?.let { detailCoverThemeFor(it, lightMode = lightMode).container },
        initiallyExpanded = true,
        quickEntrance = true,
    ) {
        Column(
            Modifier.weight(1f, fill = false)
                .align(Alignment.CenterHorizontally)
                .then(if (pad) Modifier.widthIn(max = 640.dp) else Modifier)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .reportFloatingSheetContentHeight()
                .padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TokiText(
                    stringResource(R.string.player_listen_together),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f),
                )
                if (lt.busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            }
            Spacer(Modifier.height(8.dp))
            TokiSettingsCard(horizontalMargin = 0.dp) {
                if (!lt.inRoom) {
                    if (profile == null) {
                        TokiText(
                            stringResource(R.string.msg_login_netease_first),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                    }
                    Button(
                        onClick = {
                            vm.listenTogether.create()
                            inviteAfterCreate = vm.listenTogetherState.value.busy || vm.listenTogetherState.value.isHost
                        },
                        enabled = !lt.busy,
                        modifier = Modifier.fillMaxWidth().height(ExpressiveActionHeight),
                        shape = ExpressiveActionShape,
                    ) {
                        TokiText(stringResource(R.string.lt_invite_friend))
                    }
                    TokiText(
                        stringResource(R.string.lt_invite_friend_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                    Spacer(Modifier.height(16.dp))
                    TokiText(stringResource(R.string.lt_join_section), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    val parsed = remember(invitation) { parseLtInvite(invitation) }
                    val validInvite = parsed?.first?.isNotBlank() == true && (parsed?.second ?: 0L) > 0
                    OutlinedTextField(
                        value = invitation,
                        onValueChange = { invitation = it },
                        label = { TokiText(stringResource(R.string.lt_invite_link_label)) },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    FilledTonalButton(
                        onClick = { vm.listenTogether.join(invitation, "") },
                        enabled = !lt.busy && validInvite,
                        modifier = Modifier.fillMaxWidth().height(ExpressiveActionHeight),
                        shape = ExpressiveActionShape,
                    ) {
                        TokiText(stringResource(R.string.lt_join))
                    }
                } else {
                    val link = buildLtShareLink(shareSongId, lt.roomId, lt.inviterId)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TokiText(
                            stringResource(if (lt.isHost) R.string.lt_role_host else R.string.lt_role_guest),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Spacer(Modifier.width(12.dp))
                        TokiText(
                            stringResource(R.string.lt_room_code) + "：" + lt.roomId,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (!lt.isHost && lt.roomSongName != null) {
                        TokiText(
                            stringResource(R.string.lt_syncing_song, lt.roomSongName!!),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 4.dp),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    TokiText(
                        link,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                    )
                    Row(Modifier.padding(top = 4.dp)) {
                        TextButton(onClick = { showInviteChooser(context, link) }) {
                            TokiText(stringResource(R.string.lt_invite_friend))
                        }
                        TextButton(onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            clipboard?.setPrimaryClip(ClipData.newPlainText("listen-together", link))
                            Toast.makeText(context, context.getString(R.string.lt_copied), Toast.LENGTH_SHORT).show()
                        }) { TokiText(stringResource(R.string.lt_copy)) }
                    }
                    Spacer(Modifier.height(8.dp))
                    TokiText(stringResource(R.string.lt_members), style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(4.dp))
                    if (lt.users.isEmpty()) {
                        TokiText(
                            stringResource(R.string.lt_members_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            for (user in lt.users) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    AsyncImage(
                                        user.avatarUrl, user.nickname,
                                        Modifier.size(36.dp).clip(CircleShape),
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    TokiText(user.nickname, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    TextButton(
                        onClick = { vm.listenTogether.leave(); onDismiss() },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        TokiText(
                            stringResource(if (lt.isHost) R.string.lt_end else R.string.lt_leave),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }
}
