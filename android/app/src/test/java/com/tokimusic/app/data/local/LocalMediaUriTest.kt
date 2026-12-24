package com.tokimusic.app.data.local

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalMediaUriTest {
    @Test fun onlyLocalFileOrContentUrisAreEligible() {
        assertTrue(isLocalMediaUri("file:///storage/emulated/0/Music/sample.mp3"))
        assertTrue(isLocalMediaUri("content://media/external/audio/media/7"))
        assertTrue(isLocalMediaUri("/storage/emulated/0/Music/sample.wav"))
        assertFalse(isLocalMediaUri("https://example.invalid/remote.mp3"))
        assertFalse(isLocalMediaUri("tokimusic-lx://audio/remote-token"))
        assertFalse(isLocalMediaUri(""))
    }
}
