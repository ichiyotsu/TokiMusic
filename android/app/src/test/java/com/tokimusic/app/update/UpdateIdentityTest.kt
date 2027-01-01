package com.tokimusic.app.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Synthetic manifest/signature metadata: no real signing keys or login data. */
class UpdateIdentityTest {
    private val installed = UpdateApkIdentity("com.tokimusic.test.next", 261248L, setOf("synthetic-test-signer"))
    private val newer = installed.copy(versionCode = 261249L)

    @Test fun samePackageSignerAndNewerVersionKeepsInstallationIdentity() {
        assertTrue(canUpdateInPlace(installed, newer))
        assertTrue(canUpdateInPlace(installed, newer, expectedVersionCode = 261249))
    }

    @Test fun cannotOfferAnInstallThatWouldNotBeAnInPlaceUpdate() {
        assertFalse(canUpdateInPlace(installed, newer.copy(packageName = "com.tokimusic.mobile")))
        assertFalse(canUpdateInPlace(installed, newer.copy(signerDigests = setOf("different-signer"))))
        assertFalse(canUpdateInPlace(installed, newer.copy(signerDigests = emptySet())))
        assertFalse(canUpdateInPlace(installed.copy(signerDigests = emptySet()), newer))
        assertFalse(canUpdateInPlace(installed, installed))
        assertFalse(canUpdateInPlace(installed, installed.copy(versionCode = 261247L)))
        assertFalse(canUpdateInPlace(installed, newer, expectedVersionCode = 261250))
        assertFalse(canUpdateInPlace(installed, null))
        assertFalse(canUpdateInPlace(null, newer))
    }
}
