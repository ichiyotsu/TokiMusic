package com.tokimusic.app.ui.components

/** Codesign 2026-12-29 geometry; all values are dp and based on measured layout width. */
internal object DockGeometry {
    const val height = 56f
    const val selectionHeight = 48f
    const val inset = 4f
    const val iconSize = 24f
    const val widthFraction = 0.84f
    const val searchWidth = 56f
    const val separateGap = 8f
    const val itemMinWidth = 48f
    const val itemMaxWidth = 96f

    fun itemWidth(available: Float, count: Int, hasSearch: Boolean): Float {
        require(count > 0)
        val overhead = inset * 2f + if (hasSearch) searchWidth + separateGap else 0f
        val preferred = (available * widthFraction - overhead) / count
        val maximum = ((available - overhead) / count).coerceAtLeast(1f)
        return preferred.coerceIn(itemMinWidth, itemMaxWidth).coerceAtMost(maximum)
    }

    /** System inset is consumed by navigationBarsPadding; do not count it twice. */
    fun bottomExtra(systemInset: Float, navVisible: Boolean): Float =
        if (navVisible) maxOf(2f, 22f - systemInset.coerceAtLeast(0f)) else 16f

    fun miniPlayerBottom(systemInset: Float, navVisible: Boolean, measuredNavHeight: Float): Float =
        systemInset.coerceAtLeast(0f) + bottomExtra(systemInset, navVisible) +
            if (navVisible) measuredNavHeight + separateGap else 0f
}
