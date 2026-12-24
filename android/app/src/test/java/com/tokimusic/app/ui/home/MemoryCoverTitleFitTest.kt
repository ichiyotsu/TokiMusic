package com.tokimusic.app.ui.home

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.ceil

class MemoryCoverTitleFitTest {
    @Test fun existingTitleSizeIsPreservedWhenThereIsEnoughSpace() {
        assertEquals(1f, fitMemoryCoverTitleScale(140) { ceil(100 * it).toInt() }, 0f)
        assertEquals(1f, fitMemoryCoverTitleScale(100) { ceil(100 * it).toInt() }, 0f)
    }

    @Test fun narrowCoverFitsEveryCharacterWithoutChangingItsWidth() {
        val width = 70
        val scale = fitMemoryCoverTitleScale(width) { ceil(100 * it).toInt() }
        assertTrue(scale in 0.69f..0.70f)
        assertTrue(ceil(100 * scale).toInt() <= width)
        assertEquals(0f, fitMemoryCoverTitleScale(0) { 100 }, 0f)
    }
}
