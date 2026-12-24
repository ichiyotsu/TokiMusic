package com.tokimusic.app.data.qqskill

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

/** Metadata only. There is intentionally no media URL, playback or download method. */
internal data class QqDailyTrack(val mid: String, val title: String, val artist: String, val detailUrl: String)
internal enum class QqDailyProblem { Credential, RateLimited, Network, Provider, Response, Empty, Storage }
internal sealed interface QqDailyResult {
    data class Ready(val tracks: List<QqDailyTrack>) : QqDailyResult
    data class Failed(val problem: QqDailyProblem) : QqDailyResult
}

internal fun validQqSkillKey(value: String): Boolean =
    value.matches(Regex("qmk-[A-Za-z0-9_-]{1,256}"))

private val songMidPattern = Regex("[A-Za-z0-9]{1,40}")

/** Only a provider's documented HTTPS detail paths are accepted, never arbitrary redirects/media URLs. */
internal fun qqOfficialDetailUrl(mid: String, provided: String?): String? {
    if (!songMidPattern.matches(mid)) return null
    val parsed = runCatching { provided?.toHttpUrl() }.getOrNull()
    if (parsed != null && parsed.isHttps && parsed.port == 443 &&
        parsed.username.isEmpty() && parsed.password.isEmpty() &&
        ((parsed.host == "y.qq.com" && parsed.encodedPath == "/n/ryqq/songDetail/$mid") ||
            (parsed.host == "i2.y.qq.com" && parsed.encodedPath == "/a/song/$mid"))
    ) {
        // Do not carry unexpected query parameters from a remote response.
        return parsed.newBuilder().query(null).fragment(null).build().toString()
    }
    return "https://i2.y.qq.com/a/song/$mid"
}

private fun metadataText(value: Any?): String? = (value as? String)
    ?.replace(Regex("[\\p{Cc}\\p{Cf}]"), " ")?.trim()?.take(256)?.takeIf { it.isNotBlank() }

internal fun parseQqDailyMix(raw: String): QqDailyResult = try {
    val root = JSONObject(raw)
    fun nonzeroOrInvalid(name: String): Boolean {
        val v = root.opt(name)
        return v != null && v != JSONObject.NULL && v.toString().toLongOrNull() != 0L
    }
    if (nonzeroOrInvalid("ret") || nonzeroOrInvalid("sub_ret")) {
        QqDailyResult.Failed(QqDailyProblem.Provider)
    } else {
        val list = root.optJSONArray("songlist")
        if (list == null) {
            QqDailyResult.Failed(QqDailyProblem.Response)
        } else {
            val tracks = (0 until minOf(list.length(), 30)).mapNotNull { i ->
                val row = list.optJSONObject(i) ?: return@mapNotNull null
                val mid = row.opt("songMid") as? String ?: return@mapNotNull null
                val title = metadataText(row.opt("songName")) ?: return@mapNotNull null
                val artist = metadataText(row.opt("singerName")) ?: return@mapNotNull null
                val url = qqOfficialDetailUrl(mid, row.opt("songH5Url") as? String)
                    ?: return@mapNotNull null
                QqDailyTrack(mid, title, artist, url)
            }.distinctBy { it.mid }
            if (tracks.isNotEmpty()) QqDailyResult.Ready(tracks)
            else QqDailyResult.Failed(if (list.length() == 0) QqDailyProblem.Empty else QqDailyProblem.Response)
        }
    }
} catch (_: Exception) {
    QqDailyResult.Failed(QqDailyProblem.Response)
}

internal interface QqDailyMixApi {
    suspend fun daily(key: String): QqDailyResult
    fun cancel()
}

/** Official personal recommendation API, Tencent Music qqmusic-skills 0.0.5. */
internal class QqDailyMixClient(
    private val allowed: () -> Boolean,
    private val endpoint: HttpUrl = "https://a.y.qq.com/discover/daily-mix".toHttpUrl(),
) : QqDailyMixApi {
    private val http = OkHttpClient.Builder()
        .followRedirects(false).followSslRedirects(false).retryOnConnectionFailure(false)
        .connectTimeout(8, TimeUnit.SECONDS).readTimeout(12, TimeUnit.SECONDS)
        .callTimeout(15, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            if (!allowed()) throw IOException("QQ source disabled")
            chain.proceed(chain.request())
        }.build()

    override fun cancel() = http.dispatcher.cancelAll()

    override suspend fun daily(key: String): QqDailyResult {
        if (!allowed()) return QqDailyResult.Failed(QqDailyProblem.Network)
        if (!validQqSkillKey(key)) return QqDailyResult.Failed(QqDailyProblem.Credential)
        val body = JSONObject().put("params", JSONObject())
            .put("comm", JSONObject().put("skill_version", "0.0.5"))
            .toString().toRequestBody("application/json".toMediaType())
        val request = Request.Builder().url(endpoint).post(body)
            .header("Authorization", "Bearer $key").build()
        return suspendCancellableCoroutine { continuation ->
            val call = http.newCall(request)
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(object : Callback {
                override fun onFailure(call: Call, e: IOException) {
                    if (continuation.isActive) continuation.resume(QqDailyResult.Failed(QqDailyProblem.Network))
                }
                override fun onResponse(call: Call, response: Response) {
                    val result = try {
                        response.use {
                            when {
                                it.code in listOf(401, 403) -> QqDailyResult.Failed(QqDailyProblem.Credential)
                                it.code == 429 -> QqDailyResult.Failed(QqDailyProblem.RateLimited)
                                !it.isSuccessful -> QqDailyResult.Failed(QqDailyProblem.Provider)
                                else -> {
                                    val source = it.body?.source()
                                    // Metadata for at most 30 rows; bound unexpected response length.
                                    if (source == null || source.request(256_001L)) QqDailyResult.Failed(QqDailyProblem.Response)
                                    else parseQqDailyMix(source.readUtf8())
                                }
                            }
                        }
                    } catch (_: IOException) {
                        QqDailyResult.Failed(QqDailyProblem.Network)
                    } catch (_: Exception) {
                        QqDailyResult.Failed(QqDailyProblem.Response)
                    }
                    if (continuation.isActive) continuation.resume(result)
                }
            })
        }
    }
}
