package com.tokimusic.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewFeatureLocksTest {
    @Test fun experimentalFeaturesAreOffEvenForExistingEnabledPreferences() {
        assertTrue(PreviewFeatureLocks.algorithmLocked)
        assertTrue(PreviewFeatureLocks.scrobbleLocked)
        for (savedValue in listOf(false, true)) {
            assertFalse(PreviewFeatureLocks.algorithmEnabled(savedValue))
            assertFalse(PreviewFeatureLocks.scrobbleEnabled(savedValue))
        }
    }
}
