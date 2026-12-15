package com.tokimusic.desktop

import com.tokimusic.desktop.data.MusicSource
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SearchSourceSelectionTest {
    @Test fun keepsTheSelectedSourceWhenBothAreEnabled() {
        assertEquals(MusicSource.QQ, resolveSearchSource(MusicSource.QQ, listOf(MusicSource.NETEASE, MusicSource.QQ)))
    }

    @Test fun fallsBackToTheOnlyEnabledSource() {
        assertEquals(MusicSource.QQ, resolveSearchSource(MusicSource.NETEASE, listOf(MusicSource.QQ)))
        assertEquals(MusicSource.NETEASE, resolveSearchSource(MusicSource.QQ, listOf(MusicSource.NETEASE)))
    }

    @Test fun returnsNoSourceWhenBothAreDisabled() {
        assertNull(resolveSearchSource(MusicSource.NETEASE, emptyList()))
    }
}
