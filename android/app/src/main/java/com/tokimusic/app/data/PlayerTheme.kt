package com.tokimusic.app.data

enum class PlayerTheme(val label: String, val storageKey: String) {
    Toki("Toki", "toki"),
    Ins("Ins", "ins");

    val isIns: Boolean get() = this == Ins

    companion object {
        /** Existing installations with any selected Ins layout migrate to the coherent Ins theme. */
        fun resolve(saved: String?, cover: Int, controls: Int, lyrics: Int): PlayerTheme =
            entries.firstOrNull { it.storageKey == saved }
                ?: if (listOf(cover, controls, lyrics).any { it == 1 }) Ins else Toki
    }
}
