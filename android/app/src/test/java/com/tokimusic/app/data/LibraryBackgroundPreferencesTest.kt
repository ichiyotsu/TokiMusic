package com.tokimusic.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class LibraryBackgroundPreferencesTest {
    @Test fun settingsAreIndependentAndClamped() {
        val selected = LibraryBackgroundPreferences(70, 30, 24, true, 10)
        assertEquals(selected, selected.normalized())
        assertEquals(
            LibraryBackgroundPreferences(0, 100, 48, true, 0),
            LibraryBackgroundPreferences(-10, 150, 98, true, -1).normalized(),
        )
        assertFalse(LibraryBackgroundPreferences().imageBlurEnabled)
        assertEquals(75, LibraryBackgroundPreferences().imageOpacity)
    }

    @Test fun importedBitmapIsBoundedWithoutChangingAspectOrUpscaling() {
        assertEquals(1920 to 960, boundedLibraryImageSize(7680, 3840))
        assertEquals(960 to 1920, boundedLibraryImageSize(3840, 7680))
        assertEquals(720 to 1600, boundedLibraryImageSize(720, 1600))
        assertEquals(1 to 1920, boundedLibraryImageSize(1, 12000))
    }

    @Test(expected = IllegalArgumentException::class)
    fun invalidImageDimensionsAreRejected() {
        boundedLibraryImageSize(0, 100)
    }
}
