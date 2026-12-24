package com.tokimusic.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.data.qqskill.QqDailyProblem
import com.tokimusic.app.data.qqskill.QqOfficialRecommendations
import com.tokimusic.app.data.qqskill.QqOfficialState
import com.tokimusic.app.data.qqskill.validQqSkillKey
import com.tokimusic.app.ui.components.TokiDialog
import com.tokimusic.app.ui.components.TokiText

@Composable
internal fun qqOfficialStatusText(state: QqOfficialState): String = when {
    state.problem == QqDailyProblem.Storage -> stringResource(R.string.qq_official_storage)
    !state.configured -> stringResource(R.string.qq_official_unconfigured)
    state.sourceOff -> stringResource(R.string.qq_official_source_off)
    state.loading -> stringResource(R.string.qq_official_loading)
    state.problem != null -> stringResource(when (state.problem) {
        QqDailyProblem.Credential -> R.string.qq_official_key_rejected
        QqDailyProblem.RateLimited -> R.string.qq_official_limited
        QqDailyProblem.Network -> R.string.qq_official_network
        QqDailyProblem.Empty -> R.string.qq_official_empty
        else -> R.string.qq_official_failed
    })
    state.tracks.isNotEmpty() -> stringResource(R.string.qq_official_ready, state.tracks.size)
    else -> stringResource(R.string.qq_official_waiting)
}

@Composable
internal fun QqOfficialSettingsDialog(controller: QqOfficialRecommendations, onDismiss: () -> Unit) {
    val state by controller.state.collectAsState()
    val uri = LocalUriHandler.current
    // Not rememberSaveable: the input is not persisted in a Bundle or shown back after storage.
    var key by remember { mutableStateOf("") }
    TokiDialog(
        icon = Icons.Rounded.Security,
        title = stringResource(R.string.qq_official_title),
        onDismiss = { key = ""; onDismiss() },
        subtitle = stringResource(R.string.qq_official_privacy),
        confirmText = stringResource(R.string.qq_official_save),
        confirmEnabled = validQqSkillKey(key.trim()),
        onConfirm = {
            if (controller.configure(key.trim())) { key = ""; onDismiss() }
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TokiText(qqOfficialStatusText(state), style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(
                value = key,
                onValueChange = { key = it.take(300) },
                modifier = Modifier.fillMaxWidth(),
                label = { TokiText(stringResource(R.string.qq_official_key)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            )
            FilledTonalButton(
                onClick = { runCatching { uri.openUri("https://y.qq.com/n/ryqq_v2/qqmusic_skills") } },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            ) { TokiText(stringResource(R.string.qq_official_key_page)) }
            if (state.configured || state.problem == QqDailyProblem.Storage) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(
                        onClick = { controller.refresh(force = true) },
                        enabled = state.configured && !state.sourceOff && !state.loading,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) { TokiText(stringResource(R.string.qq_official_refresh)) }
                    FilledTonalButton(
                        onClick = { key = ""; controller.clear() },
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp),
                    ) { TokiText(stringResource(R.string.qq_official_remove)) }
                }
            }
        }
    }
}
