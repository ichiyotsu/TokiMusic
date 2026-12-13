package com.tokimusic.app.update

import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/** 第三轮第 15 项：应用内更新检查。用户决定（2026-11-21）：提醒 + 弹窗——
 * 检查到新版时弹提醒，不自动下载，不做独立更新页；用户点确认后
 * 再下载安装（见 UpdateInstaller）。
 * 第五轮第 15 项：每次冷启动都查一次（去掉每天一次节流；设置 → 通用
 * 有“启动时检查更新”开关，默认开）；有新版时弹底部弹窗（见 UpdateDialog）。
 * 注意：未登录的 GitHub API 每小时限 60 次。 */

data class LatestRelease(
    /** 不带 v 前缀的版本号（如 0.1.7；预发布后缀 -bN 保留原样）。 */
    val version: String,
    /** Release 正文（对话框里截断到 400 字，与应用内更新页的截断一致）。 */
    val notes: String,
    /** TokiMusic-{version}.apk 的下载地址；找不到对应附件时为 null。 */
    val apkUrl: String?,
    /** APK 附件的字节数（GitHub assets 的 size 字段）；拿不到时为 null。 */
    val apkSizeBytes: Long? = null,
)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: LatestRelease) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    /** 网络失败或服务端返回非 200（由调用方提示“检查失败，请稍后重试”）。 */
    data object Failed : UpdateCheckResult
}

/** Semver 比较（忽略前导 v 与 -aN/-bN 后缀；缺段按 0 计）。
 * 返回 >0 表示 latest 比 current 新，0 表示相同，<0 表示更旧。 */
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

/**
 * 测试版本判定（本轮第 3 条，纯函数，可单测）：新格式 x.x.x-betax /
 * x.x.x-alphax（如 0.2.0-beta1）——取 "-" 后的预发布段判断，后缀按
 * 格式约定全小写；无后缀的正式版（如 0.1.22）为 false，旧 -bN 后缀
 * 不是 beta/alpha 词、同样为 false。测试版本仍走正常更新通道（检查
 * 不排除、不隐藏、无独立渠道），只是更新弹窗文案改「发现测试版本」。
 */
fun isTestVersion(version: String): Boolean {
    val v = version.trim().removePrefix("v")
    // Test 渠道代号（YYMMNN 纯数字，如 261203）也是测试版本。
    if (v.isNotEmpty() && v.all { it.isDigit() }) return true
    val suffix = v.substringAfter('-', "")
    return suffix.startsWith("beta") || suffix.startsWith("alpha")
}

/** 从 releases/latest 的 JSON 解析版本、说明与 APK 下载地址。 */
fun parseLatestRelease(json: String): LatestRelease? {
    val obj = JSONObject(json)
    if (!obj.has("tag_name")) return null
    val version = obj.optString("tag_name").removePrefix("v")
    val notes = obj.optString("body", "")
    var apkUrl: String? = null
    var anyApkUrl: String? = null
    var apkSizeBytes: Long? = null
    val assets = obj.optJSONArray("assets") ?: return LatestRelease(version, notes, null)
    for (i in 0 until assets.length()) {
        val asset = assets.optJSONObject(i) ?: continue
        val name = asset.optString("name")
        val url = asset.optString("browser_download_url")
        if (url.isEmpty()) continue
        if (name.endsWith(".apk")) {
            if (anyApkUrl == null) anyApkUrl = url
            if (name == "TokiMusic-$version.apk") {
                apkUrl = url
                apkSizeBytes = asset.optLong("size", -1).takeIf { it >= 0 }
            }
        }
    }
    return LatestRelease(version, notes, apkUrl ?: anyApkUrl, apkSizeBytes)
}

/** 更新渠道（用户裁决 2026-12-14）：标准版只读标准版 release，
 * 测试版只读测试版 release，互不串读。 */
enum class UpdateChannel { STANDARD, TEST }

/** 渠道判定（纯函数）：测试版包名 com.tokimusic.test 走 TEST，
 * 其余（含标准版 com.tokimusic.app）走 STANDARD。 */
fun updateChannelForPackage(packageName: String): UpdateChannel =
    if (packageName == "com.tokimusic.test") UpdateChannel.TEST else UpdateChannel.STANDARD

/** Test tag 代号解析（纯函数）：test-YYMMNN → YYMMNN 数值；
 * 非 test- 前缀或后缀非纯数字返回 null。 */
fun testCodeFromTag(tag: String): Int? {
    if (!tag.startsWith("test-")) return null
    val code = tag.removePrefix("test-")
    if (code.isEmpty() || !code.all { it.isDigit() }) return null
    return code.toIntOrNull()
}

/**
 * 从 releases 列表 JSON 挑最新测试版（纯函数）：只认 tag 前缀 test-
 * 且 prerelease=true 的条目，取代号最大者；列表混有标准版/草稿/
 * 非数字代号一律忽略。无合格条目返回 null。version 为代号字符串
 * （如 261203），APK 优先 TokiMusicTest-{代号}.apk，否则任一 .apk。
 */
fun pickLatestTestRelease(json: String): LatestRelease? {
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
    val notes = obj.optString("body", "")
    var apkUrl: String? = null
    var anyApkUrl: String? = null
    var apkSizeBytes: Long? = null
    val assets = obj.optJSONArray("assets")
    if (assets != null) {
        for (i in 0 until assets.length()) {
            val asset = assets.optJSONObject(i) ?: continue
            val name = asset.optString("name")
            val url = asset.optString("browser_download_url")
            if (url.isEmpty()) continue
            if (name.endsWith(".apk")) {
                if (anyApkUrl == null) anyApkUrl = url
                if (name == "TokiMusicTest-$version.apk") {
                    apkUrl = url
                    apkSizeBytes = asset.optLong("size", -1).takeIf { it >= 0 }
                }
            }
        }
    }
    return LatestRelease(version, notes, apkUrl ?: anyApkUrl, apkSizeBytes)
}

object UpdateChecker {
    private const val LATEST_URL = "https://api.github.com/repos/ichiyotsu/tokimusic/releases/latest"
    private const val RELEASES_URL =
        "https://api.github.com/repos/ichiyotsu/tokimusic/releases?per_page=30"
    private val http = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    /**
     * 查一次更新，按包名分渠道：标准版读 releases/latest 做 semver
     * 比较；测试版读 releases 列表挑 test- prerelease 代号最大者，
     * 与当前代号（currentVersion 的数值）比较。apiUrl 仅供测试注入。
     */
    suspend fun checkForUpdate(
        currentVersion: String,
        packageName: String = "com.tokimusic.app",
        apiUrl: String? = null,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val channel = updateChannelForPackage(packageName)
        try {
            val req = Request.Builder()
                .url(apiUrl ?: if (channel == UpdateChannel.TEST) RELEASES_URL else LATEST_URL)
                .header("User-Agent", "TokiMusic-Android")
                .header("Accept", "application/vnd.github+json")
                .build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext UpdateCheckResult.Failed
                val body = resp.body?.string() ?: return@withContext UpdateCheckResult.Failed
                when (channel) {
                    UpdateChannel.STANDARD -> {
                        val release = parseLatestRelease(body)
                            ?: return@withContext UpdateCheckResult.Failed
                        if (compareVersions(currentVersion, release.version) > 0) {
                            UpdateCheckResult.UpdateAvailable(release)
                        } else {
                            UpdateCheckResult.UpToDate
                        }
                    }
                    UpdateChannel.TEST -> {
                        // 列表里没有 test- prerelease：视为已是最新，不算失败。
                        val release = pickLatestTestRelease(body)
                            ?: return@withContext UpdateCheckResult.UpToDate
                        val currentCode = currentVersion.trim().toIntOrNull() ?: 0
                        val latestCode = release.version.toIntOrNull() ?: 0
                        if (latestCode > currentCode) {
                            UpdateCheckResult.UpdateAvailable(release)
                        } else {
                            UpdateCheckResult.UpToDate
                        }
                    }
                }
            }
        } catch (_: Exception) {
            UpdateCheckResult.Failed
        }
    }
}
