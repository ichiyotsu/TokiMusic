package io.github.ichiyotsu.codesign.blur

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.PullToRefresh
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
    PullToRefresh(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier,
        pullToRefreshState = rememberPullToRefreshState(),
        contentPadding = PaddingValues(
            top = codesignRefreshIndicatorTop(bodyContentTop, chromeBottom, chromeFadeExtent),
        ),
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
}
