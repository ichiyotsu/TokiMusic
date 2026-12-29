package com.tokimusic.app.ui.components

/** Codesign 2026-12-30.3 geometry; all values are dp and based on measured layout width. */
internal object DockGeometry {
    const val height = 72f
    const val selectionHeight = 56f
    const val inset = 8f
    const val iconSize = 24f
    const val searchWidth = 56f
    const val separateGap = 8f
    const val itemMinWidth = 48f
    const val nominalItemWidth = 64f

    fun sideGap(available: Float, count: Int, hasSearch: Boolean): Float =
        if (hasSearch) (available - count * itemMinWidth - searchWidth).coerceIn(0f, separateGap) else 0f

    fun horizontalInset(available: Float, count: Int, hasSearch: Boolean): Float {
        val side = if (hasSearch) searchWidth + sideGap(available, count, true) else 0f
        return ((available - count * itemMinWidth - side) / 2f).coerceIn(0f, inset)
    }

    fun itemWidth(available: Float, count: Int, hasSearch: Boolean): Float {
        require(count > 0)
        val overhead = horizontalInset(available, count, hasSearch) * 2f +
            if (hasSearch) searchWidth + sideGap(available, count, true) else 0f
        val maximum = ((available - overhead) / count).coerceAtLeast(1f)
        // Intrinsic production dock: never grow on a wide tablet merely to fill a fraction.
        // Narrow windows spend horizontal slack first to protect 48dp touch targets.
        // If the window is physically narrower than all touch targets, fit instead of clipping destinations.
        return nominalItemWidth.coerceAtMost(maximum)
    }

    /** Decoration only: measured layout and touch bounds remain unchanged. */
    fun pressScaleX(amount: Float, reduceMotion: Boolean): Float =
        if (reduceMotion) 1f else 1f + 0.10f * amount.coerceIn(0f, 1f)

    fun pressScaleY(amount: Float, reduceMotion: Boolean): Float =
        if (reduceMotion) 1f else 1f + 0.08f * amount.coerceIn(0f, 1f)

    /** System inset is consumed by navigationBarsPadding; do not count it twice. */
    fun bottomExtra(systemInset: Float, navVisible: Boolean): Float =
        if (navVisible) maxOf(2f, 22f - systemInset.coerceAtLeast(0f)) else 16f

    fun miniPlayerBottom(systemInset: Float, navVisible: Boolean, measuredNavHeight: Float): Float =
        systemInset.coerceAtLeast(0f) + bottomExtra(systemInset, navVisible) +
            if (navVisible) measuredNavHeight + separateGap else 0f
}
