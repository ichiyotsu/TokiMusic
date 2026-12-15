package com.tokimusic.desktop

import com.tokimusic.desktop.ui.components.detailTrackColumnCount
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

class PadDetailGeometryTest {
    @Test fun landscapeColumnCornersRespectOddAndShortLists() {
        assertEquals(listOf(0, 0), (0..1).map { detailTrackColumnCount(0, it) })
        assertEquals(listOf(1, 0), (0..1).map { detailTrackColumnCount(1, it) })
        assertEquals(listOf(2, 2), (0..1).map { detailTrackColumnCount(4, it) })
        assertEquals(listOf(3, 2), (0..1).map { detailTrackColumnCount(5, it) })
    }
}
