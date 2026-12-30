package com.tokimusic.app.ui.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import com.tokimusic.app.ui.pressDim
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import com.tokimusic.app.ui.components.OverflowFadeRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.produceState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.tokimusic.app.data.AppStrings
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.tokimusic.app.R
import com.tokimusic.app.data.model.MusicSource
import com.tokimusic.app.data.model.Playlist
import com.tokimusic.app.data.model.Song
import com.tokimusic.app.ui.AppViewModel
import com.tokimusic.app.ui.AuthState
import com.tokimusic.app.ui.GridCellBounds
import com.tokimusic.app.ui.gridCellWidthDp
import com.tokimusic.app.ui.homeRecommendGridHeightDp
import com.tokimusic.app.ui.homeRecommendPlaylistVisibleCount
import com.tokimusic.app.ui.theme.FredokaFamily
import com.tokimusic.app.ui.theme.LocalReduceMotion
import com.tokimusic.app.ui.theme.TokiMotion
import com.tokimusic.app.ui.theme.fontFamilyForText
import com.tokimusic.app.ui.components.PlaylistCard
import com.tokimusic.app.ui.components.SongRow
import com.tokimusic.app.ui.components.SourceBadge
import com.tokimusic.app.ui.components.resolveArtistTapAt
import com.tokimusic.app.ui.theme.tokiPageColor
import com.tokimusic.app.ui.theme.tokiGlassFade
import com.tokimusic.app.ui.components.TokiText
import com.tokimusic.app.ui.components.DiscoveryArtwork
import com.tokimusic.app.ui.theme.LocalDarkTheme
import com.tokimusic.app.ui.theme.detailCoverThemeFor
import com.tokimusic.app.ui.theme.rememberCoverColors

/**
 * Home, rebuilt from the reference: a large in-content title with the avatar at
 * the top right, a capsule search, tall recommendation cards （每日推荐 / 私人雷达）,
 * recommended playlists and new songs. Every
 * section is fed by the NetEase API service — no Demo data: login-gated
 * sections ask the user to sign in, and a dead service shows an error + retry.
 * The pinned overlay title is hidden on this page (see TokiMusicApp).
 * （本轮 0127 第 17 条：主页「最近播放」横排已删除，资料库的最近播放不动。）
 *
 * Sixth round, batch 2: dual-source display + Home rearrangement —
 * order 每日推荐 → 推荐歌单 3 行 → 推荐新歌（0.1.18
 * 第 13 项：排行榜分区已从主页删除）；推荐歌单 3 行横向网格（网易云 +
 * QQ 同一网格，卡片带源角标）；推荐新歌 0.1.19 第 1 项起分网易云 / QQ
 * 两个板块，每块 3 行横向网格，来源 icon 在歌名之后；下拉刷新
 * （PullToRefreshBox）与冷启动共用 loadHome；
 * 两源都关时只留本地音乐区（MediaStore 扫描 + 本地播放）。
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun HomeScreen(
    vm: AppViewModel,
    topPadding: Dp,
    bottomPadding: Dp,
    hazeState: dev.chrisbanes.haze.HazeState,
    onOpenLogin: () -> Unit,
    onOpenPlaylist: (Long) -> Unit,
    onOpenMix: () -> Unit,
    onOpenPlayer: (Rect?) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenExplore: () -> Unit,
    onOpenLocalLibrary: () -> Unit,
    // 本轮（0144）T3：根层共享转场作用域（TokiMusicApp 传入）——推荐
    // Round 3 item 12: song-row artist names open the artist page.
    onOpenArtist: (Long) -> Unit = {},
    // 0.1.15 第 2 项：QQ 歌曲的歌手按 mid 进 QQ 歌手页。
    onOpenQqArtist: (String) -> Unit = {},
    // 本轮（0130）第 2 条：Pad 时推荐块改固定卡宽（四块一排全放下
    // 的尺寸），不再随权重撑满行宽。
    pad: Boolean = false,
) {
    val home by vm.home.collectAsState()
    val authState by vm.authState.collectAsState()
    val accountProfile by vm.profile.collectAsState()
    val qqAuthState by vm.qqAuthState.collectAsState()
    val qqLoginAccepted by vm.qqLoginAccepted.collectAsState()
    val playLogGeneration by vm.player.playEventLog.changeCount.collectAsState()
    var hasUsedSource by remember { mutableStateOf(vm.store.homeSourceUsed || vm.store.firstLoginMs > 0L) }
    val hasPlaybackHistory by produceState<Boolean?>(initialValue = null, key1 = playLogGeneration) {
        value = withContext(Dispatchers.IO) { runCatching { vm.player.playEventLog.hasPlaybackHistory() }.getOrNull() }
    }
    LaunchedEffect(hasPlaybackHistory, authState, qqAuthState, qqLoginAccepted) {
        if (hasPlaybackHistory == true || authState == AuthState.LoggedIn ||
            qqAuthState == AuthState.LoggedIn || qqLoginAccepted) {
            hasUsedSource = true
            vm.store.homeSourceUsed = true
        }
    }
    val neteaseEnabled by vm.neteaseEnabled.collectAsState()
    val qqEnabled by vm.qqEnabled.collectAsState()
    val officialQq by vm.officialQqRecommendations.state.collectAsState()
    val officialDaily = officialQq.tracks.takeIf { qqEnabled && officialQq.configured }.orEmpty()
    var showOfficialDaily by remember { mutableStateOf(false) }
    LaunchedEffect(qqEnabled, officialQq.configured) {
        if (qqEnabled && officialQq.configured) vm.officialQqRecommendations.refresh()
        else showOfficialDaily = false
    }

    // 0.1.21：算法推荐分区与开关已撤除（画像改为常开基础设施，在
    // VM 的 loadHome 里直接重排推荐流），主页不再有独立推荐区。
    val localTracks by vm.localTracks.collectAsState()
    // 本轮（0124）第 19 项：徽标显示条件从「双源都开」放宽为「≥2 个在线源开启」。
    val bothEnabled = listOf(neteaseEnabled, qqEnabled).count { it } >= 2
    val reduceMotion = LocalReduceMotion.current
    var entered by remember { mutableStateOf(false) }
    // 进场淡入：透明度 tween200（Cirro 位移弹簧/透明度 tween 分工）。
    val enterAlpha by animateFloatAsState(if (entered) 1f else 0f, animationSpec = TokiMotion.fade(), label = "homeEnter")
    LaunchedEffect(Unit) { entered = true }
    // 本轮（0124）第 23 项：主页推荐块顺序（LazyColumn 作用域不是
    // Composable，状态必须提到这里）。
    var blockOrder by remember { mutableStateOf(HomeBlockOrder.apply(vm.store.homeBlockOrder)) }
    // 2026-12-11 第 5 项：回顾与 QQ 每日/雷达也算内容——此前漏了，
    // 只剩回顾有数据时加载/错误态会整页提前返回、回顾区被挡住。
    // 大改版 Phase A：推荐歌单/推荐新歌已迁探索页，主页内容判定
    // 只看主页自己的区块（四板块 / Mix / 音乐回忆 / 本地模式）。
    val publicSongs = publicRecommendationSongs(neteaseEnabled, home.loggedIn, authState, home.newSongs)
    val showDaily = neteaseEnabled && home.loggedIn && home.daily.isNotEmpty()
    val dailySongs = if (showDaily) home.daily else publicSongs
    val showRadar = privateRadarVisible(neteaseEnabled, home.localMode, accountProfile?.uid)
    val radarTracks = visiblePrivateRadarTracks(
        neteaseEnabled, home.localMode, accountProfile?.uid, home.radarAccountUid, home.radar,
    )
    val radarLoading = home.radarLoading && home.radarAccountUid == accountProfile?.uid
    val showQqDaily = qqEnabled && (officialDaily.isNotEmpty() || home.qqDaily.isNotEmpty())
    val showQqRadar = qqEnabled && home.qqRadar.isNotEmpty()
    val visibleBlocks = HomeBlockOrder.visible(
        blockOrder, dailySongs.isNotEmpty(), showRadar, showQqDaily, showQqRadar,
    )
    val mixHasSongs = home.favoriteMix.songs.isNotEmpty()
    val months = remember(home.retrospectives) { home.retrospectives.filter { it.second.isNotEmpty() }.sortedByDescending { it.first } }
    val hasContent = home.localMode || visibleBlocks.isNotEmpty() || mixHasSongs || months.isNotEmpty()
    val pullState = rememberPullToRefreshState()
    // Sixth round, batch 2, item 20: local-mode audio permission + scan.
    // The launcher lives here (not in the section) because the local song
    // rows are LazyColumn items, not a nested composable.
    val context = LocalContext.current
    val legacyPackage = "com.tokimusic.app"
    val oldApp = remember(context) { context.packageManager.getLaunchIntentForPackage(legacyPackage) }
    var showMigrationNotice by remember(context, oldApp) {
        mutableStateOf(context.packageName == "com.tokimusic.android" &&
            oldApp != null && !vm.store.legacyMigrationNoticeDismissed)
    }
    val audioPermission = if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_AUDIO
        else Manifest.permission.READ_EXTERNAL_STORAGE
    var hasLocalPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val localPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasLocalPermission = granted
        if (granted) vm.scanLocalSongs()
    }
    LaunchedEffect(home.localMode, hasLocalPermission) {
        if (home.localMode && hasLocalPermission) vm.scanLocalSongs()
    }
    // Sixth round, batch 2, item 34: pull-to-refresh shares loadHome with
    // cold start; the indicator only shows on a user pull (home.loading
    // is the cold-start spinner, home.isPullRefreshing is the pull one).
    PullToRefreshBox(
        isRefreshing = home.isPullRefreshing,
        onRefresh = { vm.refreshHome() },
        state = pullState,
        modifier = Modifier.fillMaxSize(),
    ) {
    // 第三轮第 14 项：列表上下边缘 32dp 淡出（内容滑到悬浮标题 / 底栏
    // 下方时柔和消失，与歌单详情同款；淡出层不处理触摸，不挡滚动）。
    Box(Modifier.fillMaxSize()) {
    // 本轮（0124）第 1 项：自研回弹已移除，列表回到平台默认 overscroll
    // （主页顶部仍有下拉刷新 PullToRefreshBox，互不影响）。
    LazyColumn(
        Modifier.fillMaxSize().graphicsLayer { alpha = if (reduceMotion) 1f else enterAlpha },
        contentPadding = PaddingValues(top = topPadding + 8.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 2026-12-11：五页固定悬浮标题——主页标题即顶栏固定 chip
        // 「TokiMusic」，页内 44sp 大标题撤除不双标题。
        if (showMigrationNotice) {
            item(key = "legacy-migration-notice") {
                Card(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                ) {
                    Column(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TokiText(stringResource(R.string.home_legacy_migration_title), style = MaterialTheme.typography.titleMedium)
                        TokiText(
                            stringResource(R.string.home_legacy_migration_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            FilledTonalButton(onClick = {
                                oldApp?.let { runCatching { context.startActivity(it) } }
                            }) { TokiText(stringResource(R.string.home_legacy_migration_open)) }
                            FilledTonalButton(onClick = {
                                vm.store.legacyMigrationNoticeDismissed = true
                                showMigrationNotice = false
                            }) { TokiText(stringResource(android.R.string.ok)) }
                        }
                    }
                }
            }
        }
        item(key = "home-greeting") {
            val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
            val greet = stringResource(when (hour) {
                in 5..10 -> R.string.home_greeting_morning
                in 11..16 -> R.string.home_greeting_afternoon
                else -> R.string.home_greeting_evening
            })
            val name = accountProfile?.nickname?.takeIf { !home.localMode && home.loggedIn && authState == AuthState.LoggedIn && it.isNotBlank() }
            TokiText(if (name == null) greet else stringResource(R.string.home_greeting_named, greet, name),
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        val localHeroMode = home.localMode || (!neteaseEnabled && !qqEnabled)
        val primaryMode = homeHeroMode(localHeroMode, hasLocalPermission, home.localSongs.isNotEmpty(), hasContent)
        val showSourceLogin = shouldShowHomeSourceLogin(
            neteaseEnabled = neteaseEnabled,
            localMode = localHeroMode,
            loginRequired = !home.loggedIn && (authState == AuthState.LoggedOut || authState == AuthState.Expired),
            usedSource = hasUsedSource || qqLoginAccepted || qqAuthState == AuthState.LoggedIn,
            playbackHistory = hasPlaybackHistory,
        )
        if (primaryMode != HomeHeroMode.None || showSourceLogin) {
            item(key = "home-primary-hero") {
                HomePrimaryArea(
                    pad = pad,
                    localMode = localHeroMode,
                    mode = primaryMode,
                    onRequestPermission = { localPermissionLauncher.launch(audioPermission) },
                    onRescan = { vm.scanLocalSongs() },
                    onOpenLocalLibrary = onOpenLocalLibrary,
                    onOpenLogin = onOpenLogin,
                    showNeteaseLogin = showSourceLogin,
                )
            }
        }
        if (home.loading && !hasContent) {
            item {
                Box(Modifier.fillMaxWidth().padding(vertical = 48.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            item(key = "home-mix-hero") { HomeMixHero(home.favoriteMix.songs, onOpenMix) }
            return@LazyColumn
        }
        if (home.error && !hasContent) {
            item {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Rounded.CloudOff, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    TokiText(stringResource(R.string.home_connect_failed_netease), style = MaterialTheme.typography.titleMedium)
                    TokiText(
                        stringResource(R.string.common_check_network_retry),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FilledTonalButton(onClick = { vm.refreshHome() }, Modifier.height(56.dp)) { TokiText(stringResource(R.string.common_retry)) }
                }
            }
            item(key = "home-mix-hero") { HomeMixHero(home.favoriteMix.songs, onOpenMix) }
            return@LazyColumn
        }
        // Sixth round, batch 2, item 20: both network sources off → only
        // the local player remains (scan + play on-device files).
        if (home.localMode) {
            // A local-only Mix uses the same filtered local listening history.
            item(key = "home-mix-hero") { HomeMixHero(home.favoriteMix.songs, onOpenMix) }
            // In local-only mode the feed contains actual local files, not source recommendations.
            items(home.localSongs, key = { "offline:${it.id}" }) { song ->
                SongRow(song) {
                    val index = home.localSongs.indexOf(song)
                    if (index >= 0) vm.play(home.localSongs, index)
                }
            }
            return@LazyColumn
        }
        if (!home.localMode && visibleBlocks.isNotEmpty()) {
            item(key = "home-recommendations") {
                ReorderableRecommendationRow(
                    keys = visibleBlocks,
                    pad = pad,
                    onOrderCommitted = { newVisibleOrder ->
                        val merged = HomeBlockOrder.mergeVisible(blockOrder, newVisibleOrder)
                        blockOrder = merged
                        vm.store.homeBlockOrder = HomeBlockOrder.serialize(merged)
                    },
                ) { key ->
                    when (key) {
                        HomeBlockOrder.DAILY -> RecommendCard(
                            title = stringResource(if (showDaily) R.string.home_daily else R.string.home_public_recommend),
                            songs = dailySongs,
                            canOpen = true,
                            onLogin = onOpenLogin,
                            onOpen = { onOpenPlaylist(if (showDaily) -1L else PUBLIC_RECOMMEND_PLAYLIST_ID) },
                            hazeState = hazeState,
                            showSourceBadge = bothEnabled,
                            compact = false,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        HomeBlockOrder.RADAR -> RecommendCard(
                            title = stringResource(R.string.home_radar),
                            songs = radarTracks,
                            metadataSubtitle = when {
                                radarTracks.isEmpty() && radarLoading -> stringResource(R.string.common_loading)
                                radarTracks.isEmpty() -> stringResource(R.string.home_radar_unavailable)
                                home.radarStale -> stringResource(R.string.home_radar_stale)
                                else -> null
                            },
                            canOpen = true,
                            onLogin = onOpenLogin,
                            onOpen = {
                                if (radarTracks.isNotEmpty()) onOpenPlaylist(PRIVATE_RADAR_VIRTUAL_ID)
                                else if (!radarLoading) vm.refreshHome()
                            },
                            hazeState = hazeState,
                            showSourceBadge = bothEnabled,
                            compact = false,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        HomeBlockOrder.QQ_DAILY -> RecommendCard(
                            title = "Daily 30",
                            // Official metadata has no artwork or local playable item in its schema.
                            songs = if (officialDaily.isNotEmpty()) emptyList() else home.qqDaily,
                            metadataSubtitle = officialDaily.takeIf { it.isNotEmpty() }?.let {
                                stringResource(if (officialQq.loading || officialQq.problem != null) R.string.qq_official_card_stale else R.string.qq_official_card_caption, it.size)
                            },
                            canOpen = true,
                            onLogin = onOpenLogin,
                            onOpen = { if (officialDaily.isNotEmpty()) showOfficialDaily = true else onOpenPlaylist(-3L) },
                            hazeState = hazeState,
                            showSourceBadge = true,
                            source = MusicSource.QQ,
                            compact = false,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        else -> RecommendCard(
                            title = "For You",
                            songs = home.qqRadar,
                            canOpen = true,
                            onLogin = onOpenLogin,
                            onOpen = { onOpenPlaylist(-4L) },
                            hazeState = hazeState,
                            showSourceBadge = true,
                            source = MusicSource.QQ,
                            compact = false,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
        item(key = "home-mix-hero") {
            HomeMixHero(home.favoriteMix.songs, onOpenMix)
        }
        // 本轮（0127）第 17 条：主页「最近播放」区已整段删除（原 0124
        // 第 22 项的本机 PlayEventLog 横排卡）。资料库「歌曲」页的
        // 最近播放是另一套（MineUiState.recent + 资料库自己的列表），
        // 不受影响；回顾区（同为 PlayEventLog 数据）保留。
        // 每个有记录的月份各用一张封面卡，点开进入月度回忆歌单。
        musicMemoryItems(months, onOpenPlaylist, pad)

    }
        Box(
            Modifier.fillMaxWidth().height(32.dp).align(Alignment.TopCenter).background(
                Brush.verticalGradient(listOf(tokiPageColor(), Color.Transparent)),
            ),
        )
        Box(
            Modifier.fillMaxWidth().height(32.dp).align(Alignment.BottomCenter).background(
                Brush.verticalGradient(listOf(Color.Transparent, tokiPageColor())),
            ),
        )
    }
    }
    if (showOfficialDaily && officialDaily.isNotEmpty() && qqEnabled) {
        QqOfficialDailyDialog(officialDaily, officialQq.problem != null || officialQq.loading, onDismiss = { showOfficialDaily = false })
    }
}


@Composable
private fun HomePrimaryArea(
    pad: Boolean,
    localMode: Boolean,
    mode: HomeHeroMode,
    onRequestPermission: () -> Unit,
    onRescan: () -> Unit,
    onOpenLocalLibrary: () -> Unit,
    onOpenLogin: () -> Unit,
    showNeteaseLogin: Boolean,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val action = when (mode) {
            HomeHeroMode.GrantAudio -> Triple(R.string.home_local_grant, R.string.home_hero_grant_hint, onRequestPermission)
            HomeHeroMode.ScanLocal -> Triple(R.string.home_local_rescan, R.string.home_local_empty, onRescan)
            HomeHeroMode.OpenLibrary -> Triple(R.string.home_local_music, R.string.home_hero_library_hint, onOpenLocalLibrary)
            HomeHeroMode.None -> null
        }
        if (action != null) {
            val title = stringResource(action.first)
            HomeHero(
                eyebrow = stringResource(R.string.home_hero_device),
                title = title,
                detail = stringResource(action.second),
                cover = null,
                pad = pad,
                coverLabel = title,
                onCoverClick = action.third,
            )
        }
        if (showNeteaseLogin && !localMode) {
            HomeLoginCard(onOpenLogin)
        }
    }
}

/** A single genuine login action, preserving the existing NetEase authorization entry. */
@Composable
private fun HomeLoginCard(onLogin: () -> Unit) {
    Card(
        onClick = onLogin,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    ) {
        Box(Modifier.fillMaxWidth().heightIn(min = 144.dp).padding(24.dp)) {
            TokiText(
                stringResource(R.string.home_login_cta),
                modifier = Modifier.align(Alignment.CenterStart).padding(end = 40.dp),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Icon(
                Icons.Rounded.NorthEast, contentDescription = null,
                modifier = Modifier.align(Alignment.TopEnd).size(28.dp),
            )
        }
    }
}

/** The existing locally generated Mix opens its existing frequent/liked content, not a new fake feed. */
@Composable
private fun HomeMixHero(songs: List<Song>, onOpen: () -> Unit) {
    val song = songs.firstOrNull()
    val artworkUrls = songs.take(3).map { it.picUrl }
    val coverRadius = mixCoverRadiusDp(artworkUrls)
    val palette = detailCoverThemeFor(rememberCoverColors(song?.id ?: 0L, song?.picUrl.orEmpty()), lightMode = !LocalDarkTheme.current)
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        shape = coverRadius?.let { RoundedCornerShape(it.dp) } ?: RoundedCornerShape(percent = 50),
        colors = CardDefaults.cardColors(containerColor = palette.containerStrong, contentColor = palette.onContainer)) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(Modifier.weight(1f)) {
                    TokiText(stringResource(R.string.home_your_mix), style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold, color = palette.onContainer)
                    TokiText(if (songs.isEmpty()) stringResource(R.string.home_mix_preparing) else stringResource(R.string.common_song_count, songs.size), style = MaterialTheme.typography.bodyMedium,
                        color = palette.onContainer.copy(alpha = .78f))
                }
                Box(Modifier.size(68.dp).clip(RoundedCornerShape(percent = 50)).background(palette.accent),
                    contentAlignment = Alignment.Center) {
                    Icon(Icons.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(32.dp), tint = palette.accentOn)
                }
            }
            // Real artwork from this Mix; no placeholder recommendations or synthetic songs.
            if (coverRadius != null) {
                Row(Modifier.fillMaxWidth().height(126.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    songs.take(3).forEach { track ->
                        DiscoveryArtwork(track.picUrl, Modifier.weight(1f).fillMaxSize(), palette.onContainer)
                    }
                }
            }
        }
    }
}

private fun LazyListScope.musicMemoryItems(
    months: List<Pair<Int, List<Song>>>,
    onOpenPlaylist: (Long) -> Unit,
    pad: Boolean,
) {
    if (months.isEmpty()) return
    item(key = "music-memory") {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            TokiText(
                stringResource(R.string.home_music_memory),
                Modifier.padding(horizontal = 24.dp),
                style = MaterialTheme.typography.titleLarge,
            )
            OverflowFadeRow(
                contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(months, key = { it.first }) { (monthKey, tracks) ->
                    RetrospectiveCard(monthKey, tracks, pad, playlistKnownDuration(tracks)) {
                        onOpenPlaylist(com.tokimusic.app.player.Retrospective.playlistId(monthKey))
                    }
                }
            }

        }
    }
}

/** 推荐新歌分源小标题（0.1.19 第 1 项；0.1.20 第 3 项改英文原名
 * "Netease Music" / "QQ Music"）。 */
@Composable
internal fun NewSongsSourceLabel(text: String) {
    TokiText(
        text,
        Modifier.padding(horizontal = 24.dp),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

/** New songs share a source heading; individual rows do not repeat its icon. */
@Composable
internal fun NewSongsGrid(songs: List<Song>, vm: AppViewModel, onOpenArtist: (Long) -> Unit, onOpenQqArtist: (String) -> Unit = {}) {
    // 0.1.15 第 2 项：QQ 新歌的歌手名按 mid 进 QQ 歌手页（按行所在
    // 列表分流——0.1.19 起每块是单源列表，逻辑不变）。
    // 0127 第 9 条：播放上下文文案在组合作用域先解析（点击 lambda 里不能调 stringResource）。
    val recommendPlayContext = stringResource(R.string.home_recommend_songs)
    // 本轮（0132）第 10 条：行宽走全局行格钳制（280–520dp）——手机
    // 内容宽 352 时钳制结果就是整幅 352（与旧 screenWidth − 48 一致），
    // Pad 上每列收窄成多列横排，不再一首歌占满整屏宽。
    val rowWidthDp = gridCellWidthDp(
        (LocalConfiguration.current.screenWidthDp - 48).toFloat(),
        GridCellBounds.ROW_MIN_DP,
        GridCellBounds.ROW_MAX_DP,
    )
    LazyHorizontalGrid(
        // 本轮（0124）第 12 项：单源改 3 行（原 5 行；行高同口径：
        // (372 − 4×8) / 5 = 68/行 → 3 行 = 3×68 + 2×8 = 220dp）。
        rows = GridCells.Fixed(3),
        modifier = Modifier.fillMaxWidth().height(220.dp),
        contentPadding = PaddingValues(horizontal = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 单源列表内 id 唯一（网易云真实 id / QQ 合成 id 各自不重复），key 用下标保险。
        items(count = songs.size, key = { it }) { index ->
            val song = songs[index]
            Box(Modifier.width(rowWidthDp.dp)) {
                SongRow(
                    song,
                    onOpenArtistAt = { artistIndex -> resolveArtistTapAt(song, artistIndex, onOpenArtist, onOpenQqArtist) },
                    onLongPress = { vm.openSongActions(it) },
                    horizontalPadding = 0.dp,
                ) { vm.play(songs, index, recommendPlayContext) }
            }
        }
    }
}

/** Tall recommendation card: cover art full-bleed with a scrim, label + artists at the bottom.
 *
 * 第二轮第 7 项：圆角 28dp → 20dp；标题与介绍文字读封面取色自适应
 * （亮封面深字、暗封面白字）；文字背景用淡出的模糊层（底部渐进磨砂，
 * 与底栏同配方），黑罩只留少量兜底；图片仍全幅铺满。
 */
@Composable
private fun RecommendCard(
    title: String,
    songs: List<Song>,
    canOpen: Boolean,
    onLogin: () -> Unit,
    onOpen: () -> Unit,
    hazeState: dev.chrisbanes.haze.HazeState,
    showSourceBadge: Boolean = false,
    // 大排查 B2：徽标按卡片来源画——QQ 每日/雷达传 QQ，之前这里写死
    // 网易云，QQ 卡片顶着网易云徽标。
    source: MusicSource = MusicSource.NETEASE,
    // 2026-12-11 第 4 项：手机四块一行时的紧凑版式——内边距、字号、
    // 徽标与底部淡出高按窄卡等比收小，标题一行、歌手行一行省略。
    compact: Boolean = false,
    modifier: Modifier = Modifier,
    metadataSubtitle: String? = null,
) {
    val hasCover = canOpen && songs.isNotEmpty()
    val coverColors = if (hasCover) com.tokimusic.app.ui.theme.rememberCoverColors(songs.first().id, songs.first().picUrl)
        else null
    val textColor = coverColors?.onCoverText() ?: Color.White
    val dimColor = coverColors?.onCoverTextDim() ?: Color.White.copy(alpha = 0.8f)
    // 0.1.21 第 4 项：玻璃固定开启，模糊只看设备采样能力。
    val blurOn = com.tokimusic.app.ui.theme.TokiBlurCapability.canSampleInWindow
    Card(
        onClick = if (canOpen) onOpen else onLogin,
        modifier = modifier.fillMaxWidth().aspectRatio(200f / 260f),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomStart) {
            if (hasCover) {
                AsyncImage(
                    songs.first().picUrl,
                    title,
                    Modifier.matchParentSize(),
                    contentScale = ContentScale.Crop,
                )
                // 淡出的模糊层：只盖底部文字区，自下而上渐弱；玻璃关闭时不画。
                if (blurOn) {
                    Box(
                        Modifier.align(Alignment.BottomStart).fillMaxWidth().height(132.dp)
                            .tokiGlassFade(hazeState, fadeFromTop = false, artworkSurface = true),
                    )
                }
                Box(
                    Modifier.matchParentSize().background(
                        // 本轮（0124）第 24 项：有封面主题色时，下半改走
                        // 主题色淡出（每张卡自己的封面色，下缘最浓、
                        // 中部渐隐），压住封面让底部文字读得清；无封面色
                        // 时回退原中性黑 scrim（行为不变）。
                        if (coverColors != null) {
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.5f to Color.Transparent,
                                    1f to com.tokimusic.app.ui.theme.coverBottomFadeColor(
                                        coverColors.top, coverColors.bottom,
                                        lightMode = !com.tokimusic.app.ui.theme.LocalDarkTheme.current,
                                    ),
                                ),
                            )
                        } else {
                            Brush.verticalGradient(
                                if (blurOn) listOf(Color.Transparent, Color.Black.copy(alpha = 0.18f), Color.Black.copy(alpha = 0.32f))
                                else listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.8f)),
                            )
                        },
                    ),
                )
                // 批次 D Pad 3：卡内标题/副文恒居左（原状即
                // BottomStart + 默认 Start，手机/Pad 同；此处显式
                // 写死防后续改动漂移）。
                Column(
                    Modifier.padding(if (compact) 10.dp else 24.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp),
                    horizontalAlignment = Alignment.Start,
                ) {
                    TokiText(
                        title,
                        style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge,
                        color = textColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TokiText(
                        metadataSubtitle ?: artistLine(songs),
                        style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                        color = dimColor,
                        maxLines = if (compact) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Rounded.MusicNote,
                        contentDescription = null,
                        modifier = Modifier.size(if (compact) 32.dp else 56.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    )
                }
                // 批次 D Pad 3：卡内标题/副文恒居左（原状即
                // BottomStart + 默认 Start，手机/Pad 同；此处显式
                // 写死防后续改动漂移）。
                Column(
                    Modifier.padding(if (compact) 10.dp else 24.dp),
                    verticalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 4.dp),
                    horizontalAlignment = Alignment.Start,
                ) {
                    TokiText(
                        title,
                        style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    TokiText(
                        metadataSubtitle ?: stringResource(R.string.home_login_to_view),
                        style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                        maxLines = if (compact) 1 else Int.MAX_VALUE,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            // 第六轮第二批第 21 项：双源都启用时，卡片左上角叠 28dp 源徽标。
            // 0.1.16 第 1 项起徽标底色是品牌色（网易云 #ff5757、QQ #879101），
            // 不再是莫奈色系；来源由 source 参数定（B2）。
            if (showSourceBadge) {
                SourceBadge(source, size = if (compact) 20 else 28, modifier = Modifier.align(Alignment.TopStart).padding(if (compact) 6.dp else 12.dp))
            }
        }
    }
}

internal fun playlistKnownDuration(songs: List<Song>): Long? =
    songs.takeIf { it.isNotEmpty() && it.all { song -> song.durationMs > 0 } }?.sumOf { it.durationMs }

private fun artistLine(songs: List<Song>): String {
    val artists = songs.flatMap { it.artists }.map { it.name }.distinct()
    // 0127 第 9 条：分隔符与「等」后缀随 App 语言（非组合作用域，走 AppStrings）。
    val separator = AppStrings.getOrFallback(R.string.home_artist_separator, "，")
    return if (artists.size > 4) {
        artists.take(4).joinToString(separator) + AppStrings.getOrFallback(R.string.home_more_artists_suffix, "等")
    } else {
        artists.joinToString(separator)
    }
}

/**
 * 本地模式生成卡（0.1.20 第 5 项）：与每日推荐卡同版式（200/260），
 * 无封面图——用主题色渐变兜底，左下标题 + 说明。
 */
@Composable
private fun LocalGeneratedCard(title: String, count: Int, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val palette = com.tokimusic.app.ui.theme.detailCoverThemeFor(
        com.tokimusic.app.ui.theme.CoverColors(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.surfaceContainer),
        lightMode = !com.tokimusic.app.ui.theme.LocalDarkTheme.current)
    com.tokimusic.app.ui.components.RecordPlaylistCard(
        title, count, palette, modifier,
        artwork = { Box(Modifier.fillMaxSize().background(Brush.linearGradient(listOf(palette.accent, palette.container))), contentAlignment = Alignment.Center) {
            Icon(Icons.Rounded.MusicNote, null, tint = palette.onContainer)
        } },
        onOpen = onClick,
    )
}

/** Generated monthly artwork. The date is part of the cover, not a second row title. */
@Composable
private fun RetrospectiveCard(monthKey: Int, tracks: List<Song>, pad: Boolean, duration: Long?, onClick: () -> Unit) {
    val darkTheme = com.tokimusic.app.ui.theme.LocalDarkTheme.current
    val colors = com.tokimusic.app.player.Retrospective.coverColors(monthKey, darkTheme)
    val artworkUrls = remember(tracks) { memoryArtworkUrls(tracks) }
    MemoryFeatureCard(monthCoverTitle(monthKey), colors, tracks.size, onClick,
        description = stringResource(R.string.msg_retrospective_name, com.tokimusic.app.player.Retrospective.monthOf(monthKey)),
        cardWidth = if (pad) 200.dp else 174.dp, duration = duration, artworkUrls = artworkUrls)
}

/**
 * 本轮（0127）第 19 条：推荐歌单的刷新窗口（纯函数，JVM 单测覆盖）。
 * 根因：网易云 personalized 推荐池由服务端按账号周期性生成，同一
 * 请求每次返回同一有序池；客户端原先只取池的前 12 个（limit=12），
 * 所以下拉刷新虽然每次都真发请求，看到的永远是同一组。改为拉满
 * 池（limit=30）后按手动刷新次数滚动窗口：第 rotation 次刷新取
 * 第 rotation 个窗口（步长 = window，对池长取模环绕，窗口可跨
 * 池尾接回池头）；池不大于窗口时原样返回（无更多可刷，如实呈现）。
 */
internal fun <T> rotateRecommendWindow(pool: List<T>, rotation: Int, window: Int): List<T> {
    if (window <= 0 || pool.size <= window) return pool
    val offset = ((rotation.toLong() * window) % pool.size).toInt()
    if (offset == 0) return pool.take(window)
    return (pool.drop(offset) + pool.take(offset)).take(window)
}

/**
 * 本轮（0127）第 19 条：整表滚动（QQ 推荐歌单用，纯函数，JVM 单测
 * 覆盖）——不截断，只按手动刷新次数把列表左旋 rotation × step
 * 位（对表长取模），每次刷新起点不同、内容全保留。
 */
internal fun <T> rotateRecommendList(list: List<T>, rotation: Int, step: Int): List<T> {
    if (list.size <= 1 || step <= 0) return list
    val offset = ((rotation.toLong() * step) % list.size).toInt()
    if (offset == 0) return list
    return list.drop(offset) + list.take(offset)
}

/** 0.1.18 第 14 项：两源推荐歌单 round-robin 交错——网易云、QQ 各取一张轮流排，某源取完后剩下的另一源接在后面；来源仍由卡片上的 SourceBadge 区分。纯函数，JVM 单测覆盖。 */
internal fun interleavePlaylists(first: List<Playlist>, second: List<Playlist>): List<Playlist> {
    if (first.isEmpty()) return second
    if (second.isEmpty()) return first
    val out = ArrayList<Playlist>(first.size + second.size)
    val n = maxOf(first.size, second.size)
    for (i in 0 until n) {
        if (i < first.size) out.add(first[i])
        if (i < second.size) out.add(second[i])
    }
    return out
}

/** Existing Pad width cap and phone two-column card width are retained in one scrollable row. */
internal const val PAD_RECOMMEND_COLUMNS = 4

internal fun recommendCardWidthDp(contentWidthDp: Float, columns: Int, spacingDp: Float = 16f): Float {
    if (columns <= 0) return contentWidthDp
    return (contentWidthDp - (columns - 1) * spacingDp) / columns
}

internal fun homeRecommendationRowCardWidthDp(viewportWidthDp: Float, pad: Boolean): Float {
    val contentWidth = (viewportWidthDp - 48f).coerceAtLeast(1f)
    val width = recommendCardWidthDp(contentWidth, if (pad) PAD_RECOMMEND_COLUMNS else 2)
        .coerceAtLeast(1f)
    return if (pad) width.coerceAtMost(200f) else width
}

/** While history is still being checked, don't briefly flash a login prompt. */
internal fun shouldShowHomeSourceLogin(
    neteaseEnabled: Boolean, localMode: Boolean, loginRequired: Boolean,
    usedSource: Boolean, playbackHistory: Boolean?,
): Boolean = neteaseEnabled && !localMode && loginRequired && !usedSource && playbackHistory == false

/** Horizontally scrollable recommendations, with the existing long-press/persisted ordering. */
@Composable
private fun ReorderableRecommendationRow(
    keys: List<String>,
    pad: Boolean,
    onOrderCommitted: (List<String>) -> Unit,
    cellContent: @Composable (String) -> Unit,
) {
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cellWidth = homeRecommendationRowCardWidthDp(maxWidth.value, pad).dp
        val spacing = 16.dp
        val density = LocalDensity.current
        val stepPx = with(density) { (cellWidth + spacing).toPx() }.coerceAtLeast(1f)
        val edgePx = with(density) { cellWidth.toPx() * 0.5f }
        val stepScrollPx = with(density) { 12.dp.toPx() }
        val direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
        val state = rememberLazyListState()
        val reduceMotion = LocalReduceMotion.current
        val latestCommit by rememberUpdatedState(onOrderCommitted)
        var order by remember { mutableStateOf(keys) }
        var draggingKey by remember { mutableStateOf<String?>(null) }
        var dragOffset by remember { mutableStateOf(0f) }
        LaunchedEffect(keys) {
            if (draggingKey == null) order = keys
            else if (order.toSet() != keys.toSet()) {
                draggingKey = null
                dragOffset = 0f
                order = keys
            }
        }
        val scope = rememberCoroutineScope()
        val shifts = remember { mutableStateMapOf<String, Animatable<Float, androidx.compose.animation.core.AnimationVector1D>>() }
        fun shiftFor(key: String) = shifts.getOrPut(key) { Animatable(0f) }
        fun moveIfNeeded(key: String, delta: Float) {
            if (draggingKey != key) return
            dragOffset += delta
            val index = order.indexOf(key)
            if (index < 0) return
            val target = (index + (dragOffset / stepPx).roundToInt()).coerceIn(0, order.lastIndex)
            if (target == index) return
            val oldOrder = order
            val newOrder = HomeBlockOrder.move(order, index, target)
            for (other in newOrder) {
                if (other == key || reduceMotion) continue
                val oldIndex = oldOrder.indexOf(other)
                val newIndex = newOrder.indexOf(other)
                if (oldIndex >= 0 && oldIndex != newIndex) {
                    val shift = shiftFor(other)
                    scope.launch {
                        shift.snapTo(shift.value + (oldIndex - newIndex) * stepPx)
                        shift.animateTo(0f, TokiMotion.cirroSpring(314, 0f))
                    }
                }
            }
            order = newOrder
            dragOffset -= (target - index) * stepPx
        }
        // Scroll the row during a held drag at either viewport edge, so even
        // the offscreen recommendations remain reachable for reordering.
        LaunchedEffect(draggingKey, state, stepPx) {
            val key = draggingKey ?: return@LaunchedEffect
            while (draggingKey == key) {
                withFrameNanos { }
                val layout = state.layoutInfo
                val item = layout.visibleItemsInfo.firstOrNull { it.key == key } ?: continue
                val center = item.offset + item.size / 2f + dragOffset
                val backwards = center < layout.viewportStartOffset + edgePx
                val forwards = center > layout.viewportEndOffset - edgePx
                val delta = when {
                    backwards -> -stepScrollPx
                    forwards -> stepScrollPx
                    else -> 0f
                }
                if (delta != 0f) {
                    val used = state.scrollBy(delta)
                    if (draggingKey == key) moveIfNeeded(key, used)
                }
            }
        }
        LazyRow(
            state = state,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(spacing),
            userScrollEnabled = draggingKey == null,
        ) {
            items(order, key = { it }) { key ->
                val shift = shiftFor(key)
                val isDragging = draggingKey == key
                Box(
                    Modifier.width(cellWidth)
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer {
                            translationX = direction * if (isDragging) dragOffset else shift.value
                            if (isDragging && !reduceMotion) {
                                scaleX = 1.03f
                                scaleY = 1.03f
                                shadowElevation = 16.dp.toPx()
                            }
                        }
                        .pointerInput(key, stepPx, direction) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    draggingKey = key
                                    dragOffset = 0f
                                },
                                onDragEnd = {
                                    if (draggingKey == key) latestCommit(order)
                                    draggingKey = null
                                    dragOffset = 0f
                                },
                                onDragCancel = {
                                    if (draggingKey == key) latestCommit(order)
                                    draggingKey = null
                                    dragOffset = 0f
                                },
                                onDrag = { change, amount ->
                                    change.consume()
                                    moveIfNeeded(key, amount.x * direction)
                                },
                            )
                        },
                ) { cellContent(key) }
            }
        }
    }
}
