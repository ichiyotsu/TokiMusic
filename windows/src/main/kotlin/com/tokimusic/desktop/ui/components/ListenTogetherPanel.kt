package com.tokimusic.desktop.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tokimusic.desktop.data.api.buildLtShareLink
import com.tokimusic.desktop.player.ListenTogetherController

/** Content only; caller owns popup bounds, back navigation and the lifetime of the room. */
@Composable
fun ListenTogetherPanel(
    controller: ListenTogetherController,
    loggedIn: Boolean,
    currentNeteaseSongId: Long?,
    modifier: Modifier = Modifier,
) {
    val room by controller.state.collectAsState()
    var roomInput by remember { mutableStateOf("") }
    var inviterInput by remember { mutableStateOf("") }
    Column(
        modifier = modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("一起听", style = MaterialTheme.typography.headlineSmall)
        when {
            room.inRoom -> {
                Text(if (room.isHost) "你是房主" else "已加入房间")
                SelectionContainer {
                    Text("房间码：${room.roomId}")
                }
                if (room.isHost) {
                    SelectionContainer {
                        Text(buildLtShareLink(currentNeteaseSongId ?: 0L, room.roomId, room.inviterId))
                    }
                    Text("可选中并复制邀请链接", style = MaterialTheme.typography.bodySmall)
                }
                room.roomSongName?.let { Text("正在同步：$it") }
                room.users.forEach { Text(it.nickname.ifBlank { it.userId.toString() }) }
                Button(onClick = controller::leave) { Text(if (room.isHost) "结束房间" else "退出房间") }
            }
            !loggedIn -> Text("请先登录网易云音乐")
            else -> {
                Button(onClick = controller::create, enabled = !room.busy) { Text("创建房间") }
                OutlinedTextField(
                    roomInput, { roomInput = it }, modifier = Modifier.fillMaxWidth(),
                    label = { Text("邀请链接或房间码") }, enabled = !room.busy, singleLine = true,
                )
                OutlinedTextField(
                    inviterInput, { inviterInput = it }, modifier = Modifier.fillMaxWidth(),
                    label = { Text("邀请人 ID（使用房间码时必填）") }, enabled = !room.busy, singleLine = true,
                )
                Button(
                    onClick = { controller.join(roomInput, inviterInput) },
                    enabled = !room.busy && roomInput.isNotBlank(),
                ) { Text("加入房间") }
            }
        }
    }
}
