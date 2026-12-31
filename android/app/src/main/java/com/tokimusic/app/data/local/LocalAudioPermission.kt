package com.tokimusic.app.data.local

import android.Manifest
import android.os.Build

/** Android 13 split audio storage out of the legacy external-storage permission. */
fun localAudioReadPermission(apiLevel: Int = Build.VERSION.SDK_INT): String =
    if (apiLevel >= 33) Manifest.permission.READ_MEDIA_AUDIO else Manifest.permission.READ_EXTERNAL_STORAGE
