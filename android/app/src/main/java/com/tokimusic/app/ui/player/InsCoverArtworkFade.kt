package com.tokimusic.app.ui.player

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer

/** A broad alpha mask lets Ins artwork disappear before its own edge, revealing the local background. */
internal fun Modifier.insCoverArtworkFade(): Modifier = graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithCache {
        val fade = Brush.verticalGradient(
            0f to Color.White,
            .36f to Color.White,
            .51f to Color.White.copy(alpha = .90f),
            .66f to Color.White.copy(alpha = .56f),
            .80f to Color.White.copy(alpha = .19f),
            .93f to Color.Transparent,
            1f to Color.Transparent,
        )
        onDrawWithContent { drawContent(); drawRect(fade, blendMode = BlendMode.DstIn) }
    }
