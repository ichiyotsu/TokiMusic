package com.tokimusic.app.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class OnboardingKindTest {
    @Test
    fun freshInstallWelcomes() {
        assertEquals(OnboardingKind.Welcome, onboardingKind(false, 0, 0, 32))
    }

    @Test
    fun upgradeWelcomesBack() {
        assertEquals(OnboardingKind.WelcomeBack, onboardingKind(true, 0, 31, 32))
        assertEquals(OnboardingKind.WelcomeBack, onboardingKind(false, 0, 31, 32))
        assertEquals(OnboardingKind.WelcomeBack, onboardingKind(true, 31, 32, 32))
    }

    @Test
    fun shownThisVersionNeverAgain() {
        assertEquals(OnboardingKind.None, onboardingKind(false, 32, 32, 32))
        assertEquals(OnboardingKind.None, onboardingKind(true, 32, 31, 32))
    }

    @Test
    fun sameVersionReinstallWithWipedDataWelcomes() {
        assertEquals(OnboardingKind.Welcome, onboardingKind(false, 0, 0, 32))
    }
}
