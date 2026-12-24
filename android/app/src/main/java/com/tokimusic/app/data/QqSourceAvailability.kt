package com.tokimusic.app.data

/** Test.33 maintenance switch: all app entry points share one effective source state. */
internal object QqSourceAvailability {
    const val underMaintenance = true

    fun effectiveEnabled(requested: Boolean): Boolean = requested && !underMaintenance
}
