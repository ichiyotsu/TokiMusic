package com.tokimusic.app.ui.components

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountAvatarTest {
    @Test fun anonymousEmptyAvatarUsesUserShareIcon() {
        assertTrue(useSignedOutAccountIcon("", false))
        assertTrue(useSignedOutAccountIcon("  ", false))
    }

    @Test fun signedInAndCustomAvatarsKeepExistingImagePath() {
        assertFalse(useSignedOutAccountIcon("", true))
        assertFalse(useSignedOutAccountIcon("https://example.invalid/avatar.png", true))
        assertFalse(useSignedOutAccountIcon("/local/custom-avatar.jpg", false))
    }
}
