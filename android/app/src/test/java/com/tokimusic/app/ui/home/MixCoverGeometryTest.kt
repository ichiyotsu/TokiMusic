package com.tokimusic.app.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MixCoverGeometryTest {
    @Test fun onlyActualArtworkUsesTheCardRadius() {
        assertNull(mixCoverRadiusDp(emptyList()))
        assertNull(mixCoverRadiusDp(listOf("", " ")))
        assertEquals(20, mixCoverRadiusDp(listOf("", "https://example.invalid/cover.jpg")))
    }
}
