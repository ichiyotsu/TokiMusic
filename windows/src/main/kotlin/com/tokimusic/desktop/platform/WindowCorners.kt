package com.tokimusic.desktop.platform

import java.awt.Dimension
import java.awt.EventQueue
import java.awt.Frame
import java.awt.GraphicsDevice
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import java.awt.event.WindowStateListener
import java.awt.geom.RoundRectangle2D

/** Outer chrome: keep native Windows 11 policy, without changing Compose hit testing. */
internal class WindowCorners(
    private val window: Frame,
    private val radiusDp: Float,
    private val floating: () -> Boolean,
) {
    private val enabled = System.getProperty("os.name").orEmpty().startsWith("Windows", ignoreCase = true)
    private var installed = false
    private var roundedByDwm: Boolean? = null
    private var nativeUnsupported = false
    private var fallbackSize: Dimension? = null

    private val componentListener = object : ComponentAdapter() {
        override fun componentShown(e: ComponentEvent) = refresh()
        override fun componentMoved(e: ComponentEvent) = refresh()
        override fun componentResized(e: ComponentEvent) = refresh()
    }
    private val stateListener = WindowStateListener { refresh() }

    fun install() = onEventThread {
        if (!enabled || installed) return@onEventThread
        installed = true
        window.addComponentListener(componentListener)
        window.addWindowStateListener(stateListener)
        refreshOnEventThread()
    }

    fun refresh() = onEventThread { refreshOnEventThread() }

    fun dispose() = onEventThread {
        if (!installed) return@onEventThread
        installed = false
        window.removeComponentListener(componentListener)
        window.removeWindowStateListener(stateListener)
        if (window.isDisplayable && fallbackSize != null) {
            runCatching { window.shape = null }
        }
        fallbackSize = null
    }

    private fun refreshOnEventThread() {
        if (!installed || !window.isShowing || !window.isDisplayable) return
        val nativeMaximized = window.extendedState and Frame.MAXIMIZED_BOTH != 0
        val rounded = shouldRoundWindow(
            floating = floating(),
            nativeMaximized = nativeMaximized,
            nativeFullscreen = window.graphicsConfiguration?.device?.fullScreenWindow === window,
        )

        if (!nativeUnsupported) {
            if (roundedByDwm == rounded) return
            if (WindowBackdrop.applyCornerPreference(window, rounded)) {
                roundedByDwm = rounded
                return
            }
            nativeUnsupported = true
        }
        // Only shape the older Windows fallback; installing a window region on a DWM-
        // rounded window would disable its compositor-drawn corners and normal snap policy.
        if (!rounded) {
            if (fallbackSize != null) {
                runCatching { window.shape = null }.onSuccess { fallbackSize = null }
            }
            return
        }
        val size = window.size
        if (size == fallbackSize || size.width <= 0 || size.height <= 0 || !window.isUndecorated) return
        runCatching {
            val supported = window.graphicsConfiguration?.device?.isWindowTranslucencySupported(
                GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSPARENT,
            ) == true
            if (supported) {
                window.shape = fallbackCornerShape(size.width, size.height, radiusDp)
                fallbackSize = size
            }
        }
    }

    private inline fun onEventThread(crossinline action: () -> Unit) {
        if (EventQueue.isDispatchThread()) action() else EventQueue.invokeLater { action() }
    }
}

internal fun shouldRoundWindow(
    floating: Boolean,
    nativeMaximized: Boolean,
    nativeFullscreen: Boolean,
): Boolean = floating && !nativeMaximized && !nativeFullscreen

/** AWT sizes and shape coordinates are both in user space; do not multiply by display scale. */
internal fun fallbackCornerShape(width: Int, height: Int, radius: Float): RoundRectangle2D.Float {
    val diameter = (radius * 2f).coerceIn(0f, minOf(width, height).coerceAtLeast(0).toFloat())
    return RoundRectangle2D.Float(0f, 0f, width.toFloat(), height.toFloat(), diameter, diameter)
}
