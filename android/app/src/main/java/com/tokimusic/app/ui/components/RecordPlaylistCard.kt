package com.tokimusic.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.ui.theme.DetailCoverTheme
import com.tokimusic.app.ui.library.LocalLibraryGlass
import com.tokimusic.app.ui.library.libraryGlassSurface

/** Shared Codesign playlist artwork: left square sleeve, partially visible record and
 * left-aligned metadata. The record is decorative; only the whole card is actionable. */
@Composable
internal fun RecordPlaylistCard(
    title: String,
    trackCount: Int,
    palette: DetailCoverTheme,
    modifier: Modifier = Modifier,
    creator: String = "",
    sourceBadge: MusicSource? = null,
    artwork: @Composable () -> Unit,
    onOpen: () -> Unit,
) {
    val libraryGlass = LocalLibraryGlass.current != null
    val shape = RoundedCornerShape(24.dp)
    val cardInk = if (libraryGlass) MaterialTheme.colorScheme.onSurface else palette.onContainer
    val surfaceModifier = if (libraryGlass) modifier.clip(shape).libraryGlassSurface(palette.containerStrong, shape) else modifier
    Card(onClick = onOpen, modifier = surfaceModifier, shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (libraryGlass) Color.Transparent else palette.containerStrong,
            contentColor = cardInk,
        )) {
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
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                val density = LocalDensity.current
                val bodyStyle = MaterialTheme.typography.bodySmall
                // Display the actual author label, never a numeric account ID.
                TokiText(creator.trim().takeIf { it.isNotEmpty() && !it.all(Char::isDigit) } ?: "—", style = bodyStyle,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, color = cardInk.copy(alpha = if (libraryGlass) 1f else .8f))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    var titleOverflow by remember(title) { mutableStateOf(false) }
                    var titleWidthPx by remember(title) { mutableIntStateOf(0) }
                    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
                    val fadeWidth = minOf(18.dp, with(density) { (titleWidthPx * .5f).toDp() })
                    TokiText(
                        title,
                        Modifier.weight(1f, fill = false).then(
                            if (titleOverflow && titleWidthPx > 0) {
                                Modifier.fadingEdges(horizontal = true, edge = fadeWidth, left = rtl, right = !rtl)
                            } else Modifier,
                        ),
                        style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                        maxLines = 1, softWrap = false, overflow = TextOverflow.Clip, color = cardInk,
                        onTextLayout = { layout ->
                            titleOverflow = layout.didOverflowWidth
                            titleWidthPx = layout.size.width
                        },
                    )
                    if (trackCount >= 0) {
                        val spokenCount = stringResource(R.string.common_song_count, trackCount)
                        Box(
                            Modifier.clip(RoundedCornerShape(percent = 50))
                                .background(palette.accent)
                                .clearAndSetSemantics { contentDescription = spokenCount }
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            TokiText(trackCount.toString(), style = bodyStyle, maxLines = 1,
                                softWrap = false, overflow = TextOverflow.Clip, color = palette.accentOn)
                        }
                    }
                }
            }
        }
    }
}
