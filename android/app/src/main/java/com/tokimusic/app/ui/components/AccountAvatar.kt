package com.tokimusic.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.ui.theme.LocalDarkTheme

/** Only the anonymous account's empty/default avatar uses the Tabler outline. */
internal fun useSignedOutAccountIcon(url: String, signedIn: Boolean): Boolean =
    !signedIn && url.isBlank()

/**
 * Keep both account entry points on the same circular, themed avatar design.
 * Custom images and signed-in avatars retain the previous image loading/fallback
 * path, including its content description. Artist avatars continue using Avatar.
 */
@Composable
fun AccountAvatar(url: String, signedIn: Boolean, size: Int = 40) {
    if (!useSignedOutAccountIcon(url, signedIn)) {
        Avatar(url, size, defaultImage = painterResource(R.drawable.toki_default_avatar))
        return
    }
    val gradient = if (LocalDarkTheme.current) {
        Brush.linearGradient(listOf(Color(0xFF757575), Color(0xFF414141)))
    } else {
        Brush.linearGradient(listOf(Color(0xFFECECEC), Color(0xFFBDBDBD)))
    }
    Box(
        modifier = Modifier.size(size.dp).clip(CircleShape)
            .background(gradient),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_account_user_share),
            contentDescription = stringResource(R.string.common_avatar),
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size((size * 0.6f * 0.6f).dp),
        )
    }
}
