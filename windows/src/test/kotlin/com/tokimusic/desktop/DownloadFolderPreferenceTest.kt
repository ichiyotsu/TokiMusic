package com.tokimusic.desktop

import com.tokimusic.desktop.data.api.DesktopApiSettings
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.jupiter.api.io.TempDir

class DownloadFolderPreferenceTest {
    @TempDir lateinit var temp: File

    @Test
    fun persistsNormalizedUnicodeFolderWithoutChangingOtherSettings() {
        val settingsFile = File(temp, "settings.properties")
        val first = DesktopApiSettings(settingsFile)
        val selected = File(temp, "音乐/../夜の音楽")
        assertNull(first.savedDownloadFolder)
        first.audioQuality = "lossless"
        first.savedDownloadFolder = selected

        val reloaded = DesktopApiSettings(settingsFile)
        assertEquals(selected.absoluteFile.normalize(), reloaded.savedDownloadFolder)
        assertEquals("lossless", reloaded.audioQuality)
    }

    @Test
    fun clearingPreferenceRestoresUnsetState() {
        val settingsFile = File(temp, "settings.properties")
        val settings = DesktopApiSettings(settingsFile)
        settings.savedDownloadFolder = temp
        settings.savedDownloadFolder = null
        assertNull(DesktopApiSettings(settingsFile).savedDownloadFolder)
    }
}
