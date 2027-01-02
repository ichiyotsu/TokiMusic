package io.github.ichiyotsu.codesign.blur

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.PullToRefresh
import top.yukonga.miuix.kmp.basic.RefreshState
import top.yukonga.miuix.kmp.basic.rememberPullToRefreshState

/** Caller-localized captions, in the order used by the Canvas refresh indicator. */
data class CodesignRefreshLabels(
    val pull: String,
    val release: String,
    val refreshing: String,
    val complete: String,
) {
    fun asList(): List<String> = listOf(pull, release, refreshing, complete)
}

/** Use measured chrome in the container's coordinates, not a hardcoded status bar.
 * The indicator must clear the gradient as well as the controls. The list keeps
 * ownership of its own content padding; the Miuix header expands the list's
 * layout and is merely offset to that same chrome-safe position.
 */
fun codesignRefreshIndicatorTop(
    bodyContentTop: Dp,
    chromeBottom: Dp,
    chromeFadeExtent: Dp = 12.dp,
): Dp = maxOf(0.dp, bodyContentTop, chromeBottom.coerceAtLeast(0.dp) + chromeFadeExtent.coerceAtLeast(0.dp))

/** Only announce a caption once the pinned Miuix header has reached the
 * corresponding visible phase. Pull and busy captions are faded in by Miuix;
 * avoid exposing text while the header is still visually empty.
 */
internal fun codesignVisibleRefreshCaption(
    phase: RefreshState,
    visualProgress: Float,
    labels: CodesignRefreshLabels,
): String? = when (phase) {
    RefreshState.Idle -> null
    RefreshState.Pulling -> labels.pull.takeIf { visualProgress > 0.6f }
    RefreshState.ThresholdReached -> labels.release
    RefreshState.Refreshing -> labels.refreshing.takeIf { visualProgress >= 0.75f }
    RefreshState.RefreshComplete -> labels.complete.takeIf { visualProgress > 0.5f }
}

/** Product-neutral adapter for the exact Miuix pull animation used by
 * Canvas Test.12. It draws the ring, threshold feedback and four captions;
 * it neither loads data nor installs Miuix's theme around the app.
 *
 * Keep persistent floating controls outside this layout: its refresh header
 * intentionally pushes the scrolling body down. Hoist [isRefreshing] from
 * the real request and reset it on completion/cancellation. A cold-start
 * loader should not be bound to this state.
 */
@Composable
fun CodesignPullToRefresh(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    labels: CodesignRefreshLabels,
    bodyContentTop: Dp,
    chromeBottom: Dp,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.onSurfaceVariant,
    chromeFadeExtent: Dp = 12.dp,
    content: @Composable () -> Unit,
) {
    val state = rememberPullToRefreshState()
    val indicatorTop = codesignRefreshIndicatorTop(bodyContentTop, chromeBottom, chromeFadeExtent)
    val caption by remember(state, labels) {
        derivedStateOf { codesignVisibleRefreshCaption(state.refreshState, state.visualProgress, labels) }
    }
    Box {
        PullToRefresh(
            isRefreshing = isRefreshing,
            onRefresh = onRefresh,
            modifier = modifier,
            pullToRefreshState = state,
            contentPadding = PaddingValues(top = indicatorTop),
            color = color,
            circleSize = 20.dp,
            refreshTexts = labels.asList(),
            refreshTextStyle = TextStyle(
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = color,
            ),
            content = content,
        )
        // The upstream header is measured above the list, then moved below
        // floating chrome using offset(). On Android its native accessibility
        // subtree is clipped to the original measured bounds even though the
        // ring and caption are visibly rendered at the offset. Expose that
        // actual visible Miuix state at its real position as a polite live
        // region. This sibling draws nothing and has no pointer handler.
        caption?.let { visibleText ->
            Box(Modifier.matchParentSize()) {
                Box(
                    Modifier.align(Alignment.TopCenter)
                        .offset(y = indicatorTop + 26.dp)
                        .fillMaxWidth()
                        .height(24.dp)
                        .semantics {
                            contentDescription = visibleText
                            liveRegion = LiveRegionMode.Polite
                        },
                )
            }
        }
    }
}
