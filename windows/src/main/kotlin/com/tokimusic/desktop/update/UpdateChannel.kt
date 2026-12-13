package com.tokimusic.desktop.update

import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** 更新渠道（用户裁决 2026-12-14，与 Android 同口径）：标准版只读
 * 标准版 release，测试版只读测试版 release，互不串读。 */
enum class UpdateChannel { STANDARD, TEST }

/** 本构建的包名标识（与 build.gradle.kts 的 packageName 一致；
 * 标准版为 TokiMusic，测试版为 TokiMusicTest）。 */
const val APP_PACKAGE_NAME = "TokiMusicTest"

/** 渠道判定（纯函数）：包名 TokiMusicTest 走 TEST，其余走 STANDARD。 */
fun updateChannelForPackage(packageName: String): UpdateChannel =
    if (packageName == "TokiMusicTest") UpdateChannel.TEST else UpdateChannel.STANDARD

/** Test tag 代号解析（纯函数）：test-YYMMNN → YYMMNN 数值；
 * 非 test- 前缀或后缀非纯数字返回 null。 */
fun testCodeFromTag(tag: String): Int? {
    if (!tag.startsWith("test-")) return null
    val code = tag.removePrefix("test-")
    if (code.isEmpty() || !code.all { it.isDigit() }) return null
    return code.toIntOrNull()
}

/** Semver 比较（忽略前导 v 与 -后缀；缺段按 0 计），与 Android 同口径。 */
fun compareVersions(current: String, latest: String): Int {
    fun parts(v: String): List<Int> =
        v.trim().removePrefix("v").substringBefore("-").split(".")
            .map { it.toIntOrNull() ?: 0 }
    val a = parts(current)
    val b = parts(latest)
    for (i in 0 until maxOf(a.size, b.size)) {
        val d = (b.getOrElse(i) { 0 }) - (a.getOrElse(i) { 0 })
        if (d != 0) return d
    }
    return 0
}

data class ChannelRelease(
    /** 标准版为 semver（如 0.1.29），测试版为代号字符串（如 261203）。 */
    val version: String,
    /** 对应渠道安装包下载地址（标准版 .exe / 测试版 TokiMusicTest-{代号}.exe）。 */
    val exeUrl: String?,
)

/** 从 releases/latest JSON 解析标准版（纯函数）。 */
fun parseLatestRelease(json: String): ChannelRelease? {
    val obj = JSONObject(json)
    if (!obj.has("tag_name")) return null
    val version = obj.optString("tag_name").removePrefix("v")
    return ChannelRelease(version, pickExeUrl(obj, "TokiMusic-$version.exe"))
}

/**
 * 从 releases 列表 JSON 挑最新测试版（纯函数）：只认 tag 前缀 test-
 * 且 prerelease=true 的条目，取代号最大者；无合格条目返回 null。
 */
fun pickLatestTestRelease(json: String): ChannelRelease? {
    val array = JSONArray(json)
    var bestCode = -1
    var best: JSONObject? = null
    for (i in 0 until array.length()) {
        val obj = array.optJSONObject(i) ?: continue
        if (!obj.optBoolean("prerelease", false)) continue
        val code = testCodeFromTag(obj.optString("tag_name")) ?: continue
        if (code > bestCode) {
            bestCode = code
            best = obj
        }
    }
    val obj = best ?: return null
    val version = bestCode.toString()
    return ChannelRelease(version, pickExeUrl(obj, "TokiMusicTest-$version.exe"))
}

private fun pickExeUrl(release: JSONObject, preferredName: String): String? {
    val assets = release.optJSONArray("assets") ?: return null
    var anyExeUrl: String? = null
    for (i in 0 until assets.length()) {
        val asset = assets.optJSONObject(i) ?: continue
        val name = asset.optString("name")
        val url = asset.optString("browser_download_url")
        if (url.isEmpty() || !name.endsWith(".exe")) continue
        if (name == preferredName) return url
        if (anyExeUrl == null) anyExeUrl = url
    }
    return anyExeUrl
}

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: ChannelRelease) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data object Failed : UpdateCheckResult
}

/** 按渠道判定新旧（纯函数）：标准版 semver 比较，测试版代号数值比较；
 * 测试版列表无 test- prerelease（release 为 null）视为已是最新。 */
fun evaluateUpdate(
    channel: UpdateChannel,
    currentVersion: String,
    release: ChannelRelease?,
): UpdateCheckResult {
    if (release == null) return UpdateCheckResult.UpToDate
    val newer = when (channel) {
        UpdateChannel.STANDARD -> compareVersions(currentVersion, release.version) > 0
        UpdateChannel.TEST ->
            (release.version.toIntOrNull() ?: 0) > (currentVersion.trim().toIntOrNull() ?: 0)
    }
    return if (newer) UpdateCheckResult.UpdateAvailable(release) else UpdateCheckResult.UpToDate
}

private const val LATEST_URL = "https://api.github.com/repos/ichiyotsu/tokimusic/releases/latest"
private const val RELEASES_URL =
    "https://api.github.com/repos/ichiyotsu/tokimusic/releases?per_page=30"

/** 查一次更新（按包名分渠道）；失败返回 Failed。 */
suspend fun checkForUpdate(
    currentVersion: String,
    packageName: String = APP_PACKAGE_NAME,
): UpdateCheckResult = withContext(Dispatchers.IO) {
    val channel = updateChannelForPackage(packageName)
    runCatching {
        val conn = URL(if (channel == UpdateChannel.TEST) RELEASES_URL else LATEST_URL)
            .openConnection() as HttpURLConnection
        conn.setRequestProperty("User-Agent", "TokiMusic-Desktop")
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.connectTimeout = 10_000
        conn.readTimeout = 10_000
        if (conn.responseCode !in 200..299) return@runCatching UpdateCheckResult.Failed
        val text = conn.inputStream.bufferedReader().use { it.readText() }
        val release = when (channel) {
            UpdateChannel.STANDARD -> parseLatestRelease(text)
                ?: return@runCatching UpdateCheckResult.Failed
            UpdateChannel.TEST -> pickLatestTestRelease(text)
        }
        evaluateUpdate(channel, currentVersion, release)
    }.getOrElse { UpdateCheckResult.Failed }
}
