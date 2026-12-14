package com.tokimusic.desktop.ui.screens

import com.tokimusic.desktop.update.APP_VERSION
import com.tokimusic.desktop.update.ChannelRelease
import com.tokimusic.desktop.update.openUpdateDownload
import com.tokimusic.desktop.ui.theme.LocalDesktopMotion
import com.tokimusic.desktop.ui.theme.DesktopMotion

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tokimusic.desktop.AppState
import com.tokimusic.desktop.Page
import com.tokimusic.desktop.platform.chooseDownloadFolder
import com.tokimusic.desktop.ui.components.Avatar
import com.tokimusic.desktop.ui.components.SegmentPosition
import com.tokimusic.desktop.ui.components.SettingsRow
import com.tokimusic.desktop.ui.components.TokiDialog
import com.tokimusic.desktop.ui.components.TokiGlassIconButton
import com.tokimusic.desktop.ui.components.TokiSettingsCard
import com.tokimusic.desktop.ui.components.TokiSwitch
import com.tokimusic.desktop.ui.components.TokiText
import com.tokimusic.desktop.ui.components.TwoDetentSheet
import com.tokimusic.desktop.ui.components.positionOf
import com.tokimusic.desktop.ui.components.rememberCoverColors
import com.tokimusic.desktop.ui.components.segmentedCorners
import com.tokimusic.desktop.ui.layout.LayoutMath
import com.tokimusic.desktop.ui.theme.TokiLogoutRed
import com.tokimusic.desktop.ui.theme.LocalTokiSheetGlass
import com.tokimusic.desktop.ui.theme.TokiDarkSheetTheme
import com.tokimusic.desktop.ui.theme.TokiSheetGlassStyle
import com.tokimusic.desktop.ui.theme.sheetButtonGlassColor
import com.tokimusic.desktop.ui.theme.sheetButtonTheme
import com.tokimusic.desktop.ui.theme.tokiPageColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.awt.Window
import java.io.File
import java.time.LocalDate
import kotlin.math.roundToInt

/** 「我的」二级页（Android SettingsSub；显示名 0127 第 6 条定版）。 */
private enum class SettingsSub(val title: String) {
    General("通用"), Storage("存储"), Personalize("设计"), Audio("音频"),
    Lyrics("歌词"), Achievements("成就"), Account("账号"),
}

/** 源开关 / 退出登录的二次确认（Android SourceConfirm；0148 起三源）。 */
private sealed interface SourceConfirm {
    data class Toggle(val enable: Boolean) : SourceConfirm
    data object Logout : SourceConfirm
    data class QqToggle(val enable: Boolean) : SourceConfirm
    data object QqLogout : SourceConfirm
}

/** 与 windows/build.gradle.kts 的 version 同步（关于 / 检查更新用）。 */

private const val TOKIUI_VERSION = "0.2.0-beta1"

/** Android components/NeteaseBadgeBackground（源图标品牌色 #FF5757）。 */
private val NeteaseBrand = Color(0xFFFF5757)

/** QQ 音乐品牌绿（Android SourceBadge 的 QQ 色口径）。 */
private val QqBrand = Color(0xFF31C27C)

/**
 * 「我的」两档底部面板（批次 B 第 8/9 项 + 批次 D Pad 6）：与
 * 「更多」同一套设计——本体全宽贴窗口底边、内容限宽 720dp 居中、
 * 2/3 + 撑满，黑底低模糊合成、内容恒深色系、按钮/卡片走当前
 * 歌曲封面主题色（无当前歌曲时全局中性深色）。一级页去标题与
 * 关闭钮（关闭走下滑/点手柄/遮罩）；二级页裸排返回 + 标题。
 * 网易云登录只保留头像入口（点头像登录），页内二维码按钮与源行
 * 「登录」已去掉；QQ 登录入口不受影响。
 */
@Composable
fun BoxScope.MinePanelOverlay(state: AppState, owner: Window) {
    val motion = LocalDesktopMotion.current
    var sub by remember { mutableStateOf<SettingsSub?>(null) }
    val shownGroups = remember { mutableSetOf<String>() }
    val listStates = remember { mutableMapOf<SettingsSub?, LazyListState>() }
    var sourceConfirm by remember { mutableStateOf<SourceConfirm?>(null) }
    var algoNotice by remember { mutableStateOf(false) }
    var updateResult by remember { mutableStateOf<String?>(null) }
    var availableUpdate by remember { mutableStateOf<ChannelRelease?>(null) }
    var showLogin by remember { mutableStateOf(false) }
    var showQqLogin by remember { mutableStateOf(false) }
    var achievementSource by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(sub) { if (sub != SettingsSub.Achievements) achievementSource = null }
    // 面板关闭时回到一级（下次打开从「我的」主页开始，与 Android
    // SettingsOverlay 每次打开的初始态一致）。
    LaunchedEffect(state.minePanelOpen) {
        if (!state.minePanelOpen) {
            sub = null
            sourceConfirm = null
            showLogin = false
            showQqLogin = false
        }
    }
    val scope = rememberCoroutineScope()

    val currentSong = state.engine.current
    val coverColors = rememberCoverColors(currentSong?.picUrl ?: "")
    // 批次 B 第 8 项：黑底低模糊 + 恒深色系 + 主题按钮；淡出跟随黑底。
    val sheetBg = Color.Black
    val sheetTheme = sheetButtonTheme(if (currentSong != null) coverColors else null)
    val backdrop = tokiPageColor()

    val open = state.minePanelOpen
    if (open) {
        TokiDarkSheetTheme(
            TokiSheetGlassStyle(
                veilColor = sheetTheme.containerStrong,
                accentColor = sheetTheme.accent,
                accentOnColor = sheetTheme.accentOn,
                contentColor = sheetTheme.onContainer,
                backdrop = backdrop,
            ),
        ) {
        TwoDetentSheet(onDismiss = { state.closeMine() }, contentMaxWidth = 720.dp) {
            Column(Modifier.fillMaxSize()) {
                // 批次 B 第 9 项：一级页去标题与关闭钮；二级页只给
                // 裸排返回按钮 + 标题（无底色/边框/玻璃 chip）。
                if (sub != null) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = {
                            if (sub == SettingsSub.Achievements && achievementSource != null) {
                                achievementSource = null
                            } else {
                                sub = null
                            }
                        }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "返回",
                            )
                        }
                        TokiText(
                            sub!!.title,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (sub == SettingsSub.Account || sub == SettingsSub.Achievements) {
                            SettingsBetaBadge()
                        }
                    }
                }
                Box(Modifier.weight(1f).padding(horizontal = 24.dp)) {
                    val subContent: LazyListScope.(SettingsSub) -> Unit = { target ->
                        when (target) {
                            SettingsSub.General -> generalSection(
                                state,
                                onAlgoNotice = { algoNotice = true },
                                onCheckUpdate = { onDone ->
                                    scope.launch {
                                        val result = com.tokimusic.desktop.update.checkForUpdate()
                                        onDone()
                                        availableUpdate = (result as? com.tokimusic.desktop.update.UpdateCheckResult.UpdateAvailable)?.release
                                        updateResult = when (result) {
                                            is com.tokimusic.desktop.update.UpdateCheckResult.UpdateAvailable ->
                                                "发现新版本 ${result.release.version}"
                                            com.tokimusic.desktop.update.UpdateCheckResult.UpToDate -> "已是最新版本"
                                            com.tokimusic.desktop.update.UpdateCheckResult.Failed -> "检查失败，请稍后重试"
                                        }
                                    }
                                },
                            )
                            SettingsSub.Storage -> storageSection(state, owner)
                            SettingsSub.Personalize -> personalizeSection(state)
                            SettingsSub.Audio -> audioSection(state)
                            SettingsSub.Lyrics -> lyricsSection(state)
                            SettingsSub.Account -> accountSection()
                            SettingsSub.Achievements -> achievementsSection(
                                state,
                                pad = false,
                                detailLabel = achievementSource,
                            ) { achievementSource = it }
                        }
                    }
                    AnimatedContent(
                        targetState = sub,
                        transitionSpec = {
                            if (!motion.enabled) {
                                return@AnimatedContent (EnterTransition.None togetherWith ExitTransition.None).using(null)
                            }
                            if (targetState != null) {
                                (slideInHorizontally(motion.tween(DesktopMotion.NavigationMillis, easing = FastOutSlowInEasing)) { it / 8 } + fadeIn(motion.tween(DesktopMotion.NavigationMillis))) togetherWith
                                    (slideOutHorizontally(motion.tween(DesktopMotion.NavigationMillis, easing = FastOutSlowInEasing)) { -it / 8 } + fadeOut(motion.tween(DesktopMotion.NavigationMillis)))
                            } else {
                                (slideInHorizontally(motion.tween(DesktopMotion.NavigationMillis, easing = FastOutSlowInEasing)) { -it / 8 } + fadeIn(motion.tween(DesktopMotion.NavigationMillis))) togetherWith
                                    (slideOutHorizontally(motion.tween(DesktopMotion.NavigationMillis, easing = FastOutSlowInEasing)) { it / 8 } + fadeOut(motion.tween(DesktopMotion.NavigationMillis)))
                            }
                        },
                        label = "mine-panel-sub-page",
                        modifier = Modifier.fillMaxSize(),
                    ) { targetSub ->
                        val listState = remember(targetSub) { listStates.getOrPut(targetSub) { LazyListState() } }
                        Box(Modifier.fillMaxSize()) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                if (targetSub == null) {
                                    mainAccountSections(state, shownGroups, { sourceConfirm = it }, onLogin = { showLogin = true }, onQqLogin = { showQqLogin = true })
                                    mainEntrySections(shownGroups, selectedSub = null) { sub = it }
                                } else {
                                    subContent(targetSub)
                                }
                            }
                            SettingsColumnFades(listState, sheetBg)
                        }
                    }
                }
            }
        }
        }
    }
    // Dialogs render at the shell root (not inside the panel card) so
    // the overlay dialog covers the whole window, as it did when Mine
    // was a full-screen page.
    sourceConfirm?.let { confirm ->
        SourceConfirmDialog(
            confirm = confirm,
            onDismiss = { sourceConfirm = null },
            onConfirm = {
                when (confirm) {
                    is SourceConfirm.Toggle -> state.neteaseEnabled = confirm.enable
                    SourceConfirm.Logout -> state.logout()
                    is SourceConfirm.QqToggle -> state.qqEnabled = confirm.enable
                    SourceConfirm.QqLogout -> state.qqLogout()
                }
                sourceConfirm = null
            },
        )
    }
    if (algoNotice) {
        TokiDialog(
            icon = Icons.Rounded.Info,
            title = "算法推荐",
            onDismiss = { algoNotice = false },
        ) {
            TokiText("算法推荐暂不可用", style = MaterialTheme.typography.bodyMedium)
        }
    }
    updateResult?.let { result ->
        TokiDialog(
            icon = Icons.Rounded.Info,
            title = "检查更新",
            onDismiss = { updateResult = null; availableUpdate = null },
            confirmText = if (availableUpdate != null) "下载 Windows 安装程序" else null,
            onConfirm = availableUpdate?.let { release ->
                {
                    if (openUpdateDownload(release)) {
                        updateResult = "已在浏览器打开下载。下载完成后请手动运行安装程序。"
                    } else {
                        updateResult = "无法打开浏览器。请在 GitHub 发布页下载对应的 Windows 安装程序。"
                    }
                    availableUpdate = null
                }
            },
        ) {
            TokiText(result, style = MaterialTheme.typography.bodyMedium)
        }
    }
    if (showLogin) {
        LoginDialog(state) { showLogin = false }
    }
    if (showQqLogin) {
        QqLoginDialog(state) { showQqLogin = false }
    }
}

/** 列的上下淡出（Android 口径：仅在能向该方向滚时画 24dp 渐变带）。 */
@Composable
private fun androidx.compose.foundation.layout.BoxScope.SettingsColumnFades(
    listState: LazyListState,
    sheetBg: Color,
) {
    val showTopFade by remember { derivedStateOf { listState.canScrollBackward } }
    if (showTopFade) {
        Box(
            Modifier.fillMaxWidth().height(24.dp).align(Alignment.TopCenter).background(
                Brush.verticalGradient(listOf(sheetBg, Color.Transparent)),
            ),
        )
    }
    val showBottomFade by remember { derivedStateOf { listState.canScrollForward } }
    if (showBottomFade) {
        Box(
            Modifier.fillMaxWidth().height(24.dp).align(Alignment.BottomCenter).background(
                Brush.verticalGradient(listOf(Color.Transparent, sheetBg)),
            ),
        )
    }
}

/**
 * 设置板块的首次淡入上浮（Android settingsGroupEnterModifier 逐字
 * 移植）：180ms 淡入 + 上浮 12dp，最多延迟 60ms；只播
 * 一次（播过的组记进 shown 集，列表重建时直接显示）。
 */
@Composable
private fun settingsGroupEnterModifier(
    key: String,
    index: Int,
    shown: MutableSet<String>,
): Modifier {
    val motion = LocalDesktopMotion.current
    if (!motion.enabled) {
        LaunchedEffect(key) { shown += key }
        return Modifier
    }
    var visible by remember(key) { mutableStateOf(key in shown) }
    LaunchedEffect(key) {
        shown += key
        visible = true
    }
    val density = LocalDensity.current
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = motion.tween(DesktopMotion.SurfaceMillis, delayMillis = (index * 15).coerceAtMost(60)),
        label = "settings-group-alpha",
    )
    val offsetYPx by animateFloatAsState(
        targetValue = if (visible) 0f else with(density) { 12.dp.toPx() },
        animationSpec = motion.tween(DesktopMotion.SurfaceMillis, delayMillis = (index * 15).coerceAtMost(60)),
        label = "settings-group-offset",
    )
    return Modifier.graphicsLayer {
        this.alpha = alpha
        translationY = offsetYPx
    }
}

/** 默认自定义 ID（Android components/defaultCustomId 逐字移植）：
 *  有首次登录时间时 = 该时刻的 yyMMddHH，否则回退 uid。 */
fun defaultCustomId(firstLoginMs: Long, uid: Long, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): String =
    if (firstLoginMs > 0L) {
        java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(firstLoginMs), zone)
            .format(java.time.format.DateTimeFormatter.ofPattern("yyMMddHH", java.util.Locale.US))
    } else {
        uid.toString()
    }

/** 桌面头像选择（AWT 文件对话框）；选中后由调用方拷入数据目录。 */
private fun pickAvatarFile(): File? {
    val dialog = java.awt.FileDialog(null as java.awt.Frame?, "选择头像", java.awt.FileDialog.LOAD)
    dialog.isVisible = true
    val dir = dialog.directory
    val name = dialog.file
    return if (dir != null && name != null) File(dir, name) else null
}

/**
 * 「我的」一级页账号区（Android mainAccountSections 逐值移植）：头像
 * 卡 + 源 logo 行。Pad 居左列（4)，手机与入口区同列按原顺序渲染。
 * 桌面差异：源行只有 NeteaseMusic（Single 分段）；登录过期卡无对应
 * 状态不出现；头像选择走 AWT 文件对话框（Android 是系统图片选择器）。
 */
private fun LazyListScope.mainAccountSections(
    state: AppState,
    shownGroups: MutableSet<String>,
    onRequestConfirm: (SourceConfirm) -> Unit,
    onLogin: () -> Unit,
    onQqLogin: () -> Unit,
) {
    item {
        val motion = LocalDesktopMotion.current
        val profile = state.profile
        var editing by remember { mutableStateOf(false) }
        val chevronRotation by animateFloatAsState(
            targetValue = if (editing) 180f else 0f,
            animationSpec = motion.tween(220),
            label = "editChevron",
        )
        var nameDraft by remember(state.settings.customDisplayName, profile?.nickname) {
            mutableStateOf(state.settings.customDisplayName.ifBlank { profile?.nickname ?: "" })
        }
        var idDraft by remember(state.settings.customUserId, profile?.uid) {
            mutableStateOf(
                if (profile == null) state.settings.customUserId
                else state.settings.customUserId.ifBlank { defaultCustomId(state.settings.firstLoginMs, profile.uid) },
            )
        }
        // 批次 B 第 8 项：头像卡同走面板主题玻璃合成底。
        val avatarSheetGlass = LocalTokiSheetGlass.current
        Card(
            Modifier.fillMaxWidth().padding(horizontal = 4.dp)
                .then(settingsGroupEnterModifier("main-avatar", 0, shownGroups)),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (avatarSheetGlass != null) {
                    sheetButtonGlassColor(avatarSheetGlass.veilColor, avatarSheetGlass.backdrop)
                } else {
                    MaterialTheme.colorScheme.surfaceContainer
                },
                contentColor = avatarSheetGlass?.contentColor ?: MaterialTheme.colorScheme.onSurface,
            ),
        ) {
            Row(Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
                Box {
                    // 头像一圈约 25% 透明度的柔和阴影环（深浅模式同值）。
                    Box(
                        Modifier.shadow(
                            elevation = 6.dp,
                            shape = CircleShape,
                            clip = false,
                            ambientColor = Color.Black.copy(alpha = 0.25f),
                            spotColor = Color.Black.copy(alpha = 0.25f),
                        ),
                    ) {
                        // 网易云登录只保留头像入口：未登录时点头像
                        // 扫码登录（页内二维码按钮/源行登录已去掉）。
                        Box(
                            if (profile == null) {
                                Modifier.clip(CircleShape).clickable { onLogin() }
                            } else {
                                Modifier
                            },
                        ) {
                            Avatar(state.settings.customAvatarPath.ifBlank { profile?.avatarUrl ?: "" }, 64)
                        }
                    }
                    Box(
                        Modifier.align(Alignment.BottomEnd).size(24.dp).clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary)
                            .clickable {
                                val picked = pickAvatarFile()
                                if (picked != null) {
                                    runCatching {
                                        val target = File(state.settings.dataDir, "profile_avatar.jpg")
                                        target.parentFile?.mkdirs()
                                        picked.copyTo(target, overwrite = true)
                                        state.settings.customAvatarPath = target.absolutePath
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Edit,
                            contentDescription = "更换头像",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    TokiText(
                        state.settings.customDisplayName.ifBlank { profile?.nickname ?: "未登录" },
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    if (profile == null) {
                        TokiText(
                            "点击头像扫码登录 NeteaseMusic",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                if (profile != null) {
                    IconButton(onClick = { editing = !editing }) {
                        Icon(
                            Icons.Rounded.KeyboardArrowDown,
                            contentDescription = if (editing) "收起" else "编辑",
                            modifier = Modifier.graphicsLayer { rotationZ = chevronRotation },
                        )
                    }
                }
            }
            AnimatedVisibility(
                visible = editing && profile != null,
                enter = fadeIn(motion.tween(220)) + expandVertically(motion.tween(220)),
                exit = fadeOut(motion.tween(220)) + shrinkVertically(motion.tween(220)),
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        label = { TokiText("User") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = idDraft,
                        onValueChange = { idDraft = it },
                        label = { TokiText("ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End),
                    ) {
                        Button(
                            onClick = {
                                state.settings.customDisplayName = nameDraft.trim()
                                state.settings.customUserId = idDraft.trim()
                                editing = false
                            },
                            Modifier.height(56.dp),
                        ) { TokiText("保存") }
                        OutlinedButton(
                            onClick = {
                                nameDraft = state.settings.customDisplayName.ifBlank { profile?.nickname ?: "" }
                                idDraft = if (profile == null) state.settings.customUserId
                                else state.settings.customUserId.ifBlank { defaultCustomId(state.settings.firstLoginMs, profile.uid) }
                                editing = false
                            },
                            Modifier.height(56.dp),
                        ) { TokiText("取消") }
                    }
                }
            }
        }
    }
    // 源行组（stagger 第 1 档）：NeteaseMusic / QQMusic 两行，
    // 各自开关 + 登录态（YouTubeMusic 源已于大改版删除）。
    // QQ 登录走短信验证码对话框。
    item {
        Column(
            Modifier.fillMaxWidth().then(settingsGroupEnterModifier("main-sources", 1, shownGroups)),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            SourceRow(
                name = "NeteaseMusic",
                accountText = state.profile?.let { "UID ${it.uid}" },
                loggedIn = state.profile != null,
                enabled = state.neteaseEnabled,
                onToggle = { onRequestConfirm(SourceConfirm.Toggle(it)) },
                onLogout = { onRequestConfirm(SourceConfirm.Logout) },
                // 网易云页内登录入口已去掉，只保留头像登录。
                onLogin = null,
                position = SegmentPosition.First,
            )
            SourceRow(
                name = "QQMusic",
                accountText = state.qqProfile?.nickname,
                loggedIn = state.qqProfile != null,
                enabled = state.qqEnabled,
                onToggle = { onRequestConfirm(SourceConfirm.QqToggle(it)) },
                onLogout = { onRequestConfirm(SourceConfirm.QqLogout) },
                onLogin = onQqLogin,
                position = SegmentPosition.Last,
                toggleEnabled = true,
                brandColor = QqBrand,
            )
        }
    }
}

/**
 * 「我的」一级页设置入口组（Android mainEntrySections 逐值移植）：
 * 通用 / 存储 / 设计 / 音频 / 歌词 / 成就 / 账号七个二级页入口，
 * 同组分段圆角、组内 4dp 细缝（stagger 第 3 档）。成就与账号带
 * beta 徽章（标题栏口径）。
 */
private fun LazyListScope.mainEntrySections(
    shownGroups: MutableSet<String>,
    selectedSub: SettingsSub?,
    onOpenSub: (SettingsSub) -> Unit,
) {
    item {
        Column(
            Modifier.fillMaxWidth().then(settingsGroupEnterModifier("main-entries", 3, shownGroups)),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // 批次 B 第 9 项：选项介绍 20–50 字（Android 同文案）。
            SubRow("通用", "管理听歌记录上报、算法推荐、启动检查更新与关于信息。", onClick = { onOpenSub(SettingsSub.General) }, position = SegmentPosition.First, selected = selectedSub == SettingsSub.General)
            SubRow("存储", "查看应用总占用与缓存大小，清理缓存并核对本地歌曲占用。", onClick = { onOpenSub(SettingsSub.Storage) }, position = SegmentPosition.Middle, selected = selectedSub == SettingsSub.Storage)
            SubRow("设计", "切换浅色模式与减少动效，并选择界面显示所用的语言。", onClick = { onOpenSub(SettingsSub.Personalize) }, position = SegmentPosition.Middle, selected = selectedSub == SettingsSub.Personalize)
            SubRow("音频", "选择播放音质档位，并开启或关闭系统的空间音频效果。", onClick = { onOpenSub(SettingsSub.Audio) }, position = SegmentPosition.Middle, selected = selectedSub == SettingsSub.Audio)
            SubRow("歌词", "设置翻译与罗马音显示，以及实时、锁屏和悬浮歌词。", onClick = { onOpenSub(SettingsSub.Lyrics) }, position = SegmentPosition.Middle, selected = selectedSub == SettingsSub.Lyrics)
            SubRow("成就", "查看各来源的加入天数与陪伴记录，回顾你的听歌历程。", onClick = { onOpenSub(SettingsSub.Achievements) }, position = SegmentPosition.Middle, selected = selectedSub == SettingsSub.Achievements)
            SubRow("账号", "绑定 Google 账号，用自己的 Drive 同步设置与等级。", onClick = { onOpenSub(SettingsSub.Account) }, position = SegmentPosition.Last, badge = "beta", selected = selectedSub == SettingsSub.Account)
        }
    }
}

/**
 * 设置入口行（Android SubRow 逐值移植）：分段圆角卡，标题 + 右侧
 * chevron，最小高 64；选中态 = primaryContainer 底 + onPrimaryContainer
 * 文字/图标（Pad 主从下当前打开的二级页）；标题后可带 beta 徽章。
 */
@Composable
private fun SubRow(
    title: String,
    description: String? = null,
    onClick: () -> Unit,
    position: SegmentPosition = SegmentPosition.Single,
    badge: String? = null,
    selected: Boolean = false,
) {
    // 批次 B 第 8 项：入口卡底走面板主题玻璃合成；选中态 accent。
    val sheetGlass = LocalTokiSheetGlass.current
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        shape = segmentedCorners(position, 28.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                selected -> sheetGlass?.accentColor ?: MaterialTheme.colorScheme.primaryContainer
                sheetGlass != null -> sheetButtonGlassColor(sheetGlass.veilColor, sheetGlass.backdrop)
                else -> MaterialTheme.colorScheme.surfaceContainer
            },
            contentColor = when {
                selected -> sheetGlass?.accentOnColor ?: MaterialTheme.colorScheme.onPrimaryContainer
                sheetGlass != null -> sheetGlass.contentColor
                else -> MaterialTheme.colorScheme.onSurface
            },
        ),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 24.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TokiText(
                        title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (selected) {
                            sheetGlass?.accentOnColor ?: MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            Color.Unspecified
                        },
                    )
                    if (badge != null) {
                        SettingsBetaBadge(Modifier.padding(start = 8.dp))
                    }
                }
                if (description != null) {
                    TokiText(
                        description,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (selected) {
                            (sheetGlass?.accentOnColor ?: MaterialTheme.colorScheme.onPrimaryContainer)
                                .copy(alpha = 0.75f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = if (selected) {
                    sheetGlass?.accentOnColor ?: MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            )
        }
    }
}

/** beta 小徽章（Android BetaBadge：surfaceContainerHigh 底、6dp 圆角、
 *  labelSmall、onSurfaceVariant 字，与悬浮标题栏 titleBadge 同款）。 */
@Composable
private fun SettingsBetaBadge(modifier: Modifier = Modifier.padding(start = 8.dp)) {
    Box(
        modifier.clip(RoundedCornerShape(6.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        TokiText(
            "beta",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * 源 logo 行（Android SourceRow 逐值移植）：左侧源图标圆底（品牌色
 * 15% 淡底 + 全色图标 24)，中间源名 + 账号（未登录显示「未登录」），
 * 右侧退出图标钮（登录时）+ 开关 + 登录钮（未登录时）；整行可点切换
 * （需登录）；开关与退出都走二次确认。桌面品牌矢量未打包，图标形
 * 用 MusicNote 替代、品牌色 #FF5757 照 Android 值。
 */
@Composable
private fun SourceRow(
    name: String,
    accountText: String?,
    loggedIn: Boolean,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onLogout: () -> Unit,
    onLogin: (() -> Unit)?,
    position: SegmentPosition = SegmentPosition.Single,
    // 0148：QQ/YT 的源开关不以登录为门槛（YT 根本没有登录）；网易云
    // 行保持 0141 口径（未登录时开关禁用、整行点击不切换）。
    toggleEnabled: Boolean = loggedIn,
    brandColor: Color = NeteaseBrand,
) {
    val sheetGlass = LocalTokiSheetGlass.current
    Card(
        onClick = { if (toggleEnabled) onToggle(!enabled) },
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        shape = segmentedCorners(position, 28.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (sheetGlass != null) {
                sheetButtonGlassColor(sheetGlass.veilColor, sheetGlass.backdrop)
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
            contentColor = sheetGlass?.contentColor ?: MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 24.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(brandColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = brandColor, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                TokiText(name, style = MaterialTheme.typography.titleMedium)
                TokiText(
                    accountText ?: "未登录",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (loggedIn) {
                IconButton(onClick = onLogout) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = "退出登录", tint = TokiLogoutRed)
                }
            }
            TokiSwitch(checked = enabled, onCheckedChange = onToggle, enabled = toggleEnabled)
            if (!loggedIn && onLogin != null) {
                TextButton(onClick = onLogin) { TokiText("登录") }
            }
        }
    }
}

/** 源开关 / 退出登录的二次确认弹窗（Android SourceConfirmDialog 逐值移植）。 */
@Composable
private fun SourceConfirmDialog(confirm: SourceConfirm, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val (title, text, isLogout) = when (confirm) {
        is SourceConfirm.Toggle -> if (confirm.enable) {
            Triple("启用NeteaseMusic？", "启用后Home、Library与搜索将显示NeteaseMusic 的内容。", false)
        } else {
            Triple("停用NeteaseMusic？", "停用后该源的内容不再显示，本地播放不受影响。", false)
        }
        SourceConfirm.Logout -> Triple(
            "退出登录NeteaseMusic？",
            "退出后该源的歌单与收藏不再显示，本地播放不受影响。",
            true,
        )
        is SourceConfirm.QqToggle -> if (confirm.enable) {
            Triple("启用QQMusic？", "启用后Home、Library与搜索将显示QQMusic 的内容。", false)
        } else {
            Triple("停用QQMusic？", "停用后该源的内容不再显示，本地播放不受影响。", false)
        }
        SourceConfirm.QqLogout -> Triple(
            "退出登录QQMusic？",
            "退出后该源的歌单与收藏不再显示，本地播放不受影响。",
            true,
        )
    }
    TokiDialog(
        icon = if (isLogout) Icons.AutoMirrored.Rounded.Logout else Icons.Rounded.SwapHoriz,
        title = title,
        onDismiss = onDismiss,
        confirmText = "确认",
        onConfirm = onConfirm,
        confirmDestructive = isLogout,
    ) {
        TokiText(text, style = MaterialTheme.typography.bodyMedium)
    }
}

/**
 * 通用页（Android generalSection 逐值移植）：备注文本全部在栏外
 * （bodySmall 说明行）；每行开关一张 Single 卡。桌面差异：检查更新
 * 走 GitHub Releases 接口真实查询（Android 是自有 UpdateChecker，
 * 目标同为本仓库 latest release）；导出崩溃日志行无对应设施省略。
 */
private fun LazyListScope.generalSection(
    state: AppState,
    onAlgoNotice: () -> Unit,
    onCheckUpdate: (onDone: () -> Unit) -> Unit,
) {
    item {
        var scrobble by remember { mutableStateOf(state.settings.scrobbleEnabled) }
        TokiSettingsCard(onClick = { val nv = !scrobble; scrobble = nv; state.settings.scrobbleEnabled = nv }) {
            Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                TokiText("听歌记录上报", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                TokiSwitch(
                    checked = scrobble,
                    onCheckedChange = { scrobble = it; state.settings.scrobbleEnabled = it },
                )
            }
        }
    }
    item {
        TokiText(
            "开启后，播放的歌曲会同步到你的 NeteaseMusic 听歌记录；仅上报该源的歌曲，需要先登录。",
            Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    // 算法推荐开关置灰不可操作（默认开）：整行禁用态，点按提示不可用。
    item {
        TokiSettingsCard(onClick = onAlgoNotice) {
            Row(
                Modifier.fillMaxWidth().height(64.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TokiText(
                    "算法推荐",
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                )
                TokiSwitch(
                    checked = state.settings.algorithmRecommendEnabled,
                    onCheckedChange = null,
                    enabled = false,
                )
            }
        }
    }
    item {
        TokiText(
            "关闭时，推荐歌单与推荐新歌按音乐源的默认顺序；开启后，按你的听歌口味重新排序。播放记录只保存在本机（不上传），用于口味画像与回顾歌单；画像存内部存储、更新不丢，定期整理成月度汇总，不会无限增长。",
            Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    item {
        var checkOnLaunch by remember { mutableStateOf(state.settings.checkUpdateOnLaunch) }
        TokiSettingsCard(onClick = { val nv = !checkOnLaunch; checkOnLaunch = nv; state.settings.checkUpdateOnLaunch = nv }) {
            Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                TokiText("启动时检查更新", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                TokiSwitch(
                    checked = checkOnLaunch,
                    onCheckedChange = { checkOnLaunch = it; state.settings.checkUpdateOnLaunch = it },
                )
            }
        }
    }
    item {
        TokiText(
            "每次打开软件时检查一次新版本；关闭后只在设置里手动检查。",
            Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    // 检查更新 / 关于一组（组内 4dp 细缝）；桌面无崩溃日志行，关于为末项。
    item {
        var checking by remember { mutableStateOf(false) }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TokiSettingsCard(
                SegmentPosition.First,
                onClick = {
                    if (checking) return@TokiSettingsCard
                    checking = true
                    onCheckUpdate { checking = false }
                },
            ) {
                SettingsRow("检查更新", "当前版本 $APP_VERSION", horizontalPadding = 0.dp)
            }
            TokiSettingsCard(SegmentPosition.Last) {
                SettingsRow("关于 TokiMusic", "版本 $APP_VERSION · TokiUI $TOKIUI_VERSION", horizontalPadding = 0.dp)
            }
        }
    }
}

/** 文件大小格式化（Android data/local formatFileSize 逐字移植）。 */
fun formatFileSize(bytes: Long): String {
    if (bytes < 0) return "—"
    val units = arrayOf("B", "KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = 0
    while (value >= 1024.0 && unit < units.lastIndex) {
        value /= 1024.0
        unit++
    }
    return if (unit == 0) {
        "${bytes}B"
    } else if (value == value.toLong().toDouble()) {
        "${value.toLong()}${units[unit]}"
    } else {
        "${(value * 10).toLong() / 10.0}${units[unit]}"
    }
}

/** 桌面存储统计：数据目录递归字节（总占用）+ cache 子目录字节。 */
private fun computeStorageStats(dataDir: File): Pair<Long, Long> {
    fun dirSize(dir: File): Long =
        if (!dir.exists()) 0L else dir.walkTopDown().filter { it.isFile }.sumOf { it.length() }
    return dirSize(dataDir) to dirSize(File(dataDir, "cache"))
}

/**
 * 存储页（Android storageSection 的桌面等价）：总占用 = 应用数据目录
 * （~/.tokimusic-desktop）的真实递归字节；缓存 = 其 cache 子目录
 * （清理 = 真删该目录内容）。Android 的三桶占用行依赖本地导入登记，
 * 桌面无本地曲库，不出现（见 NOTES 缺口清单）。
 */
private fun LazyListScope.storageSection(state: AppState, owner: Window) {
    item {
        var statsKey by remember { mutableIntStateOf(0) }
        var stats by remember { mutableStateOf<Pair<Long, Long>?>(null) }
        LaunchedEffect(statsKey) {
            stats = withContext(Dispatchers.IO) { computeStorageStats(state.settings.dataDir) }
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TokiSettingsCard(SegmentPosition.First) {
                Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                    TokiText("总占用", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    TokiText(
                        stats?.let { formatFileSize(it.first) } ?: "统计中…",
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
            }
            TokiSettingsCard(SegmentPosition.Last) {
                Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                    TokiText("缓存", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    TokiText(
                        stats?.let { formatFileSize(it.second) } ?: "—",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.width(12.dp))
                    TextButton(onClick = {
                        val cacheDir = File(state.settings.dataDir, "cache")
                        runCatching { cacheDir.deleteRecursively() }
                        statsKey++
                    }) { TokiText("清理缓存") }
                }
            }
        }
    }
    item {
        val changeFolder = { chooseDownloadFolder(owner, state.downloadFolder)?.let(state::setDownloadFolder); Unit }
        TokiSettingsCard(SegmentPosition.Single, onClick = changeFolder) {
            SettingsRow(
                headline = "下载文件夹",
                supporting = state.downloadFolder.path,
                horizontalPadding = 0.dp,
                trailing = { TextButton(onClick = changeFolder) { TokiText("更改") } },
            )
        }
    }
    item {
        TokiText(
            "总占用为本机应用数据目录的实际大小；清理缓存只删缓存目录，不影响播放记录与设置。",
            Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * 设计页（Android personalizeSection 逐值移植）：浅色模式 + 减少
 * 动效两张卡一组。桌面差异：语言行省略（桌面无 i18n 基础设施，
 * 全部文案为简体中文写死，见 NOTES）。
 */
private fun LazyListScope.personalizeSection(state: AppState) {
    item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TokiSettingsCard(SegmentPosition.First, onClick = { state.darkTheme = !state.darkTheme }) {
                Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                    TokiText("浅色模式", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    TokiSwitch(checked = !state.darkTheme, onCheckedChange = { state.darkTheme = !it })
                }
            }
            TokiSettingsCard(SegmentPosition.Last, onClick = { state.reduceMotion = !state.reduceMotion }) {
                SettingsRow(
                    headline = "减少动效",
                    supporting = "Windows 关闭动画效果时也会减少动效。",
                    horizontalPadding = 0.dp,
                    trailing = { TokiSwitch(checked = state.reduceMotion, onCheckedChange = { state.reduceMotion = it }) },
                )
            }
        }
    }
}

/**
 * 音频页（Android audioSection 逐值移植）：播放音质四档单选（同组
 * 分段圆角）+ 无损说明 + 空间音频开关与说明。音质写
 * DesktopApiSettings.audioQuality（客户端取址时实时读，下一首生效）。
 * 空间音频只落存储：桌面引擎无空间化实现（见 NOTES 平台差异）。
 */
private fun LazyListScope.audioSection(state: AppState) {
    val options = listOf("standard", "higher", "exhigh", "lossless")
    item {
        TokiText(
            "播放音质",
            Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.titleLarge,
        )
    }
    item {
        var quality by remember { mutableStateOf(state.settings.audioQuality) }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            options.forEachIndexed { index, key ->
                val label = when (key) {
                    "standard" -> "标准"
                    "higher" -> "较高"
                    "exhigh" -> "极高"
                    else -> "无损"
                }
                TokiSettingsCard(positionOf(index, options.size), onClick = { quality = key; state.settings.audioQuality = key }) {
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = quality == key, onClick = { quality = key; state.settings.audioQuality = key })
                        Spacer(Modifier.width(8.dp))
                        TokiText(label, style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
    item {
        TokiText(
            "无损需要歌曲本身提供无损版本，否则自动用较低音质；新选择从下一首歌生效。",
            Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    item {
        var spatialAudio by remember { mutableStateOf(state.settings.spatialAudioEnabled) }
        TokiSettingsCard(onClick = {
            val nv = !spatialAudio
            spatialAudio = nv
            state.settings.spatialAudioEnabled = nv
        }) {
            Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                TokiText("空间音频", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                TokiSwitch(
                    checked = spatialAudio,
                    onCheckedChange = {
                        spatialAudio = it
                        state.settings.spatialAudioEnabled = it
                    },
                )
            }
        }
    }
    item {
        TokiText(
            "对立体声内容做系统级空间化，从下一首歌生效；需要设备支持空间音频，不支持的设备上无效果。",
            Modifier.padding(horizontal = 4.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * 歌词页（Android lyricsSection 的桌面部分）：翻译显示 + 罗马音显示
 * 一组（分段圆角），开关直接写真存储（AppState 状态镜像设置文件，
 * 播放器歌词参数从设置读）。Android 的实时歌词 / 锁屏歌词 / 悬浮
 * 歌词三行依赖通知、锁屏页与悬浮窗，桌面均无对应功能，整行省略
 * （见 NOTES 平台差异）；距离模糊由更多面板写同一存储。逐字高亮
 * 与逐字时序已随整句歌词删除。
 */
private fun LazyListScope.lyricsSection(state: AppState) {
    item {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TokiSettingsCard(SegmentPosition.First, onClick = { state.showTranslation = !state.showTranslation }) {
                Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                    TokiText("翻译显示", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    TokiSwitch(
                        checked = state.showTranslation,
                        onCheckedChange = { state.showTranslation = it },
                    )
                }
            }
            TokiSettingsCard(SegmentPosition.Last, onClick = { state.showRomaji = !state.showRomaji }) {
                Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
                    TokiText("罗马音显示", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    TokiSwitch(
                        checked = state.showRomaji,
                        onCheckedChange = { state.showRomaji = it },
                    )
                }
            }
        }
    }
}

/**
 * 账号页（Android TokiAccountSection 的未配置态逐值移植）：桌面没有
 * 配置任何 OAuth 客户端（GoogleConfig.isConfigured 在桌面恒假），
 * 故 Google 绑定卡呈未配置文案、Drive 卡呈「请先绑定」文案，与
 * Android 未配置时完全一致；数据存放说明照原文。
 */
private fun LazyListScope.accountSection() {
    item {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            TokiSettingsCard(position = SegmentPosition.Single, horizontalMargin = 0.dp) {
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TokiText("Google 账号", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TokiText(
                        "未配置：需要先在 Google Cloud Console 创建 OAuth 客户端并填入客户端 ID 后才能绑定。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            TokiSettingsCard(position = SegmentPosition.Single, horizontalMargin = 0.dp) {
                Column(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TokiText("Drive 同步", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TokiText(
                        "请先绑定 Google 账号。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            TokiText(
                "同步数据保存在你自己 Google Drive 的应用专属文件夹中（tokimusic-sync.json），包含设置偏好、音乐等级、口味记录、已下载歌单结构与喜欢歌曲的身份信息，不包含音频文件，也不包含任何登录凭据。删除该文件即可清除云端同步数据。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}
