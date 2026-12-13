package com.tokimusic.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.ui.components.TokiText
import kotlinx.coroutines.launch

/** 启动教程场景（2026-12-11 第 9 项，纯函数判定，可单测）。 */
enum class OnboardingKind { None, Welcome, WelcomeBack }

/**
 * 判定：本版本已展示过 → 不再弹；无既有数据且从未启动过（全新
 * 安装/同版本重装清数据）→「欢迎使用」；有既有数据或旧版本启动
 * 过、升级后首次 →「欢迎回到」。
 */
fun onboardingKind(
    hasExistingData: Boolean,
    shownVersion: Int,
    lastLaunchedVersion: Int,
    currentVersion: Int,
): OnboardingKind = when {
    shownVersion >= currentVersion -> OnboardingKind.None
    !hasExistingData && lastLaunchedVersion == 0 -> OnboardingKind.Welcome
    else -> OnboardingKind.WelcomeBack
}

/**
 * 启动教程（PixelMusic Setup 分步形态借鉴）：欢迎 → 音源 →
 * 外观 → 完成，可跳过。只在判定场景显示一次（调用方记版本标记）。
 * 2026-12-13 第 16 项：首屏标题为「欢迎使用 TokiMusic」（升级
 * 用户「欢迎回到 TokiMusic」），标题下方是 App 介绍文字。
 */
@Composable
fun OnboardingOverlay(
    kind: OnboardingKind,
    neteaseEnabled: Boolean,
    qqEnabled: Boolean,
    lightMode: Boolean,
    onSourceChange: (netease: Boolean, qq: Boolean) -> Unit,
    onLightModeChange: (Boolean) -> Unit,
    onFinish: () -> Unit,
    // 批次 D Pad 1：Pad 欢迎页全屏适配（去 560dp 限宽居中，
    // 内容按全宽排布）；手机版不变。
    pad: Boolean = false,
) {
    val pagerState = rememberPagerState(pageCount = { 4 })
    val scope = rememberCoroutineScope()
    var netease by remember { mutableStateOf(neteaseEnabled) }
    var qq by remember { mutableStateOf(qqEnabled) }
    Box(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center,
    ) {
        // 批次 D Pad 1：Pad 全屏排布——整幅宽高、页边距放大到
        // 64/56dp，标题升 displayLarge、介绍升 titleLarge 且只占
        // 左半幅（不拉满整行），选项改横排卡片利用全宽；手机版
        // 保持原 28/48dp 边距与字号逐值不变。
        Column(
            Modifier.fillMaxSize()
                .padding(
                    horizontal = if (pad) 64.dp else 28.dp,
                    vertical = if (pad) 56.dp else 48.dp,
                ),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onFinish) {
                    TokiText(stringResource(R.string.onboarding_skip))
                }
            }
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                Column(
                    Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                ) {
                    when (page) {
                        0 -> {
                            TokiText(
                                stringResource(
                                    if (kind == OnboardingKind.WelcomeBack) {
                                        R.string.onboarding_welcome_back
                                    } else {
                                        R.string.onboarding_welcome
                                    },
                                ),
                                style = if (pad) MaterialTheme.typography.displayLarge else MaterialTheme.typography.displaySmall,
                            )
                            Spacer(Modifier.height(16.dp))
                            TokiText(
                                stringResource(R.string.onboarding_welcome_desc),
                                style = if (pad) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth(if (pad) 0.55f else 1f),
                            )
                        }
                        1 -> {
                            TokiText(
                                stringResource(R.string.onboarding_sources),
                                style = if (pad) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineMedium,
                            )
                            Spacer(Modifier.height(12.dp))
                            TokiText(
                                stringResource(R.string.onboarding_sources_desc),
                                style = if (pad) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth(if (pad) 0.55f else 1f),
                            )
                            Spacer(Modifier.height(24.dp))
                            if (pad) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    OnboardingToggleCard("NeteaseMusic", netease, Modifier.weight(1f)) {
                                        netease = it
                                        onSourceChange(it, qq)
                                    }
                                    OnboardingToggleCard("QQMusic", qq, Modifier.weight(1f)) {
                                        qq = it
                                        onSourceChange(netease, it)
                                    }
                                }
                            } else {
                                OnboardingToggle("NeteaseMusic", netease) {
                                    netease = it
                                    onSourceChange(it, qq)
                                }
                                OnboardingToggle("QQMusic", qq) {
                                    qq = it
                                    onSourceChange(netease, it)
                                }
                            }
                        }
                        2 -> {
                            TokiText(
                                stringResource(R.string.onboarding_appearance),
                                style = if (pad) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineMedium,
                            )
                            Spacer(Modifier.height(12.dp))
                            TokiText(
                                stringResource(R.string.onboarding_appearance_desc),
                                style = if (pad) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth(if (pad) 0.55f else 1f),
                            )
                            Spacer(Modifier.height(24.dp))
                            if (pad) {
                                OnboardingToggleCard(
                                    stringResource(R.string.onboarding_light_mode),
                                    lightMode,
                                    Modifier.fillMaxWidth(0.5f),
                                    onLightModeChange,
                                )
                            } else {
                                OnboardingToggle(stringResource(R.string.onboarding_light_mode), lightMode, onLightModeChange)
                            }
                        }
                        else -> {
                            TokiText(
                                stringResource(R.string.onboarding_done),
                                style = if (pad) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineMedium,
                            )
                            Spacer(Modifier.height(12.dp))
                            TokiText(
                                stringResource(R.string.onboarding_done_desc),
                                style = if (pad) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.fillMaxWidth(if (pad) 0.55f else 1f),
                            )
                        }
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(4) { index ->
                        Box(
                            Modifier.size(if (index == pagerState.currentPage) 22.dp else 8.dp, 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (index == pagerState.currentPage) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                ),
                        )
                    }
                }
                Button(
                    onClick = {
                        if (pagerState.currentPage >= 3) {
                            onFinish()
                        } else {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    },
                    modifier = Modifier.height(56.dp),
                    shape = RoundedCornerShape(percent = 50),
                ) {
                    TokiText(
                        stringResource(
                            if (pagerState.currentPage >= 3) R.string.onboarding_start else R.string.onboarding_next,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TokiText(label, style = MaterialTheme.typography.titleMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

/** Pad 欢迎页选项卡（批次 D Pad 1）：surfaceContainer 圆角卡 +
 * 标题/开关横排，宽度由调用方 weight/比例给，不拉伸变形。 */
@Composable
private fun OnboardingToggleCard(
    label: String,
    checked: Boolean,
    modifier: Modifier = Modifier,
    onChange: (Boolean) -> Unit,
) {
    Row(
        modifier.clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .padding(horizontal = 24.dp, vertical = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TokiText(label, style = MaterialTheme.typography.titleLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
