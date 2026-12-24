package com.tokimusic.app.data

/** Temporary release gates for two General settings; independent of local listening history and Mix. */
internal object PreviewFeatureLocks {
    const val algorithmLocked = true
    const val scrobbleLocked = true

    fun algorithmEnabled(requested: Boolean): Boolean = requested && !algorithmLocked
    fun scrobbleEnabled(requested: Boolean): Boolean = requested && !scrobbleLocked
}
