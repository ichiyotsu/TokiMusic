package com.tokimusic.desktop.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape

internal object DesktopChromeShape {
    // Keep the MiniPlayer and floating title-bar controls in the same pill family.
    val capsule = RoundedCornerShape(percent = 50)

    // A top-level window needs straight resize edges, not literal capsule ends.
    // DWM uses its standard window radius; match that scale on older Windows.
    const val windowFallbackRadiusDp = 8f
}
