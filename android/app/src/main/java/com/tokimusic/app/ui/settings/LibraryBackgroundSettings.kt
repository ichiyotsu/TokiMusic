package com.tokimusic.app.ui.settings

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.data.LibraryBackgroundPreferences
import com.tokimusic.app.data.LibraryBackgroundStore
import com.tokimusic.app.ui.components.TokiCardRow
import com.tokimusic.app.ui.components.TokiSlider
import com.tokimusic.app.ui.components.TokiSwitch
import com.tokimusic.app.ui.components.TokiText
import com.tokimusic.app.ui.library.LibraryWallpaper
import com.tokimusic.app.ui.theme.tokiPageColor
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** The picker grants access to one photo only, with no media/storage permission request. */
@Composable
internal fun LibraryBackgroundSettings(store: LibraryBackgroundStore) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val options = store.preferences
    val hasImage = store.imageRevision != null
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            if (!store.replaceImage(uri)) {
                Toast.makeText(context, R.string.library_background_import_failed, Toast.LENGTH_SHORT).show()
            }
        }
    }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        TokiText(stringResource(R.string.library_background_hint), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (hasImage) {
            Box(Modifier.fillMaxWidth().height(144.dp).clip(RoundedCornerShape(20.dp)).background(tokiPageColor())) {
                LibraryWallpaper(store) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        TokiCardRow(Icons.Rounded.QueueMusic, stringResource(R.string.library_playlists),
                            stringResource(R.string.library_background_preview), horizontalPadding = 20.dp)
                    }
                }
            }
        }
        Button(
            modifier = Modifier.fillMaxWidth(),
            enabled = !store.importing,
            onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        ) {
            TokiText(stringResource(if (hasImage) R.string.library_background_replace else R.string.library_background_choose))
        }
        if (store.importing) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (hasImage) {
            LibraryAppearanceSlider(
                stringResource(R.string.library_background_image_opacity),
                options.imageOpacity, 100, 5, true,
            ) { store.update(store.preferences.copy(imageOpacity = it)) }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                TokiText(stringResource(R.string.library_background_image_blur), Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge)
                TokiSwitch(checked = options.imageBlurEnabled, onCheckedChange = {
                    store.update(store.preferences.copy(imageBlurEnabled = it))
                })
            }
            LibraryAppearanceSlider(
                stringResource(R.string.library_background_image_blur_amount),
                options.imageBlurDp, 48, 4, false, options.imageBlurEnabled,
            ) { store.update(store.preferences.copy(imageBlurDp = it)) }
            LibraryAppearanceSlider(
                stringResource(R.string.library_background_row_opacity),
                options.rowOpacity, 100, 5, true,
            ) { store.update(store.preferences.copy(rowOpacity = it)) }
            LibraryAppearanceSlider(
                stringResource(R.string.library_background_row_blur),
                options.rowBlurDp, 48, 4, false,
            ) { store.update(store.preferences.copy(rowBlurDp = it)) }
            TextButton(
                modifier = Modifier.fillMaxWidth(),
                enabled = !store.importing,
                onClick = { store.update(LibraryBackgroundPreferences()) },
            ) { TokiText(stringResource(R.string.library_background_reset_values)) }
            TextButton(
                modifier = Modifier.fillMaxWidth(),
                enabled = !store.importing,
                onClick = { scope.launch { store.removeImage() } },
            ) { TokiText(stringResource(R.string.library_background_remove), color = MaterialTheme.colorScheme.error) }
        }
    }
}

@Composable
private fun LibraryAppearanceSlider(
    label: String,
    value: Int,
    maximum: Int,
    increment: Int,
    percent: Boolean,
    enabled: Boolean = true,
    onChange: (Int) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TokiText(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            TokiText(stringResource(if (percent) R.string.library_background_percent else R.string.library_background_dp, value),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        TokiSlider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt()) },
            modifier = Modifier.fillMaxWidth(),
            enabled = enabled,
            valueRange = 0f..maximum.toFloat(),
            steps = maximum / increment - 1,
        )
    }
}
