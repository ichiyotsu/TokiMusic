package com.tokimusic.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.tokimusic.app.R
import io.github.ichiyotsu.codesign.blur.CodesignRefreshLabels

/** The shared indicator owns ordering; Music owns localized product captions. */
@Composable
internal fun tokiRefreshLabels() = CodesignRefreshLabels(
    pull = stringResource(R.string.refresh_pull),
    release = stringResource(R.string.refresh_release),
    refreshing = stringResource(R.string.refresh_busy),
    complete = stringResource(R.string.refresh_complete),
)
