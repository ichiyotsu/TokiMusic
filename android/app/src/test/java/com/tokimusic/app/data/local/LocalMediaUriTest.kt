package com.tokimusic.app.data.local

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalMediaUriTest {
    @Test fun localSidecarTextUsesTheExistingTimedLineParser() {
        val fixture = "[00:01.00]First test marker\n[00:03.50]Second test marker"
        val lines = com.tokimusic.app.data.lyric.YrcParser.parse(null, fixture, null, null)
        org.junit.Assert.assertEquals(listOf("First test marker", "Second test marker"), lines.map { it.text })
    }

    @Test fun onlyLocalFileOrContentUrisAreEligible() {
        assertTrue(isLocalMediaUri("file:///storage/emulated/0/Music/sample.mp3"))
        assertTrue(isLocalMediaUri("content://media/external/audio/media/7"))
        assertTrue(isLocalMediaUri("/storage/emulated/0/Music/sample.wav"))
        assertFalse(isLocalMediaUri("https://example.invalid/remote.mp3"))
        assertFalse(isLocalMediaUri("tokimusic-lx://audio/remote-token"))
        assertFalse(isLocalMediaUri(""))
    }
}
