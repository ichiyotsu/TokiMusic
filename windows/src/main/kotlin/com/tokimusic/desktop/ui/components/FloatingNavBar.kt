package com.tokimusic.desktop.ui.components
import com.tokimusic.desktop.ui.theme.LocalDesktopMotion

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.tokimusic.desktop.ui.theme.TokiGlassBackdrop
import com.tokimusic.desktop.ui.theme.tokiPillColor
import kotlin.math.roundToInt

/**
 * 底部悬浮导航（2026-12-11 大改版第 1/11 项）：主页/探索/媒体库
 * 三项胶囊 + 独立搜索圆钮。「我的」不在胶囊内（头像触发面板）。
 * 指示器是单中心弹簧：一颗药丸的中心以 spring 追随选中项中心
 * （不做双边动画，避免跳动）；hover/按压时选择框在顶层渲染
 * （zIndex 最高、无裁剪，桌面等价 Android 长按选择框顶层）。
 * 搜索页时胶囊指示器淡出、搜索钮呈选中态。
 */
enum class NavDest { Home, Explore, Library }

private val NavItemWidth = 64.dp
private val NavItemHeight = 56.dp
private val NavInset = 8.dp

/** 指示器中心 x（dp，纯函数）：inset + index*itemW + itemW/2。 */
fun navIndicatorCenterDp(index: Int): Float =
    NavInset.value + index * NavItemWidth.value + NavItemWidth.value / 2f

@Composable
fun FloatingNavBar(
    current: NavDest?,
    onSelect: (NavDest) -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = LocalDesktopMotion.current
    val shape = RoundedCornerShape(percent = 50)
    val density = LocalDensity.current.density
    val dests = listOf(
        Triple(NavDest.Home, Icons.Rounded.Home, "主页"),
        Triple(NavDest.Explore, Icons.Rounded.Explore, "探索"),
        Triple(NavDest.Library, Icons.Rounded.LibraryMusic, "媒体库"),
    )
    val selectedIndex = dests.indexOfFirst { it.first == current }
    // 单中心弹簧：只动画一个中心坐标，药丸宽度恒定。
    val center = remember { Animatable(navIndicatorCenterDp(selectedIndex.coerceAtLeast(0))) }
    LaunchedEffect(selectedIndex, motion) {
        if (selectedIndex >= 0) {
            center.animateTo(
                navIndicatorCenterDp(selectedIndex),
                motion.spring(dampingRatio = 0.88f, stiffness = 500f),
            )
        }
    }
    val indicatorAlpha by animateFloatAsState(
        targetValue = if (selectedIndex >= 0) 1f else 0f,
        animationSpec = motion.tween(120),
        label = "navIndicatorAlpha",
    )
    var hoveredIndex by remember { mutableStateOf(-1) }

    Box(modifier, contentAlignment = Alignment.Center) {
        TokiGlassBackdrop(shape = shape, modifier = Modifier.matchParentSize())
        // 指示器药丸（玻璃之上、图标之下）。
        Box(
            Modifier.align(Alignment.CenterStart)
                .offset { IntOffset(((center.value - NavItemWidth.value / 2f) * density).roundToInt(), 0) }
                .size(width = NavItemWidth, height = NavItemHeight)
                .graphicsLayer { alpha = indicatorAlpha }
                .clip(CircleShape)
                .background(tokiPillColor()),
        )
        Row(
            modifier = Modifier.padding(horizontal = NavInset, vertical = NavInset),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            dests.forEachIndexed { index, (dest, icon, label) ->
                NavItem(
                    icon = icon,
                    label = label,
                    onHoverChange = { hovered -> hoveredIndex = if (hovered) index else -1 },
                ) { onSelect(dest) }
            }
        }
        // hover/按压选择框：顶层渲染，不被胶囊裁剪。第 10 项：
        // 去掉选中框边框、框形恒定只平移，只留 lift 高光底色。
        if (hoveredIndex >= 0) {
            Box(
                Modifier.align(Alignment.CenterStart)
                    .zIndex(10f)
                    .offset {
                        IntOffset(
                            ((navIndicatorCenterDp(hoveredIndex) - NavItemWidth.value / 2f) * density).roundToInt(),
                            0,
                        )
                    }
                    .size(width = NavItemWidth, height = NavItemHeight)
                    .background(
                        androidx.compose.ui.graphics.Color.White.copy(alpha = 0.10f),
                        RoundedCornerShape(percent = 50),
                    ),
            )
        }
    }
}

/** 胶囊 + 独立搜索圆钮，间距 8dp。 */
@Composable
fun NavCapsuleRow(
    current: NavDest?,
    onSelect: (NavDest) -> Unit,
    onSearch: () -> Unit,
    searchSelected: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FloatingNavBar(current, onSelect)
        TokiSideActionButton(
            Icons.Rounded.Search,
            "搜索",
            onClick = onSearch,
            selected = searchSelected,
        )
    }
}

/** 56dp 圆形玻璃按钮（搜索钮）；选中时药丸色底 + hover 顶层框。 */
@Composable
fun TokiSideActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    Box(modifier.requiredSize(56.dp)) {
        TokiLongPressLabel(contentDescription) {
            Box(
                Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .clickable(interactionSource = interaction, indication = null) { onClick() }
                    .pressScale(interaction),
                contentAlignment = Alignment.Center,
            ) {
                TokiGlassBackdrop(shape = CircleShape, modifier = Modifier.matchParentSize())
                if (selected) {
                    Box(Modifier.matchParentSize().clip(CircleShape).background(tokiPillColor()))
                }
                Icon(
                    icon,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        if (hovered) {
            // 第 10 项：去边框，只留高光底色。
            Box(
                Modifier.matchParentSize().zIndex(10f)
                    .background(
                        androidx.compose.ui.graphics.Color.White.copy(alpha = 0.10f),
                        CircleShape,
                    ),
            )
        }
    }
}

@Composable
private fun NavItem(
    icon: ImageVector,
    label: String,
    onHoverChange: (Boolean) -> Unit,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val hovered by interaction.collectIsHoveredAsState()
    val pressed by interaction.collectIsPressedAsState()
    LaunchedEffect(hovered || pressed) { onHoverChange(hovered || pressed) }
    TokiLongPressLabel(label) {
        Box(
            modifier = Modifier
                .size(width = NavItemWidth, height = NavItemHeight)
                .clip(CircleShape)
                .clickable(interactionSource = interaction, indication = null) { onClick() }
                .pressScale(interaction),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
