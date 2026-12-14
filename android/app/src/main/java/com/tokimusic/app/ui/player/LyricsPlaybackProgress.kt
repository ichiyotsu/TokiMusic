package com.tokimusic.app.ui.player

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.data.model.Song
import com.tokimusic.app.ui.components.TokiText
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LyricsPlaybackProgress(
    song: Song,
    durationMs: Long,
    positionMs: Long,
    container: Color,
    content: Color,
    accent: Color,
    modifier: Modifier = Modifier,
    onSeek: (Long) -> Unit,
) {
    val duration = durationMs.coerceAtLeast(1L)
    val sliderState = remember(song.source, song.id, duration) {
        SliderState(positionMs.coerceIn(0L, duration).toFloat(), 0, 0f..duration.toFloat())
    }
    val interaction = remember(sliderState) { MutableInteractionSource() }
    val dragging by interaction.collectIsDraggedAsState()
    var seekGuardUntil by remember(sliderState) { mutableLongStateOf(0L) }
    val description = stringResource(R.string.lyrics_playback_progress)
    LaunchedEffect(positionMs, dragging, seekGuardUntil, sliderState) {
        if (!dragging) {
            // Keep the selected time while the player's asynchronous seek settles.
            val wait = seekGuardUntil - SystemClock.elapsedRealtime()
            if (wait > 0L) delay(wait)
            if (!sliderState.isDragging) sliderState.value = positionMs.coerceIn(0L, duration).toFloat()
        }
    }
    Row(
        modifier.background(container, RoundedCornerShape(percent = 50))
            .heightIn(min = 48.dp).padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TokiText(
            formatClock(sliderState.value.toLong()),
            style = MaterialTheme.typography.labelMedium,
            color = content,
            maxLines = 1,
        )
        Slider(
            state = sliderState,
            enabled = durationMs > 0L,
            onValueChange = { sliderState.value = it },
            onValueChangeFinished = {
                if (durationMs > 0L) {
                    seekGuardUntil = SystemClock.elapsedRealtime() + 700L
                    onSeek(sliderState.value.toLong().coerceIn(0L, duration))
                }
            },
            modifier = Modifier.weight(1f).semantics { contentDescription = description },
            interactionSource = interaction,
            thumb = {
                Box(
                    Modifier.size(width = 4.dp, height = 18.dp)
                        .background(accent.copy(alpha = if (durationMs > 0L) 1f else 0.38f), RoundedCornerShape(2.dp)),
                )
            },
            track = {
                LyricsProgressTrack(
                    fraction = { sliderState.value / duration.toFloat() },
                    played = accent,
                    remaining = content.copy(alpha = 0.28f),
                )
            },
        )
        TokiText(
            if (durationMs > 0L) formatClock(durationMs) else "–:–",
            style = MaterialTheme.typography.labelMedium,
            color = content,
            maxLines = 1,
        )
    }
}

/** Only the played portion is wavy; the native slider still handles input and accessibility. */
@Composable
private fun LyricsProgressTrack(fraction: () -> Float, played: Color, remaining: Color) {
    Canvas(Modifier.fillMaxWidth().height(12.dp)) {
        val boundary = size.width * fraction().coerceIn(0f, 1f)
        val y = size.height / 2f
        val rtl = layoutDirection == LayoutDirection.Rtl
        fun x(fromStart: Float): Float = if (rtl) size.width - fromStart else fromStart

        val gap = 3.dp.toPx()
        val tail = boundary + gap
        if (tail < size.width) {
            drawLine(remaining, Offset(x(tail), y), Offset(x(size.width), y), 3.dp.toPx(), StrokeCap.Round)
        }
        val head = boundary - gap
        if (head > 0f) {
            val step = 1.5.dp.toPx()
            val waveLength = 20.dp.toPx()
            val maxAmplitude = 2.dp.toPx()
            val path = Path().apply {
                moveTo(x(0f), y)
                var next = step
                while (next < head) {
                    val taper = (minOf(next, head - next) / (waveLength / 4f)).coerceIn(0f, 1f)
                    lineTo(x(next), y + maxAmplitude * taper * sin((next / waveLength * 2.0 * PI).toFloat()))
                    next += step
                }
                lineTo(x(head), y)
            }
            drawPath(path, played, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
        }
    }
}
