package com.tokimusic.app.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingKindTest {
    @Test
    fun freshInstallAndInterruptedSetupWelcome() {
        assertEquals(OnboardingKind.FirstInstall, onboardingKind(false, 0, 0, 32, 100, 100))
        assertEquals(OnboardingKind.FirstInstall, onboardingKind(false, 0, 32, 32, 100, 100))
        // Login during first setup is not completion; resume it even after process death.
        assertEquals(OnboardingKind.FirstInstall, onboardingKind(true, 0, 32, 32, 100, 100, startedVersion = 32))
    }

    @Test
    fun versionUpdateUsesCompletedMarkerAndDoesNotRepeatAfterCurrentCompletion() {
        assertEquals(OnboardingKind.VersionUpdate, onboardingKind(false, 31, 31, 32, 100, 200))
        assertEquals(OnboardingKind.VersionUpdate, onboardingKind(true, 31, 32, 32, 100, 200))
        assertEquals(OnboardingKind.None, onboardingKind(true, 32, 32, 32, 100, 200))
        assertEquals(OnboardingKind.None, onboardingKind(true, 33, 33, 32, 100, 200))
    }

    @Test
    fun legacyUpgradeGetsTourButNotFalseCompletedSetup() {
        assertEquals(OnboardingKind.LegacyUpdate, onboardingKind(false, 0, 0, 32, 100, 200))
        assertEquals(OnboardingKind.LegacyUpdate, onboardingKind(false, 0, 31, 32, 0, 0))
        assertEquals(OnboardingKind.LegacyUpdate, onboardingKind(false, 0, 32, 32, 100, 200))
        assertEquals(OnboardingKind.None, onboardingKind(true, 0, 0, 32, 100, 100))
    }

    @Test
    fun firstInstallRetainsSetupAndHasThreeHighlights() {
        val pages = onboardingPages(OnboardingKind.FirstInstall, needsLogin = true, needsLibraryPermission = true)
        assertEquals(listOf(OnboardingPage.Welcome, OnboardingPage.Recommendations, OnboardingPage.ListeningHistory,
            OnboardingPage.Experience, OnboardingPage.Sources, OnboardingPage.Appearance, OnboardingPage.Login,
            OnboardingPage.LocalLibrary, OnboardingPage.Done), pages)
    }

    @Test
    fun completedLoginAndLibraryPermissionAreSkippedOnUpgrade() {
        val pages = onboardingPages(OnboardingKind.VersionUpdate, needsLogin = false, needsLibraryPermission = false)
        assertEquals(listOf(OnboardingPage.Welcome, OnboardingPage.Recommendations,
            OnboardingPage.ListeningHistory, OnboardingPage.Experience, OnboardingPage.Done), pages)
        assertFalse(OnboardingPage.Sources in pages)
        assertFalse(OnboardingPage.Appearance in pages)
        assertFalse(OnboardingPage.Login in pages)
        assertFalse(OnboardingPage.LocalLibrary in pages)
        // A transient session check / permission state must not send an
        // existing reader through the first-install steps again.
        val optional = onboardingPages(OnboardingKind.VersionUpdate, true, true)
        assertEquals(pages, optional)
        assertEquals(pages, onboardingPages(OnboardingKind.LegacyUpdate, true, true))
        assertEquals(emptyList<OnboardingPage>(), onboardingPages(OnboardingKind.None, true, true))
    }
}
