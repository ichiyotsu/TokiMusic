package com.tokimusic.desktop.ui.theme

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.runtime.staticCompositionLocalOf

/** Motion for shell and player surfaces; input and playback timing are independent. */
internal enum class DesktopMotion {
    Full,
    Reduced;

    val enabled: Boolean get() = this == Full

    fun <T> tween(
        durationMillis: Int,
        delayMillis: Int = 0,
        easing: Easing = FastOutSlowInEasing,
    ): FiniteAnimationSpec<T> =
        if (enabled) androidx.compose.animation.core.tween(durationMillis, delayMillis, easing)
        else snap()

    fun <T> spring(
        dampingRatio: Float,
        stiffness: Float,
        visibilityThreshold: T? = null,
    ): FiniteAnimationSpec<T> =
        if (enabled) androidx.compose.animation.core.spring(dampingRatio, stiffness, visibilityThreshold)
        else snap()

    companion object {
        const val FeedbackMillis = 120
        const val SurfaceMillis = 180
        const val NavigationMillis = 220

        fun fromPreferences(appReducesMotion: Boolean, systemAnimationsEnabled: Boolean): DesktopMotion =
            if (appReducesMotion || !systemAnimationsEnabled) Reduced else Full
    }
}

internal val LocalDesktopMotion = staticCompositionLocalOf { DesktopMotion.Full }
