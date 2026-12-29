package com.tokimusic.app.data

/** Shared source gate. Test reopens opt-in QQ access; the stored preference defaults to off. */
internal object QqSourceAvailability {
    const val underMaintenance = false

    fun effectiveEnabled(requested: Boolean): Boolean = requested && !underMaintenance
}
