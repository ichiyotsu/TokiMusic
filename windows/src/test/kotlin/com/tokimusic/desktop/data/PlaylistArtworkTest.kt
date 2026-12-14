package com.tokimusic.desktop.data

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class PlaylistArtworkTest {
    @Test
    fun `scheme relative cover uses HTTPS and malformed metadata is ignored`() {
        assertEquals("https://example.com/art.png", playlistArtworkUrl("  //example.com/art.png "))
        assertEquals("https://example.com/art.png", playlistArtworkUrl("https://example.com/art.png"))
        assertNull(playlistArtworkUrl("null"))
        assertNull(playlistArtworkUrl("file:///private/art.png"))
    }
}
