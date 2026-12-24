package com.tokimusic.app.data.api

/**
 * Official website handoff only, not an app authorization exchange. NetEase publishes
 * no verified callback for this app, so opening or signing in on the site must never
 * mutate the app session or be treated as a successful app login. No credentials pass
 * through TokiMusic; existing QR linking remains the option for app account access.
 */
internal object NeteaseOfficialPhoneLogin {
    const val URL = "https://music.163.com/"

    /** True only means the system accepted the external page launch. */
    fun open(openWebsite: (String) -> Unit): Boolean =
        runCatching { openWebsite(URL) }.isSuccess
}
