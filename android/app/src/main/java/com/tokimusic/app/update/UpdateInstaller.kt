package com.tokimusic.app.update

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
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

/** Only an in-place update may be handed to the installer. The current Test
 * and stable variants deliberately have different identities. Android's
 * package installer still performs the final signature/integrity checks. */
internal data class UpdateApkIdentity(
    val packageName: String,
    val versionCode: Long,
    val signerDigests: Set<String>,
)

internal fun canUpdateInPlace(
    installed: UpdateApkIdentity?,
    candidate: UpdateApkIdentity?,
    expectedVersionCode: Int? = null,
): Boolean = installed != null && candidate != null &&
    installed.packageName.isNotBlank() && candidate.packageName == installed.packageName &&
    installed.signerDigests.isNotEmpty() && candidate.signerDigests == installed.signerDigests &&
    candidate.versionCode > installed.versionCode &&
    (expectedVersionCode == null || candidate.versionCode == expectedVersionCode.toLong())

internal enum class UpdateHandoff { Opened, Incompatible, Failed }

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

    private fun identity(info: PackageInfo?): UpdateApkIdentity? {
        val pkg = info ?: return null
        val signers = pkg.signingInfo?.apkContentsSigners ?: return null
        if (signers.isEmpty()) return null
        val digests = signers.map { signature ->
            java.security.MessageDigest.getInstance("SHA-256").digest(signature.toByteArray())
                .joinToString("") { "%02x".format(it.toInt() and 0xff) }
        }.toSet()
        return UpdateApkIdentity(pkg.packageName, pkg.longVersionCode, digests)
    }

    private fun installedIdentity(context: Context): UpdateApkIdentity? {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= 33) {
            pm.getPackageInfo(context.packageName,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, PackageManager.GET_SIGNING_CERTIFICATES)
        }
        return identity(info)
    }

    private fun archiveIdentity(context: Context, apk: File): UpdateApkIdentity? {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= 33) {
            pm.getPackageArchiveInfo(apk.absolutePath,
                PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageArchiveInfo(apk.absolutePath, PackageManager.GET_SIGNING_CERTIFICATES)
        }
        return identity(info)
    }

    /** Reject wrong package/signing lineage or non-newer APKs before requesting
     * an install; never offer an uninstall/reinstall as an automatic fallback. */
    internal suspend fun installApk(context: Context, apk: File, expectedVersionCode: Int? = null): UpdateHandoff {
        val compatible = withContext(Dispatchers.IO) {
            runCatching {
                canUpdateInPlace(installedIdentity(context), archiveIdentity(context, apk), expectedVersionCode)
            }.getOrDefault(false)
        }
        if (!compatible) return UpdateHandoff.Incompatible
        return try {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", apk)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            UpdateHandoff.Opened
        } catch (_: ActivityNotFoundException) {
            UpdateHandoff.Failed
        } catch (_: SecurityException) {
            UpdateHandoff.Failed
        } catch (_: IllegalArgumentException) {
            UpdateHandoff.Failed
        }
    }
}
