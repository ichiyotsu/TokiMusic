package com.tokimusic.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.ui.theme.DetailCoverTheme

/** Shared Codesign playlist artwork: left square sleeve, partially visible record and
 * left-aligned metadata. The record is decorative; only the whole card is actionable. */
@Composable
internal fun RecordPlaylistCard(
    title: String,
    metadata: String,
    palette: DetailCoverTheme,
    modifier: Modifier = Modifier,
    sourceBadge: MusicSource? = null,
    artwork: @Composable () -> Unit,
    onOpen: () -> Unit,
) {
    Card(onClick = onOpen, modifier = modifier, shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = palette.containerStrong, contentColor = palette.onContainer)) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(1.32f)) {
                Canvas(Modifier.align(Alignment.CenterEnd).fillMaxHeight(.84f).aspectRatio(1f)) {
                    drawCircle(Color(0xFF242424))
                    repeat(7) { i ->
                        drawCircle(Color.White.copy(alpha = .13f), radius = size.minDimension * (.19f + i * .044f),
                            style = Stroke(width = 1.dp.toPx()))
                    }
                    drawCircle(palette.accent, radius = size.minDimension * .14f)
                }
                Box(Modifier.align(Alignment.CenterStart).fillMaxHeight().aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp)).background(palette.container), contentAlignment = Alignment.Center) {
                    artwork()
                }
                if (sourceBadge != null) SourceBadge(sourceBadge, size = 20, modifier = Modifier.align(Alignment.TopStart).padding(6.dp))
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                TokiText(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, color = palette.onContainer)
                TokiText(metadata, style = MaterialTheme.typography.bodySmall, maxLines = 1,
                    overflow = TextOverflow.Ellipsis, color = palette.onContainer.copy(alpha = .8f))
            }
        }
    }
}
