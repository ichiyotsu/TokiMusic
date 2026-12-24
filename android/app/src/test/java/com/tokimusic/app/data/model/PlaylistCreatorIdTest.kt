package com.tokimusic.app.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistCreatorIdTest {
    @Test fun explicitCreatorAlwaysWins() {
        assertEquals(42L, playlistCreatorId(42L, 900L))
    }

    @Test fun missingCreatorUsesOnlyVerifiedOwner() {
        assertEquals(900L, playlistCreatorId(0L, 900L))
        assertEquals(0L, playlistCreatorId(0L))
        assertEquals(0L, playlistCreatorId(-5L, -2L))
    }
}
