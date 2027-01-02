package com.tokimusic.app.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.haooz.softglass.backdrop.backdrops.LayerBackdrop
import com.tokimusic.app.data.LibraryBackgroundPreferences
import com.tokimusic.app.data.LibraryBackgroundStore
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.TokiBlurCapability
import com.tokimusic.app.ui.theme.tokiPageColor
import io.github.ichiyotsu.codesign.blur.CodesignGaussianPreset
import io.github.ichiyotsu.codesign.blur.codesignBackdropSource
import io.github.ichiyotsu.codesign.blur.codesignGlassSurface
import io.github.ichiyotsu.codesign.blur.rememberCodesignBackdrop

internal data class LibraryGlass(
    val backdrop: LayerBackdrop,
    val settings: LibraryBackgroundPreferences,
)

internal val LocalLibraryGlass = compositionLocalOf<LibraryGlass?> { null }

/** Separate wallpaper-only source: rows sample the image, never other rows/text or chrome. */
@Composable
internal fun LibraryWallpaper(
    store: LibraryBackgroundStore,
    content: @Composable () -> Unit,
) {
    val revision = store.imageRevision
    if (revision == null) {
        content()
        return
    }
    val preferences = store.preferences
    val context = LocalContext.current
    val pageColor = tokiPageColor()
    val dark = LocalDarkTheme.current
    val backdrop = rememberCodesignBackdrop()
    val imageRequest = remember(store, revision) {
        ImageRequest.Builder(context).data(store.imageFile)
            .memoryCacheKey("local-library-wallpaper-$revision")
            .diskCachePolicy(CachePolicy.DISABLED)
            .build()
    }
    Box(Modifier.fillMaxSize()) {
        val sampling = TokiBlurCapability.canSampleInWindow && preferences.rowBlurDp > 0 &&
            preferences.rowOpacity < 100
        Box(Modifier.fillMaxSize()
            .then(if (sampling) Modifier.codesignBackdropSource(backdrop) else Modifier)
            .background(pageColor)) {
            AsyncImage(
                model = imageRequest,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = preferences.imageOpacity / 100f,
                modifier = Modifier.fillMaxSize().then(
                    if (preferences.imageBlurEnabled && preferences.imageBlurDp > 0)
                        Modifier.blur(preferences.imageBlurDp.dp) else Modifier,
                ),
            )
            // Legibility scrim is separate from user-controlled wallpaper opacity, and
            // ensures even high-contrast photos leave the ordinary library text readable.
            Box(Modifier.matchParentSize().background(pageColor.copy(alpha = if (dark) .60f else .62f)))
        }
        CompositionLocalProvider(LocalLibraryGlass provides LibraryGlass(backdrop, preferences)) {
            // Both modes keep strong primary/secondary foreground contrast over arbitrary photos.
            val scheme = MaterialTheme.colorScheme
            MaterialTheme(colorScheme = scheme.copy(onSurfaceVariant = scheme.onSurface)) { content() }
        }
    }
}

/** True clipped Gaussian behind buttons, independently adjustable from the wallpaper itself. */
@Composable
internal fun Modifier.libraryGlassSurface(defaultColor: Color, shape: Shape = RectangleShape): Modifier {
    val glass = LocalLibraryGlass.current ?: return background(defaultColor, shape)
    val appearance = glass.settings
    val veil = MaterialTheme.colorScheme.surfaceContainer
    val alpha = appearance.rowOpacity / 100f
    return if (appearance.rowBlurDp == 0 || appearance.rowOpacity == 100) {
        background(veil.copy(alpha = alpha), shape)
    } else codesignGlassSurface(
        backdrop = glass.backdrop,
        preset = CodesignGaussianPreset(appearance.rowBlurDp, alpha),
        veil = veil,
        shape = shape,
        canSample = TokiBlurCapability.canSampleInWindow,
    )
}
