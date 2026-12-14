package com.tokimusic.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import coil.compose.AsyncImage

/**
 * 第五轮第 25 项：折叠封面页（歌单详情 / 歌手页）共用的结构——封面是
 * LazyColumn 的第 0 项，随列表一起滑上去，而不是列表外固定高度的 Box。
 * 旧结构用累计滚动量反推封面高度，漏算已完全滚出可视区的行（每行约
 * 68dp），滚动量算少、封面永远收不完（0.1.8 里残留 0–36dp 抖动，
 * G 阶段 1/3 后固定残留约 35–103dp）；新结构把滚动交给 LazyColumn
 * 本身，不再算任何滚动量。
 */

/** Detail cover extends to two-thirds of the measured page viewport. */
const val COLLAPSING_COVER_FRACTION = 2f / 3f

/** A full-width cover that scrolls with the list and blends into its flat theme color. */
fun LazyListScope.collapsingCoverItem(coverUrl: String, name: String, height: Dp, fadeTo: Color) {
    item {
        CollapsingCover(coverUrl, name, height, fadeTo)
    }
}

/**
 * 折叠封面本体（本轮 0130 从 [collapsingCoverItem] 抽出共用）：手机版
 * 是 LazyColumn 第 0 项；Pad 版详情页左列固定区用同一块——同高度、
 * 同下缘淡出，视觉与手机版一致，只是容器不同（不随列表滚动）。
 */
@Composable
fun CollapsingCover(coverUrl: String, name: String, height: Dp, fadeTo: Color) {
    Box(Modifier.fillMaxWidth().height(height).clipToBounds().background(fadeTo)) {
        AsyncImage(coverUrl, name, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        // Sample a smoothstep-style transition only at the bottom of the artwork.
        // End before the layout edge so the last rows are exactly the same color
        // as the next list item, including while the artwork is scrolling.
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(
                    0f to fadeTo.copy(alpha = 0f),
                    0.48f to fadeTo.copy(alpha = 0f),
                    0.57f to fadeTo.copy(alpha = 0.10f),
                    0.66f to fadeTo.copy(alpha = 0.35f),
                    0.75f to fadeTo.copy(alpha = 0.65f),
                    0.84f to fadeTo.copy(alpha = 0.90f),
                    0.93f to fadeTo,
                    1f to fadeTo,
                ),
            ),
        )
    }
}

/**
 * 折叠封面页的悬浮标题触发条件：标题行（第 1 项，封面之后）完全滑出
 * 可视区后。沿用旧触发的语义（标题完全消失才淡入悬浮标题），只是
 * 项号从 0 变成 1——封面现在占了第 0 项。
 */
fun LazyListState.isTitleScrolledOut(): Boolean = firstVisibleItemIndex > 1
