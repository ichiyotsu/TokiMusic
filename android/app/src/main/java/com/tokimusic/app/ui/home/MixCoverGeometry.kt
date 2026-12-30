package com.tokimusic.app.ui.home

/** Covers use the standard 20dp artwork card; a text-only Mix remains a full capsule. */
internal fun mixCoverRadiusDp(visibleArtworkUrls: List<String>): Int? =
    if (visibleArtworkUrls.any { it.isNotBlank() }) 20 else null
