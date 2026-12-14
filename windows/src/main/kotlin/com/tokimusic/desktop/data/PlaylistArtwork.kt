package com.tokimusic.desktop.data

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

/** Catalogue artwork can be an absolute URL or a scheme-relative CDN URL. */
internal fun playlistArtworkUrl(value: String?): String? {
    val trimmed = value?.trim().orEmpty()
    val url = if (trimmed.startsWith("//")) "https:$trimmed" else trimmed
    return url.toHttpUrlOrNull()?.toString()
}
