package com.tokimusic.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import android.util.AtomicFile
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

/** Device-local appearance only. Never put wallpaper files or settings into account sync. */
internal data class LibraryBackgroundPreferences(
    val imageOpacity: Int = 75,
    val rowOpacity: Int = 50,
    val rowBlurDp: Int = 24,
    val imageBlurEnabled: Boolean = false,
    val imageBlurDp: Int = 16,
) {
    fun normalized(): LibraryBackgroundPreferences = copy(
        imageOpacity = imageOpacity.coerceIn(0, 100),
        rowOpacity = rowOpacity.coerceIn(0, 100),
        rowBlurDp = rowBlurDp.coerceIn(0, 48),
        imageBlurDp = imageBlurDp.coerceIn(0, 48),
    )
}

/** Normalize the selected image to a bounded, private copy before displaying it. */
internal fun boundedLibraryImageSize(width: Int, height: Int, maximumEdge: Int = 1920): Pair<Int, Int> {
    require(width > 0 && height > 0 && maximumEdge > 0)
    val ratio = (maximumEdge.toDouble() / maxOf(width, height)).coerceAtMost(1.0)
    return (width * ratio).roundToInt().coerceAtLeast(1) to
        (height * ratio).roundToInt().coerceAtLeast(1)
}

internal class LibraryBackgroundStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("tokimusic_library_appearance", Context.MODE_PRIVATE)
    // Updates keep the app-owned copy. The image is intentionally not uploaded or cloud-backed up.
    private val image = AtomicFile(File(appContext.noBackupFilesDir, "library-wallpaper.webp"))
    val imageFile: File get() = image.baseFile
    var imageRevision by mutableStateOf(imageFile.takeIf { it.isFile }?.lastModified())
        private set
    var importing by mutableStateOf(false)
        private set

    var preferences by mutableStateOf(
        LibraryBackgroundPreferences(
            imageOpacity = prefs.getInt("image_opacity", 75),
            rowOpacity = prefs.getInt("row_opacity", 50),
            rowBlurDp = prefs.getInt("row_blur_dp", 24),
            imageBlurEnabled = prefs.getBoolean("image_blur_enabled", false),
            imageBlurDp = prefs.getInt("image_blur_dp", 16),
        ).normalized()
    )
        private set

    fun update(value: LibraryBackgroundPreferences) {
        val next = value.normalized()
        if (preferences == next) return
        preferences = next
        prefs.edit()
            .putInt("image_opacity", next.imageOpacity)
            .putInt("row_opacity", next.rowOpacity)
            .putInt("row_blur_dp", next.rowBlurDp)
            .putBoolean("image_blur_enabled", next.imageBlurEnabled)
            .putInt("image_blur_dp", next.imageBlurDp)
            .apply()
    }

    suspend fun replaceImage(uri: Uri): Boolean {
        if (importing) return false
        importing = true
        return withContext(NonCancellable) {
            try {
                // The OS grants only the selected photo URI. Encoding happens off the UI thread;
                // the previous wallpaper remains intact if decoding/writing fails.
                val replaced = withContext(Dispatchers.IO) {
                    if (uri.scheme != "content") return@withContext false
                    runCatching {
                        val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(appContext.contentResolver, uri)) { decoder, info, _ ->
                            val (width, height) = boundedLibraryImageSize(info.size.width, info.size.height)
                            decoder.setTargetSize(width, height)
                            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                        }
                        try {
                            val output = image.startWrite()
                            try {
                                check(bitmap.compress(Bitmap.CompressFormat.WEBP_LOSSY, 88, output))
                                image.finishWrite(output)
                            } catch (failure: Throwable) {
                                image.failWrite(output)
                                throw failure
                            }
                        } finally {
                            bitmap.recycle()
                        }
                        true
                    }.getOrDefault(false)
                }
                if (replaced) imageRevision = maxOf(imageFile.lastModified(), (imageRevision ?: 0L) + 1L)
                replaced
            } finally {
                importing = false
            }
        }
    }

    suspend fun removeImage() {
        if (importing) return
        importing = true
        withContext(NonCancellable) {
            try {
                withContext(Dispatchers.IO) { image.delete() }
                imageRevision = imageFile.takeIf { it.isFile }?.lastModified()
            } finally {
                importing = false
            }
        }
    }
}
