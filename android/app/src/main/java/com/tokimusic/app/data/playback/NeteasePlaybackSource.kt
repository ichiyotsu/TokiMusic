package com.tokimusic.app.data.playback

import com.tokimusic.app.R
import com.tokimusic.app.data.AppStrings
import com.tokimusic.app.data.api.ApiException
import com.tokimusic.app.data.api.ApiErrorKind
import com.tokimusic.app.data.api.SongUrlResult
import com.tokimusic.app.data.api.apiErrorText
import com.tokimusic.app.data.model.Song
import kotlinx.coroutines.CancellationException

internal class NeteasePlaybackSource(
    private val custom: CustomPlaybackSource,
    private val provider: suspend (Song) -> SongUrlResult,
    private val diagnoseAlways: (String) -> Unit,
) : PlaybackSourceAdapter {
    override suspend fun resolve(song: Song, interactive: Boolean): PlaybackAddress? {
        fun diagnose(message: String) { if (interactive) diagnoseAlways(message) }
        custom.resolve(song)?.let { return it }
        val result = try {
            provider(song)
        } catch (e: CancellationException) {
            throw e
        } catch (e: ApiException) {
            if (interactive || e.kind == ApiErrorKind.RateLimited) diagnoseAlways(apiErrorText(e)); return null
        } catch (e: Exception) {
            diagnose(AppStrings.getOrFallback(R.string.msg_no_play_url_retry, "无法获取播放地址，请重试")); return null
        }
        // 本轮（0132）第 1 条：试听片段不当完整歌曲播——旧判断只在
        // url 为空时看 isTrial，带片段地址时直接把片段交给了播放器，
        // 播几秒流结束就自动切歌。现在只要 isTrial 就拦下并说明。
        if (result.isTrial) {
            diagnose(AppStrings.getOrFallback(R.string.msg_trial_only, "这首歌仅提供试听，暂无完整播放地址"))
            return null
        }
        val url = result.url
        if (url.isNullOrBlank()) {
            diagnose(AppStrings.getOrFallback(R.string.msg_no_play_url, "这首歌暂无播放地址（可能无版权或需 VIP）"))
            return null
        }
        return PlaybackAddress(url, PlaybackOrigin.Provider)
    }
}
