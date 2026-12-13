package com.tokimusic.desktop

import androidx.compose.animation.core.SnapSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import com.tokimusic.desktop.ui.theme.DesktopMotion
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class DesktopMotionTest {
    @Test
    fun applicationAndWindowsBothNeedToAllowMotion() {
        assertEquals(DesktopMotion.Full, DesktopMotion.fromPreferences(false, true))
        assertEquals(DesktopMotion.Reduced, DesktopMotion.fromPreferences(true, true))
        assertEquals(DesktopMotion.Reduced, DesktopMotion.fromPreferences(false, false))
        assertEquals(DesktopMotion.Reduced, DesktopMotion.fromPreferences(true, false))
    }

    @Test
    fun reducedModeEliminatesStaggerDelaysAndSpringMotion() {
        val motion = DesktopMotion.Reduced
        assertEquals(0, assertIs<SnapSpec<Float>>(motion.tween<Float>(220, delayMillis = 60)).delay)
        assertIs<SnapSpec<Float>>(motion.spring<Float>(dampingRatio = 0.8f, stiffness = 420f))
    }

    @Test
    fun defaultModeRetainsTheRequestedTimingAndSpring() {
        val motion = DesktopMotion.Full
        val tween = assertIs<TweenSpec<Float>>(motion.tween<Float>(220, delayMillis = 30))
        assertEquals(220, tween.durationMillis)
        assertEquals(30, tween.delay)
        assertIs<SpringSpec<Float>>(motion.spring<Float>(dampingRatio = 0.8f, stiffness = 420f))
    }
}
