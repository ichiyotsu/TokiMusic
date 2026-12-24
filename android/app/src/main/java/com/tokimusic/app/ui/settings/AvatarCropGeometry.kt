package com.tokimusic.app.ui.settings

import kotlin.math.roundToInt

/** Image-oriented pixel coordinates (ImageDecoder has already applied EXIF). */
internal data class AvatarCrop(
    val centerX: Float = .5f,
    val centerY: Float = .5f,
    val zoom: Float = 1f,
) {
    fun window(width: Int, height: Int): AvatarCropWindow {
        require(width > 0 && height > 0)
        val side = (minOf(width, height) / zoom.coerceIn(1f, 5f)).roundToInt().coerceAtLeast(1)
        val left = (centerX * width - side / 2f).roundToInt().coerceIn(0, width - side)
        val top = (centerY * height - side / 2f).roundToInt().coerceIn(0, height - side)
        return AvatarCropWindow(left, top, side)
    }

    fun transformed(width: Int, height: Int, viewport: Float, dx: Float, dy: Float, scale: Float): AvatarCrop {
        if (viewport <= 0f || !viewport.isFinite() || !dx.isFinite() || !dy.isFinite() ||
            !scale.isFinite() || scale <= 0f) return this
        val current = window(width, height)
        val nextZoom = (zoom * scale).coerceIn(1f, 5f)
        val side = minOf(width, height) / nextZoom
        val x = current.left + current.side / 2f - dx * side / viewport
        val y = current.top + current.side / 2f - dy * side / viewport
        return AvatarCrop(
            (x.coerceIn(side / 2f, width - side / 2f) / width),
            (y.coerceIn(side / 2f, height - side / 2f) / height),
            nextZoom,
        )
    }
}

internal data class AvatarCropWindow(val left: Int, val top: Int, val side: Int)
