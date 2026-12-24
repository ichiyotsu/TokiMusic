package com.tokimusic.app.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DetailMetadataLineTest {
    @Test fun durationUsesCumulativeMinutesAndTwoDigitSeconds() {
        assertEquals("102:12", detailMetadataDuration(6_132_000L))
        assertEquals("1:03", detailMetadataDuration(63_000L))
        assertEquals("0:09", detailMetadataDuration(9_000L))
    }
    @Test fun unknownDurationIsOmitted() {
        assertNull(detailMetadataDuration(0))
        assertNull(detailMetadataDuration(-1))
    }
}
