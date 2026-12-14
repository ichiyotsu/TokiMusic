package com.tokimusic.desktop.ui.components
import com.tokimusic.desktop.ui.theme.LocalDesktopMotion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.tokimusic.desktop.ui.theme.TokiGlassBackdrop
import com.tokimusic.desktop.ui.theme.tokiFaintShadow
import com.tokimusic.desktop.ui.theme.TokiSpace
import kotlin.math.roundToInt

/**
 * 壳层悬浮标题栏（2026-12-11 大改版第 2 项，与 0148 顶栏的取舍）：
 * 0148 的品牌行（图标+TokiMusic）+ 标题胶囊双行取消——新设计五页
 * 固定标题（主页 TokiMusic / 探索 / 媒体库 / 搜索 / 我的）本身即
 * 品牌与页名，单行悬浮玻璃标题胶囊居左；右侧保留桌面必需件：
 * 头像（触发「我的」面板）/ 详情页收藏·关注 + 窗口控件。二级页
 * 返回钮从左侧弹出、标题右移（两段动画），退出反向。
 * 玻璃走 Glass.kt 统一配方（veil 0.45 + tint + 描边），详情页可
 * 传主题色 veil（[themedVeilColor]）与标题色（[themedContentColor]）。
 */
@Composable
fun ShellHeader(
    title: String,
    onBack: (() -> Unit)?,
    onHeightMeasured: (Dp) -> Unit,
    modifier: Modifier = Modifier,
    titleAlpha: Float = 1f,
    titleOffsetY: Float = 0f,
    titleSolidColor: Color? = null,
    titleBadge: String? = null,
    titleFontFamily: FontFamily? = null,
    titleFontWeight: FontWeight? = null,
    themedVeilColor: Color? = null,
    themedContentColor: Color? = null,
    // 批次 A 第 4 项：详情页滚动离顶后悬浮件淡阴影强度 0→1。
    shadowAlpha: Float = 0f,
    trailing: (@Composable () -> Unit)? = null,
    windowControls: (@Composable () -> Unit)? = null,
    brandedHome: Boolean = false,
) {
    val motion = LocalDesktopMotion.current
    val density = LocalDensity.current
    // 返回钮弹出进度：0 无返回（标题贴左），1 返回钮完全弹出。
    val backProgress by animateFloatAsState(
        targetValue = if (onBack != null) 1f else 0f,
        animationSpec = motion.spring(dampingRatio = 0.8f, stiffness = 420f),
        label = "headerBackProgress",
    )
    Row(
        modifier
            .fillMaxWidth()
            .onSizeChanged { onHeightMeasured(with(density) { it.height.toDp() }) }
            .padding(horizontal = TokiSpace.xl)
            .height(72.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            // 标题胶囊随返回钮弹出右移（两段动画的第一段）。
            if (brandedHome) {
                HomeBrandChip()
            } else TitleChip(
                title = title,
                titleAlpha = titleAlpha,
                titleOffsetY = titleOffsetY,
                titleSolidColor = titleSolidColor,
                titleBadge = titleBadge,
                titleFontFamily = titleFontFamily,
                titleFontWeight = titleFontWeight,
                themedVeilColor = themedVeilColor,
                themedContentColor = themedContentColor,
                shadowAlpha = shadowAlpha,
                modifier = Modifier
                    .offset { IntOffset((backProgress * 68f * density.density).roundToInt(), 0) },
            )
            if (backProgress > 0.01f && onBack != null) {
                Box(
                    Modifier.graphicsLayer {
                        alpha = backProgress
                        scaleX = 0.6f + 0.4f * backProgress
                        scaleY = 0.6f + 0.4f * backProgress
                        translationX = (backProgress - 1f) * 24f * density.density
                    },
                ) {
                    TokiScrollBackChip(
                        onBack,
                        themedVeilColor = themedVeilColor,
                        themedContentColor = themedContentColor,
                        shadowAlpha = shadowAlpha,
                    )
                }
            }
        }
        Spacer(Modifier.weight(1f))
        if (trailing != null) {
            trailing()
            if (windowControls != null) Spacer(Modifier.width(TokiSpace.md))
        }
        windowControls?.invoke()
    }
}

/** Distinct home wordmark: white inset inside the outlined black capsule. */
@Composable
private fun HomeBrandChip() {
    val shape = RoundedCornerShape(percent = 50)
    Box(
        Modifier.height(56.dp)
            .background(Color.Black, shape)
            .border(1.dp, Color(0xFF454545), shape)
            .padding(5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.background(Color.White, shape).padding(horizontal = 18.dp, vertical = 5.dp),
            contentAlignment = Alignment.Center,
        ) {
            TokiText(
                "TokiMusic",
                style = MaterialTheme.typography.headlineMedium,
                color = Color.Black,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
            )
        }
    }
}

/**
 * 页标题胶囊：药丸形、最小高 56、统一玻璃配方、headlineMedium Bold；
 * 详情页传主题色 veil/标题色。滚动淡出由 [titleAlpha]/[titleOffsetY]
 * 驱动；[titleSolidColor] 在玻璃下垫不透明层（详情页滚动后）。
 */
@Composable
fun TitleChip(
    title: String,
    modifier: Modifier = Modifier,
    strong: Boolean = false,
    titleAlpha: Float = 1f,
    titleOffsetY: Float = 0f,
    titleSolidColor: Color? = null,
    titleBadge: String? = null,
    titleFontFamily: FontFamily? = null,
    titleFontWeight: FontWeight? = null,
    themedVeilColor: Color? = null,
    themedContentColor: Color? = null,
    shadowAlpha: Float = 0f,
) {
    val motion = LocalDesktopMotion.current
    val content = themedContentColor ?: MaterialTheme.colorScheme.onSurface
    val titleShape = RoundedCornerShape(percent = 50)
    Box(
        modifier
            .heightIn(min = 56.dp)
            .tokiFaintShadow(shadowAlpha, titleShape)
            .clip(titleShape)
            .graphicsLayer { alpha = titleAlpha; translationY = titleOffsetY }
            .let { if (titleSolidColor != null) it.background(titleSolidColor, titleShape) else it },
        contentAlignment = Alignment.CenterStart,
    ) {
        TokiGlassBackdrop(
            shape = titleShape,
            modifier = Modifier.matchParentSize(),
            overrideColor = themedVeilColor,
        )
        AnimatedContent(
            targetState = title,
            transitionSpec = {
                if (!motion.enabled) {
                    return@AnimatedContent (EnterTransition.None togetherWith ExitTransition.None).using(null)
                }
                (fadeIn(motion.tween(180)) + slideInVertically(motion.tween(180)) { it / 8 }) togetherWith
                    (fadeOut(motion.tween(180)) + slideOutVertically(motion.tween(180)) { -it / 8 })
            },
            label = "headerTitle",
        ) { currentTitle ->
            Row(
                Modifier.padding(horizontal = TokiSpace.lg),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TokiText(
                    currentTitle,
                    modifier = Modifier.weight(1f, fill = false),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = titleFontWeight ?: FontWeight.Bold,
                    fontFamily = titleFontFamily,
                    color = content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (titleBadge != null) {
                    Box(
                        Modifier.clip(RoundedCornerShape(6.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        TokiText(
                            titleBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

/** 56dp 圆形玻璃返回钮（详情页主题色可选）。 */
@Composable
fun TokiScrollBackChip(
    onClick: () -> Unit,
    strong: Boolean = false,
    themedVeilColor: Color? = null,
    themedContentColor: Color? = null,
    shadowAlpha: Float = 0f,
) {
    val interaction = remember { MutableInteractionSource() }
    val content = themedContentColor ?: MaterialTheme.colorScheme.onSurface
    TokiLongPressLabel("返回") {
        Box(
            Modifier
                .size(56.dp)
                .tokiFaintShadow(shadowAlpha, CircleShape)
                .clip(CircleShape)
                .clickable(interactionSource = interaction, indication = null) { onClick() }
                .pressScale(interaction),
            contentAlignment = Alignment.Center,
        ) {
            TokiGlassBackdrop(
                shape = CircleShape,
                modifier = Modifier.matchParentSize(),
                overrideColor = themedVeilColor,
            )
            Icon(
                Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "返回",
                tint = content,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

/** 56dp 玻璃圆钮（收藏/关注等标题栏动作；主题色可选）。 */
@Composable
fun TokiGlassIconButton(
    icon: ImageVector,
    label: String,
    strong: Boolean = false,
    themedVeilColor: Color? = null,
    themedContentColor: Color? = null,
    tintOverride: Color? = null,
    shadowAlpha: Float = 0f,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    TokiLongPressLabel(label) {
        Box(
            Modifier
                .size(56.dp)
                .tokiFaintShadow(shadowAlpha, CircleShape)
                .clip(CircleShape)
                .clickable(interactionSource = interaction, indication = null) { onClick() }
                .pressScale(interaction),
            contentAlignment = Alignment.Center,
        ) {
            TokiGlassBackdrop(
                shape = CircleShape,
                modifier = Modifier.matchParentSize(),
                overrideColor = themedVeilColor,
            )
            Icon(
                icon,
                contentDescription = label,
                tint = tintOverride ?: themedContentColor ?: MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}
