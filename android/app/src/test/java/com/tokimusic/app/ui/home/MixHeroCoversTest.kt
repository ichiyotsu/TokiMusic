package com.tokimusic.app.ui.home

import com.tokimusic.app.data.model.Song
import com.tokimusic.app.ui.MixKind
import com.tokimusic.app.ui.MixPlaylist
import org.junit.Assert.assertEquals
import org.junit.Test

class MixHeroCoversTest {
    private fun mix(kind: MixKind, vararg art: String) = MixPlaylist(
        kind,
        art.mapIndexed { index, url -> Song(index.toLong(), "Song", emptyList(), picUrl = url) },
    )

    @Test fun noListeningHistoryLeavesTheThreeDrawnShapesEmpty() {
        assertEquals(emptyList<String>(), mixHeroCovers(listOf(mix(MixKind.Liked, ""))))
    }

    @Test fun givesEachAvailableMixItsOwnCoverBeforeUsingExtraTracks() {
        val mixes = listOf(
            mix(MixKind.Frequent, "", "frequent", "older"),
            mix(MixKind.Recent, "recent", "older2"),
            mix(MixKind.Liked, "liked"),
        )
        assertEquals(listOf("frequent", "recent", "liked"), mixHeroCovers(mixes))
    }

    @Test fun duplicateImagesAreSkippedAndDoNotConsumeAnArtSlot() {
        val mixes = listOf(
            mix(MixKind.Frequent, "same", "second", "third", "outside"),
            mix(MixKind.Recent, "same", "fourth"),
        )
        assertEquals(listOf("same", "second", "third"), mixHeroCovers(mixes))
    }
}
