package com.tokimusic.app.data.playback

import com.tokimusic.app.R
import com.tokimusic.app.data.AppStrings
import com.tokimusic.app.data.api.ApiException
import com.tokimusic.app.data.api.QqSongUrlResult
import com.tokimusic.app.data.model.Song
import kotlinx.coroutines.CancellationException

/** Adapter for the existing QQ provider; no changes to its authorization or media protocol. */
internal class QqPlaybackSource(
    private val hasCredential: () -> Boolean,
    private val custom: CustomPlaybackSource,
    private val provider: suspend (Song) -> QqSongUrlResult,
    private val report: (String, Boolean) -> Unit,
) : PlaybackSourceAdapter {
    override suspend fun resolve(song: Song, interactive: Boolean): PlaybackAddress? {
        fun diagnose(message: String, notify: Boolean = true) { if (interactive) report(message, notify) }
        diagnose(AppStrings.getOrFallback(R.string.settings_qq_playback_requesting, "正在请求 QQ 播放授权"), notify = false)
        if (!hasCredential()) {
            diagnose(AppStrings.getOrFallback(R.string.msg_login_qq_first, "请先登录 QQMusic")); return null
        }
        custom.resolve(song)?.let {
            diagnose(AppStrings.getOrFallback(R.string.settings_qq_playback_address_received, "已收到播放地址，等待媒体播放器"), notify = false)
            return it
        }
        return try {
            when (val r = provider(song)) {
                is QqSongUrlResult.Url -> {
                    diagnose(AppStrings.getOrFallback(R.string.settings_qq_playback_address_received, "已收到播放地址，等待媒体播放器"), notify = false)
                    PlaybackAddress(r.url, PlaybackOrigin.Provider)
                }
                QqSongUrlResult.NotLoggedIn -> { diagnose(AppStrings.getOrFallback(R.string.msg_login_qq_first, "请先登录 QQMusic")); null }
                QqSongUrlResult.NoPermission -> { diagnose(AppStrings.getOrFallback(R.string.msg_qq_no_permission, "QQMusic 暂无这首歌的播放权限（可能需要登录或 VIP）")); null }
                // Playback authorization and account verification are
                // independent; never overwrite account status from here.
                QqSongUrlResult.CredentialExpired -> {
                    // Only the account-verification flow may change account
                    // authentication. This result rejects the playback request.
                    diagnose(AppStrings.getOrFallback(R.string.msg_qq_playback_auth_rejected, "QQ 播放授权被拒绝，请在音源设置重新验证；资料库与播放权限独立")); null
                }
                QqSongUrlResult.RefreshUnverified -> {
                    diagnose(AppStrings.getOrFallback(R.string.msg_qq_playback_refresh_unverified, "QQ 播放凭证暂无法刷新，请在音源设置重新验证")); null
                }
                is QqSongUrlResult.Unavailable -> {
                    val diagnostic = when {
                        r.result == 0 || r.result == -1 -> AppStrings.getOrFallback(R.string.msg_qq_playback_no_address, "QQ 未返回播放地址，具体原因未确认")
                        r.layer == QqSongUrlResult.Unavailable.Layer.Request -> AppStrings.getOrFallback(
                            R.string.msg_qq_playback_request_code, "QQ 播放授权子请求返回代码 %1\$d，具体原因未确认", r.result)
                        else -> AppStrings.getOrFallback(R.string.msg_qq_playback_item_code,
                            "QQ 歌曲授权结果返回代码 %1\$d，具体原因未确认", r.result)
                    }
                    diagnose(diagnostic)
                    null
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            val diagnostic = when {
                e.httpCode in 100..599 -> AppStrings.getOrFallback(R.string.msg_qq_playback_http,
                    "QQ 播放请求 HTTP %1\$d，请稍后重试", e.httpCode)
                e.apiCode != 0 -> AppStrings.getOrFallback(R.string.msg_qq_playback_envelope_code,
                    "QQ 播放请求外层返回代码 %1\$d，具体原因未确认", e.apiCode)
                else -> AppStrings.getOrFallback(R.string.msg_no_play_url_retry, "无法获取播放地址，请重试")
            }
            diagnose(diagnostic)
            null
        } catch (e: Exception) {
            diagnose(AppStrings.getOrFallback(R.string.msg_no_play_url_retry, "无法获取播放地址，请重试")); null
        }
    }
}
