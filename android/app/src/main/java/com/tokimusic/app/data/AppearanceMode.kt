package com.tokimusic.app.data

/** Persist the user's choice separately from the currently resolved light/dark theme. */
enum class AppearanceMode(val storageKey: String) {
    Light("light"),
    Dark("dark"),
    System("system");

    fun resolveLightMode(systemDark: Boolean): Boolean = when (this) {
        Light -> true
        Dark -> false
        System -> !systemDark
    }

    companion object {
        /** Existing installs keep their explicit legacy light/dark selection. */
        fun fromStored(raw: String?, legacyLight: Boolean): AppearanceMode =
            entries.firstOrNull { it.storageKey == raw } ?: if (legacyLight) Light else Dark
    }
}
