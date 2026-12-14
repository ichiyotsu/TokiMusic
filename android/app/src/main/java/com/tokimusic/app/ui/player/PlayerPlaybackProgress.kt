package com.tokimusic.app.ui.player

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.tokimusic.app.data.model.Song
import com.tokimusic.app.ui.components.TokiText
import com.tokimusic.app.ui.components.rememberPlayerThumbLiftScale
import kotlinx.coroutines.delay

/** The main player and phone lyrics share exactly the same seek control and time layout. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PlayerPlaybackProgress(
    song: Song,
    durationMs: Long,
    positionMs: Long,
    accent: Color,
    primaryText: Color,
    secondaryText: Color,
    modifier: Modifier = Modifier,
    accessibilityLabel: String? = null,
    onSeek: (Long) -> Unit,
) {
    val duration = durationMs.coerceAtLeast(1L)
    val enabled = durationMs > 0L
    val sliderState = remember(song.source, song.id, duration) {
        SliderState(positionMs.coerceIn(0L, duration).toFloat(), 0, 0f..duration.toFloat())
    }
    val interaction = remember(sliderState) { MutableInteractionSource() }
    val dragging by interaction.collectIsDraggedAsState()
    var seekGuardUntil by remember(sliderState) { mutableLongStateOf(0L) }
    LaunchedEffect(positionMs, dragging, seekGuardUntil, sliderState) {
        if (!dragging) {
            // Don't let stale playback ticks pull the thumb backwards during or just after a seek.
            val wait = seekGuardUntil - SystemClock.elapsedRealtime()
            if (wait > 0L) delay(wait)
            if (!sliderState.isDragging) sliderState.value = positionMs.coerceIn(0L, duration).toFloat()
        }
    }
    val sliderLabel = if (accessibilityLabel == null) Modifier else
        Modifier.semantics { contentDescription = accessibilityLabel }
    Column(modifier.fillMaxWidth()) {
        Slider(
            state = sliderState,
            enabled = enabled,
            onValueChange = { sliderState.value = it },
            onValueChangeFinished = {
                if (enabled) {
                    seekGuardUntil = SystemClock.elapsedRealtime() + 700L
                    onSeek(sliderState.value.toLong().coerceIn(0L, duration))
                }
            },
            modifier = Modifier.fillMaxWidth().then(sliderLabel),
            colors = SliderDefaults.colors(
                thumbColor = accent,
                activeTrackColor = accent,
                inactiveTrackColor = accent.copy(alpha = 0.32f),
            ),
            interactionSource = interaction,
            thumb = {
                val lift = rememberPlayerThumbLiftScale(dragging)
                Box(
                    Modifier.size(width = 4.dp, height = 28.dp)
                        .graphicsLayer { scaleX = lift; scaleY = lift }
                        .background(accent.copy(alpha = if (enabled) 1f else 0.38f), RoundedCornerShape(2.dp)),
                )
            },
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TokiText(
                formatClock(sliderState.value.toLong()),
                style = MaterialTheme.typography.labelLarge,
                color = primaryText,
                maxLines = 1,
            )
            TokiText(
                if (enabled) formatClock(durationMs) else "–:–",
                style = MaterialTheme.typography.labelLarge,
                color = secondaryText,
                maxLines = 1,
            )
        }
    }
}
