package com.tokimusic.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.ui.Dest
import com.tokimusic.app.ui.pressScale
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.LocalReduceMotion
import com.tokimusic.app.ui.theme.tokiChromeRim
import com.tokimusic.app.ui.theme.tokiPillColor
import com.tokimusic.app.ui.theme.tokiSolidChromeShadow
import io.github.ichiyotsu.codesign.blur.CodesignDockItem
import io.github.ichiyotsu.codesign.blur.CodesignIconDock

data class NavBarEntry(val dest: Dest, val icon: ImageVector, val label: Int)

val navEntries = listOf(
    NavBarEntry(Dest.Home, Icons.Rounded.Home, R.string.nav_home),
    NavBarEntry(Dest.Explore, Icons.Rounded.Explore, R.string.nav_explore),
    NavBarEntry(Dest.Library, Icons.Rounded.LibraryMusic, R.string.nav_media_library),
)

/** Shared Canvas dock. Music supplies only routes, localized labels, and the sampled shape. */
@Composable
fun FloatingNavBar(
    current: Dest,
    onSelect: (Dest) -> Unit,
    modifier: Modifier = Modifier,
    glass: Modifier = Modifier,
    localOnly: Boolean = false,
    itemWidth: Dp = DockGeometry.nominalItemWidth.dp,
    horizontalInset: Dp = DockGeometry.inset.dp,
) {
    val entries = if (localOnly) navEntries.filter { it.dest != Dest.Explore } else navEntries
    val shape = RoundedCornerShape(50)
    val haptic = LocalHapticFeedback.current
    val items = entries.map { entry -> CodesignDockItem(entry.icon, stringResource(entry.label)) }
    CodesignIconDock(
        items = items,
        selectedIndex = entries.indexOfFirst { it.dest == current },
        onSelect = { index ->
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onSelect(entries[index].dest)
        },
        modifier = modifier,
        glass = Modifier.tokiSolidChromeShadow(shape).clip(shape).then(glass).tokiChromeRim(shape),
        ink = MaterialTheme.colorScheme.onSurface,
        dark = LocalDarkTheme.current,
        reduceMotion = LocalReduceMotion.current,
        itemWidth = itemWidth,
        horizontalInset = horizontalInset,
        verticalInset = DockGeometry.inset.dp,
        height = DockGeometry.height.dp,
    )
}

/**
 * Independent round glass button beside the capsule (TokiStudio 0.1.10,
 * after TokiNote's standalone button): 56dp circle, 8dp from the capsule,
 * same glass layer as the capsule. 0.1.21 第 4 项：玻璃关时整圆填
 * primary 的实色形态已随实色预设删除，只剩玻璃形态。
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TokiSideActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    glass: Modifier,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    // Layout and hit area lock inside the 56dp circle. Blur and press-scale
    // must not draw outside it, or the animation would cover the capsule.
    // The visible 8dp gap still comes from the outer row.
    Box(modifier.requiredSize(56.dp).tokiSolidChromeShadow(CircleShape).clipToBounds()) {
        Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .then(glass)
                    .tokiChromeRim(CircleShape)
                    .then(if (selected) Modifier.background(tokiPillColor(), CircleShape) else Modifier)
                    .clickable(
                        interactionSource = interaction,
                        indication = ripple(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        role = Role.Button,
                    ) {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onClick()
                    }
                    .pressScale(interaction),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(DockGeometry.iconSize.dp),
                )
            }
    }
}

