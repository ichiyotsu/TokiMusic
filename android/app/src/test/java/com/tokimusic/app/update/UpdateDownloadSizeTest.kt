package com.tokimusic.app.update

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateDownloadSizeTest {
    @Test fun completeKnownAndUnknownLengths() {
        assertTrue(completeApkDownload(100L, 100L, 100L))
        assertTrue(completeApkDownload(100L, -1L, 100L))
        assertTrue(completeApkDownload(100L, 100L, null))
        assertTrue(completeApkDownload(100L, -1L, null))
    }

    @Test fun emptyTruncatedAndMismatchedPackagesAreRejected() {
        assertFalse(completeApkDownload(0L, -1L, null))
        assertFalse(completeApkDownload(99L, 100L, null))
        assertFalse(completeApkDownload(99L, -1L, 100L))
        assertFalse(completeApkDownload(100L, 99L, 100L))
        assertFalse(completeApkDownload(100L, 100L, 101L))
    }
}
