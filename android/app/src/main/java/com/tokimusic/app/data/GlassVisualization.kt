package com.tokimusic.app.data

/** Exterior glass presets scale both blur radius and color veil; 100% is solid. */
enum class GlassVisualization(val percent: Int) {
    P25(25),
    P50(50),
    P75(75),
    P100(100);

    val veilAlpha: Float get() = if (this == P100) 1f else MAX_FROST_VEIL_ALPHA * percent / 100f
    val blurRadiusDp: Int get() = if (this == P100) 0 else CHROME_MAX_BLUR_RADIUS_DP * percent / 100
    val tintScale: Float get() = if (this == P100) 0f else percent / 100f
    val samplesBlur: Boolean get() = this != P100

    companion object {
        const val MAX_FROST_VEIL_ALPHA = 0.85f
        const val LEGACY_BLUR_RADIUS_DP = 32
        const val CHROME_MAX_BLUR_RADIUS_DP = 64
        const val LEGACY_DETAIL_VEIL_ALPHA = 0.45f
        const val THEMED_DETAIL_MINIPLAYER_VEIL_ALPHA = 0.84f
        val default = P50

        fun fromStoredPercent(percent: Int): GlassVisualization =
            entries.firstOrNull { it.percent == percent } ?: default
    }
}

/** Shared chrome follows the global preset, even on cover-tinted detail pages.
 * Explicit color roles for content cards may retain their opacity, except in solid mode. */
internal fun chromeVeilAlpha(
    visualization: GlassVisualization,
    detailChrome: Boolean = false,
    explicitAlpha: Float? = null,
): Float = if (!visualization.samplesBlur) 1f else explicitAlpha ?: visualization.veilAlpha

/** The theme hue may follow the cover, but all MiniPlayer chrome shares the same preset. */
internal fun miniPlayerChromeVeilAlpha(visualization: GlassVisualization, detailChrome: Boolean, themed: Boolean): Float =
    visualization.veilAlpha

/** Cover tint is independent from blur; detail chrome no longer bypasses solid mode. */
internal fun chromeBlurPreset(visualization: GlassVisualization, detailChrome: Boolean): GlassVisualization =
    visualization

/** Smoothstep mask mixes a single Gaussian result with the unblurred source. */
internal fun smoothGlassMaskAlpha(position: Float, fadeFromTop: Boolean): Float {
    val t = position.coerceIn(0f, 1f)
    val smooth = t * t * (3f - 2f * t)
    return if (fadeFromTop) 1f - smooth else smooth
}

/** Full frost over occupied chrome; only the final reference-length strip fades.
 * Position and coverage are normalized to the effect's bounded rectangle.
 */
internal fun chromeMaskCoverage(occupiedDp: Float, fadeDp: Float): Float {
    val occupied = occupiedDp.coerceAtLeast(0f)
    return if (occupied + fadeDp.coerceAtLeast(0f) > 0f)
        occupied / (occupied + fadeDp.coerceAtLeast(0f)) else 0f
}

internal fun coveredChromeMaskAlpha(position: Float, occupiedFraction: Float, fadeFromTop: Boolean): Float {
    val clearDistance = if (fadeFromTop) position else 1f - position
    val covered = occupiedFraction.coerceIn(0f, 1f)
    if (covered >= 1f || clearDistance <= covered) return 1f
    return smoothGlassMaskAlpha((clearDistance - covered) / (1f - covered), true)
}
