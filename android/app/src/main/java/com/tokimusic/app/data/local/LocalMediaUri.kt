package com.tokimusic.app.data.local

/** Classify URI strings without opening a network or resolving a remote provider. */
internal fun isLocalMediaUri(uri: String): Boolean =
    uri.startsWith("file://") || uri.startsWith("content://") || uri.startsWith("/")
