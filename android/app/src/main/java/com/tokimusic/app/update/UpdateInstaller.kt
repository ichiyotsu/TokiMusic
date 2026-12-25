package com.tokimusic.app.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.nio.file.AtomicMoveNotSupportedException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/** 第三轮第 15 项：更新包下载 + 安装。下载到 cacheDir/update/（FileProvider
 * 授临时读权限后调起系统安装器）。Android 8+ 需用户在系统设置里允许
 * “安装未知应用”：canInstallPackages() 为 false 时先跳设置页再下载。 */

/** Refuse empty/truncated packages; an unknown length (-1/null) is allowed. */
internal fun completeApkDownload(downloaded: Long, contentLength: Long, expectedSize: Long?): Boolean =
    downloaded > 0 && (contentLength < 0 || downloaded == contentLength) &&
        (expectedSize == null || downloaded == expectedSize)

object UpdateInstaller {
    private val http = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    /** 本应用是否已被允许安装未知应用（Android 8 以下恒为 true）。 */
    fun canInstallPackages(context: Context): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }

    /** 跳到本应用的“允许安装未知应用”系统设置页。 */
    fun openUnknownSourcesSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    /** 流式下载 APK；onProgress(已下载字节, 总字节，总字节未知时为 -1)。
     * 失败返回 null（调用方提示“下载失败，请稍后重试”）。 */
    suspend fun downloadApk(
        context: Context,
        url: String,
        version: String,
        expectedSize: Long? = null,
        onProgress: (Long, Long) -> Unit = { _, _ -> },
    ): File? = withContext(Dispatchers.IO) {
        var partial: File? = null
        try {
            val req = Request.Builder().url(url).header("User-Agent", "TokiMusic-Android").build()
            http.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@withContext null
                val body = resp.body ?: return@withContext null
                val dir = File(context.cacheDir, "update").apply { mkdirs() }
                val safeVersion = version.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80).ifBlank { "unknown" }
                val file = File(dir, "TokiMusic-$safeVersion.apk")
                val staging = File.createTempFile("TokiMusic-", ".part", dir)
                partial = staging
                val total = body.contentLength()
                var done = 0L
                body.byteStream().use { input ->
                    staging.outputStream().use { output ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            coroutineContext.ensureActive()
                            val n = input.read(buf)
                            if (n < 0) break
                            output.write(buf, 0, n)
                            done += n
                            onProgress(done, total)
                        }
                    }
                }
                coroutineContext.ensureActive()
                if (!completeApkDownload(done, total, expectedSize)) return@withContext null
                // Only expose a fully received .apk; a failed retry never replaces
                // an earlier complete package. Both paths are on the same volume.
                try {
                    Files.move(staging.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
                } catch (_: AtomicMoveNotSupportedException) {
                    Files.move(staging.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
                }
                file
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            null
        } finally {
            partial?.let { runCatching { it.delete() } }
        }
    }

    /** Open the system installer; keep the dialog if Android refuses the handoff. */
    fun installApk(context: Context, apk: File): Boolean {
        return try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        } catch (_: IllegalArgumentException) {
            false
        }
    }
}
