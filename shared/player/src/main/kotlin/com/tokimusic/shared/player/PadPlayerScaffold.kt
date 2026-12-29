package com.tokimusic.shared.player

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared landscape playback layout. Media, controls and lyrics remain platform slots:
 * Android uses Coil and Media3, while Windows supplies its own artwork and player.
 */
@Composable
fun PadPlayerMainLayout(
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
    artwork: @Composable (Modifier) -> Unit,
    controls: @Composable (compact: Boolean) -> Unit,
    lyrics: @Composable () -> Unit,
) {
    val metrics = PadPlayerLayout.supportingPaneMetrics(width.value, height.value, LocalDensity.current.fontScale)
    Row(modifier.fillMaxSize().padding(vertical = 8.dp)) {
        Column(
            Modifier.width(metrics.leftWidthDp.dp).fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = metrics.sideInsetDp.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Keep actual transport controls reachable without letting large artwork
            // consume their height. A single artwork slot also gives the existing
            // Pad cover transition a stable measured landing rectangle.
            artwork(Modifier.size(metrics.artworkWidthDp.dp))
            Spacer(Modifier.height(if (metrics.compactControls) 8.dp else 16.dp))
            Box(Modifier.width(metrics.controlsWidthDp.dp)) { controls(metrics.compactControls) }
        }
        Box(
            Modifier.weight(1f).fillMaxHeight().padding(start = 8.dp, end = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.widthIn(max = 760.dp).fillMaxWidth().fillMaxHeight()) { lyrics() }
        }
    }
}

@Composable
fun PadPlayerQueueLayout(
    modifier: Modifier = Modifier,
    playback: @Composable () -> Unit,
    lyrics: @Composable () -> Unit,
) {
    Row(
        modifier.fillMaxSize().padding(horizontal = PadPlayerLayout.QUEUE_INSET_DP.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(PadPlayerLayout.QUEUE_GUTTER_DP.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { playback() }
        Box(Modifier.weight(1f).fillMaxHeight()) { lyrics() }
    }
}
