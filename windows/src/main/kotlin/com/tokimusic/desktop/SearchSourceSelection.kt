package com.tokimusic.desktop

import com.tokimusic.desktop.data.MusicSource

internal fun resolveSearchSource(preferred: MusicSource, enabled: List<MusicSource>): MusicSource? =
    preferred.takeIf { it in enabled } ?: enabled.firstOrNull()
