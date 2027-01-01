package com.tokimusic.app.ui

import com.tokimusic.app.data.local.localAudioReadPermission
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tokimusic.app.ui.components.ExpressiveActionHeight
import com.tokimusic.app.ui.components.ExpressiveActionShape
import com.tokimusic.app.ui.components.ExpressiveActionWidth
import com.tokimusic.app.BuildConfig
import com.tokimusic.app.R
import com.tokimusic.app.data.QqSourceAvailability
import com.tokimusic.app.ui.settings.LoginDialog
import com.tokimusic.app.ui.settings.QqSmsLoginDialog
import com.tokimusic.app.ui.components.TokiText
import kotlinx.coroutines.launch

/** A completed version marker is stronger than install timestamps or a launch marker. */
enum class OnboardingKind { None, FirstInstall, VersionUpdate, LegacyUpdate }

fun onboardingKind(
    hasExistingData: Boolean,
    shownVersion: Int,
    lastLaunchedVersion: Int,
    currentVersion: Int,
    firstInstallTime: Long,
    lastUpdateTime: Long,
    startedVersion: Int = 0,
): OnboardingKind = when {
    shownVersion >= currentVersion -> OnboardingKind.None
    shownVersion > 0 -> OnboardingKind.VersionUpdate
    startedVersion == currentVersion && currentVersion > 0 -> OnboardingKind.FirstInstall
    lastLaunchedVersion in 1 until currentVersion ||
        (firstInstallTime > 0 && lastUpdateTime > firstInstallTime) -> OnboardingKind.LegacyUpdate
    !hasExistingData -> OnboardingKind.FirstInstall
    else -> OnboardingKind.None
}

fun shouldShowOnboarding(
    hasExistingData: Boolean,
    shownVersion: Int,
    lastLaunchedVersion: Int,
    currentVersion: Int,
    firstInstallTime: Long,
    lastUpdateTime: Long,
): Boolean = onboardingKind(hasExistingData, shownVersion, lastLaunchedVersion,
    currentVersion, firstInstallTime, lastUpdateTime) != OnboardingKind.None

internal enum class OnboardingPage {
    Welcome, Recommendations, ListeningHistory, Experience, Sources, Appearance,
    Login, LocalLibrary, Done,
}

/** Three version highlights; update flows never rerun the initial source and theme selection. */
internal fun onboardingPages(
    kind: OnboardingKind,
    needsLogin: Boolean,
    needsLibraryPermission: Boolean,
): List<OnboardingPage> = if (kind == OnboardingKind.None) emptyList() else buildList {
    add(OnboardingPage.Welcome)
    add(OnboardingPage.Recommendations)
    add(OnboardingPage.ListeningHistory)
    add(OnboardingPage.Experience)
    if (kind == OnboardingKind.FirstInstall) {
        add(OnboardingPage.Sources)
        add(OnboardingPage.Appearance)
        if (needsLogin) add(OnboardingPage.Login)
        if (needsLibraryPermission) add(OnboardingPage.LocalLibrary)
    }
    add(OnboardingPage.Done)
}

/** Welcome and one-time version tour. Login and local permission remain voluntary. */
@Composable
fun OnboardingOverlay(
    vm: AppViewModel,
    kind: OnboardingKind,
    neteaseEnabled: Boolean,
    qqEnabled: Boolean,
    lightMode: Boolean,
    onSourceChange: (netease: Boolean, qq: Boolean) -> Unit,
    onLightModeChange: (Boolean) -> Unit,
    onFinish: () -> Unit,
    pad: Boolean = false,
) {
    val context = LocalContext.current
    val neAuth by vm.authState.collectAsState()
    val qqAuth by vm.qqAuthState.collectAsState()
    val qqAccepted by vm.qqLoginAccepted.collectAsState()
    val audioPermission = localAudioReadPermission()
    var audioGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, audioPermission) == PackageManager.PERMISSION_GRANTED)
    }
    var permissionDenied by remember { mutableStateOf(false) }
    val requestAudio = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        audioGranted = it
        permissionDenied = !it
        if (it) vm.scanLocalSongs()
    }
    // Saved credentials are not a claim of verification. Existing users may continue
    // without re-authenticating; an explicitly expired session can be fixed voluntarily.
    val neConfigured = vm.store.cookie.split(';').any {
        it.trim().startsWith("MUSIC_U=") && it.substringAfter('=').isNotBlank()
    } && neAuth != AuthState.Expired
    val qqConfigured = vm.store.qqMusicId.isNotBlank() && vm.store.qqMusicKey.isNotBlank() &&
        qqAuth != AuthState.Expired
    val pages = remember(kind) {
        onboardingPages(
            kind,
            // An update is a tour, not setup. Login and permissions remain
            // available from settings if the user really needs them.
            needsLogin = kind == OnboardingKind.FirstInstall,
            needsLibraryPermission = kind == OnboardingKind.FirstInstall && !audioGranted,
        )
    }
    if (pages.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    var netease by remember { mutableStateOf(neteaseEnabled) }
    var qq by remember { mutableStateOf(QqSourceAvailability.effectiveEnabled(qqEnabled)) }
    val qqMaintenance = QqSourceAvailability.underMaintenance
    val qqLabel = if (qqMaintenance) "QQMusic · " + stringResource(R.string.settings_qq_maintenance) else "QQMusic"
    var showNeteaseLogin by remember { mutableStateOf(false) }
    var showQqLogin by remember { mutableStateOf(false) }
    val scheme = MaterialTheme.colorScheme
    val currentPage = pagerState.currentPage
    BoxWithConstraints(
        Modifier.fillMaxSize()
            .background(scheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val short = maxHeight < 540.dp
        val horizontalPadding = if (pad && maxWidth >= 640.dp) 64.dp else if (short) 20.dp else 28.dp
        val pageWidth = maxWidth - horizontalPadding * 2
        val wideCards = pad && pageWidth >= 480.dp && LocalDensity.current.fontScale <= 1.3f
        val actionWidth = minOf(ExpressiveActionWidth, maxOf(48.dp, (pageWidth - 48.dp) / 2))
        Column(
            Modifier.fillMaxSize().padding(
                horizontal = horizontalPadding,
                vertical = if (short) 4.dp else if (pad) 32.dp else 20.dp,
            ),
        ) {
            IconButton(onClick = onFinish, modifier = Modifier.align(Alignment.End)) {
                Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.onboarding_skip),
                    tint = scheme.onSurfaceVariant)
            }
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { index ->
                val page = pages[index]
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    // The logo's initial center stays at the same viewport anchor
                    // on every page. Long text/actions scroll through the common layout.
                    val logoSize = if (short) 48.dp else 68.dp
                    val logoTop = maxOf(0.dp, (maxHeight - logoSize) / 2)
                    Column(
                        Modifier.fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(top = logoTop, bottom = if (short) 8.dp else 16.dp),
                        horizontalAlignment = Alignment.Start,
                        verticalArrangement = Arrangement.Top,
                    ) {
                        OnboardingStepLogo(page, small = short)
                        Spacer(Modifier.height(if (short) 10.dp else 20.dp))
                        val title = when (page) {
                            OnboardingPage.Welcome -> stringResource(
                                if (kind == OnboardingKind.VersionUpdate) R.string.onboarding_welcome_back
                                else R.string.onboarding_welcome,
                                BuildConfig.VERSION_NAME,
                            )
                            OnboardingPage.Recommendations -> stringResource(R.string.onboarding_update_recommendations)
                            OnboardingPage.ListeningHistory -> stringResource(R.string.onboarding_update_history)
                            OnboardingPage.Experience -> stringResource(R.string.onboarding_update_experience)
                            OnboardingPage.Sources -> stringResource(R.string.onboarding_sources)
                            OnboardingPage.Appearance -> stringResource(R.string.onboarding_appearance)
                            OnboardingPage.Login -> stringResource(R.string.onboarding_login)
                            OnboardingPage.LocalLibrary -> stringResource(R.string.onboarding_local_library)
                            OnboardingPage.Done -> stringResource(R.string.onboarding_done)
                        }
                        TokiText(title, style = if (pad) MaterialTheme.typography.displayLarge else MaterialTheme.typography.displaySmall)
                        Spacer(Modifier.height(if (short) 10.dp else 16.dp))
                        val description = when (page) {
                            OnboardingPage.Welcome -> stringResource(
                                if (kind == OnboardingKind.FirstInstall) R.string.onboarding_welcome_desc
                                else R.string.onboarding_update_welcome_desc,
                            )
                            OnboardingPage.Recommendations -> stringResource(R.string.onboarding_update_recommendations_desc)
                            OnboardingPage.ListeningHistory -> stringResource(R.string.onboarding_update_history_desc)
                            OnboardingPage.Experience -> stringResource(R.string.onboarding_update_experience_desc)
                            OnboardingPage.Sources -> stringResource(R.string.onboarding_sources_desc)
                            OnboardingPage.Appearance -> stringResource(R.string.onboarding_appearance_desc)
                            OnboardingPage.Login -> stringResource(R.string.onboarding_login_desc)
                            OnboardingPage.LocalLibrary -> stringResource(R.string.onboarding_local_library_desc)
                            OnboardingPage.Done -> stringResource(R.string.onboarding_done_desc)
                        }
                        TokiText(description, style = if (pad) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                            color = scheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth(if (wideCards) 0.65f else 1f))
                        when (page) {
                            OnboardingPage.Sources -> {
                                Spacer(Modifier.height(if (short) 16.dp else 24.dp))
                                if (wideCards) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                        OnboardingToggleCard("NeteaseMusic", netease, Modifier.weight(1f)) {
                                            netease = it
                                            onSourceChange(it, qq)
                                        }
                                        OnboardingToggleCard(qqLabel, qq, Modifier.weight(1f), enabled = !qqMaintenance) {
                                            qq = it
                                            onSourceChange(netease, it)
                                        }
                                    }
                                } else {
                                    OnboardingToggle("NeteaseMusic", netease) {
                                        netease = it
                                        onSourceChange(it, qq)
                                    }
                                    OnboardingToggle(qqLabel, qq, enabled = !qqMaintenance) {
                                        qq = it
                                        onSourceChange(netease, it)
                                    }
                                }
                            }
                            OnboardingPage.Appearance -> {
                                Spacer(Modifier.height(if (short) 16.dp else 24.dp))
                                if (wideCards) {
                                    OnboardingToggleCard(stringResource(R.string.onboarding_light_mode), lightMode,
                                        Modifier.fillMaxWidth(0.5f), onChange = onLightModeChange)
                                } else {
                                    OnboardingToggle(stringResource(R.string.onboarding_light_mode), lightMode, onChange = onLightModeChange)
                                }
                            }
                            OnboardingPage.Login -> {
                                Spacer(Modifier.height(if (short) 16.dp else 24.dp))
                                if (netease) {
                                    if (neAuth == AuthState.LoggedIn) {
                                        OnboardingActionText("NeteaseMusic · " + stringResource(R.string.settings_logged_in))
                                    } else if (!neConfigured) {
                                        OnboardingActionButton(stringResource(R.string.settings_qr_login_netease), onClick = { showNeteaseLogin = true })
                                    } else {
                                        OnboardingActionText("NeteaseMusic · " + stringResource(R.string.onboarding_saved_login))
                                    }
                                }
                                if (qq && !qqMaintenance) {
                                    if (qqAuth == AuthState.LoggedIn) {
                                        OnboardingActionText("QQMusic · " + stringResource(R.string.settings_logged_in))
                                    } else if (!qqConfigured && !qqAccepted) {
                                        OnboardingActionButton("QQMusic · " + stringResource(R.string.settings_qq_sms_login), onClick = { showQqLogin = true })
                                    } else {
                                        OnboardingActionText("QQMusic · " + stringResource(R.string.onboarding_saved_login))
                                    }
                                }
                            }
                            OnboardingPage.LocalLibrary -> {
                                Spacer(Modifier.height(if (short) 16.dp else 24.dp))
                                if (audioGranted) {
                                    OnboardingActionText(stringResource(R.string.onboarding_local_granted))
                                } else {
                                    OnboardingActionButton(stringResource(R.string.onboarding_local_allow), onClick = { requestAudio.launch(audioPermission) })
                                    if (permissionDenied) OnboardingActionText(stringResource(R.string.onboarding_local_later))
                                }
                            }
                            else -> Unit
                        }
                    }
                }
            }
            // Same Codesign action geometry on both edges, quiet previous action.
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.width(actionWidth), contentAlignment = Alignment.CenterStart) {
                    if (currentPage > 0) {
                        FilledIconButton(
                            onClick = { scope.launch { pagerState.animateScrollToPage(currentPage - 1) } },
                            modifier = Modifier.size(width = actionWidth, height = ExpressiveActionHeight),
                            shape = RoundedCornerShape(percent = 50),
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = scheme.primary.copy(alpha = 0.12f),
                                contentColor = scheme.onSurfaceVariant,
                            ),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.onboarding_previous))
                        }
                    }
                }
                Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    TokiText(stringResource(R.string.onboarding_page_count, currentPage + 1, pages.size),
                        style = MaterialTheme.typography.labelMedium, color = scheme.onSurfaceVariant)
                }
                FilledIconButton(
                    onClick = { if (currentPage >= pages.lastIndex) onFinish()
                        else scope.launch { pagerState.animateScrollToPage(currentPage + 1) } },
                    modifier = Modifier.size(width = actionWidth, height = ExpressiveActionHeight),
                    shape = RoundedCornerShape(percent = 50),
                ) {
                    Icon(if (currentPage >= pages.lastIndex) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = stringResource(if (currentPage >= pages.lastIndex) R.string.onboarding_start
                        else R.string.onboarding_next))
                }
            }
        }
    }
    // Reuse the existing authorized login dialogs; no request is sent merely by opening onboarding.
    if (showNeteaseLogin) LoginDialog(vm) { showNeteaseLogin = false }
    if (showQqLogin && !qqMaintenance) QqSmsLoginDialog(vm) { showQqLogin = false }
}

@Composable
private fun OnboardingActionText(label: String) {
    TokiText(label, Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun OnboardingActionButton(label: String, onClick: () -> Unit) {
    FilledTonalButton(onClick = onClick, modifier = Modifier.heightIn(min = 48.dp), shape = ExpressiveActionShape) {
        TokiText(label)
    }
}

@Composable
private fun OnboardingStepLogo(page: OnboardingPage, small: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val frame = if (small) 48.dp else 68.dp
    val glyphSize = if (small) 24.dp else 32.dp
    Box(Modifier.size(frame), contentAlignment = Alignment.CenterStart) {
        if (page == OnboardingPage.Welcome) {
            Icon(
                painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.fillMaxSize().offset(x = -(frame * (33f / 108f))),
                tint = scheme.onSurfaceVariant,
            )
        } else {
            val (icon, leadingInset) = when (page) {
                OnboardingPage.Recommendations, OnboardingPage.Sources -> Icons.Rounded.LibraryMusic to 2f
                OnboardingPage.ListeningHistory -> Icons.Rounded.History to 2f
                OnboardingPage.Experience, OnboardingPage.Appearance -> Icons.Rounded.Palette to 3f
                OnboardingPage.Login -> Icons.Rounded.Person to 4f
                OnboardingPage.LocalLibrary -> Icons.Rounded.FolderOpen to 2f
                else -> Icons.Rounded.Check to 3.4f
            }
            Icon(icon, contentDescription = null,
                modifier = Modifier.size(glyphSize).offset(x = -(glyphSize * (leadingInset / 24f))),
                tint = scheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun OnboardingToggle(label: String, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TokiText(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

/** Pad 欢迎页选项卡（批次 D Pad 1）：surfaceContainer 圆角卡 +
 * 标题/开关横排，宽度由调用方 weight/比例给，不拉伸变形。 */
@Composable
private fun OnboardingToggleCard(
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier.clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TokiText(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}
