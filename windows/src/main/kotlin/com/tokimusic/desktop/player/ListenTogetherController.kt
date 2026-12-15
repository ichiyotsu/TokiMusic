package com.tokimusic.desktop.player

import com.tokimusic.desktop.data.api.LtUser
import com.tokimusic.desktop.data.api.NeteaseApi
import com.tokimusic.desktop.data.api.parseLtInvite
import com.tokimusic.desktop.data.MusicSource
import com.tokimusic.desktop.data.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch

/**
 * 一起听会话控制器（本轮 0146）。同步是叠加在现有播放器之上的一层：
 * 本类只读 PlayerController 的状态、调用它既有的 toggle/seekTo，并通过
 * AppViewModel 的 play() 切歌；关房即取消全部循环，与播放器完全脱离，
 * 不改播放器任何既有逻辑。
 *
 * 机制（全部出自上游 module/listentogether_* 与官方主机参考页）：
 * - 房主：1 秒监视本地播放快照，变化经 decideHostPublish 翻译成
 *   play/command/report（GOTO/PLAY/PAUSE/seek）与 sync/list REPLACE；
 *   每 10 秒 heartbeat 发布当前 songId/playStatus/progress（毫秒）。
 *   只发布 NeteaseMusic 源歌曲，非网易云歌曲在房期间不外发。
 * - 访客：每 3 秒 room/check 取房间播放状态（响应形状上游未给，
 *   解析是防御式多路径，见 ListenTogether.kt），经 decideGuestFollow
 *   跟随切歌 / 对齐播放态 / 进度（容差 2.5 秒）；每 15 秒刷新一次
 *   sync/playlist/get 的房间列表作为本地队列。访客不发心跳——上游
 *   没有访客上报播放状态的语义证据，访客在房靠 accept + status。
 * - 双方：每 15 秒 status/get 巡查在房状态（响应形状见参考页），
 *   服务端确认不在房才解散本地会话；网络失败只跳过本轮，不误散房。
 * - 结束/退出：上游只有 end/v2 一条路，房主「结束」与访客「退出」
 *   都走它；本地先脱离（停循环、清状态），请求失败如实报原因。
 */
class ListenTogetherController(
    private val scope: CoroutineScope,
    private val api: NeteaseApi,
    private val player: PlayerEngine,
    private val seekPreservingPlayback: (Long, Boolean) -> Unit,
    private val myUid: () -> Long?,
    private val playSongs: (List<Song>, Int) -> Unit,
    private val showMessage: (String) -> Unit,
) {
    data class UiState(
        val inRoom: Boolean = false,
        val isHost: Boolean = false,
        val roomId: String = "",
        val inviterId: Long = 0,
        val users: List<LtUser> = emptyList(),
        val busy: Boolean = false,
        /** 访客视角：房间当前同步的歌曲名（本地解析到才有）。 */
        val roomSongName: String? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state

    /** 播放指令与列表同步共用一个递增序号（参考页 clientSeq 同款）。 */
    private var clientSeq = 1L
    private var requestJob: Job? = null
    private var loopsJob: Job? = null
    private var guestQueue: List<Song> = emptyList()

    private fun failText(e: Exception) = e.message ?: "一起听失败"

    fun create() {
        val uid = myUid() ?: run {
            showMessage("请先登录 NeteaseMusic"); return
        }
        if (_state.value.inRoom || _state.value.busy) return
        _state.value = _state.value.copy(busy = true)
        requestJob = scope.launch {
            try {
                val roomId = api.listenTogetherCreate()
                _state.value = UiState(inRoom = true, isHost = true, roomId = roomId, inviterId = uid)
                showMessage("一起听房间已创建")
                startLoops()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = UiState()
                showMessage(failText(e))
            }
        }
    }

    fun join(roomInput: String, inviterInput: String) {
        if (myUid() == null) {
            showMessage("请先登录 NeteaseMusic"); return
        }
        if (_state.value.inRoom || _state.value.busy) return
        val parsed = parseLtInvite(roomInput)
        val roomId = parsed?.first ?: roomInput.trim()
        val inviterId = parsed?.second ?: inviterInput.trim().toLongOrNull()
        if (roomId.isBlank() || inviterId == null || inviterId <= 0) {
            showMessage("邀请信息不完整：需要房间码和邀请人 ID"); return
        }
        _state.value = _state.value.copy(busy = true)
        requestJob = scope.launch {
            try {
                api.listenTogetherAccept(roomId, inviterId)
                _state.value = UiState(inRoom = true, isHost = false, roomId = roomId, inviterId = inviterId)
                showMessage("已加入一起听")
                startLoops()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = UiState()
                showMessage(failText(e))
            }
        }
    }

    /** 退出（访客）/ 结束（房主）：本地先脱离，end/v2 失败如实上报。 */
    fun leave() {
        val s = _state.value
        if (!s.inRoom) return
        stopLoops()
        _state.value = UiState(busy = true)
        guestQueue = emptyList()
        requestJob = scope.launch {
            try {
                if (!api.listenTogetherEnd(s.roomId)) {
                    showMessage("结束房间未获服务端确认，房间可能仍在")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                showMessage(failText(e))
            } finally {
                if (requestJob == currentCoroutineContext()[Job] && _state.value.busy) _state.value = UiState()
            }
        }
    }

    fun release() {
        requestJob?.cancel()
        requestJob = null
        stopLoops()
        guestQueue = emptyList()
        _state.value = UiState()
    }

    private fun startLoops() {
        stopLoops()
        val s = _state.value
        if (!s.inRoom) return
        loopsJob = scope.launch {
            launch { statusLoop() }
            if (s.isHost) launch { hostLoop(s.roomId) } else launch { guestLoop() }
        }
    }

    private fun stopLoops() {
        loopsJob?.cancel()
        loopsJob = null
    }

    private fun dissolve() {
        stopLoops()
        _state.value = UiState()
        guestQueue = emptyList()
        showMessage("一起听已结束")
    }

    /** 在房巡查（双方）：只有服务端明确回「不在房」才解散。 */
    private suspend fun statusLoop() {
        while (true) {
            delay(15_000)
            val st = runCatching { api.listenTogetherStatus() }.getOrNull() ?: continue
            currentCoroutineContext().ensureActive()
            if (!st.inRoom || (st.roomId != null && st.roomId != _state.value.roomId)) {
                dissolve()
                return
            }
            val cur = _state.value
            if (cur.inRoom && st.users.isNotEmpty()) {
                _state.value = cur.copy(users = st.users)
            }
        }
    }

    private fun hostSnapshot(): LtHostSnapshot {
        val song = player.current
        return if (song != null && song.source == MusicSource.NETEASE) {
            LtHostSnapshot(
                songId = song.id,
                playing = player.playing,
                positionMs = player.positionMs,
                queueIds = player.queue.filter { it.source == MusicSource.NETEASE }.map { it.id },
            )
        } else {
            LtHostSnapshot(songId = -1, playing = false, positionMs = 0, queueIds = emptyList())
        }
    }

    private suspend fun hostLoop(roomId: String) {
        var prev: LtHostSnapshot? = null
        var prevAtMs = 0L
        var lastHeartbeatAtMs = 0L
        while (true) {
            val nowMs = System.currentTimeMillis()
            val snap = hostSnapshot()
            val actions = decideHostPublish(prev, snap, prevAtMs, nowMs, lastHeartbeatAtMs)
            for (action in actions) {
                val ok = runCatching {
                    when (action) {
                        is LtHostAction.PlayCommand -> api.listenTogetherPlayCommand(
                            roomId, action.commandType, action.playing, action.progressMs,
                            action.formerSongId, action.targetSongId, clientSeq++,
                        )
                        is LtHostAction.SyncList -> api.listenTogetherSyncList(
                            roomId, myUid() ?: 0L, clientSeq++, action.displayIds,
                        )
                        is LtHostAction.Heartbeat -> api.listenTogetherHeartbeat(
                            roomId, action.songId, action.playing, action.progressMs,
                        )
                    }
                }.isSuccess
                if (ok && action is LtHostAction.Heartbeat) lastHeartbeatAtMs = nowMs
            }
            prev = snap
            prevAtMs = nowMs
            delay(1_000)
        }
    }

    private suspend fun guestLoop() {
        var tick = 0
        refreshGuestPlaylist()
        pollGuestOnce()
        while (true) {
            delay(3_000)
            pollGuestOnce()
            if (++tick % 5 == 0) refreshGuestPlaylist()
        }
    }

    private suspend fun pollGuestOnce() {
        val s = _state.value
        if (!s.inRoom || s.isHost) return
        val fetchedAt = System.currentTimeMillis()
        val check = runCatching { api.listenTogetherRoomCheck(s.roomId) }.getOrNull() ?: return
        if (check.users.isNotEmpty()) {
            _state.value = _state.value.copy(users = check.users)
        }
        val playState = check.playState ?: return
        currentCoroutineContext().ensureActive()
        val localSong = player.current?.takeIf { it.source == MusicSource.NETEASE }
        val actions = decideGuestFollow(
            remote = LtRemoteState(playState, fetchedAt),
            localSongId = localSong?.id,
            localPlaying = player.playing,
            localPositionMs = player.positionMs,
            nowMs = System.currentTimeMillis(),
        )
        for (action in actions) applyFollow(action)
    }

    private suspend fun applyFollow(action: LtFollowAction) {
        currentCoroutineContext().ensureActive()
        if (!_state.value.inRoom) return
        when (action) {
            is LtFollowAction.SwitchSong -> {
                val songs = guestQueue.takeIf { queue -> queue.any { it.id == action.songId } }
                    ?: runCatching { api.songDetail(listOf(action.songId)) }.getOrDefault(emptyList())
                currentCoroutineContext().ensureActive()
                val idx = songs.indexOfFirst { it.id == action.songId }
                if (idx < 0) return
                _state.value = _state.value.copy(roomSongName = songs[idx].name)
                playSongs(songs, idx)
                delay(800)
                if (player.current?.id != action.songId || player.current?.source != MusicSource.NETEASE) return
                seekPreservingPlayback(action.positionMs + if (action.playing) 800 else 0, action.playing)
            }
            is LtFollowAction.SeekTo -> seekPreservingPlayback(action.positionMs, player.playing)
            is LtFollowAction.SetPlaying -> {
                if (player.playing != action.playing) player.toggle()
            }
        }
    }

    private suspend fun refreshGuestPlaylist() {
        val s = _state.value
        if (!s.inRoom || s.isHost) return
        val ids = runCatching { api.listenTogetherSyncPlaylist(s.roomId) }.getOrNull() ?: return
        if (ids.isEmpty() || ids == guestQueue.map { it.id }) return
        val songs = runCatching { api.songDetail(ids) }.getOrDefault(emptyList())
        currentCoroutineContext().ensureActive()
        if (songs.isEmpty()) return
        val byId = songs.associateBy { it.id }
        guestQueue = ids.mapNotNull { byId[it] }
    }
}
