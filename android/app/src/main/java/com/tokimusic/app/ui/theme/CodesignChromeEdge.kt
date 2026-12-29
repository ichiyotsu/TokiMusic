package com.tokimusic.app.ui.theme

/** Shared neutral chrome edge tokens, independent of artwork palettes and glass level. */
internal object CodesignChromeEdge {
    const val rimWidthDp = 0.5f
    const val shadowAmbientAlpha = 0.08f
    const val shadowSpotAlpha = 0.12f

    fun rimAlpha(dark: Boolean): Float = if (dark) 0.10f else 0.06f
    fun shadowDp(dark: Boolean): Float = if (dark) 1f else 1.5f
}
