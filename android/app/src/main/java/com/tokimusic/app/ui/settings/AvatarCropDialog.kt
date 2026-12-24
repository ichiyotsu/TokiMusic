package com.tokimusic.app.ui.settings

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ImageDecoder
import android.graphics.Paint
import android.graphics.Rect
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.ui.components.TokiDialog
import com.tokimusic.app.ui.components.TokiSlider
import com.tokimusic.app.ui.components.TokiText
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt

private const val AVATAR_PREVIEW_MAX = 2048
private const val AVATAR_OUTPUT_SIZE = 512

/** EXIF orientation is applied by ImageDecoder. The input URI is read once
 * with the temporary photo picker permission; no persisted grant or upload. */
private suspend fun decodeProfileAvatar(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
    try {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val width = info.size.width
            val height = info.size.height
            require(width > 0 && height > 0)
            val scale = minOf(1f, AVATAR_PREVIEW_MAX.toFloat() / maxOf(width, height))
            decoder.setTargetSize((width * scale).roundToInt().coerceAtLeast(1), (height * scale).roundToInt().coerceAtLeast(1))
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: OutOfMemoryError) {
        null
    } catch (_: Exception) {
        null
    }
}

/** The displayed crop and stored crop use exactly the same oriented source rect.
 * A distinct private filename avoids stale image-cache entries and preserves the
 * prior avatar if encoding fails. Never overwrite the selected image. */
private suspend fun saveProfileAvatarCrop(context: Context, source: Bitmap, crop: AvatarCrop): String? {
    val destination = File(context.filesDir, "profile_avatar_${UUID.randomUUID()}.jpg")
    val temporary = File(context.filesDir, destination.name + ".tmp")
    try {
        return withContext(Dispatchers.IO) {
            try {
                val window = crop.window(source.width, source.height)
                val output = Bitmap.createBitmap(AVATAR_OUTPUT_SIZE, AVATAR_OUTPUT_SIZE, Bitmap.Config.ARGB_8888)
                try {
                    val canvas = AndroidCanvas(output)
                    // JPEG cannot store transparency: preview also uses white.
                    canvas.drawColor(android.graphics.Color.WHITE)
                    canvas.drawBitmap(source,
                        Rect(window.left, window.top, window.left + window.side, window.top + window.side),
                        Rect(0, 0, AVATAR_OUTPUT_SIZE, AVATAR_OUTPUT_SIZE),
                        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
                    temporary.outputStream().use { stream ->
                        check(output.compress(Bitmap.CompressFormat.JPEG, 92, stream))
                        stream.fd.sync()
                    }
                    check(temporary.renameTo(destination))
                    destination.absolutePath
                } finally {
                    output.recycle()
                    temporary.delete()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: OutOfMemoryError) {
                temporary.delete()
                destination.delete()
                null
            } catch (_: Exception) {
                temporary.delete()
                destination.delete()
                null
            }
        }
    } catch (cancelled: CancellationException) {
        // Dispatch cancellation after encoding must not leave an orphan.
        withContext(NonCancellable + Dispatchers.IO) {
            temporary.delete()
            destination.delete()
        }
        throw cancelled
    }
}

internal suspend fun deletePreviousProfileAvatar(context: Context, previous: String, replacement: String) {
    if (previous.isBlank() || previous == replacement) return
    withContext(Dispatchers.IO) {
        runCatching {
            val requested = File(previous).absoluteFile
            val old = requested.canonicalFile
            val appDirectory = context.filesDir.canonicalFile
            // Only remove app-owned profile avatars, never a picker source,
            // content URI, arbitrary file, provider/account image or symlink target.
            if (requested == old && old.parentFile == appDirectory &&
                (old.name == "profile_avatar.jpg" || old.name.matches(Regex("profile_avatar_[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}\\.jpg")))) {
                old.delete()
            }
        }
    }
}

@Composable
internal fun AvatarCropDialog(
    uri: Uri,
    onDismiss: () -> Unit,
    onSaved: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var bitmap by remember(uri) { mutableStateOf<Bitmap?>(null) }
    var loading by remember(uri) { mutableStateOf(true) }
    var failed by remember(uri) { mutableStateOf(false) }
    var saving by remember(uri) { mutableStateOf(false) }
    var crop by remember(uri) { mutableStateOf(AvatarCrop()) }
    LaunchedEffect(uri) {
        bitmap = decodeProfileAvatar(context, uri)
        loading = false
        failed = bitmap == null
    }
    // The bounded source is released with the dialog; do not manually recycle
    // a bitmap still referenced by Compose's render thread.
    TokiDialog(
        icon = Icons.Rounded.Edit,
        title = stringResource(R.string.settings_avatar_crop_title),
        onDismiss = { if (!saving) onDismiss() },
        dismissText = if (saving) null else stringResource(R.string.common_cancel),
        confirmText = stringResource(R.string.common_confirm),
        confirmEnabled = bitmap != null && !loading && !saving,
        onConfirm = {
            val image = bitmap
            if (image != null && !saving) {
                saving = true
                failed = false
                val selectedCrop = crop
                scope.launch {
                    val path = saveProfileAvatarCrop(context, image, selectedCrop)
                    if (path != null) onSaved(path)
                    else {
                        saving = false
                        failed = true
                    }
                }
            }
        },
    ) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            if (loading) {
                TokiText(stringResource(R.string.settings_avatar_crop_loading))
            } else {
                bitmap?.let { source ->
                    val image = remember(source) { source.asImageBitmap() }
                    val description = stringResource(R.string.settings_avatar_crop_preview)
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Canvas(
                            Modifier.widthIn(max = 280.dp).fillMaxWidth().aspectRatio(1f)
                                .clip(CircleShape).background(androidx.compose.ui.graphics.Color.White)
                                .semantics { contentDescription = description }
                                .pointerInput(source, saving) {
                                    if (!saving) detectTransformGestures { _, pan, zoom, _ ->
                                        crop = crop.transformed(source.width, source.height, size.width.toFloat(), pan.x, pan.y, zoom)
                                    }
                                },
                        ) {
                            val window = crop.window(source.width, source.height)
                            drawImage(image,
                                srcOffset = IntOffset(window.left, window.top),
                                srcSize = IntSize(window.side, window.side),
                                dstOffset = IntOffset.Zero,
                                dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
                                filterQuality = FilterQuality.Medium)
                        }
                    }
                    TokiText(stringResource(R.string.settings_avatar_crop_help),
                        style = MaterialTheme.typography.bodySmall)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TokiText(stringResource(R.string.settings_avatar_crop_zoom))
                        TokiSlider(value = crop.zoom, onValueChange = { zoom ->
                            if (!saving) crop = crop.transformed(source.width, source.height, 1f, 0f, 0f, zoom / crop.zoom)
                        }, enabled = !saving, valueRange = 1f..5f, modifier = Modifier.weight(1f))
                    }
                    FilledTonalButton(onClick = { crop = AvatarCrop() }, enabled = !saving,
                        shape = CircleShape) { TokiText(stringResource(R.string.settings_avatar_crop_reset)) }
                }
            }
            if (saving) TokiText(stringResource(R.string.settings_avatar_crop_saving))
            if (failed) TokiText(stringResource(R.string.settings_avatar_crop_error), color = MaterialTheme.colorScheme.error)
        }
    }
}
