package com.tokimusic.app.data

import org.junit.Assert.*
import org.junit.Test

class AppearanceModeTest {
    @Test fun legacyChoicesRemainExplicit() {
        assertEquals(AppearanceMode.Light, AppearanceMode.fromStored(null, true))
        assertEquals(AppearanceMode.Dark, AppearanceMode.fromStored(null, false))
        assertEquals(AppearanceMode.Dark, AppearanceMode.fromStored("unknown", false))
    }

    @Test fun allModesRoundTripAndOverrideLegacyPreference() {
        for (mode in AppearanceMode.entries) {
            assertEquals(mode, AppearanceMode.fromStored(mode.storageKey, false))
            assertEquals(mode, AppearanceMode.fromStored(mode.storageKey, true))
        }
    }

    @Test fun onlySystemFollowsConfiguration() {
        assertTrue(AppearanceMode.Light.resolveLightMode(true))
        assertTrue(AppearanceMode.Light.resolveLightMode(false))
        assertFalse(AppearanceMode.Dark.resolveLightMode(true))
        assertFalse(AppearanceMode.Dark.resolveLightMode(false))
        assertFalse(AppearanceMode.System.resolveLightMode(true))
        assertTrue(AppearanceMode.System.resolveLightMode(false))
    }
}
