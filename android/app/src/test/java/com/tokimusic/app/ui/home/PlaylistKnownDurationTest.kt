package com.tokimusic.app.ui.home

import com.tokimusic.app.data.model.Song
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaylistKnownDurationTest {
    private fun song(id: Long, duration: Long) = Song(id, "Track", emptyList(), durationMs = duration)

    @Test fun onlyCompleteKnownDurationsAreDisplayed() {
        assertNull(playlistKnownDuration(emptyList()))
        assertNull(playlistKnownDuration(listOf(song(1, 1000), song(2, 0))))
        assertNull(playlistKnownDuration(listOf(song(1, -1))))
        assertEquals(3000L, playlistKnownDuration(listOf(song(1, 1000), song(2, 2000))))
    }
}
