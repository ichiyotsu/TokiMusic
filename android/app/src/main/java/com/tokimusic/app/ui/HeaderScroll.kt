package com.tokimusic.app.ui

/**
 * Android adaptive breakpoint from TokiUI docs/platforms/android.md.
 * Narrow windows keep the floating capsule; this width and above use a NavigationRail.
 */
const val ExpandedWindowBreakpointDp = 840

fun usesNavigationRail(widthDp: Float): Boolean = widthDp >= ExpandedWindowBreakpointDp

/**
 * 本轮（0130）Pad 布局断点：窗口宽 ≥600dp（Material 3 Medium 口径）
 * 时启用 Pad 布局——底部播放器/底栏同行、详情/播放器/我的页 4:6
 * 分栏、更多面板右下停靠。选 600 而非 rail 的 840：小平板竖屏
 * （600–800dp）与折叠屏展开态也算 Pad；横屏手机（宽 >600dp）
 * 同样会进 Pad 布局，这是宽度口径的已知代价（用户按宽度提的）。
 */
const val PadWindowBreakpointDp = 600

fun isPadLayout(widthDp: Float): Boolean = widthDp >= PadWindowBreakpointDp

/**
 * 悬浮标题页名判定（纯函数可单测）：四个一级页（主页/探索/媒体库/搜索）的固定悬浮标题统一用 Fredoka SemiBold——标题恰为该页
 * 区域名时才算；二级页（详情/分区/设置子页，哪怕标题恰好同名）
 * 不算，走主题字体 Bold。2026-12-11 五页标题栏固定悬浮后由原 Home/Library 两页扩到四页（「我的」走头像覆盖形态、自带同款标题）。
 */
fun isPageNameTitle(
    dest: Dest,
    isSecondLevel: Boolean,
    title: String,
    homeTitle: String,
    libraryTitle: String,
    exploreTitle: String = "",
    searchTitle: String = "",
): Boolean {
    if (isSecondLevel) return false
    return when (dest) {
        Dest.Home -> title == homeTitle
        Dest.Library -> title == libraryTitle
        Dest.Explore -> exploreTitle.isNotEmpty() && title == exploreTitle
        Dest.Search -> searchTitle.isNotEmpty() && title == searchTitle
    }
}

// TokiStudio 0.1.10 deleted scroll-overlap reporting: the title frost is
// always on, so there is no header offset to track anymore.
//
// 例外（第二轮第 8 项，仅限歌单详情页）：标题行滑出可视区后，悬浮标题以
// 淡入 + 上移动画出现。滚动上报只活在 PlaylistDetailScreen 内部
// （LazyListState + onHeaderVisible），不扩散到其他页。
