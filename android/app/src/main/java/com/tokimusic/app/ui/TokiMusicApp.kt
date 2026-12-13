package com.tokimusic.app.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.tokimusic.app.R
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.PlaylistGroup
import com.tokimusic.app.data.model.groupPlaylists
import com.tokimusic.app.ui.albums.AlbumDetailScreen
import com.tokimusic.app.ui.artist.ArtistScreen
import com.tokimusic.app.ui.components.Avatar
import com.tokimusic.app.ui.components.FloatingNavBar
import com.tokimusic.app.ui.components.HeroMotion
import com.tokimusic.app.ui.components.OverlayTitleHeader
import com.tokimusic.app.ui.components.SongActionsSheet
import com.tokimusic.app.ui.components.TokiGlassIconButton
import com.tokimusic.app.ui.components.TokiLongPressLabel
import com.tokimusic.app.ui.components.navEntries
import com.tokimusic.app.ui.home.HomeScreen
import com.tokimusic.app.ui.library.LibraryScreen
import com.tokimusic.app.ui.library.LibrarySection
import com.tokimusic.app.ui.stats.ListeningStatsScreen
import com.tokimusic.app.ui.player.MiniPlayer
import com.tokimusic.app.ui.player.MiniPlayerPro
import com.tokimusic.app.ui.player.MoreSheet
import com.tokimusic.app.player.rememberCastActive
import com.tokimusic.app.player.showCastChooser
import androidx.fragment.app.FragmentActivity
import com.tokimusic.app.ui.player.PlayerScreen
import com.tokimusic.app.ui.player.PlayerSheet
import com.tokimusic.app.ui.playlists.PlaylistDetailScreen
import com.tokimusic.app.ui.settings.SettingsOverlay
import androidx.compose.ui.text.font.FontWeight
import com.tokimusic.app.ui.theme.FredokaFamily
import com.tokimusic.app.ui.theme.ThemePreferences
import com.tokimusic.app.ui.theme.TokiGlassFade
import com.tokimusic.app.ui.theme.TokiMusicTheme
import com.tokimusic.app.ui.theme.TokiBlurCapability
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.theme.swipeBackShouldPop
import com.tokimusic.app.ui.theme.rememberCoverColors
import com.tokimusic.app.ui.theme.tokiContentChromeStrong
import com.tokimusic.app.ui.theme.tokiContentGlassMiniPlayer
import com.tokimusic.app.ui.theme.detailCoverTheme
import com.tokimusic.app.ui.theme.miniPlayerGlassVeil
import com.tokimusic.app.ui.theme.tokiGlassFade
import com.tokimusic.app.ui.theme.tokiPageColor
import com.tokimusic.app.ui.theme.tokiPageBackground
import com.tokimusic.app.ui.theme.tokiSpace
import com.tokimusic.app.BuildConfig
import com.tokimusic.app.update.AppOptimizer
import com.tokimusic.app.update.LatestRelease
import com.tokimusic.app.update.OptimizeResult
import com.tokimusic.app.update.OptimizeSheet
import com.tokimusic.app.update.OptimizeSnapshot
import com.tokimusic.app.update.UpdateCheckResult
import com.tokimusic.app.update.UpdateChecker
import com.tokimusic.app.update.UpdatePrompt
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

/**
 * 本轮（0132）第 3 条：歌单详情的进入来源——决定 Pad 三栏的 2 号
 * 栏内容。Home = 主页歌单单列列表；Library = 音乐等级块 + 六个
 * 分区入口；Other（搜索等）= 无主栏，Pad 普通 4:6。
 */
enum class PlaylistOrigin { Home, Library, LibraryRecent, Other }

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class)
@Composable
fun TokiMusicApp(
    // 第六轮第 29 项：从通知栏媒体卡片点进时直达播放器页——冷启动用初始参数，
    // singleTop 复用时走 openPlayerRequests（MainActivity.onNewIntent 发出）。
    openPlayerInitially: Boolean = false,
    openPlayerRequests: SharedFlow<Boolean>? = null,
) {
    val vm: AppViewModel = viewModel()
    // One-off messages from the ViewModel (login expired, unplayable song,
    // like failed…): show once as a toast, then consume.
    val context = LocalContext.current
    val userMessage by vm.userMessage.collectAsState()
    LaunchedEffect(userMessage) {
        userMessage?.let { Toast.makeText(context, it, Toast.LENGTH_SHORT).show(); vm.consumeMessage() }
    }
    // 第五轮第 15 项：每次冷启动都查一次更新（去掉每天一次节流；设置 →
    // 通用可关“启动时检查更新”）。LaunchedEffect(Unit) 只在冷启动跑一次，
    // 从后台切回前台不重复查。有新版时弹底部弹窗（UpdatePrompt），不自动下载。
    // 第六轮第 9 项：延后到 5 秒，不与首页请求抢带宽。
    var pendingUpdate by remember { mutableStateOf<LatestRelease?>(null) }
    LaunchedEffect(Unit) {
        delay(5000)
        if (!vm.store.checkUpdateOnLaunch) return@LaunchedEffect
        when (val r = UpdateChecker.checkForUpdate(vm.versionName)) {
            is UpdateCheckResult.UpdateAvailable -> pendingUpdate = r.release
            else -> Unit
        }
    }
    // 第五轮第 15 项：更新完首次启动（versionCode 变大）时，先算优化前数值
    // 再弹二次确认问是否优化；确认后清理并展示优化后数值，拒绝则本次跳过
    // （记下当前 versionCode，下次升版再问）。首次记录（0）时只记数不弹。
    var optimizeSnapshot by remember { mutableStateOf<OptimizeSnapshot?>(null) }
    var optimizeResult by remember { mutableStateOf<OptimizeResult?>(null) }
    var optimizeCleaning by remember { mutableStateOf(false) }
    val optimizeScope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        val lastCode = vm.store.lastLaunchedVersionCode
        val currentCode = BuildConfig.VERSION_CODE
        if (AppOptimizer.isUpgrade(lastCode, currentCode)) {
            optimizeSnapshot = AppOptimizer.measure(context, BuildConfig.VERSION_NAME)
        } else if (lastCode == 0) {
            vm.store.lastLaunchedVersionCode = currentCode
        }
    }
    // 拒绝/上滑关闭都算“本次跳过”：记下当前 versionCode，下次升版再问。
    val dismissOptimize: () -> Unit = {
        vm.store.lastLaunchedVersionCode = BuildConfig.VERSION_CODE
        optimizeSnapshot = null
        optimizeResult = null
    }
    var theme by remember {
        mutableStateOf(
            ThemePreferences(
                reduceMotion = vm.store.reduceMotion,
                lightMode = vm.store.lightMode,
            ),
        )
    }
    val updateTheme: (ThemePreferences) -> Unit = { next ->
        theme = next
        vm.store.reduceMotion = next.reduceMotion
        vm.store.lightMode = next.lightMode
    }
    // 0.1.21 第 4 项：玻璃模糊开关与玻璃关的实色预设（原 TokiUI 莫奈
    // 悬浮底栏那套）一并删除——外观只剩玻璃一条路径，组件不再收
    // backdropBlur 参数，需要判断时直接看 TokiBlurCapability。

    TokiMusicTheme(
        reduceMotion = theme.reduceMotion,
        lightMode = theme.lightMode,
    ) {
        var dest by remember { mutableStateOf(Dest.Home) }
        var playlistId by remember { mutableStateOf<Long?>(null) }
        // 本轮（0132）第 3 条：歌单详情的进入来源决定 Pad 三栏的
        // 2 号栏内容（Home = 主页歌单列表；Library = 等级块 + 六个
        // 入口；Other = 无主栏、普通 4:6）。每个 onOpenPlaylist 入口
        // 都必须显式赋值，防串源。
        var playlistOrigin by remember { mutableStateOf(PlaylistOrigin.Other) }
        // 三栏 2 号栏收起状态：每个新歌单默认展开。
        var masterPaneVisible by remember(playlistId) { mutableStateOf(true) }
        // 本轮（0132）第 12 条：播放器「更多」页状态提升到根层渲染
        // （Pad 居右面板的遮罩要盖满含状态栏的全屏——播放器页自身被
        // 顶部 28dp 内边距 + 圆角裁切的面板 Box 包着，子层画不出去）。
        var playerShowMore by rememberSaveable { mutableStateOf(false) }
        val playerCastActive = rememberCastActive()
        val defaultPlaylistTitle = stringResource(R.string.app_playlist)
        var playlistTitle by remember { mutableStateOf(defaultPlaylistTitle) }
        // Round 3 item 12: artist + album detail pages (same level as
        // playlistId). Stacking: opening an artist from a playlist keeps
        // the playlist underneath (back returns to it); opening an album
        // from an artist keeps the artist underneath. The pageKey/onBack
        // priority is album > artist > playlist > search > stats > section.
        var artistId by remember { mutableStateOf<Long?>(null) }
        val defaultArtistTitle = stringResource(R.string.app_artist)
        var artistTitle by remember { mutableStateOf(defaultArtistTitle) }
        var albumId by remember { mutableStateOf<Long?>(null) }
        val defaultAlbumTitle = stringResource(R.string.app_album)
        var albumTitle by remember { mutableStateOf(defaultAlbumTitle) }
        // 0.1.15 第 2 项：QQ 歌手 / 专辑页按 mid 路由（与网易云
        // 的 Long id 不是同一空间，另起两个导航状态；QQ 歌手与
        // 网易云歌手互斥——打开一个时清掉另一个，下同专辑）。
        var qqArtistMid by remember { mutableStateOf<String?>(null) }
        var qqAlbumMid by remember { mutableStateOf<String?>(null) }
        // Round 3 item 2: the open Library section lives here (with
        // playlistId) so second-level pages get the floating title + back.
        var librarySection by remember { mutableStateOf<LibrarySection?>(null) }
        // Round 3 item 13: listening-stats second-level page.
        var statsOpen by remember { mutableStateOf(false) }
        // 本轮（0124）第 15b 项：音乐等级详情二级页（资料库等级块点入）。
        var levelOpen by remember { mutableStateOf(false) }
        // 0.1.17 第 17 项：网易云收听报告二级页（资料库网易云听歌时长入口）。
        // Sixth round, batch 2, item 10: the stats page's 〈!〉 annotation.
        // 2026-12-11：五页标题栏固定悬浮标题——主页 TokiMusic、
        // 探索/媒体库/搜索/我的用区域名，始终显示不随滚动淡入淡出
        // 或跟随分区（主页页内大标题、媒体库分区跟随均已撤）。
        val defaultHomeSectionTitle = "TokiMusic"
        val defaultLibraryTitle = stringResource(R.string.nav_media_library)
        // 第六轮第 29 项：播放器页开关可保存——进程重建 / 从通知点进后仍回到
        // 播放器页；歌词视图与沉浸态在 PlayerScreen 里同样可保存。
        var showPlayer by rememberSaveable { mutableStateOf(openPlayerInitially) }
        LaunchedEffect(openPlayerRequests) {
            openPlayerRequests?.collect { if (it) showPlayer = true }
        }
        // 第六轮第 36 项：歌手页是否从播放器页点开——是则返回时回到播放器页
        // （播放器与歌手页都是二级页，导航栈顺序：播放器在下、歌手页在上）。
        var artistFromPlayer by remember { mutableStateOf(false) }
        val closeArtist: () -> Unit = {
            artistId = null
            if (artistFromPlayer) { artistFromPlayer = false; showPlayer = true }
        }
        // 0.1.15 第 2 项：QQ 歌手页的返回（与 closeArtist 同款：
        // 从播放器点开时返回播放器页）。
        val closeQqArtist: () -> Unit = {
            qqArtistMid = null
            if (artistFromPlayer) { artistFromPlayer = false; showPlayer = true }
        }
        // 设置页：底部弹窗（第二轮第 4 项，TokiNote SheetContainer 配方），
        // 不再是独立全屏页。搜索在 0.1.20 第 11 项改为独立一级页
        // （Dest.Search），不再是弹窗。
        var showSettings by remember { mutableStateOf(false) }
        // 本轮（0127）第 12 条：MiniPlayer Pro 面板（长按 MiniPlayer
        // 1.5 秒触发，顶部半屏展开；状态在根层，面板画在根 Box 上）。
        var showMiniPro by remember { mutableStateOf(false) }
        val density = LocalDensity.current
        // 本轮（0130）：Pad 布局总开关——窗口宽 ≥600dp（isPadLayout），
        // 一处计算、向下传给各页与底部 chrome。口径取应用窗口宽
        // （LocalConfiguration，分屏时即窗口宽）。
        val pad = isPadLayout(LocalConfiguration.current.screenWidthDp.toFloat())
        // Phase C 第 2 步：手机播放器 sheet 的唯一时钟（progress
        // ∈[0,1]，0=MiniPlayer、1=全屏）；showPlayer 仍是目标态，
        // PlayerSheet 内部 LaunchedEffect 以 Cirro 双 spring 追赶。
        // 状态提在根层：底层页 scale/scrim、顶栏与 nav 淡出都读它
        // （graphicsLayer/drawBehind 绘制期读，不触发重组）。Pad 不
        // 用 sheet（播放器仍是页面），progress 恒 0 不参与。冷启动
        // 通知直达时初始即 1（无展开动画、直接全屏）。
        val playerSheetProgress = remember {
            Animatable(if (showPlayer && !pad) 1f else 0f)
        }
        // nav 胶囊量测高（BottomChrome 回报、只增不减缓存）：sheet
        // collapsed 矩形在一级页时锚在 nav 上方，底边距 = 导航
        // inset + 8 + nav 高 + 8。初值 72dp = 胶囊行高 56 + 上下
        // inset 各 8，量测到后校正。
        var navHeightDp by remember { mutableStateOf(72f) }
        // 第二轮第 8 项：歌单详情的悬浮标题只在标题行滑出可视区后出现
        // （淡入 + 上移动画）；进新歌单时先复位为隐藏。第三轮第 5 项起，
        // 该动画只作用在标题 chip 上，返回 chip 一直显示。歌手/专辑页
        // 同款规则（第 12 项），各有自己的可见标志；headerAlpha 取最
        // 上层详情页的那一个。
        var detailHeaderVisible by remember { mutableStateOf(false) }
        LaunchedEffect(playlistId) { detailHeaderVisible = false }
        var artistHeaderVisible by remember { mutableStateOf(false) }
        LaunchedEffect(artistId) { artistHeaderVisible = false }
        var albumHeaderVisible by remember { mutableStateOf(false) }
        LaunchedEffect(albumId) { albumHeaderVisible = false }
        // 0.1.15 第 2 项：QQ 歌手 / 专辑页的悬浮标题复位（与网易云同款）。
        LaunchedEffect(qqArtistMid) { artistHeaderVisible = false }
        LaunchedEffect(qqAlbumMid) { albumHeaderVisible = false }
        // 0.1.13 第 24 / 25 项：顶栏右侧的收藏 / 关注按钮态——歌单详情与
        // 歌手页通过 onFavoriteAction / onFollowAction 上报 (是否已选, 切换)；
        // 进新歌单 / 歌手时先复位（详情未加载完之前不显示旧按钮）。
        var playlistFavAction by remember { mutableStateOf<Pair<Boolean, () -> Unit>?>(null) }
        var artistFollowAction by remember { mutableStateOf<Pair<Boolean, () -> Unit>?>(null) }
        LaunchedEffect(playlistId) { playlistFavAction = null }
        LaunchedEffect(artistId) { artistFollowAction = null }
        LaunchedEffect(qqArtistMid) { artistFollowAction = null }
        val topDetailHeaderVisible = when {
            albumId != null -> albumHeaderVisible
            qqAlbumMid != null -> albumHeaderVisible
            artistId != null -> artistHeaderVisible
            qqArtistMid != null -> artistHeaderVisible
            playlistId != null -> detailHeaderVisible
            else -> true
        }
        // 标题显隐（Cirro topShade 口径）：透明度 tween200、位移
        // standard 300/0.1。
        val headerAlpha by animateFloatAsState(
            targetValue = if (albumId == null && qqAlbumMid == null && artistId == null && qqArtistMid == null && playlistId == null || topDetailHeaderVisible) 1f else 0f,
            animationSpec = TokiMotion.scrimTween(),
            label = "detailHeaderAlpha",
        )
        val headerOffsetY by animateFloatAsState(
            targetValue = if (albumId == null && qqAlbumMid == null && artistId == null && qqArtistMid == null && playlistId == null || topDetailHeaderVisible) 0f else with(density) { -8.dp.toPx() },
            animationSpec = TokiMotion.standard(),
            label = "detailHeaderOffset",
        )
        val profile by vm.profile.collectAsState()
        // 0.1.13 第 18 项：自定义头像（头像入口也显示自定义头像）。
        val customAvatarPath by vm.customAvatarPath.collectAsState()
        // 第六轮第 1 项：源启用开关（主页左上角下拉入口只在双源都启用时出现）。
        val neteaseEnabled by vm.neteaseEnabled.collectAsState()
        val qqEnabled by vm.qqEnabled.collectAsState()
        val hazeState = rememberHazeState()
        // 加强档磨砂（第二轮第 1 项）：导航胶囊 + 悬浮标题共用。
        val barGlass = tokiContentChromeStrong(hazeState)

        val playerState by vm.player.state.collectAsState()
        // 第三轮第 21 项：播放器封面取色提升到这里——外层满屏 Box 用它画
        // 渐变（盖住 28dp 条带与底部圆角外的条带），状态栏图标深浅也跟随
        // 它；PlayerScreen 复用同一份取色，不再各自取色。
        val playerSong = playerState.current
        val playerCoverColors = rememberCoverColors(playerSong?.id ?: 0L, playerSong?.picUrl ?: "")
        // 2026-12-11 第 1 项：当前详情页（歌单/歌手/专辑，含 QQ）上报
        // 的封面取色，按 pageKey 对账——只有与当前最上层详情页同键的
        // 上报才生效，离开详情页（键变空/变 tab）自动恢复原样。顶栏
        // 返回/收藏/关注钮、标题 chip 与 MiniPlayer 共用这份主题色板。
        var detailCoverReport by remember { mutableStateOf<Pair<String, com.tokimusic.app.ui.theme.CoverColors?>?>(null) }
        val currentDetailKey: String? = when {
            // 手机 sheet 展开时底层详情页仍在，主题色保留（Mini
            // 玻璃在转场中不换底）；Pad 播放器页仍清。
            showPlayer && pad -> null
            albumId != null -> "album:$albumId"
            qqAlbumMid != null -> "qqalbum:$qqAlbumMid"
            artistId != null -> "artist:$artistId"
            qqArtistMid != null -> "qqartist:$qqArtistMid"
            playlistId != null -> "playlist:$playlistId"
            else -> null
        }
        val detailTheme = detailCoverReport
            ?.takeIf { it.first == currentDetailKey }
            ?.second
            ?.let { detailCoverTheme(it.top, it.bottom, theme.lightMode) }
        // 0.1.18 第 25 项：MiniPlayer 拆出自己的玻璃——85dp 强模糊。
        // 0.1.19 第 5 项：模糊之上叠一层动态底（miniPlayerGlassVeil，
        // 按封面亮度调，纯黑背景提亮、纯白背景加深），免得纯模糊在
        // 纯黑背景上看不见。0.1.21 第 4 项：玻璃关的实色回退已删。
        // 0.1.21 第 7 项曾让浅色 veil 落到深灰 #2C2C2E/α0.35，栏体
        // 在白页上发灰、与底栏不一致——2026-12-11 用户要求浅色下
        // MiniPlayer 底色与底栏完全一致、不要灰色：浅色直接复用底栏
        // 同一个 barGlass（tokiContentChromeStrong：32dp 加强档模糊 +
        // 浅色 tint + surfaceContainer 45% veil，两处同层浮层采样，
        // 手机/Pad 共用这一份 modifier）。深色保持原 85dp + 动态底
        // 不变（深色下本就与底栏同属深色玻璃观感，用户未要求改）。
        // 2026-12-11 模糊统一：MiniPlayer 与底栏同一套玻璃——非详情
        // 页直接复用 barGlass（深/浅一致）；详情页内换封面主题色
        // veil（强度仍全局 45%，模糊同为 32dp 全局配方）。
        val miniPlayerGlass = if (detailTheme != null) {
            Modifier.tokiContentGlassMiniPlayer(hazeState, detailTheme.container)
        } else {
            barGlass
        }
        val playerView = LocalView.current
        LaunchedEffect(showPlayer, playerCoverColors, theme.lightMode) {
            val window = (playerView.context as? Activity)?.window ?: return@LaunchedEffect
            // 播放器打开时按封面亮度切图标深浅（亮封面深色图标）；
            // 关闭后跟随应用明暗：深色 → 浅色图标、浅色（0.1.21 第 7
            // 项）→ 深色图标。
            WindowInsetsControllerCompat(window, playerView).isAppearanceLightStatusBars =
                if (showPlayer) (playerSong != null && playerCoverColors.isLight()) else theme.lightMode
        }
        val pageTitle = when {
            showPlayer && pad -> stringResource(R.string.app_now_playing)
            albumId != null -> albumTitle
            qqAlbumMid != null -> albumTitle
            artistId != null -> artistTitle
            qqArtistMid != null -> artistTitle
            playlistId != null -> playlistTitle
            statsOpen -> stringResource(R.string.app_listening_time)
            levelOpen -> stringResource(R.string.app_music_level)
            librarySection != null -> stringResource(librarySection!!.titleRes)
            dest == Dest.Home -> defaultHomeSectionTitle
            dest == Dest.Explore -> stringResource(R.string.nav_explore)
            // 0.1.20 第 4 项：资料库一级页的悬浮标题跟随页内分区滚动。
            dest == Dest.Library -> defaultLibraryTitle
            // 0.1.21 第 1 项：搜索已不在 navEntries 里（恢复独立圆钮），
            // 标题显式给，否则 else 的 first{dest} 找不到会抛异常。
            dest == Dest.Search -> stringResource(R.string.nav_search)
            else -> stringResource(navEntries.first { it.dest == dest }.label)
        }
        // The player is a second-level page: no top bar, no bottom bar, no
        // rail — but it now carries its own floating back chip (0.1.10: every
        // second-level page gets one). Tab pages (Home / Library)
        // draw the pinned overlay title too (round 2 item 3); playlist detail
        // keeps its overlay title for now — round 2 item 8 makes it
        // scroll-driven in phase B.
        // 第五轮第 9 项（用户确认）：底栏隐藏所有二级页都一样做——导航胶囊
        // 只在三个 tab 页显示；MiniPlayer 仍留在底边（见 BottomChrome）。
        val isSecondLevel = albumId != null || qqAlbumMid != null || artistId != null || qqArtistMid != null || playlistId != null ||
            statsOpen || levelOpen || librarySection != null
        // 手机 sheet 化后底栏常驻（nav 随 progress 淡出/下沉、Mini
        // 由 sheet 承担、BottomChrome 只留占位）；Pad 仍整栏隐藏。
        val chromeVisible = if (pad) !showPlayer else true
        // 五页固定悬浮标题：含「我的」在内五页共用根层这一套，
        // 始终固定显示（详情页标题 chip 的滚动淡入是二级页口径，
        // 不在此列）。
        val headerVisible = chromeVisible
        val effectiveTitleAlpha = headerAlpha
        // 本轮（0133）第 3 项：悬浮标题显示的是一级页页名
        // （Home / Library）时用 Fredoka SemiBold；分区标题与
        // 详情页标题不算页名（isPageNameTitle 纯函数判定）。
        val pageNameTitle = !(showPlayer && pad) && isPageNameTitle(
            dest, isSecondLevel, pageTitle,
            defaultHomeSectionTitle, defaultLibraryTitle,
            exploreTitle = stringResource(R.string.nav_explore),
            searchTitle = stringResource(R.string.nav_search),
        )
        val bottomNavVisible = if (pad) !showPlayer && !isSecondLevel else !isSecondLevel
        val onBack: (() -> Unit)? = when {
            showPlayer -> ({ showPlayer = false })
            albumId != null -> ({ albumId = null })
            qqAlbumMid != null -> ({ qqAlbumMid = null })
            artistId != null -> closeArtist
            qqArtistMid != null -> closeQqArtist
            playlistId != null -> ({ playlistId = null })
            statsOpen -> ({ statsOpen = false })
            levelOpen -> ({ levelOpen = false })
            librarySection != null -> ({ librarySection = null })
            else -> null
        }
        BackHandler(enabled = showPlayer) { showPlayer = false }
        BackHandler(enabled = !showPlayer && albumId != null) { albumId = null }
        BackHandler(enabled = !showPlayer && albumId == null && qqAlbumMid != null) { qqAlbumMid = null }
        BackHandler(enabled = !showPlayer && albumId == null && qqAlbumMid == null && artistId != null) { closeArtist() }
        BackHandler(enabled = !showPlayer && albumId == null && qqAlbumMid == null && artistId == null && qqArtistMid != null) { closeQqArtist() }
        BackHandler(enabled = !showPlayer && albumId == null && qqAlbumMid == null && artistId == null && qqArtistMid == null && playlistId != null) { playlistId = null }
        BackHandler(enabled = !showPlayer && albumId == null && qqAlbumMid == null && artistId == null && qqArtistMid == null && playlistId == null && statsOpen) { statsOpen = false }
        BackHandler(enabled = !showPlayer && albumId == null && qqAlbumMid == null && artistId == null && qqArtistMid == null && playlistId == null && !statsOpen && levelOpen) { levelOpen = false }
        BackHandler(enabled = !showPlayer && albumId == null && qqAlbumMid == null && artistId == null && qqArtistMid == null && playlistId == null && !statsOpen && !levelOpen && librarySection != null) { librarySection = null }

        val contentGap = tokiSpace("lg")
        val statusBarHeight = with(density) { WindowInsets.statusBars.getTop(this).toDp() }
        // Phase C 第 1 步：tab 切换方向横滑距离——PixelMusic 方向感
        // （按 ordinal 定向），滑距取屏宽 18% 与 64dp 的小者（原 24dp
        // 太含蓄、50% 宽又与 push 混淆，18% 量级是两者之间）。
        val screenWidthDp = LocalConfiguration.current.screenWidthDp
        val tabSlidePx = with(density) { minOf(screenWidthDp * 0.18f, 64f).dp.roundToPx() }
        // Phase C 第 1 步 swipe-back：详情页左缘 32dp 横拖跟手，页面
        // 整体右移（swipeOffsetPx），松手投影判定（swipeBackShouldPop）
        // 成立则先滑出屏外再走现有 onBack，并置 swipePop 让本次 pop
        // 转场只淡入（页面已拖走，不再二次滑出）；不成立 spring 回位。
        // 底层页在 AnimatedContent 空闲时不组合，拖动露出的是页面
        // 背景 + 压暗层（见下方 drawBehind），非真实底层页——架构内
        // 的近似，报告已说明。
        val swipeOffset = remember { Animatable(0f) }
        var swipePop by remember { mutableStateOf(false) }
        val swipeScope = rememberCoroutineScope()
        val currentOnBack by rememberUpdatedState(onBack)
        LaunchedEffect(swipePop) {
            if (swipePop) {
                delay(700)
                swipePop = false
            }
        }
        var topBarHeight by remember { mutableStateOf(0.dp) }
        var measuredChrome by remember { mutableStateOf(0.dp) }
        val topPadding = if (topBarHeight > 0.dp) topBarHeight else statusBarHeight + 64.dp
        val bottomPadding = measuredChrome + contentGap

        // Page identity drives the transitions: the player slides up from the
        // bottom, a playlist detail slides in from the right, tabs crossfade.
        // 第五轮第 1 项：资料库分段页也编进 pageKey（否则分段页进出没有
        // 动画触发点——pageKey 之前一直是 dest，分段切换不触发 AnimatedContent）。
        val pageKey: Any = when {
            // Phase C 第 2 步：手机播放器不再是页面（sheet 覆盖层，
            // 底层页保持组合）；Pad 仍走 "player" 页。
            showPlayer && pad -> "player"
            albumId != null -> "album:$albumId"
            qqAlbumMid != null -> "qqalbum:$qqAlbumMid"
            artistId != null -> "artist:$artistId"
            qqArtistMid != null -> "qqartist:$qqArtistMid"
            playlistId != null -> "playlist:$playlistId"
            statsOpen -> "stats"
            levelOpen -> "level"
            librarySection != null -> "section:$librarySection"
            else -> dest
        }

        BoxWithConstraints(Modifier.fillMaxSize().background(tokiPageBackground())) {
            // 本轮（0144）：根层 SharedTransitionLayout——T3（首页歌单
            // 卡 ↔ 歌单详情页，sharedBounds）的共享转场挂在这一层；
            // 作用域经参数下传给 HomeScreen 与详情页包装层（Pad 不
            // 下传）。T1（MiniPlayer ↔ 播放器）已在 Phase C 第 2 步
            // sheet 化时退役，手机播放器是根层 PlayerSheet 覆盖层。
            SharedTransitionLayout(Modifier.fillMaxSize()) {
            // 本轮（0130）第 1 条：Pad（≥600dp）起导航改走底部悬浮行
            // （播放器左 + 底栏右，见 BottomChrome 的 Pad 分支）——原
            // ≥840dp 的 NavigationRail 与悬浮底栏并存即双导航，本轮起
            // 移除；usesNavigationRail 函数保留（TokiUI 口径工具）。
            Row(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    Scaffold(
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets(0, 0, 0, 0),
                        topBar = {
                            if (headerVisible) {
                                OverlayTitleHeader(
                                    // Phase C 第 2 步：手机 sheet 展开时顶栏随
                                    // progress 淡出上移（绘制期读时钟）；Pad
                                    // progress 恒 0、无影响（整栏显隐照旧）。
                                    modifier = Modifier.graphicsLayer {
                                        val p = if (pad) 0f else playerSheetProgress.value
                                        alpha = 1f - p
                                        translationY = -16.dp.toPx() * p
                                    },
                                    title = pageTitle,
                                    onBack = onBack,
                                    onHeightMeasured = { topBarHeight = it },
                                    hazeState = hazeState,
                                    strong = true,
                                    // 0.1.19 第 1 项：顶栏只在设置打开时才注册
                                    // 成 haze 源（平时注册会抑制 chip 自身的
                                    // 磨砂，见 OverlayTitleHeader 的注释）。
                                    captureForBackdrop = showSettings,
                                    // 本轮（0125）第 3 项：等级页的 beta 徽章
                                    // 放进悬浮标题栏（标题文字正后方），页面
                                    // 内容区不再单独放标题行。
                                    titleBadge = if (levelOpen) "beta" else null,
                                    // 本轮（0133）第 3 项：页名标题用 Fredoka SemiBold。
                                    titleFontFamily = if (pageNameTitle) FredokaFamily else null,
                                    titleFontWeight = if (pageNameTitle) FontWeight.SemiBold else null,
                                    chipContainerColor = detailTheme?.container,
                                    chipContentColor = detailTheme?.onContainer,
                                    // 第三轮第 5 项：淡入/上移只作用在标题 chip 上
                                    // （titleAlpha/titleOffsetY），返回 chip 一直显示。
                                    titleAlpha = effectiveTitleAlpha,
                                    titleOffsetY = headerOffsetY,
                                    // 2026-12-11 模糊统一：详情标题 chip 走真玻璃
                                    // （主题色 veil 45% + 32dp 模糊），不再垫不透明
                                    // 底色盖住模糊。
                                    titleSolidColor = null,
                                    // 0.1.15 第 3 项：主页 / 资料库左上角的源切换
                                    // 入口已删——源开关只在设置里调。
                                    leading = null,
                                    // Tab 页：头像入口放标题行右侧（第 3 项）；资料库分段 /
                                    // 听歌时长不放，只留返回 chip；歌单详情页放收藏星星
                                    // （0.1.13 第 25 项），歌手页放关注按钮（第 24 项）。
                                    // 搜索是底部弹窗，不占标题位。
                                    // 第六轮第二批第 10 项：听歌时长页标题栏右侧放一个〈!〉，
                                    // 点开在 icon 下方显示悬浮注释（Netease x h）。
                                    trailing = when {
                                        // 0.1.13 第 25 项：歌单详情页顶栏右侧收藏星星
                                        // （单个 icon；详情未加载完时不显示）。
                                        // 0.1.14 第 5 项：改成返回 chip 同款磨砂圆钮。
                                        playlistId != null && artistId == null && qqArtistMid == null && albumId == null && qqAlbumMid == null && playlistFavAction != null -> {
                                            {
                                                val (isFav, toggleFav) = playlistFavAction!!
                                                TokiGlassIconButton(
                                                    icon = if (isFav) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                    label = if (isFav) stringResource(R.string.app_unfavorite_playlist) else stringResource(R.string.app_favorite_playlist),
                                                                    hazeState = hazeState,
                                                    containerColor = detailTheme?.container,
                                                    contentColor = detailTheme?.onContainer,
                                                    onClick = toggleFav,
                                                )
                                            }
                                        }
                                        // 0.1.13 第 24 项：歌手页顶栏右侧关注按钮
                                        // （单个 icon；未关注是加号人形，已关注是对勾）。
                                        // 0.1.14 第 5 项：改成返回 chip 同款磨砂圆钮。
                                        artistId != null && albumId == null && qqAlbumMid == null && artistFollowAction != null -> {
                                            {
                                                val (isFollowed, toggleFollow) = artistFollowAction!!
                                                TokiGlassIconButton(
                                                    icon = if (isFollowed) Icons.Rounded.Check else Icons.Rounded.PersonAdd,
                                                    label = if (isFollowed) stringResource(R.string.app_unfollow) else stringResource(R.string.app_follow),
                                                                    hazeState = hazeState,
                                                    containerColor = detailTheme?.container,
                                                    contentColor = detailTheme?.onContainer,
                                                    onClick = toggleFollow,
                                                )
                                            }
                                        }
                                        // 0.1.20 第 11 项：搜索页顶栏右侧放源
                                        // 选择器（≥2 个在线源开启时才出现；单源
                                        // 时搜索自动钳制到该源，不需要选择器）。
                                        // 切换按新源重跑最近一次查询。本轮
                                        // （0124）第 19 项：扩到三源。
                                        dest == Dest.Search && playlistId == null && artistId == null && albumId == null && librarySection == null && !statsOpen && listOf(neteaseEnabled, qqEnabled).count { it } >= 2 -> {
                                            {
                                                val searchSource by vm.searchSource.collectAsState()
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    if (neteaseEnabled) {
                                                        com.tokimusic.app.ui.search.SearchSourceButton(
                                                            MusicSource.NETEASE,
                                                            searchSource == MusicSource.NETEASE,
                                                        ) { vm.setSearchSource(MusicSource.NETEASE) }
                                                    }
                                                    if (qqEnabled) {
                                                        com.tokimusic.app.ui.search.SearchSourceButton(
                                                            MusicSource.QQ,
                                                            searchSource == MusicSource.QQ,
                                                        ) { vm.setSearchSource(MusicSource.QQ) }
                                                    }
                                                    // 五页一致：源选择器之后仍保留头像入口。
                                                    TokiLongPressLabel(if (profile == null) stringResource(R.string.app_login) else stringResource(R.string.settings_my), below = true) {
                                                        IconButton(onClick = { showSettings = true }) {
                                                            Avatar(customAvatarPath.ifBlank { profile?.avatarUrl ?: "" }, 48)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        // 本轮（0124）第 20 项：资料库分区
                                        // （收藏/歌单/歌手/专辑）顶栏右侧源
                                        // 切换器，与搜索页同组件同规则（≥2
                                        // 源开启才出现）；本地页不在切换内。
                                        dest == Dest.Library && playlistId == null && artistId == null && albumId == null &&
                                            (librarySection == com.tokimusic.app.ui.library.LibrarySection.Liked ||
                                                librarySection == com.tokimusic.app.ui.library.LibrarySection.Playlists ||
                                                librarySection == com.tokimusic.app.ui.library.LibrarySection.Artists ||
                                                librarySection == com.tokimusic.app.ui.library.LibrarySection.Albums) &&
                                            !statsOpen &&
                                            listOf(neteaseEnabled, qqEnabled).count { it } >= 2 -> {
                                            {
                                                val librarySource by vm.librarySource.collectAsState()
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                ) {
                                                    if (neteaseEnabled) {
                                                        com.tokimusic.app.ui.search.SearchSourceButton(
                                                            MusicSource.NETEASE,
                                                            librarySource == MusicSource.NETEASE,
                                                        ) { vm.setLibrarySource(MusicSource.NETEASE) }
                                                    }
                                                    if (qqEnabled) {
                                                        com.tokimusic.app.ui.search.SearchSourceButton(
                                                            MusicSource.QQ,
                                                            librarySource == MusicSource.QQ,
                                                        ) { vm.setLibrarySource(MusicSource.QQ) }
                                                    }
                                                }
                                            }
                                        }
                                        // 本轮：资料库顶栏右侧改回头像（与主页
                                        // 同款同落点）——原 0.1.20/0.1.21 的
                                        // 读取图标分支删除；导入入口收进资料
                                        // 库主页的「本地」卡 → 二级页页首的
                                        // 导入按钮（见 LibraryScreen）。
                                        playlistId == null && artistId == null && albumId == null && librarySection == null && !statsOpen -> {
                                            {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    TokiLongPressLabel(if (profile == null) stringResource(R.string.app_login) else stringResource(R.string.settings_my), below = true) {
                                                        // 五页一致的头像快捷入口：切到「我的」一级区
                                                        // （清二级页状态，与底栏切 tab 同口径）。
                                                        IconButton(onClick = { showSettings = true }) {
                                                            Avatar(customAvatarPath.ifBlank { profile?.avatarUrl ?: "" }, 48)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        else -> null
                                    },
                                )
                            }
                        },
                    ) { _ ->
                        // Phase C 第 1 步 swipe-back 手势层：只观察 Initial
                        // pass，左缘 32dp 内横向主导过 slop 才接管消费——
                        // 内容点击/竖滚不受影响。跟手 (0.85,0.08) 平滑，
                        // 松手投影判定（swipeBackShouldPop，系数 0.099）。
                        val swipeBackGesture = if (isSecondLevel && !showPlayer && onBack != null) {
                            Modifier.pointerInput(pageKey) {
                                val edgePx = 32.dp.toPx()
                                val widthPx = size.width.toFloat()
                                awaitPointerEventScope {
                                    while (true) {
                                        val downEvent = awaitPointerEvent(PointerEventPass.Initial)
                                        val down = downEvent.changes.firstOrNull { it.changedToDown() } ?: continue
                                        if (down.position.x > edgePx) continue
                                        val startX = down.position.x
                                        val startY = down.position.y
                                        var lastX = startX
                                        var tracking = false
                                        var abandoned = false
                                        var canceled = false
                                        val tracker = VelocityTracker()
                                        tracker.addPosition(down.uptimeMillis, down.position)
                                        var finished = false
                                        while (!finished) {
                                            val event = awaitPointerEvent(PointerEventPass.Initial)
                                            val change = event.changes.firstOrNull { it.id == down.id }
                                            if (change == null) {
                                                finished = true
                                                canceled = true
                                                break
                                            }
                                            if (!change.pressed) {
                                                finished = true
                                                canceled = !change.changedToUp()
                                            } else if (!abandoned) {
                                                lastX = change.position.x
                                                tracker.addPosition(change.uptimeMillis, change.position)
                                                val dx = lastX - startX
                                                val dy = change.position.y - startY
                                                if (!tracking) {
                                                    if (kotlin.math.abs(dy) > viewConfiguration.touchSlop &&
                                                        kotlin.math.abs(dy) > kotlin.math.abs(dx)
                                                    ) {
                                                        abandoned = true
                                                    } else if (dx > viewConfiguration.touchSlop &&
                                                        dx > kotlin.math.abs(dy)
                                                    ) {
                                                        tracking = true
                                                    }
                                                }
                                                if (tracking) {
                                                    change.consume()
                                                    val target = dx.coerceIn(0f, widthPx)
                                                    swipeScope.launch {
                                                        swipeOffset.animateTo(target, TokiMotion.follow())
                                                    }
                                                }
                                            }
                                        }
                                        if (tracking) {
                                            val velocityPx = tracker.calculateVelocity().x
                                            val shouldPop = !canceled && swipeBackShouldPop(
                                                fraction = (lastX - startX) / widthPx,
                                                velocityDpPerSec = velocityPx / this@pointerInput.density,
                                                screenWidthDp = widthPx / this@pointerInput.density,
                                            )
                                            if (shouldPop) {
                                                swipeScope.launch {
                                                    swipeOffset.animateTo(
                                                        widthPx,
                                                        TokiMotion.pop(),
                                                        initialVelocity = velocityPx,
                                                    )
                                                    swipePop = true
                                                    currentOnBack?.invoke()
                                                    swipeOffset.snapTo(0f)
                                                }
                                            } else {
                                                swipeScope.launch {
                                                    swipeOffset.animateTo(
                                                        0f,
                                                        TokiMotion.standard(),
                                                        initialVelocity = velocityPx,
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Modifier
                        }
                        Box(Modifier.fillMaxSize()) {
                            // swipe-back 露出层压暗（绘制期读 offset，不重组）。
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .drawBehind {
                                        val f = (swipeOffset.value / size.width).coerceIn(0f, 1f)
                                        if (f > 0f) {
                                            drawRect(Color.Black, alpha = 0.12f * (1f - f))
                                        }
                                    },
                            )
                            Box(
                                Modifier
                                    .fillMaxSize()
                                    .then(swipeBackGesture)
                                    .graphicsLayer {
                                        translationX = swipeOffset.value
                                        shadowElevation =
                                            if (swipeOffset.value > 0.5f) 24f * density.density else 0f
                                        shape = RectangleShape
                                        clip = false
                                        // Cirro 校准：sheet 展开时底层页
                                        // scale 1-0.08p（Pad 不适用，p 恒 0）。
                                        val sheetP = if (pad) 0f else playerSheetProgress.value
                                        scaleX = 1f - 0.08f * sheetP
                                        scaleY = 1f - 0.08f * sheetP
                                    }
                                    .hazeSource(hazeState)
                                    .background(tokiPageBackground()),
                            ) {
                                AnimatedContent(
                                    targetState = pageKey,
                                    transitionSpec = {
                                        val toPlayer = targetState == "player"
                                        val fromPlayer = initialState == "player"
                                        // 第五轮第 1 项：二级页统一从右滑入（之前只覆盖
                                        // 歌单详情）；tab 间切换仍纯淡入淡出。二级页
                                        // 之间互切（如歌单 → 歌手）方向不明，走淡入淡出。
                                        fun isDetailKey(key: Any): Boolean {
                                            val s = key as? String ?: return false
                                            return s.startsWith("album:") || s.startsWith("qqalbum:") || s.startsWith("artist:") || s.startsWith("qqartist:") ||
                                                s.startsWith("playlist:") || s.startsWith("section:") ||
                                                s == "stats" || s == "level" || s == "netease-report"
                                        }
                                        val toDetail = isDetailKey(targetState) && !isDetailKey(initialState) && initialState != "player"
                                        val fromDetail = isDetailKey(initialState) && !isDetailKey(targetState) && targetState != "player"
                                        // 第六轮第 12 项：tab 间切换按 tab 顺序方向滑入 24dp
                                        // + 淡入淡出（Home → Library 从右进、向左出，反向对
                                        // 称）；同 tab 重复点不触发（pageKey 不变）；从二级页
                                        // 返回仍走原有的从右滑入。
                                        val isTabSwitch = targetState is Dest && initialState is Dest && targetState != initialState
                                        val tabDir = if (isTabSwitch) {
                                            if ((targetState as Dest).ordinal > (initialState as Dest).ordinal) 1 else -1
                                        } else 0
                                        // 本轮（0144）：歌单详情的 hero 路径（手机）——整页
                                        // 由 sharedBounds 从卡片边界扩张（见详情分支与
                                        // PlaylistCard），页面本体只淡入淡出，避免与
                                        // 边界动画双重位移；Pad 不启用、仍走下方原分支。
                                        val toPlaylistHero = !pad && (targetState as? String)?.startsWith("playlist:") == true
                                        val fromPlaylistHero = !pad && (initialState as? String)?.startsWith("playlist:") == true
                                        when {
                                            // 第六轮第 13 项：播放器面板从 MiniPlayer 处弹出——
                                            // 缩放 0.95→1 + 淡入 + 弹簧；关闭反向（缩放 1→0.95 +
                                            // 淡出，取代原来的底部滑出）。0.1.18 第 6 项：弹簧
                                            // 改 MD3E spatial spec（之前手写 spring(0.8, 500)）。
                                            // 本轮（0144）T1：手机形态改走小幅上滑 + 淡入——
                                            // 封面本体由共享元素飞行接管（录屏里是面板自
                                            // 底部升起 + 封面从 MiniPlayer 放大），页面再
                                            // 缩放会与飞行叠加；Pad 无共享元素、保留原缩放。
                                            // Pad 播放器进出（Cirro 附属层原则）：
                                            // 进场大表面欠阻尼弹簧 scale 0.95→1 +
                                            // 透明度 tween200；退场 tween150
                                            // FastOutLinearIn。手机无此页（sheet）。
                                            toPlayer ->
                                                (scaleIn(TokiMotion.surfaceEnter(), initialScale = 0.95f) + fadeIn(TokiMotion.scrimTween())) togetherWith
                                                    fadeOut(TokiMotion.scrimTween())
                                            fromPlayer ->
                                                fadeIn(TokiMotion.scrimTween()) togetherWith
                                                    (scaleOut(TokiMotion.exitTween(), targetScale = 0.95f) + fadeOut(TokiMotion.exitTween()))
                                            // T3 hero（Cirro caller 校准）：矩形通道
                                            // push 350/0、pop 350/0.1 在
                                            // PlaylistBounds 内分流；页面层主通道
                                            // push 375/0、pop 350/0.1。父页缩
                                            // 0.92 + fade 到 0.4 alpha 近似
                                            // Cirro 的 0.6 遮罩（AnimatedContent
                                            // 无真 scrim 通道，透出页面背景
                                            // 近似压黑）；snapshot 交叉淡化以
                                            // fade200 近似（前 30% 淡入的窗口
                                            // 无法在 AnimatedContent 表达）。
                                            toPlaylistHero -> ContentTransform(
                                                fadeIn(TokiMotion.fade()),
                                                scaleOut(TokiMotion.push(), targetScale = TokiMotion.CALLER_PARENT_SCALE) +
                                                    fadeOut(TokiMotion.scrimTween(), targetAlpha = 1f - TokiMotion.CALLER_SCRIM_ALPHA),
                                                targetContentZIndex = 1f,
                                            )
                                            fromPlaylistHero -> ContentTransform(
                                                scaleIn(TokiMotion.pop(), initialScale = TokiMotion.CALLER_PARENT_SCALE) +
                                                    fadeIn(TokiMotion.scrimTween(), initialAlpha = 1f - TokiMotion.CALLER_SCRIM_ALPHA),
                                                fadeOut(TokiMotion.exitTween()),
                                                targetContentZIndex = -1f,
                                            )
                                            // 详情 push（Cirro 主通道 375/0；歌手/专辑
                                            // 与歌单 caller 同体系，第 1 步 Glasmio
                                            // 300/0 本步对齐）：进入页全宽滑入，
                                            // 底层页退 30% 视差 + 压黑（几何保留
                                            // Glasmio，时钟走 Cirro 命名法）。
                                            // 压黑近似：exit fadeOut 到 0.9 alpha（真 dim
                                            // 需在底层页上叠黑层，AnimatedContent 无此
                                            // 通道；0.9 alpha 透出页面背景，观感接近
                                            // alpha 0.1 的黑罩）。
                                            toDetail -> ContentTransform(
                                                slideInHorizontally(TokiMotion.push()) { it } +
                                                    fadeIn(TokiMotion.fade()),
                                                slideOutHorizontally(TokiMotion.push()) { -it * 3 / 10 } +
                                                    fadeOut(TokiMotion.fade(), targetAlpha = 0.9f),
                                                targetContentZIndex = 1f,
                                            )
                                            // pop 反向：详情页全宽滑出（zIndex 压在底层
                                            // 页之上），底层页从 -30% 视差位 + 0.9 alpha
                                            // 回正。swipe-back 触发的 pop 页面已拖出屏
                                            // 外，只淡入不二次滑动。
                                            fromDetail -> if (swipePop) {
                                                fadeIn(TokiMotion.fade()) togetherWith
                                                    fadeOut(TokiMotion.fade(TokiMotion.FADE_FAST_MS))
                                            } else {
                                                ContentTransform(
                                                    slideInHorizontally(TokiMotion.pop()) { -it * 3 / 10 } +
                                                        fadeIn(TokiMotion.fade(), initialAlpha = 0.9f),
                                                    slideOutHorizontally(TokiMotion.pop()) { it } +
                                                        fadeOut(TokiMotion.fade()),
                                                    targetContentZIndex = -1f,
                                                )
                                            }
                                            // Phase C 第 1 步 tab 切换：PixelMusic 方向
                                            // 感横滑（ordinal 定向、滑距屏宽 18%/64dp
                                            // 取小）+ 190ms 淡入，时钟走 spring
                                            // (0.85, 0.38) 而非它的 380ms 贝塞尔——与
                                            // 全局 spring 基线统一，中断保留速度。
                                            isTabSwitch -> (slideInHorizontally(TokiMotion.tabSwitch()) { tabDir * tabSlidePx } + fadeIn(TokiMotion.fade(190))) togetherWith
                                                (slideOutHorizontally(TokiMotion.tabSwitch()) { -tabDir * tabSlidePx } + fadeOut(TokiMotion.fade(190)))
                                            else -> fadeIn(TokiMotion.fade()) togetherWith fadeOut(TokiMotion.fade())
                                        }
                                    },
                                    label = "page",
                                ) { key ->
                                    // 本轮（0144）：本页内容的 AnimatedContentScope
                                    // 先存下来——深层分支里 this 已被 Box 等内层
                                    // 作用域遮蔽，共享转场要用的就是这一层。
                                    val pageAnimScope = this
                                    when {
                                        // 第二轮第 2 项：播放器是圆角面板形态——顶部圆角加大、
                                        // 高度略低于全屏（顶部留 28dp），面板内重新排布封面与按钮。
                                        // 第三轮第 21 项：外层满屏 Box 先画一层同取色渐变，盖住
                                        // 28dp 条带与底部条带（面板圆角/间距不变），状态栏区域
                                        // 即被背景覆盖；面板内背景保留（双层同色，无色差）。
                                        key == "player" -> Box(
                                            Modifier.fillMaxSize()
                                                .then(if (playerSong != null) Modifier.background(playerCoverColors.toBrush()) else Modifier),
                                        ) {
                                            Box(
                                                Modifier.fillMaxSize()
                                                    .padding(top = 28.dp)
                                                    .clip(RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)),
                                            ) {
                                                PlayerScreen(
                                                    vm,
                                                    onBack = { showPlayer = false },
                                                    hazeState = hazeState,
                                                                    coverColors = playerCoverColors,
                                                    // 第六轮第 36 项：播放器页歌手名可点进歌手页，
                                                    // 返回时回到播放器页。
                                                    onOpenArtist = { artistId = it; showPlayer = false; artistFromPlayer = true },
                                                    // 0.1.15 第 2 项：QQ 歌的歌手按 mid 进 QQ 歌手页。
                                                    onOpenQqArtist = { qqArtistMid = it; showPlayer = false; artistFromPlayer = true },
                                                    // 本轮（0130）第 4/6 条：Pad 分栏 + 更多面板停靠。
                                                    pad = pad,
                                                    // 本轮（0132）第 12 条：「更多」页提升到
                                                    // 根层渲染（状态在根层），这里只发请求。
                                                    onShowMore = { playerShowMore = true },
                                                )
                                            }
                                        }
                                        (key as? String)?.startsWith("album:") == true -> AlbumDetailScreen(
                                            vm, (key as String).removePrefix("album:").toLong(), bottomPadding,
                                            onTitle = { albumTitle = it },
                                            onHeaderVisible = { albumHeaderVisible = it },
                                            onCoverColors = { detailCoverReport = (key as String) to it },
                                            // 专辑页上点歌手名：专辑页让位给歌手页。
                                            onOpenArtist = { artistId = it; albumId = null },
                                        )
                                        // 0.1.15 第 2 项：QQ 专辑页（按 mid 路由）。
                                        (key as? String)?.startsWith("qqalbum:") == true -> AlbumDetailScreen(
                                            vm, 0L, bottomPadding,
                                            onTitle = { albumTitle = it },
                                            onHeaderVisible = { albumHeaderVisible = it },
                                            onCoverColors = { detailCoverReport = (key as String) to it },
                                            onOpenArtist = { artistId = it; albumId = null; qqAlbumMid = null },
                                            qqMid = (key as String).removePrefix("qqalbum:"),
                                            onOpenQqArtist = { qqArtistMid = it; qqAlbumMid = null },
                                        )
                                        (key as? String)?.startsWith("artist:") == true -> ArtistScreen(
                                            vm, (key as String).removePrefix("artist:").toLong(), bottomPadding,
                                            onTitle = { artistTitle = it },
                                            onHeaderVisible = { artistHeaderVisible = it },
                                            onCoverColors = { detailCoverReport = (key as String) to it },
                                            onOpenAlbum = { albumId = it },
                                            // 第六轮第 36 项：歌手页内再点歌手是歌手→歌手，不再
                                            // 经过播放器，返回时按原来的路走（回 tab，不回播放器）。
                                            onOpenArtist = { artistId = it; artistFromPlayer = false },
                                            // 0.1.13 第 24 项：关注态上报给顶栏右侧按钮。
                                            onFollowAction = { artistFollowAction = it },
                                            // 本轮（0130）第 3 条：Pad 4:6 分栏。
                                            pad = pad,
                                            // 本轮（0132）第 3 条 (a)：列表顶与收藏钮错开。
                                            topPadding = topPadding,
                                        )
                                        // 0.1.15 第 2 项：QQ 歌手页（按 mid 路由）。
                                        (key as? String)?.startsWith("qqartist:") == true -> ArtistScreen(
                                            vm, 0L, bottomPadding,
                                            onTitle = { artistTitle = it },
                                            onHeaderVisible = { artistHeaderVisible = it },
                                            onCoverColors = { detailCoverReport = (key as String) to it },
                                            onOpenAlbum = { albumId = it; qqArtistMid = null },
                                            onOpenArtist = { artistId = it; artistFromPlayer = false; qqArtistMid = null },
                                            onFollowAction = { artistFollowAction = it },
                                            qqMid = (key as String).removePrefix("qqartist:"),
                                            onOpenQqAlbum = { qqAlbumMid = it },
                                            onOpenQqArtist = { qqArtistMid = it; artistFromPlayer = false },
                                            pad = pad,
                                            // 本轮（0132）第 3 条 (a)：列表顶与收藏钮错开。
                                            topPadding = topPadding,
                                        )
                                        // 本轮（0132）第 3 条：Pad 三栏主从——
                                        // 来源为 Home/Library 时 2:3:5（2 号主栏
                                        // + 详情 3:5），主栏收起后详情回 4:6；
                                        // 来源为 Other 或手机时普通详情（Pad 4:6）。
                                        (key as? String)?.startsWith("playlist:") == true -> {
                                            val pid = (key as String).removePrefix("playlist:").toLong()
                                            if (pad && (playlistOrigin == PlaylistOrigin.Home || playlistOrigin == PlaylistOrigin.LibraryRecent)) {
                                                // 本轮（0136）第 6 + 9 条：1:4:5 封面栏
                                                // 布局——最左「1」是纯封面窄栏（选中项
                                                // 模糊光晕边框、长按右侧出名称、无收缩
                                                // 按钮，见 PlaylistCoverRail），详情占
                                                // 「9」并以 4:5 分信息/列表。Home 的栏
                                                // 数据与原 HomeMasterPane 同一份（主页
                                                // 推荐歌单交错序）；LibraryRecent 的栏
                                                // 数据是资料库「最近添加」同一份
                                                // myPlaylists。Library 来源维持 0132
                                                // 的 2:3:5 不变（下方分支）。
                                                val homeState by vm.home.collectAsState()
                                                val recentPlaylists by vm.myPlaylists.collectAsState()
                                                Row(Modifier.fillMaxSize()) {
                                                    Box(Modifier.weight(1f).fillMaxHeight().padding(top = topPadding)) {
                                                        com.tokimusic.app.ui.components.PlaylistCoverRail(
                                                            playlists = if (playlistOrigin == PlaylistOrigin.Home) {
                                                                com.tokimusic.app.ui.home.interleavePlaylists(homeState.playlists, homeState.qqPlaylists)
                                                            } else {
                                                                recentPlaylists
                                                            },
                                                            selectedId = pid,
                                                            onOpenPlaylist = { playlistId = it },
                                                            modifier = Modifier.fillMaxSize(),
                                                        )
                                                    }
                                                    Box(Modifier.weight(9f).fillMaxHeight()) {
                                                        PlaylistDetailScreen(
                                                            vm, pid, bottomPadding,
                                                            onTitle = { playlistTitle = it },
                                                            onHeaderVisible = { detailHeaderVisible = it },
                                                            onOpenArtist = { artistId = it },
                                                            onOpenQqArtist = { qqArtistMid = it },
                                                            onFavoriteAction = { playlistFavAction = it },
                                                            onCoverColors = { detailCoverReport = (key as String) to it },
                                                            pad = true,
                                                            topPadding = topPadding,
                                                            padInfoWeight = 4f,
                                                            padListWeight = 5f,
                                                        )
                                                    }
                                                }
                                            } else if (pad && playlistOrigin != PlaylistOrigin.Other) {
                                                Row(Modifier.fillMaxSize()) {
                                                    if (masterPaneVisible) {
                                                        Box(Modifier.weight(2f).fillMaxHeight()) {
                                                            when (playlistOrigin) {
                                                                PlaylistOrigin.Home -> com.tokimusic.app.ui.home.HomeMasterPane(
                                                                    vm, pid,
                                                                    onOpenPlaylist = { playlistId = it },
                                                                    modifier = Modifier.fillMaxSize().padding(top = topPadding),
                                                                )
                                                                else -> com.tokimusic.app.ui.library.LibraryMasterPane(
                                                                    vm,
                                                                    onOpenSection = { librarySection = it; playlistId = null },
                                                                    onOpenSettings = { showSettings = true },
                                                                    onOpenLevelDetail = { levelOpen = true; playlistId = null },
                                                                    onOpenListeningStats = { statsOpen = true; playlistId = null },
                                                                    modifier = Modifier.fillMaxSize().padding(top = topPadding),
                                                                )
                                                            }
                                                            Box(Modifier.align(Alignment.TopEnd).padding(end = 8.dp, top = topPadding)) {
                                                                TokiGlassIconButton(Icons.Rounded.ChevronLeft, stringResource(R.string.artist_collapse), hazeState) { masterPaneVisible = false }
                                                            }
                                                        }
                                                    }
                                                    Box(Modifier.weight(8f).fillMaxHeight()) {
                                                        PlaylistDetailScreen(
                                                            vm, pid, bottomPadding,
                                                            onTitle = { playlistTitle = it },
                                                            onHeaderVisible = { detailHeaderVisible = it },
                                                            onOpenArtist = { artistId = it },
                                                            // 0.1.15 第 2 项：QQ 歌单里歌曲的歌手按 mid 进 QQ 歌手页。
                                                            onOpenQqArtist = { qqArtistMid = it },
                                                            // 0.1.13 第 25 项：收藏态上报给顶栏右侧按钮。
                                                            onFavoriteAction = { playlistFavAction = it },
                                                            onCoverColors = { detailCoverReport = (key as String) to it },
                                                            pad = true,
                                                            topPadding = topPadding,
                                                            padInfoWeight = 3f,
                                                            padListWeight = 5f,
                                                            padInfoTopAction = if (!masterPaneVisible) {
                                                                { TokiGlassIconButton(Icons.Rounded.ChevronRight, stringResource(R.string.artist_expand), hazeState) { masterPaneVisible = true } }
                                                            } else {
                                                                null
                                                            },
                                                        )
                                                    }
                                                }
                                            } else if (!pad) {
                                                // 本轮（0144）T3：手机版详情页根 = sharedBounds
                                                // 目标（与主页推荐歌单卡同键 HeroMotion.
                                                // playlistCoverKey），整页从卡片边界扩张到
                                                // 全屏 / 返回时收回（scaleToBounds）；无对侧
                                                // 卡片在场时（资料库/搜索来源）不飞行、照常
                                                // 显示。Pad 走下方原分支、不启用。
                                                Box(
                                                    with(this@SharedTransitionLayout) {
                                                        Modifier.sharedBounds(
                                                            sharedContentState = rememberSharedContentState(key = HeroMotion.playlistCoverKey(pid)),
                                                            animatedVisibilityScope = pageAnimScope,
                                                            boundsTransform = HeroMotion.PlaylistBounds,
                                                            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(),
                                                        )
                                                    },
                                                ) {
                                                    PlaylistDetailScreen(
                                                        vm, pid, bottomPadding,
                                                        onTitle = { playlistTitle = it },
                                                        onHeaderVisible = { detailHeaderVisible = it },
                                                        onOpenArtist = { artistId = it },
                                                        onOpenQqArtist = { qqArtistMid = it },
                                                        onFavoriteAction = { playlistFavAction = it },
                                                            onCoverColors = { detailCoverReport = (key as String) to it },
                                                        pad = false,
                                                        topPadding = topPadding,
                                                    )
                                                }
                                            } else {
                                                PlaylistDetailScreen(
                                                    vm, pid, bottomPadding,
                                                    onTitle = { playlistTitle = it },
                                                    onHeaderVisible = { detailHeaderVisible = it },
                                                    onOpenArtist = { artistId = it },
                                                    // 0.1.15 第 2 项：QQ 歌单里歌曲的歌手按 mid 进 QQ 歌手页。
                                                    onOpenQqArtist = { qqArtistMid = it },
                                                    // 0.1.13 第 25 项：收藏态上报给顶栏右侧按钮。
                                                    onFavoriteAction = { playlistFavAction = it },
                                                            onCoverColors = { detailCoverReport = (key as String) to it },
                                                    // 本轮（0130）第 3 条：Pad 4:6 分栏。
                                                    pad = pad,
                                                    topPadding = topPadding,
                                                )
                                            }
                                        }
                                        key == "stats" -> ListeningStatsScreen(
                                            vm, topPadding, bottomPadding,
                                        )
                                        // 本轮（0124）第 15b 项：音乐等级详情页。
                                        key == "level" -> com.tokimusic.app.ui.library.LevelDetailScreen(
                                            vm, topPadding, bottomPadding,
                                        )
                                        key == Dest.Home -> HomeScreen(
                                            vm, topPadding, bottomPadding,
                                            hazeState,
                                            onOpenLogin = { showSettings = true },
                                            onOpenPlaylist = { playlistId = it; playlistOrigin = PlaylistOrigin.Home },
                                            // 本轮（0144）T3：共享转场作用域（仅手机
                                            // 形态下传给推荐歌单卡；Pad 传 null）。
                                            heroSharedScope = if (pad) null else this@SharedTransitionLayout,
                                            heroVisibilityScope = if (pad) null else pageAnimScope,
                                            onOpenArtist = { artistId = it },
                                            // 0.1.15 第 2 项：QQ 新歌的歌手按 mid 进 QQ 歌手页。
                                            onOpenQqArtist = { qqArtistMid = it },
                                            // 本轮（0130）第 2 条：Pad 推荐块定宽。
                                            pad = pad,
                                        )
                                        // 大改版 Phase A：探索一级区（推荐歌单/
                                        // 推荐新歌/最近添加）。
                                        key == Dest.Explore -> com.tokimusic.app.ui.explore.ExploreScreen(
                                            vm, topPadding, bottomPadding,
                                            onOpenPlaylist = { playlistId = it; playlistOrigin = PlaylistOrigin.Home },
                                            onOpenRecentPlaylist = { playlistId = it; playlistOrigin = PlaylistOrigin.LibraryRecent },
                                            heroSharedScope = if (pad) null else this@SharedTransitionLayout,
                                            heroVisibilityScope = if (pad) null else pageAnimScope,
                                            onOpenArtist = { artistId = it },
                                            onOpenQqArtist = { qqArtistMid = it },
                                            pad = pad,
                                        )
                                        // 0.1.20 第 11 项：搜索独立页（一级页）。
                                        key == Dest.Search -> com.tokimusic.app.ui.search.SearchPage(
                                            vm,
                                            topPadding = topPadding,
                                            bottomPadding = bottomPadding,
                                            onOpenPlaylist = { playlistId = it; playlistOrigin = PlaylistOrigin.Other },
                                            onOpenArtist = { artistId = it },
                                            onOpenQqArtist = { qqArtistMid = it },
                                        )
                                        else -> LibraryScreen(
                                            vm, topPadding, bottomPadding,
                                            onOpenSettings = { showSettings = true },
                                            onOpenPlaylist = { playlistId = it; playlistOrigin = PlaylistOrigin.Library },
                                            // 本轮（0136）第 9 条：最近添加以
                                            // LibraryRecent 来源打开（Pad 1:4:5）。
                                            onOpenRecentPlaylist = { playlistId = it; playlistOrigin = PlaylistOrigin.LibraryRecent },
                                            section = librarySection,
                                            onOpenSection = { librarySection = it },
                                            onCloseSection = { librarySection = null },
                                            onOpenListeningStats = { statsOpen = true },
                                            onOpenLevelDetail = { levelOpen = true },
                                            onOpenArtist = { artistId = it },
                                            onOpenAlbum = { albumId = it },
                                            // 0.1.15 资料库同步：QQ 关注歌手按 mid 进 QQ 歌手页。
                                            onOpenQqArtist = { qqArtistMid = it },
                                            // 0.1.20 第 4 项：悬浮标题跟随资料库分区滚动。
                                            // 本轮（0132）第 10 条：Pad 4:6 分栏。
                                            pad = pad,
                                        )
                                    }
                                }
                            }
                            // Cirro 校准：sheet 展开时底层页 scrim
                            // alpha 0.6p（页内容之上、底栏之下；下拉
                            // 刚性拖拽露出顶部时同为压暗层）。Pad 无。
                            if (!pad) {
                                Box(
                                    Modifier.fillMaxSize().drawBehind {
                                        val p = playerSheetProgress.value
                                        if (p > 0f) drawRect(Color.Black, alpha = 0.6f * p)
                                    },
                                )
                            }
                            if (headerVisible && TokiBlurCapability.canSampleInWindow) {
                                Box(
                                    Modifier
                                        .align(Alignment.TopCenter)
                                        .fillMaxWidth()
                                        .height(statusBarHeight + 64.dp + TokiGlassFade.topFadeExtra)
                                        .graphicsLayer {
                                            alpha = if (pad) 1f else 1f - playerSheetProgress.value
                                        }
                                        .tokiGlassFade(hazeState, fadeFromTop = true),
                                )
                            }
                            BottomChrome(
                                modifier = Modifier.align(Alignment.BottomCenter),
                                visible = chromeVisible,
                                navVisible = bottomNavVisible,
                                pad = pad,
                                // 手机：Mini 本体归 sheet，这里只留 70dp 占位（有歌即占，
                                // 展开时也不撤，内容底边距/nav 位置不变）；
                                // Pad：底行 Mini 本体，展开播放器页时隐藏。
                                showMiniPlayer = if (pad) !showPlayer && playerState.current != null else playerState.current != null,
                                playerState = playerState,
                                coverColors = playerCoverColors,
                                vm = vm,
                                dest = dest,
                                glass = barGlass,
                                miniPlayerGlass = miniPlayerGlass,
                                miniTheme = detailTheme,
                                onOpenPlayer = { showPlayer = true; showMiniPro = false },
                                onMiniProTrigger = { showMiniPro = true },
                                sheetProgress = { playerSheetProgress.value },
                                onNavHeight = { if (it.value > navHeightDp) navHeightDp = it.value },
                                onSelect = {
                                    dest = it
                                    playlistId = null
                                    artistId = null
                                    artistFromPlayer = false
                                    albumId = null
                                    // 0.1.15 第 2 项：切 tab 时 QQ 歌手 / 专辑页同清。
                                    qqArtistMid = null
                                    qqAlbumMid = null
                                    librarySection = null
                                    statsOpen = false
                                    showPlayer = false
                                },
                                onHeight = { if (chromeVisible) measuredChrome = it },
                            )
                        }
                    }
                    // 本轮（0127）第 10 条：「我的」改全屏覆盖页后，
                    // 原 SettingsBackdrop 遮罩层删除——覆盖页自带全屏
                    // 实时模糊背景（画在根 Box 里、Scaffold 之后），
                    // 顶栏仍经 captureForBackdrop 注册为 haze 源，
                    // 标题与头像一起进覆盖页的模糊（覆盖范围不丢）。
                }
            }
            }
        }
        // Phase C 第 2 步：手机播放器 sheet 覆盖层——在 hazeSource
        // 子树外、内容与 BottomChrome 之上、MiniPlayerPro/「更多」/
        // 设置覆盖之下。showPlayer 是目标态（通知直达/歌手页返回/
        // BackHandler 等置位点语义不变），progress 是唯一时钟。
        if (!pad) {
            PlayerSheet(
                vm = vm,
                playerState = playerState,
                coverColors = playerCoverColors,
                miniPlayerGlass = miniPlayerGlass,
                miniTheme = detailTheme,
                hazeState = hazeState,
                expanded = showPlayer,
                progress = playerSheetProgress,
                navVisible = !isSecondLevel,
                navHeightDp = navHeightDp,
                onExpandedChange = { showPlayer = it; if (it) showMiniPro = false },
                onOpenArtist = { artistId = it; showPlayer = false; artistFromPlayer = true },
                onOpenQqArtist = { qqArtistMid = it; showPlayer = false; artistFromPlayer = true },
                onShowMore = { playerShowMore = true },
                onProTrigger = { showMiniPro = true },
            )
        }
        // 本轮（0127）第 12 条：MiniPlayer Pro 面板（顶部半屏，自顶
        // 滑入）——画在内容 + 底部 chrome 之上、「我的」覆盖页之下。
        // Cirro 附属层原则：进场大表面欠阻尼弹簧（400/0.15）位移 +
        // 透明度 tween200，退场 tween150 FastOutLinearIn。
        AnimatedVisibility(
            visible = showMiniPro,
            enter = slideInVertically(TokiMotion.surfaceEnter()) { -it } +
                fadeIn(TokiMotion.scrimTween()),
            exit = slideOutVertically(TokiMotion.exitTween()) { -it } +
                fadeOut(TokiMotion.exitTween()),
            label = "miniPlayerPro",
        ) {
            MiniPlayerPro(vm, coverColors = playerCoverColors, onClose = { showMiniPro = false }, pad = pad, hazeState = hazeState)
        }
        // 本轮（0132）第 12 条：播放器「更多」页在根层渲染——Pad 居右
        // 面板的遮罩/玻璃自此盖满含状态栏的全屏（原先画在播放器页内，
        // 被其顶部 28dp 内边距 + 圆角裁切的面板 Box 挡住，状态栏区域
        // 断掉）。手机形态是 Dialog 窗口的 ModalBottomSheet，提升无
        // 行为变化。投屏逻辑与原 PlayerScreen 内实现一致（0.1.15）。
        if (playerShowMore) {
            val moreSong = playerState.current
            if (moreSong != null) {
                MoreSheet(
                    song = moreSong,
                    vm = vm,
                    hazeState = hazeState,
                    coverColors = playerCoverColors,
                    castActive = playerCastActive,
                    onPlayNext = {
                        vm.playNext(moreSong)
                        android.widget.Toast.makeText(context, context.getString(R.string.player_added_next), android.widget.Toast.LENGTH_SHORT).show()
                        playerShowMore = false
                    },
                    onCast = {
                        playerShowMore = false
                        val activity = context as? FragmentActivity
                        if (activity == null || !showCastChooser(activity)) {
                            android.widget.Toast.makeText(
                                context,
                                context.getString(if (activity == null) R.string.player_cast_unavailable else R.string.player_cast_failed),
                                android.widget.Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                    onDismiss = { playerShowMore = false },
                    docked = pad,
                )
            }
        }
        // 本轮（0127）第 10 条：「我的」是全屏覆盖页（SettingsOverlay），
        // 画在根 Box 最上层（歌曲操作弹窗等 Dialog 窗口仍在它之上，
        // 与原 sheet 时代一致）；进出走淡入 + 轻微纵向滑动（spatial/
        // effects spec 同全应用口径）。采样状态与当前歌曲主题色传进去
        // 做玻璃底色（无当前歌曲时传 null，页内回退实色）。
        // 设置覆盖页（全屏层）：进大表面弹簧 400/0.15 + 透明度
        // tween200，退 exitTween150（进弹簧、出 tween）。
        AnimatedVisibility(
            visible = showSettings,
            // 2026-12-13 第 10 项：手机形态面板自带两档升起动画，
            // 外层只淡入淡出避免双重位移；Pad 保持原滑动。
            enter = if (pad) {
                slideInVertically(TokiMotion.surfaceEnter()) { it / 8 } +
                    fadeIn(TokiMotion.scrimTween())
            } else {
                fadeIn(TokiMotion.scrimTween())
            },
            exit = if (pad) {
                slideOutVertically(TokiMotion.exitTween()) { it / 8 } +
                    fadeOut(TokiMotion.exitTween())
            } else {
                fadeOut(TokiMotion.exitTween())
            },
            label = "settings-overlay",
        ) {
            SettingsOverlay(
                vm, theme, updateTheme,
                onClose = { showSettings = false },
                hazeState = hazeState,
                coverColors = if (playerSong != null) playerCoverColors else null,
                // 本轮（0130）第 5 条：Pad 一级页双列。
                pad = pad,
            )
        }
        // 第 6 项：长按歌曲的底部弹窗；“添加”只列我创建的歌单。
        val songActions by vm.songActions.collectAsState()
        val likedIds by vm.likedIds.collectAsState()
        val myPlaylists by vm.myPlaylists.collectAsState()
        val myProfile by vm.profile.collectAsState()
        if (songActions != null) {
            val ctx = songActions!!
            val createdPlaylists = groupPlaylists(myPlaylists, myProfile?.uid ?: 0L)[PlaylistGroup.Created] ?: emptyList()
            SongActionsSheet(
                context = ctx,
                liked = ctx.song.id in likedIds,
                myPlaylists = createdPlaylists,
                onDismiss = { vm.closeSongActions() },
                onToggleLike = { vm.toggleLike(ctx.song.id) },
                onAddToPlaylist = { pl -> vm.addSongToPlaylist(ctx.song, pl); vm.closeSongActions() },
                onRemoveFromPlaylist = { ctx.playlistId?.let { vm.removeSongFromPlaylist(ctx.song, it) }; vm.closeSongActions() },
                // 本轮（0132）第 12 条：Pad 上停靠居右（同「更多」页形态）。
                docked = pad,
                hazeState = hazeState,
            )
        }
        // 第三轮第 15 项：启动自动检查发现的新版提醒（与设置页手动检查共用 UpdatePrompt）。
        // 启动教程（第 9 项）：新装「欢迎使用」/ 升级「欢迎回到」，
        // 只弹一次（onboardingShownVersion 记当前 versionCode）。
        var onboardingKindState by remember {
            mutableStateOf(
                onboardingKind(
                    hasExistingData = vm.store.firstLoginMs > 0L ||
                        vm.store.cookie.isNotBlank() || vm.store.qqMusicId.isNotBlank(),
                    shownVersion = vm.store.onboardingShownVersion,
                    lastLaunchedVersion = vm.store.lastLaunchedVersionCode,
                    currentVersion = BuildConfig.VERSION_CODE,
                ),
            )
        }
        if (onboardingKindState != OnboardingKind.None) {
            OnboardingOverlay(
                kind = onboardingKindState,
                neteaseEnabled = vm.store.neteaseEnabled,
                qqEnabled = vm.store.qqEnabled,
                lightMode = theme.lightMode,
                onSourceChange = { netease, qq ->
                    vm.store.neteaseEnabled = netease
                    vm.store.qqEnabled = qq
                },
                onLightModeChange = { updateTheme(theme.copy(lightMode = it)) },
                onFinish = {
                    vm.store.onboardingShownVersion = BuildConfig.VERSION_CODE
                    onboardingKindState = OnboardingKind.None
                },
            )
        }
        if (pendingUpdate != null) UpdatePrompt(pendingUpdate!!, currentVersion = vm.versionName, hazeState = hazeState) { pendingUpdate = null }
        // 第五轮第 15 项：更新完首次启动的优化二次确认（清理在 IO 协程里跑，
        // 按钮在清理期间禁用；清理完才记 versionCode，中途被杀下次再问）。
        if (optimizeSnapshot != null) {
            OptimizeSheet(
                snapshot = optimizeSnapshot!!,
                result = optimizeResult,
                cleaning = optimizeCleaning,
                onConfirm = {
                    if (optimizeCleaning) return@OptimizeSheet
                    optimizeCleaning = true
                    optimizeScope.launch {
                        val result = AppOptimizer.clean(context, BuildConfig.VERSION_NAME)
                        optimizeResult = result
                        optimizeCleaning = false
                        vm.store.lastLaunchedVersionCode = BuildConfig.VERSION_CODE
                    }
                },
                onDecline = dismissOptimize,
                onDismiss = dismissOptimize,
                hazeState = hazeState,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalSharedTransitionApi::class)
@Composable
private fun BottomChrome(
    modifier: Modifier = Modifier,
    visible: Boolean,
    navVisible: Boolean,
    pad: Boolean,
    showMiniPlayer: Boolean,
    playerState: com.tokimusic.app.player.PlayerState,
    coverColors: com.tokimusic.app.ui.theme.CoverColors? = null,
    vm: AppViewModel,
    dest: Dest,
    glass: Modifier,
    miniPlayerGlass: Modifier,
    miniTheme: com.tokimusic.app.ui.theme.DetailCoverTheme? = null,
    onOpenPlayer: () -> Unit,
    onMiniProTrigger: () -> Unit,
    onSelect: (Dest) -> Unit,
    onHeight: (Dp) -> Unit,
    // Phase C 第 2 步：sheet progress 读取口（绘制期读，nav 随
    // progress 淡出/下沉）与 nav 胶囊量测高回报（sheet collapsed
    // 锚点定位用）。Pad 分支不用。
    sheetProgress: () -> Float = { 0f },
    onNavHeight: (Dp) -> Unit = {},
) {
    val density = LocalDensity.current
    // 0.1.14 第 12 项：0.1.13 第 26 项的固定槽走偏了——导航栏放在固定
    // 高度的占位槽里，MiniPlayer 被冻住，进二级页底边留空槽。本轮拆掉
    // 固定槽：NavBarSlot 回到 Column 的直接子项（MiniPlayer 之下），
    // 导航栏退出时滑出 + 淡出 + 纵向收缩（布局高度跟着动画走），Column
    // 底锚定，MiniPlayer 平滑滑下去贴底，回来时滑回来；内容区底边距
    // （bottomPadding）由 onHeight 在收缩动画里逐帧跟随，不跳。
    // 0.1.14 第 2 项：底栏偏左的根因也在这个槽——Box 默认 TopStart
    // 对齐，wrap-content 的导航 Row 被顶到左边缘；直接子项走 Column
    // 的 CenterHorizontally，恢复居中。
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(TokiMotion.standard()) { it } + fadeIn(TokiMotion.scrimTween()),
        exit = slideOutVertically(TokiMotion.exitTween()) { it } + fadeOut(TokiMotion.exitTween()),
        modifier = modifier,
    ) {
        if (pad) {
            // 本轮（0130）第 1 条：Pad 底部一行——MiniPlayer 居左（4）、
            // 悬浮底栏居右（6，胶囊在右槽内右对齐），两者同行悬浮、
            // 底边距 16dp（与 MiniPlayer 自带横向 16dp 边距同口径）。
            // 二级页（navVisible = false）时 MiniPlayer 独占整行——与
            // 手机版二级页 MiniPlayer 满宽贴底的口径一致；无当前歌曲
            // 时只剩右对齐的底栏。高度仍经 onHeight 回报，内容区底
            // 边距跟随（与手机版同一机制）。
            Column(
                Modifier
                    .fillMaxWidth()
                    .onSizeChanged { onHeight(with(density) { it.height.toDp() }) }
                    .navigationBarsPadding()
                    .padding(bottom = 16.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (showMiniPlayer) {
                        Box(Modifier.weight(if (navVisible) 4f else 1f)) {
                            MiniPlayer(playerState, vm, onOpenPlayer, glass = miniPlayerGlass, coverColors = coverColors, onProTrigger = onMiniProTrigger, theme = miniTheme)
                        }
                    }
                    if (navVisible) {
                        Box(Modifier.weight(if (showMiniPlayer) 6f else 1f)) {
                            Box(Modifier.align(Alignment.CenterEnd)) {
                                NavCapsuleRow(dest, glass, onSelect)
                            }
                        }
                    }
                }
            }
        } else {
        // 0.1.18 第 23 项：MiniPlayer 是最底元素时（子页无底栏、宽屏走
        // rail），它距底边要与距右边相等——右边距是 MiniPlayer 自带的
        // 16dp 横向 padding，所以这种放置下底 padding 用 16dp；主页有
        // 底栏时保持 tokiSpace("sm")（8dp，那是底栏自己的底边距）。
        // 改前：子页放置底 8dp vs 右 16dp，不等。两值间用 spatial spec
        // 动画过渡，与底栏槽的伸缩同行，不跳。玻璃开/关都成立（这段
        // padding 与玻璃无关）。系统导航栏 inset 在 navigationBarsPadding
        // 里，两态一致，不归 app 控制。
        val miniPlayerAtBottom = !navVisible
        val chromeBottomPad by animateDpAsState(
            targetValue = if (miniPlayerAtBottom) 16.dp else tokiSpace("sm"),
            animationSpec = TokiMotion.standard(),
            label = "chromeBottomPad",
        )
        Column(
            Modifier
                .fillMaxWidth()
                .onSizeChanged { onHeight(with(density) { it.height.toDp() }) }
                .navigationBarsPadding()
                .padding(bottom = chromeBottomPad),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(tokiSpace("sm")),
        ) {
            // Phase C 第 2 步：手机 MiniPlayer 本体改归 PlayerSheet
            // （collapsed 内容层），这里只留等高 70dp 占位——内容
            // bottomPadding 与 nav 位置与 sheet 化前完全一致，sheet
            // 的 collapsed 矩形正好盖住这块占位。显隐动画口径同旧
            // MiniPlayer（有歌滑入、无歌滑出）。
            AnimatedVisibility(
                visible = showMiniPlayer,
                enter = slideInVertically(TokiMotion.standard()) { it } + fadeIn(TokiMotion.scrimTween()),
                exit = slideOutVertically(TokiMotion.exitTween()) { it } + fadeOut(TokiMotion.exitTween()),
                label = "miniPlayerPlaceholder",
            ) {
                Spacer(Modifier.fillMaxWidth().height(70.dp))
            }
            NavBarSlot(
                navVisible = navVisible,
                dest = dest,
                glass = glass,
                onSelect = onSelect,
                sheetProgress = sheetProgress,
                onNavHeight = onNavHeight,
            )
        }
        }
    }
}

/**
 * 底部导航栏（2 tab 胶囊 + 搜索圆钮）——单独抽成顶层 composable，
 * 否则在 BottomChrome 的 Box 里调 AnimatedVisibility 会撞 ColumnScope
 * 的 DSL 作用域限制（编译失败）。0.1.14 第 12 项：显隐动画加纵向
 * 展开 / 收缩（布局高度跟着动画走），退出时导航栏滑出 + 淡出 +
 * 收缩，底锚定的 Column 收短，MiniPlayer 平滑滑下去贴底；进入时
 * 反向滑回来。0.1.13 第 26 项的固定槽已拆，不再需要 onNavHeightPx。
 * 0.1.21 第 1 项：恢复独立搜索圆钮（0.1.20 第 11 项曾把搜索并进
 * 胶囊第三 tab 并删掉圆钮）；圆钮打开 Dest.Search 独立页。
 */
@Composable
private fun NavBarSlot(
    navVisible: Boolean,
    dest: Dest,
    glass: Modifier,
    onSelect: (Dest) -> Unit,
    sheetProgress: () -> Float = { 0f },
    onNavHeight: (Dp) -> Unit = {},
) {
    val density = LocalDensity.current
    // Phase C 第 2 步：sheet 展开过程中 nav 随 progress 淡出并
    // 下沉 24dp（纯函数，绘制期读时钟）；量测高回报根层给 sheet
    // 定位 collapsed 矩形（根层只增不减缓存，收缩动画的中间值
    // 不污染锚点）。
    Box(
        Modifier
            .graphicsLayer {
                val p = sheetProgress()
                alpha = 1f - p
                translationY = 24.dp.toPx() * p
            }
            .onSizeChanged { onNavHeight(with(density) { it.height.toDp() }) },
    ) {
        AnimatedVisibility(
            visible = navVisible,
            enter = slideInVertically(TokiMotion.standard()) { it } + fadeIn(TokiMotion.scrimTween()) + expandVertically(TokiMotion.standard()),
            exit = slideOutVertically(TokiMotion.exitTween()) { it } + fadeOut(TokiMotion.exitTween()) + shrinkVertically(TokiMotion.exitTween()),
        ) {
            NavCapsuleRow(dest, glass, onSelect)
        }
    }
}

/**
 * 悬浮底栏本体：三项玻璃胶囊（主页/探索/媒体库）+ 独立搜索圆钮
 * （2026-12-11 用户定调：底栏不需要个人页——「我的」点头像触发；
 * 搜索恢复独立按钮）。手机版经 [NavBarSlot] 底部居中；Pad 版放
 * 底部行右槽右对齐。搜索圆钮玻璃与胶囊同一 modifier（全局统一
 * 配方），搜索页时圆钮显选中 pill 底、胶囊指示器淡出。
 */
@Composable
private fun NavCapsuleRow(
    dest: Dest,
    glass: Modifier,
    onSelect: (Dest) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        FloatingNavBar(dest, onSelect, glass = glass)
        Spacer(Modifier.width(8.dp))
        com.tokimusic.app.ui.components.TokiSideActionButton(
            icon = Icons.Rounded.Search,
            contentDescription = stringResource(R.string.nav_search),
            onClick = { onSelect(Dest.Search) },
            glass = glass,
            selected = dest == Dest.Search,
        )
    }
}
