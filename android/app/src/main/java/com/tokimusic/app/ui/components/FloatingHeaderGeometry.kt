package com.tokimusic.app.ui.components

/** Independent primary and small-title rows; the status inset is counted once. */
internal object FloatingHeaderGeometry {
    const val primaryRowHeightDp = 64f
    const val primaryControlHeightDp = 56f
    const val subtitleHeightDp = 48f
    /** Gap below the measured primary band, used by detail subtitles and main filters. */
    const val secondaryGapDp = 8f
    const val outerMarginDp = 24f
    const val titleInsetDp = 16f

    fun subtitle(primary: String, name: String?): String? =
        name?.trim()?.takeIf { it.isNotEmpty() && it != primary.trim() }

    fun unmeasuredHeightDp(statusInsetDp: Float, hasSubtitle: Boolean): Float =
        statusInsetDp.coerceAtLeast(0f) + primaryRowHeightDp + if (hasSubtitle) secondaryGapDp + subtitleHeightDp else 0f
    /** Do not animate an unmeasured or fitting title. */
    fun subtitleOverflows(measuredTextPx: Int, viewportPx: Int): Boolean =
        viewportPx > 0 && measuredTextPx > viewportPx

    fun subtitleMarqueeEnabled(measuredTextPx: Int, viewportPx: Int, reduceMotion: Boolean): Boolean =
        !reduceMotion && subtitleOverflows(measuredTextPx, viewportPx)
}
