package com.tokimusic.desktop.update

import java.net.HttpURLConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** 更新渠道（用户裁决 2026-12-14，与 Android 同口径）：标准版只读
 * 标准版 release，测试版只读测试版 release，互不串读。 */
enum class UpdateChannel { STANDARD, TEST }

private val buildInfo by lazy {
    java.util.Properties().apply {
        UpdateChannel::class.java.getResourceAsStream("/tokimusic-build.properties")
            ?.use { load(it) } ?: error("Missing packaged TokiMusic build metadata")
    }
}
val APP_VERSION: String get() = buildInfo.getProperty("version")
val APP_PACKAGE_NAME: String get() = buildInfo.getProperty("packageName")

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


private val sequentialTestVersion = Regex("""Test\.([1-9][0-9]*)""", RegexOption.IGNORE_CASE)

private fun testSequence(value: String): Int? =
    sequentialTestVersion.matchEntire(value)?.groupValues?.get(1)?.toIntOrNull()

/** New Test.N builds come after every legacy date-code build; compare N numerically. */
private fun testVersionRank(version: String): Long? {
    val value = version.trim()
    return testSequence(value)?.let { Int.MAX_VALUE.toLong() + it }
        ?: value.toIntOrNull()?.takeIf { it >= 0 }?.toLong()
}

private val standardTag = Regex("""v?([0-9]+\.[0-9]+\.[0-9]+)(?:-(alpha|beta|rc)([0-9]+))?""")

/** Positive when latest is newer; final > rc > beta > alpha of the same base. */
fun compareVersions(current: String, latest: String): Int {
    fun key(value: String): List<Int>? {
        val m = standardTag.matchEntire(value.trim()) ?: return null
        val base = m.groupValues[1].split('.').map { it.toIntOrNull() ?: return null }
        val label = m.groupValues[2]
        return base + listOf(listOf("alpha", "beta", "rc", "").indexOf(label), m.groupValues[3].toIntOrNull() ?: 0)
    }
    val a = key(current) ?: return 0
    val b = key(latest) ?: return 0
    return b.indices.firstNotNullOfOrNull { i -> b[i].compareTo(a[i]).takeIf { it != 0 } } ?: 0
}

data class ChannelRelease(
    /** 标准版为 semver；测试版为 Test.N 或旧数字代号。 */
    val version: String,
    /** 对应渠道安装包下载地址（标准版 .exe / 测试版 TokiMusicTest-{代号}.exe）。 */
    val exeUrl: String?,
)

fun parseLatestRelease(json: String): ChannelRelease? = standardRelease(JSONObject(json))

private fun standardRelease(obj: JSONObject): ChannelRelease? {
    if (obj.optBoolean("draft")) return null
    val tag = obj.optString("tag_name")
    if (!standardTag.matches(tag)) return null
    val version = tag.removePrefix("v")
    val url = pickExeUrl(obj, tag, setOf("TokiMusic-$version.exe")) ?: return null
    return ChannelRelease(version, url)
}

fun pickLatestStandardRelease(json: String): ChannelRelease? =
    releasesFrom(json, ::standardRelease).maxWithOrNull { a, b -> compareVersions(b.version, a.version) }

fun pickLatestTestRelease(json: String): ChannelRelease? =
    releasesFrom(json) { obj ->
        if (obj.optBoolean("draft") || !obj.optBoolean("prerelease")) return@releasesFrom null
        val tag = obj.optString("tag_name")
        val sequence = testSequence(tag)
        val version = sequence?.let { "Test.$it" }
            ?: testCodeFromTag(tag)?.toString()?.takeIf { it.length == 6 }
            ?: return@releasesFrom null
        val names = if (sequence != null) setOf("TokiMusicTest-$version.exe") else {
            val packageVersion = version.chunked(2).joinToString(".") { it.toInt().toString() }
            setOf("TokiMusicTest-$version.exe", "TokiMusicTest-$packageVersion.exe")
        }
        val url = pickExeUrl(obj, tag, names) ?: return@releasesFrom null
        ChannelRelease(version, url)
    }.maxByOrNull { testVersionRank(it.version) ?: 0L }

private fun releasesFrom(json: String, parse: (JSONObject) -> ChannelRelease?): List<ChannelRelease> {
    val array = JSONArray(json)
    return (0 until array.length()).mapNotNull { array.optJSONObject(it)?.let(parse) }
}

private fun isOfficialExeUrl(url: String, tag: String, fileName: String): Boolean =
    runCatching {
        val uri = java.net.URI(url)
        uri.scheme == "https" && uri.host.equals("github.com", ignoreCase = true) &&
            uri.userInfo == null && uri.port == -1 && uri.query == null && uri.fragment == null &&
            uri.path == "/ichiyotsu/tokimusic/releases/download/$tag/$fileName"
    }.getOrDefault(false)

private fun pickExeUrl(release: JSONObject, tag: String, names: Set<String>): String? {
    val assets = release.optJSONArray("assets") ?: return null
    for (i in 0 until assets.length()) {
        val asset = assets.optJSONObject(i) ?: continue
        if (asset.optString("state") != "uploaded" || asset.optLong("size") <= 0L) continue
        val name = asset.optString("name")
        val url = asset.optString("browser_download_url")
        if (name in names && isOfficialExeUrl(url, tag, name)) return url
    }
    return null
}

/** Explicit user action: open the validated GitHub asset in the default browser.
 * The browser saves the installer; the app never runs it automatically. */
fun openUpdateDownload(release: ChannelRelease): Boolean = runCatching {
    val url = release.exeUrl ?: return false
    val uri = java.net.URI(url)
    val parts = uri.path.orEmpty().split('/')
    if (parts.size != 7 || !parts.last().endsWith(".exe") ||
        !isOfficialExeUrl(url, parts[5], parts[6])) return false
    if (!java.awt.Desktop.isDesktopSupported()) return false
    java.awt.Desktop.getDesktop().browse(uri)
    true
}.getOrDefault(false)

sealed interface UpdateCheckResult {
    data class UpdateAvailable(val release: ChannelRelease) : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data object Failed : UpdateCheckResult
}

/** 按渠道判定新旧（纯函数）：标准版 semver 比较，测试版代号数值比较；
 * 测试版列表无有效 Test 预发布（release 为 null）视为已是最新。 */
fun evaluateUpdate(
    channel: UpdateChannel,
    currentVersion: String,
    release: ChannelRelease?,
): UpdateCheckResult {
    if (release?.exeUrl == null) return UpdateCheckResult.UpToDate
    val newer = when (channel) {
        UpdateChannel.STANDARD -> compareVersions(currentVersion, release.version) > 0
        UpdateChannel.TEST -> {
            val currentRank = testVersionRank(currentVersion) ?: return UpdateCheckResult.Failed
            val latestRank = testVersionRank(release.version) ?: return UpdateCheckResult.Failed
            latestRank > currentRank
        }
    }
    return if (newer) UpdateCheckResult.UpdateAvailable(release) else UpdateCheckResult.UpToDate
}

private const val RELEASES_URL =
    "https://api.github.com/repos/ichiyotsu/tokimusic/releases?per_page=30"

private const val MAX_RELEASE_PAGES = 3

internal data class ReleasePage(val json: String, val hasNext: Boolean)

internal fun checkReleasePages(
    channel: UpdateChannel,
    currentVersion: String,
    readPage: (Int) -> ReleasePage,
): UpdateCheckResult = runCatching {
    var latest: ChannelRelease? = null
    for (page in 1..MAX_RELEASE_PAGES) {
        val result = readPage(page)
        val candidate = when (channel) {
            UpdateChannel.STANDARD -> pickLatestStandardRelease(result.json)
            UpdateChannel.TEST -> pickLatestTestRelease(result.json)
        }
        if (candidate != null && (latest == null ||
            evaluateUpdate(channel, latest.version, candidate) is UpdateCheckResult.UpdateAvailable)
        ) {
            latest = candidate
        }
        if (!result.hasNext) return@runCatching evaluateUpdate(channel, currentVersion, latest)
    }
    // An incomplete scan can still prove an update exists, but not that we're up to date.
    val result = evaluateUpdate(channel, currentVersion, latest)
    if (result is UpdateCheckResult.UpToDate) UpdateCheckResult.Failed else result
}.getOrElse { UpdateCheckResult.Failed }

/** 查一次更新（按包名分渠道）；失败返回 Failed。 */
suspend fun checkForUpdate(
    currentVersion: String = APP_VERSION,
    packageName: String = APP_PACKAGE_NAME,
): UpdateCheckResult = withContext(Dispatchers.IO) {
    checkReleasePages(updateChannelForPackage(packageName), currentVersion) { page ->
        val conn = java.net.URI("$RELEASES_URL&page=$page").toURL()
            .openConnection() as HttpURLConnection
        try {
            conn.setRequestProperty("User-Agent", "TokiMusic-Desktop")
            conn.setRequestProperty("Accept", "application/vnd.github+json")
            conn.connectTimeout = 10_000
            conn.readTimeout = 10_000
            check(conn.responseCode in 200..299)
            ReleasePage(
                conn.inputStream.bufferedReader().use { it.readText() },
                conn.getHeaderField("Link").orEmpty().contains("rel=\"next\""),
            )
        } finally {
            conn.disconnect()
        }
    }
}
