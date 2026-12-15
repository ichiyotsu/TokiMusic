package com.tokimusic.app.data.api

import java.net.URI
import java.util.Locale
import org.json.JSONObject

/** The native QQ header explicitly labels a standalone artwork for the singer's name. */
internal fun qqSingerWordmarkUrl(singer: JSONObject?, expectedMid: String): String? {
    if (singer == null || !expectedMid.matches(Regex("[A-Za-z0-9]{14}")) ||
        singer.optString("SingerMid") != expectedMid
    ) return null
    val display = singer.optJSONObject("SingerNameSpecialDisplay") ?: return null
    if (display.optInt("DisplayType") != 2) return null // Verified standalone title mode.
    val source = display.optString("PicFile").trim()
    if (source.length !in 1..2048) return null
    val uri = runCatching { URI(source) }.getOrNull() ?: return null
    val host = uri.host?.lowercase(Locale.ROOT) ?: return null
    if (uri.scheme != "https" || uri.port !in setOf(-1, 443) ||
        uri.userInfo != null || uri.rawFragment != null || host != "music-conf-cdn.y.qq.com"
    ) return null
    val path = uri.path.orEmpty()
    if (!path.startsWith("/ocs/pp/") || uri.normalize().path != path ||
        !path.lowercase(Locale.ROOT).let { it.endsWith(".png") || it.endsWith(".webp") }
    ) return null
    return source
}

/** Link only verified artist identities, never another search result with the same name. */
internal fun linkedQqWordmarkMid(neteaseId: Long, name: String): String? =
    when {
        neteaseId == 5781L && name.trim() in setOf("薛之谦", "薛之謙") -> "002J4UUk29y8BY"
        else -> null
    }
