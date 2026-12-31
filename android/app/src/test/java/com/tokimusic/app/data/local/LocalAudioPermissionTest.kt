package com.tokimusic.app.data.local

import org.junit.Assert.assertEquals
import org.junit.Test

class LocalAudioPermissionTest {
    @Test fun android12And12LUseLegacyPermission() {
        for (sdk in 31..32) {
            assertEquals("android.permission.READ_EXTERNAL_STORAGE", localAudioReadPermission(sdk))
        }
    }

    @Test fun android13Through17UseAudioPermission() {
        for (sdk in 33..37) {
            assertEquals("android.permission.READ_MEDIA_AUDIO", localAudioReadPermission(sdk))
        }
    }
}
