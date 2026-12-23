package com.tokimusic.app.ui.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlayerPreviewScaleTest {
    @Test fun scaleNeverExceedsEightyPercent() {
        assertEquals(.8f, playerPreviewScale(400, 800, 400, 800), .001f)
    }

    @Test fun portraitPreviewFitsBetweenHeaderAndIndependentBottomAction() {
        val width = 1080
        val height = 2424
        val availableWidth = 800
        val availableHeight = 1400
        val scale = playerPreviewScale(width, height, availableWidth, availableHeight)
        val scaledWidth = (width * scale).toInt()
        val scaledHeight = (height * scale).toInt()
        assertTrue(scaledWidth <= availableWidth)
        assertTrue(scaledHeight <= availableHeight)
        assertEquals(width.toFloat() / height, scaledWidth.toFloat() / scaledHeight, .002f)
        assertEquals(0f, playerPreviewScale(width, height, 800, 0), 0f)
    }

    @Test fun scaleUsesOneRatioForBothAxesAndFitsEitherOrientation() {
        assertEquals(.5f, playerPreviewScale(400, 800, 320, 400), .001f)
        assertEquals(.4f, playerPreviewScale(1000, 600, 400, 600), .001f)
        assertEquals(0f, playerPreviewScale(0, 600, 400, 600), 0f)
    }
}
