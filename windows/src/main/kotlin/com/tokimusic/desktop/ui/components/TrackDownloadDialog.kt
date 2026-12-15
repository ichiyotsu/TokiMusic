package com.tokimusic.desktop.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.runtime.*
import com.tokimusic.desktop.AppState
import com.tokimusic.desktop.data.Song
import com.tokimusic.desktop.player.TrackDownloads
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
internal fun TrackDownloadDialog(state: AppState, title: String, tracks: List<Song>, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var running by remember { mutableStateOf(false) }
    var summary by remember { mutableStateOf<String?>(null) }
    TokiDialog(
        icon = Icons.Rounded.Download,
        title = "下载歌曲",
        subtitle = summary ?: "「$title」共 ${tracks.size} 首\n保存位置：${state.downloadFolder.path}",
        onDismiss = onDismiss,
        dismissText = if (running) "停止下载" else "取消",
        confirmText = if (summary != null && !running) "完成" else "下载",
        confirmEnabled = !running && tracks.isNotEmpty(),
        onConfirm = {
            if (summary != null) onDismiss() else {
                running = true
                val folder = state.downloadFolder
                scope.launch {
                    var saved = 0
                    var skipped = 0
                    var failed = 0
                    var lastIssue: String? = null
                    summary = "准备下载…"
                    tracks.forEachIndexed { index, song ->
                        try {
                            if (TrackDownloads.download(state, folder, song)) saved++ else skipped++
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (failure: Exception) {
                            failed++
                            lastIssue = if (failure is java.io.IOException && failure.message?.any { it in '\u4e00'..'\u9fff' } == true)
                                failure.message else "网络或文件写入失败"
                        }
                        summary = "${index + 1}/${tracks.size} · 已保存 $saved · 已跳过 $skipped · 失败 $failed"
                    }
                    lastIssue?.let { summary += "\n$it" }
                    running = false
                }
            }
        },
    )
}
