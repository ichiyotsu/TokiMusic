package com.tokimusic.desktop.platform

import com.sun.jna.Native
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary

/** Read Windows' Accessibility > Visual effects > Animation effects preference. */
internal object WindowsAnimationPreference {
    private interface User32 : StdCallLibrary {
        fun SystemParametersInfoW(action: Int, parameter: Int, result: IntByReference, flags: Int): Int
    }

    private const val SPI_GETCLIENTAREAANIMATION = 0x1042

    private val user32 by lazy {
        runCatching { Native.load("user32", User32::class.java) }.getOrNull()
    }

    fun animationsEnabled(): Boolean {
        if (!System.getProperty("os.name").orEmpty().startsWith("Windows", ignoreCase = true)) return true
        return runCatching {
            val enabled = IntByReference()
            val success = user32?.SystemParametersInfoW(SPI_GETCLIENTAREAANIMATION, 0, enabled, 0) ?: 0
            success == 0 || enabled.value != 0
        }.getOrDefault(true)
    }
}
