package com.tokimusic.app.ui.components

import com.tokimusic.app.ui.theme.tokiSolidChromeShadow
import com.tokimusic.app.ui.theme.tokiChromeRim
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.snap
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.ui.Dest
import com.tokimusic.app.ui.pressScale
import com.tokimusic.app.ui.theme.FredokaFamily
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.theme.LocalReduceMotion
import com.tokimusic.app.ui.theme.navLensSlot
import com.tokimusic.app.ui.theme.navLensTranslationPx
import com.tokimusic.app.ui.theme.tokiPillColor
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

data class NavBarEntry(val dest: Dest, val icon: ImageVector, val label: Int)

/**
 * 底部悬浮胶囊 tab（纯图标无文字）。2026-12-11 大改版 Phase A：
 * 五区全进胶囊——主页 / 探索 / 媒体库 / 搜索 / 我的（原 2 tab +
 * 独立搜索圆钮 + 顶栏头像的分散入口收拢；搜索圆钮组件保留但不再
 * 上栏，头像保留为「我的」快捷入口）。图标维持 Rounded 实心单套，
 * 选中态只靠胶囊底色（pillColor）表达，图标着色恒为 onSurface。
 */
val navEntries = listOf(
    NavBarEntry(Dest.Home, Icons.Rounded.Home, R.string.nav_home),
    NavBarEntry(Dest.Explore, Icons.Rounded.Explore, R.string.nav_explore),
    NavBarEntry(Dest.Library, Icons.Rounded.LibraryMusic, R.string.nav_media_library),
)

/**
 * Narrow-window capsule, TokiStudio 0.1.10 structure.
 *
 * Size animation and clipping are separated: the glass lives on a
 * matchParentSize sibling (the ONLY regular child — the item row — is what
 * sizes the capsule; two matchParentSize children would collapse it to 0,
 * the 0.1.7 vanishing-bar bug). The clip guard sits on the item row: it
 * clips to the row width plus an 8dp slack into the gap before the side
 * button, never on the outer box (clipping the glass box would blacken
 * its edge mid-animation).
 *
 * Glass: frost only, no thick stroke. 0.1.21 第 4 项：玻璃关的实色
 * 适配（3dp primary 描边 + 加宽内边距）已随实色预设整套删除。
 *
 * Phase C 第 1 步：选中指示器从静态 pill 改为独立透镜层（lens）。
 * 第 3 步组合校准：骨架换 Cirro 双边缘果冻——左右边缘各一条
 * Animatable，方向感知分配领先边 300/0.15 / trailing 边 400/0.15
 * （向右切换右边缘领先、向左互换），指示器先被拉长再回缩；质感
 * 保留 Glasmio lift/flex——按下浮起（内容 scale 1.16、lift
 * 250/0、最短保持 0.22s），flex 由中心加速度低通驱动 scaleX
 * （lensFlex，clamp 0.75–1.15），匀速不形变。按住拖动跨 tab
 * 流动（领先边贴手指、另一边 200/0 跟随）、松手落位触发
 * onSelect，普通点按仍直接选。透镜是胶囊玻璃内的 pillColor 底 +
 * 轻高光描边层，玻璃 matchParentSize sibling 结构不动。Pad 同
 * 组件自动受益。
 */
@Composable
fun FloatingNavBar(
    current: Dest,
    onSelect: (Dest) -> Unit,
    modifier: Modifier = Modifier,
    glass: Modifier = Modifier,
    localOnly: Boolean = false,
    itemWidth: Dp = 72.dp,
    horizontalLabels: Boolean = false,
) {
    val activeEntries = if (localOnly) navEntries.filter { it.dest != Dest.Explore } else navEntries
    val shape = RoundedCornerShape(percent = 50)
    val inset = DockGeometry.inset.dp
    val density = LocalDensity.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val direction = if (rtl) -1f else 1f
    val reduceMotion = LocalReduceMotion.current
    val itemWidthPx = with(density) { itemWidth.toPx() }
    // 搜索页不在胶囊内：selectedIndex = -1 时指示器淡出（停在上次
    // 位置），不钳制到 0 跳回主页——Phase C 乱跳根源之一。
    val selectedIndex = activeEntries.indexOfFirst { it.dest == current }
    var lastSelectedIndex by remember { mutableIntStateOf(selectedIndex.coerceAtLeast(0)) }
    LaunchedEffect(selectedIndex) {
        if (selectedIndex >= 0) lastSelectedIndex = selectedIndex
    }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val pillColor = tokiPillColor()

    // 指示器单中心 Animatable（2026-12-11 乱跳修复）：旧双边缘
    // 实现每个 move 事件 scope.launch 新的 snap/animate，协程启动
    // 顺序与事件顺序脱钩，旧动画后启动把边缘拉回；flex 又对速度
    // 求导放大噪声，两者叠加即真机乱跳。新实现：中心一条
    // Animatable，拖拽在手势协程内顺序 snapTo 跟手，落位由单一
    // effect spring（中断保速）；果冻拉伸由中心速度在绘制期派生
    // （clamp 上限），无额外状态、无求导。
    val centerAnim = remember { Animatable(lastSelectedIndex + 0.5f) }
    val liftAnim = remember { Animatable(0f) }
    val indicatorAlpha = remember { Animatable(if (selectedIndex >= 0) 1f else 0f) }
    var dragging by remember { mutableStateOf(false) }
    var dragCenterSlot by remember { mutableFloatStateOf(0f) }
    // Visible release position bridges the gesture and the single settle effect.
    var pendingReleaseSlot by remember { mutableStateOf<Float?>(null) }
    val liftGen = remember { mutableIntStateOf(0) }
    val currentOnSelect by rememberUpdatedState(onSelect)
    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentHaptic by rememberUpdatedState(haptic)

    // Keep the center in normalized item coordinates. Rotation and multi-window
    // resizing only change the px conversion, not the animation's state.
    LaunchedEffect(selectedIndex, dragging, reduceMotion) {
        if (!dragging) {
            pendingReleaseSlot?.let { centerAnim.snapTo(it) }
            pendingReleaseSlot = null
            if (selectedIndex >= 0) {
                if (reduceMotion) centerAnim.snapTo(selectedIndex + 0.5f)
                else centerAnim.animateTo(selectedIndex + 0.5f, TokiMotion.dockSettle())
            }
        }
    }
    LaunchedEffect(selectedIndex, reduceMotion) {
        indicatorAlpha.animateTo(if (selectedIndex >= 0) 1f else 0f,
            if (reduceMotion) snap() else TokiMotion.fade())
    }
    LaunchedEffect(reduceMotion) {
        if (reduceMotion) liftAnim.snapTo(0f)
    }

    val lensGesture = Modifier.pointerInput(itemWidthPx, reduceMotion, activeEntries, rtl) {
        try {
            awaitPointerEventScope {
                while (true) {
                    val downEvent = awaitPointerEvent(PointerEventPass.Initial)
                    val down = downEvent.changes.firstOrNull { it.changedToDown() } ?: continue
                    val downTime = down.uptimeMillis
                    var upTime = downTime
                    val startX = down.position.x
                    var lastX = startX
                    var drag = false
                    var nearest = currentSelected.coerceAtLeast(0)
                    val gen = ++liftGen.intValue
                    if (!reduceMotion) scope.launch {
                        if (liftGen.intValue == gen) liftAnim.animateTo(1f, TokiMotion.lensLift())
                    }
                    var finished = false
                    var canceled = false
                    while (!finished) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null) {
                            finished = true
                            canceled = true
                            break
                        }
                        upTime = change.uptimeMillis
                        if (!change.pressed) {
                            finished = true
                            canceled = !change.changedToUp()
                        } else {
                            lastX = change.position.x
                            if (!drag && abs(lastX - startX) > viewConfiguration.touchSlop) {
                                drag = true
                                dragging = true
                            }
                            if (drag) {
                                change.consume()
                                // 手势协程内顺序 snap：中心 1:1 跟手，
                                // 不 launch 新协程，无竞态。
                                dragCenterSlot = navLensSlot(if (rtl) itemWidthPx * activeEntries.size - lastX else lastX, itemWidthPx, activeEntries.size)
                                val idx = dragCenterSlot.toInt()
                                    .coerceIn(0, activeEntries.lastIndex)
                                if (idx != nearest) {
                                    nearest = idx
                                    currentHaptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                        }
                    }
                    if (drag) {
                        val idx = dragCenterSlot.toInt()
                            .coerceIn(0, activeEntries.lastIndex)
                        pendingReleaseSlot = dragCenterSlot
                        dragging = false
                        if (!canceled && idx != currentSelected) {
                            currentHaptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentOnSelect(activeEntries[idx].dest)
                        }
                        // 同项松手：dragging 转 false 触发落位 effect 回中心。
                    }
                    val heldMs = upTime - downTime
                    if (!reduceMotion) scope.launch {
                        val remain = TokiMotion.LENS_LIFT_MIN_HOLD_MS - heldMs
                        if (remain > 0) delay(remain)
                        if (liftGen.intValue == gen) {
                            liftAnim.animateTo(0f, TokiMotion.lensLift())
                        }
                    }
                }
            }
        } finally {
            // pointerInput can be cancelled by resize, disposal or a settings change:
            // never leave the indicator in drag/lift mode.
            if (dragging) {
                pendingReleaseSlot = dragCenterSlot
                dragging = false
            }
            val gen = ++liftGen.intValue
            scope.launch {
                if (liftGen.intValue == gen) liftAnim.snapTo(0f)
            }
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .matchParentSize()
                .tokiSolidChromeShadow(shape)
                .clip(shape)
                .then(glass)
                .tokiChromeRim(shape),
        )
        Row(
            // 2026-12-12 第 1 项：不再给 Row 挂 clipRect 裁剪守卫——
            // 长按 lift 时选择框纵向放大到 56×1.08、横向果冻拉伸，
            // 旧裁剪（行高 + 左右 8dp slack）会把框的上下/侧边吃掉
            // 一部分。选择框改到本 Box 顶层渲染（见 Row 之后的
            // frame 层），底色层也不再被裁。
            modifier = Modifier.padding(horizontal = inset, vertical = inset),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.then(lensGesture)) {
                // 指示器层（图标之下）：pillColor 底 + 高光描边；
                // 位置/拉伸/lift/透明度全走 graphicsLayer 绘制期读。
                Box(
                    Modifier
                        .size(width = itemWidth, height = DockGeometry.selectionHeight.dp)
                        .align(Alignment.CenterStart)
                        .graphicsLayer {
                            // 2026-12-13 第 10 项：选中框跨项移动取消果冻
                            // 拉伸/椭圆变形——框形恒定、只平移落位（拖拽
                            // 跟手同理不变形）；等比 lift 放大保留。
                            val liftScale = if (reduceMotion) 1f else 1f + 0.08f * liftAnim.value
                            translationX = direction * navLensTranslationPx(if (dragging) dragCenterSlot else pendingReleaseSlot ?: centerAnim.value, itemWidthPx)
                            scaleX = liftScale
                            scaleY = liftScale
                            alpha = indicatorAlpha.value
                            shadowElevation = with(density) { 3.dp.toPx() } * (if (reduceMotion) 0f else liftAnim.value)
                            this.shape = RoundedCornerShape(percent = 50)
                            clip = false
                        }
                        .background(pillColor, RoundedCornerShape(percent = 50)),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    activeEntries.forEachIndexed { index, entry ->
                        NavItem(
                            entry = entry,
                            selected = index == selectedIndex,
                            onSelect = onSelect,
                            itemWidth = itemWidth,
                            centerAnim = centerAnim,
                            dragCenterPx = (if (dragging) dragCenterSlot else pendingReleaseSlot)?.times(itemWidthPx),
                            liftAnim = liftAnim,
                            itemCenterPx = (index + 0.5f) * itemWidthPx,
                            itemWidthPx = itemWidthPx,
                            horizontalLabels = horizontalLabels,
                        )
                    }
                }
            }
        }
        // 2026-12-12 第 1 项：长按选择框顶层渲染——与指示器底色
        // 同几何同变换（中心/lift/透明度），但画在图标与胶囊
        // 边框之上、不被任何 clip 裁切，长按时框完整可见。
        // 2026-12-13 第 10 项：去掉选中框边框与果冻拉伸，只留
        // lift 高光底色；框形恒定平移。不挡图标、不接指针。
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset(x = inset)
                .size(width = itemWidth, height = DockGeometry.selectionHeight.dp)
                .zIndex(2f)
                .graphicsLayer {
                    val liftScale = if (reduceMotion) 1f else 1f + 0.08f * liftAnim.value
                    translationX = direction * navLensTranslationPx(if (dragging) dragCenterSlot else pendingReleaseSlot ?: centerAnim.value, itemWidthPx)
                    scaleX = liftScale
                    scaleY = liftScale
                    alpha = indicatorAlpha.value
                }
                .background(
                    Color.White.copy(alpha = if (reduceMotion) 0f else 0.10f * liftAnim.value),
                    RoundedCornerShape(percent = 50),
                ),
        )
    }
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
        TokiLongPressLabel(contentDescription) {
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
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

/**
 * 导航项：纯图标，无文字标签。选中底色已移交 lens 透镜层（本项不再
 * 自绘 pill），图标着色恒为 onSurface（深色方案白、浅色方案墨色，
 * 0.1.21 第 7 项）；宽 64dp、高 56dp，图标 24dp。按下反馈由 lens
 * lift 承担：透镜下图标按与透镜中心的接近度放大到 1.16（拖动跨
 * tab 时放大权重随透镜平滑交接），故本项不再挂 pressScale / ripple。
 */
@Composable
private fun NavItem(
    entry: NavBarEntry,
    selected: Boolean,
    onSelect: (Dest) -> Unit,
    itemWidth: Dp,
    centerAnim: Animatable<Float, *>,
    dragCenterPx: Float? = null,
    liftAnim: Animatable<Float, *>,
    itemCenterPx: Float,
    itemWidthPx: Float,
    horizontalLabels: Boolean,
) {
    val haptic = LocalHapticFeedback.current
    val iconTint = MaterialTheme.colorScheme.onSurface
    val reduceMotion = LocalReduceMotion.current
    // 本轮（0133）第 3 项：胶囊本体是纯图标（0.1.19 形态），它唯一
    // 会渲染出来的文字就是长按标签——页名标签（Home / Library）
    // 在这里用 Fredoka SemiBold，与悬浮标题栏的页名同款。
    TokiLongPressLabel(entryLabel(entry), labelFontFamily = FredokaFamily, labelFontWeight = FontWeight.SemiBold) {
        Box(
            modifier = Modifier
                .size(width = itemWidth, height = DockGeometry.selectionHeight.dp)
                .semantics { this.selected = selected }
                .clickable(indication = null, interactionSource = null, role = Role.Tab) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSelect(entry.dest)
                },
            contentAlignment = Alignment.Center,
        ) {
            val renderIcon: @Composable () -> Unit = {
                Icon(
                    entry.icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(24.dp).graphicsLayer {
                        val centerNow = dragCenterPx ?: centerAnim.value * itemWidthPx
                        val proximity =
                            (1f - abs(centerNow - itemCenterPx) / itemWidthPx).coerceIn(0f, 1f)
                        val s = if (reduceMotion) 1f else 1f + 0.12f * liftAnim.value * proximity
                        scaleX = s
                        scaleY = s
                    },
                )
            }
            val renderLabel: @Composable () -> Unit = {
                TokiText(
                    entryLabel(entry),
                    color = iconTint, fontSize = 11.sp, lineHeight = 13.sp,
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                )
            }
            if (horizontalLabels) {
                Row(
                    Modifier.padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    renderIcon()
                    Box(Modifier.weight(1f, fill = false)) { renderLabel() }
                }
            } else {
                Column(
                    Modifier.padding(horizontal = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp),
                ) {
                    renderIcon()
                    renderLabel()
                }
            }
        }
    }
}

@Composable
private fun entryLabel(entry: NavBarEntry): String = stringResource(entry.label)
