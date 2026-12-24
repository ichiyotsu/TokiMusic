package com.tokimusic.app.data

/** The four visual-strength presets scale the outer frost's color veil, not its blur radius. */
enum class GlassVisualization(val percent: Int) {
    P25(25),
    P50(50),
    P75(75),
    P100(100);

    val veilAlpha: Float get() = MAX_VEIL_ALPHA * percent / 100f

    companion object {
        const val MAX_VEIL_ALPHA = 0.85f
        const val LEGACY_DETAIL_VEIL_ALPHA = 0.45f
        const val OUTER_MINIPLAYER_VEIL_ALPHA = 0.85f
        const val THEMED_DETAIL_MINIPLAYER_VEIL_ALPHA = 0.84f
        val default = P50

        fun fromStoredPercent(percent: Int): GlassVisualization =
            entries.firstOrNull { it.percent == percent } ?: default
    }
}

/** Explicit and detail-specific veil values win over the global visualization choice. */
internal fun chromeVeilAlpha(
    visualization: GlassVisualization,
    detailChrome: Boolean = false,
    explicitAlpha: Float? = null,
): Float = explicitAlpha ?: if (detailChrome) GlassVisualization.LEGACY_DETAIL_VEIL_ALPHA else visualization.veilAlpha

/** The regular MiniPlayer is intentionally fixed, not subject to the visualization preset. */
internal fun miniPlayerChromeVeilAlpha(detailChrome: Boolean, themed: Boolean): Float =
    if (!detailChrome) GlassVisualization.OUTER_MINIPLAYER_VEIL_ALPHA
    else if (themed) GlassVisualization.THEMED_DETAIL_MINIPLAYER_VEIL_ALPHA
    else GlassVisualization.LEGACY_DETAIL_VEIL_ALPHA
