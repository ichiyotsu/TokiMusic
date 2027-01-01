package com.tokimusic.app.ui.components

import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Playlist
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaylistCreatorDisplayTest {
    @Test fun creatorDisplayUsesRealNamesNeverNumericAccountIds() {
        val owned = Playlist(10, "List", creatorId = 123, creatorName = "123", source = MusicSource.NETEASE)
        val context = PlaylistCreatorContext(neteaseId = 123, neteaseName = "My music", qqId = 123, qqName = "My QQ")
        assertEquals("My music", playlistCreatorDisplayName(owned, context))
        assertEquals("My QQ", playlistCreatorDisplayName(owned.copy(source = MusicSource.QQ), context))
        assertEquals("Artist Name", playlistCreatorDisplayName(owned.copy(creatorId = 0, creatorName = "Artist Name"), context))
        assertNull(playlistCreatorDisplayName(owned.copy(creatorId = 999, creatorName = "999"), context))
        val detail = owned.copy(creatorId = 999, creatorName = "Detail Creator")
        assertEquals("Detail Creator", playlistCreatorDisplayName(owned.copy(creatorId = 0, creatorName = ""), context.copy(recent = listOf(detail))))
        assertNull(playlistCreatorDisplayName(owned.copy(creatorId = 0, creatorName = "", source = MusicSource.QQ), context.copy(recent = listOf(detail))))
        assertEquals("My music", playlistCreatorDisplayName(owned.copy(creatorName = ""), context))
    }
}
