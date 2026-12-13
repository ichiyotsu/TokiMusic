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
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.tokimusic.desktop.ui.components.SettingsRow
import com.tokimusic.desktop.ui.components.TokiSwitch
import com.tokimusic.desktop.ui.components.TokiText
import com.tokimusic.desktop.ui.theme.TokiGlassBackdrop

/**
 * 启动教程（2026-12-11 大改版第 10 项；Android ui/Onboarding.kt
 * 移植）：4 页（欢迎→音源→外观→完成），可跳过，只弹一次。
 * 新装「欢迎使用」、升级「欢迎回到」，判定口径与 Android 一致。
 * Windows 内部版本号以 packageVersion 0.1.33 对应的 33 为准
 * （与 Android versionCode 同为单调整数，判定函数逐字移植）。
 */
const val ONBOARDING_CURRENT_VERSION = 33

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
) {
    var page by remember { mutableIntStateOf(0) }
    val pages = 4
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f)),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.width(520.dp).height(560.dp).clip(RoundedCornerShape(32.dp)),
        ) {
            TokiGlassBackdrop(shape = RoundedCornerShape(32.dp), modifier = Modifier.matchParentSize())
            Column(Modifier.fillMaxSize().padding(32.dp)) {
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
                        0 -> OnboardingPage(
                            title = if (kind == OnboardingKind.WelcomeBack) "欢迎回到" else "欢迎使用",
                            body = "TokiMusic 把网易云、QQ 音乐与本地音乐收进一个播放器。花一分钟完成设置。",
                        )
                        1 -> Column {
                            OnboardingPage(
                                title = "选择音源",
                                body = "开启你使用的在线音源，本地音乐始终可用。之后可在设置中调整。",
                            )
                            Spacer(Modifier.height(16.dp))
                            SettingsRow("NeteaseMusic", horizontalPadding = 0.dp, trailing = {
                                TokiSwitch(neteaseEnabled, { onSourceChange(it, qqEnabled) })
                            })
                            SettingsRow("QQMusic", horizontalPadding = 0.dp, trailing = {
                                TokiSwitch(qqEnabled, { onSourceChange(neteaseEnabled, it) })
                            })
                        }
                        2 -> Column {
                            OnboardingPage(
                                title = "外观",
                                body = "深色为默认外观，也可以切换到浅色。",
                            )
                            Spacer(Modifier.height(16.dp))
                            SettingsRow("浅色模式", horizontalPadding = 0.dp, trailing = {
                                TokiSwitch(lightMode, onLightModeChange)
                            })
                        }
                        else -> OnboardingPage(
                            title = "一切就绪",
                            body = "登录后即可同步歌单与喜欢，开始听歌吧。",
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
}

@Composable
private fun OnboardingPage(title: String, body: String) {
    Column {
        TokiText(title, style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(16.dp))
        TokiText(
            body,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
