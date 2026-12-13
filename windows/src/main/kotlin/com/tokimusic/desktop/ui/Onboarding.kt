package com.tokimusic.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.tokimusic.desktop.ui.components.SettingsRow
import com.tokimusic.desktop.ui.components.TokiSwitch
import com.tokimusic.desktop.ui.components.TokiText
import com.tokimusic.desktop.ui.theme.tokiPageColor

/**
 * 启动教程（Android ui/Onboarding.kt 移植）：4 页（欢迎→音源→
 * 外观→完成），可跳过，只弹一次。首屏标题「欢迎使用 TokiMusic」
 * （升级「欢迎回到 TokiMusic」）+ App 介绍（第 16 项）。批次 D
 * Pad 1：窗口内全幅排布——Pad 档页边距 64/56dp、标题
 * displayLarge、介绍 titleLarge 只占左半幅（55%）、选项横排卡；
 * 紧凑档全幅 + 手机边距 28/48dp 与字号。判定口径与 Android 一致。
 */
const val ONBOARDING_CURRENT_VERSION = 261202

enum class OnboardingKind { None, Welcome, WelcomeBack }

/** 教程判定（Android onboardingKind 逐字移植，纯函数，单测覆盖）。 */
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

@Composable
fun OnboardingOverlay(
    kind: OnboardingKind,
    neteaseEnabled: Boolean,
    qqEnabled: Boolean,
    lightMode: Boolean,
    onSourceChange: (netease: Boolean, qq: Boolean) -> Unit,
    onLightModeChange: (Boolean) -> Unit,
    onFinish: () -> Unit,
    pad: Boolean = false,
) {
    var page by remember { mutableIntStateOf(0) }
    val pages = 4
    Box(
        Modifier.fillMaxSize().background(tokiPageColor()),
    ) {
        Column(
            Modifier.fillMaxSize().padding(
                horizontal = if (pad) 64.dp else 28.dp,
                vertical = if (pad) 56.dp else 48.dp,
            ),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TokiText(
                    "跳过",
                    Modifier.clip(RoundedCornerShape(percent = 50))
                        .clickable { onFinish() }
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(24.dp))
            Box(Modifier.weight(1f)) {
                when (page) {
                    0 -> Column {
                        TokiText(
                            if (kind == OnboardingKind.WelcomeBack) "欢迎回到 TokiMusic" else "欢迎使用 TokiMusic",
                            style = if (pad) MaterialTheme.typography.displayLarge else MaterialTheme.typography.displaySmall,
                        )
                        Spacer(Modifier.height(16.dp))
                        TokiText(
                            "TokiMusic 把网易云、QQ 音乐与本地音乐收进一个播放器：歌词带翻译与罗马音，还能和朋友一起听。花一分钟完成设置。",
                            style = if (pad) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.fillMaxWidth(if (pad) 0.55f else 1f),
                        )
                    }
                    1 -> Column {
                        OnboardingPage(
                            title = "选择音源",
                            body = "开启你使用的在线音源，本地音乐始终可用。之后可在设置中调整。",
                            pad = pad,
                        )
                        Spacer(Modifier.height(24.dp))
                        if (pad) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                            ) {
                                OnboardingToggleCard("NeteaseMusic", neteaseEnabled, Modifier.weight(1f)) {
                                    onSourceChange(it, qqEnabled)
                                }
                                OnboardingToggleCard("QQMusic", qqEnabled, Modifier.weight(1f)) {
                                    onSourceChange(neteaseEnabled, it)
                                }
                            }
                        } else {
                            SettingsRow("NeteaseMusic", horizontalPadding = 0.dp, trailing = {
                                TokiSwitch(neteaseEnabled, { onSourceChange(it, qqEnabled) })
                            })
                            SettingsRow("QQMusic", horizontalPadding = 0.dp, trailing = {
                                TokiSwitch(qqEnabled, { onSourceChange(neteaseEnabled, it) })
                            })
                        }
                    }
                    2 -> Column {
                        OnboardingPage(
                            title = "外观",
                            body = "深色为默认外观，也可以切换到浅色。",
                            pad = pad,
                        )
                        Spacer(Modifier.height(24.dp))
                        if (pad) {
                            OnboardingToggleCard(
                                "浅色模式", lightMode, Modifier.fillMaxWidth(0.5f), onLightModeChange,
                            )
                        } else {
                            SettingsRow("浅色模式", horizontalPadding = 0.dp, trailing = {
                                TokiSwitch(lightMode, onLightModeChange)
                            })
                        }
                    }
                    else -> OnboardingPage(
                        title = "一切就绪",
                        body = "登录后即可同步歌单与喜欢，开始听歌吧。",
                        pad = pad,
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    repeat(pages) { i ->
                        Box(
                            Modifier.size(if (i == page) 10.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (i == page) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                                ),
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier.clip(RoundedCornerShape(percent = 50))
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable { if (page < pages - 1) page++ else onFinish() }
                        .padding(horizontal = 28.dp, vertical = 14.dp),
                ) {
                    TokiText(
                        if (page < pages - 1) "下一步" else "开始使用",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingPage(title: String, body: String, pad: Boolean = false) {
    Column {
        TokiText(
            title,
            style = if (pad) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineMedium,
        )
        Spacer(Modifier.height(12.dp))
        TokiText(
            body,
            style = if (pad) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.fillMaxWidth(if (pad) 0.55f else 1f),
        )
    }
}

/** Pad 欢迎页选项卡（批次 D Pad 1）：surfaceContainer 圆角卡 +
 * 标题/开关横排，宽度由调用方 weight/比例给。 */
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
        TokiSwitch(checked, onChange)
    }
}
