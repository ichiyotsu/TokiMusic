package com.tokimusic.app.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AvatarCropGeometryTest {
    @Test fun centeredSquareFitsLandscapeAndPortrait() {
        assertEquals(AvatarCropWindow(300, 0, 600), AvatarCrop().window(1200, 600))
        assertEquals(AvatarCropWindow(0, 300, 600), AvatarCrop().window(600, 1200))
        assertEquals(AvatarCropWindow(0, 0, 512), AvatarCrop().window(512, 512))
    }

    @Test fun pinchZoomAndSliderShareSquareSourceCoordinates() {
        val initial = AvatarCrop()
        val zoomed = initial.transformed(1200, 600, 240f, 0f, 0f, 2f)
        assertEquals(AvatarCropWindow(450, 150, 300), zoomed.window(1200, 600))
        val smaller = zoomed.transformed(1200, 600, 240f, 0f, 0f, .5f)
        assertEquals(initial.window(1200, 600), smaller.window(1200, 600))
    }

    @Test fun panningClampsAtEdgesWithoutBlankPixels() {
        val zoomed = AvatarCrop().transformed(1200, 600, 240f, 0f, 0f, 2f)
        assertEquals(AvatarCropWindow(0, 0, 300),
            zoomed.transformed(1200, 600, 240f, 99999f, 99999f, 1f).window(1200, 600))
        assertEquals(AvatarCropWindow(900, 300, 300),
            zoomed.transformed(1200, 600, 240f, -99999f, -99999f, 1f).window(1200, 600))
    }

    @Test fun limitsMagnificationAndSupportsOddOrVerySmallImages() {
        for ((width, height) in listOf(1 to 1, 23 to 501, 2048 to 1, 375 to 217)) {
            val crop = AvatarCrop().transformed(width, height, 100f, -500f, 750f, 999f)
            assertEquals(5f, crop.zoom, 0f)
            val rect = crop.window(width, height)
            assertTrue(rect.side >= 1)
            assertTrue(rect.left >= 0 && rect.top >= 0)
            assertTrue(rect.left + rect.side <= width && rect.top + rect.side <= height)
        }
    }
}
