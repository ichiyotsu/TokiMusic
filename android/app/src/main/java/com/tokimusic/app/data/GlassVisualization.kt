package com.tokimusic.app.data

/** Exterior glass presets scale both blur radius and color veil; 100% is solid. */
enum class GlassVisualization(val percent: Int) {
    P25(25),
    P50(50),
    P75(75),
    P100(100);

    val veilAlpha: Float get() = if (this == P100) 1f else MAX_FROST_VEIL_ALPHA * percent / 100f
    val blurRadiusDp: Int get() = if (this == P100) 0 else LEGACY_BLUR_RADIUS_DP * percent / 100
    val tintScale: Float get() = if (this == P100) 0f else percent / 100f
    val samplesBlur: Boolean get() = this != P100

    companion object {
        const val MAX_FROST_VEIL_ALPHA = 0.85f
        const val LEGACY_BLUR_RADIUS_DP = 32
        const val LEGACY_DETAIL_VEIL_ALPHA = 0.45f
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

/** The regular MiniPlayer shares the selected preset; detail artwork keeps its legacy values. */
internal fun miniPlayerChromeVeilAlpha(visualization: GlassVisualization, detailChrome: Boolean, themed: Boolean): Float =
    if (!detailChrome) visualization.veilAlpha
    else if (themed) GlassVisualization.THEMED_DETAIL_MINIPLAYER_VEIL_ALPHA
    else GlassVisualization.LEGACY_DETAIL_VEIL_ALPHA

/** Null preset indicates the legacy detail recipe and must retain its original blur/tint. */
internal fun chromeBlurPreset(visualization: GlassVisualization, detailChrome: Boolean): GlassVisualization? =
    if (detailChrome) null else visualization
