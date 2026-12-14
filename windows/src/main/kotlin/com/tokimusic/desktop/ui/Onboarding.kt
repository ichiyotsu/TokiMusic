package com.tokimusic.desktop.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tokimusic.desktop.ui.components.SettingsRow
import com.tokimusic.desktop.ui.components.TokiSwitch
import com.tokimusic.desktop.ui.components.TokiText
import com.tokimusic.desktop.ui.theme.DesktopChromeShape
import com.tokimusic.desktop.ui.theme.LocalDarkTheme

const val ONBOARDING_CURRENT_VERSION = 261203

enum class OnboardingKind { None, Welcome, WelcomeBack }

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

/** The same dot grid and outlined capsule are used for boot and first-run setup. */
@Composable
internal fun StartupCanvas(
    runningSetup: Boolean,
    windowChrome: @Composable BoxScope.() -> Unit,
    content: @Composable BoxScope.() -> Unit,
) {
    val dark = LocalDarkTheme.current
    val paper = if (dark) Color(0xFF171A20) else Color(0xFFFEFEFE)
    val ink = if (dark) Color(0xFFECEFF3) else Color(0xFF08090A)
    val dots = if (dark) Color(0xFF47505E) else Color(0xFFC6CED9)
    BoxWithConstraints(
        Modifier.fillMaxSize()
            .background(paper)
            .drawWithCache {
                val pitch = 48.dp.toPx()
                val radius = 3.4.dp.toPx()
                val margin = 14.dp.toPx()
                val gridBounds = size
                val positions = buildList {
                    var x = margin
                    while (x < gridBounds.width) {
                        var y = margin
                        while (y < gridBounds.height) {
                            add(Offset(x, y))
                            y += pitch
                        }
                        x += pitch
                    }
                }
                onDrawBehind { positions.forEach { drawCircle(dots, radius, it) } }
            },
    ) {
        val width = minOf(maxWidth * (if (runningSetup) 0.86f else 0.77f), 1100.dp)
        val height = if (runningSetup) {
            minOf(maxHeight * 0.74f, 540.dp)
        } else {
            minOf(width / 2.2f, maxHeight * 0.60f)
        }
        Box(
            Modifier.align(Alignment.Center)
                .width(width).height(height)
                .clip(DesktopChromeShape.capsule)
                .background(paper)
                .border(if (runningSetup) 5.dp else 7.dp, ink, DesktopChromeShape.capsule),
            contentAlignment = Alignment.Center,
        ) {
            if (runningSetup) {
                content()
            } else {
                TokiText(
                    "TokiMusic",
                    color = ink,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = (width.value * 0.073f).coerceIn(32f, 76f).sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
        }
        windowChrome()
    }
}

private enum class SetupStep { Welcome, Sources, Appearance, Downloads, Ready }

@Composable
internal fun StartupSetup(
    kind: OnboardingKind,
    neteaseEnabled: Boolean,
    qqEnabled: Boolean,
    lightMode: Boolean,
    downloadFolderLabel: String,
    onSourceChange: (netease: Boolean, qq: Boolean) -> Unit,
    onLightModeChange: (Boolean) -> Unit,
    onChooseDownloadFolder: () -> Unit,
    onFinish: () -> Unit,
) {
    var page by remember { mutableIntStateOf(0) }
    val steps = SetupStep.entries
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val side = (maxWidth * 0.16f).coerceAtLeast(32.dp)
        Column(
            Modifier.fillMaxSize().padding(horizontal = side, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onFinish) { TokiText("跳过") }
            }
            key(page) {
                Column(
                    Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    when (steps[page]) {
                        SetupStep.Welcome -> {
                            SetupTitle(
                                if (kind == OnboardingKind.WelcomeBack) "欢迎回到 TokiMusic" else "欢迎使用 TokiMusic",
                                "把在线和本地音乐放在一起。先设置音源、外观和下载目录。",
                            )
                        }
                        SetupStep.Sources -> {
                            SetupTitle("选择音源", "启用你使用的在线音源，本地音乐始终可用。")
                            SettingsRow("网易云音乐", horizontalPadding = 0.dp, trailing = {
                                TokiSwitch(neteaseEnabled, { onSourceChange(it, qqEnabled) })
                            })
                            SettingsRow("QQ 音乐", horizontalPadding = 0.dp, trailing = {
                                TokiSwitch(qqEnabled, { onSourceChange(neteaseEnabled, it) })
                            })
                        }
                        SetupStep.Appearance -> {
                            SetupTitle("选择外观", "在深色与浅色之间切换，看看你更喜欢哪一个。")
                            SettingsRow("浅色模式", horizontalPadding = 0.dp, trailing = {
                                TokiSwitch(lightMode, onLightModeChange)
                            })
                        }
                        SetupStep.Downloads -> {
                            SetupTitle("下载目录", "保留默认位置，或选择其他文件夹。Windows 离线下载目前还未开放。")
                            TokiText(
                                downloadFolderLabel,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Button(onClick = onChooseDownloadFolder) { TokiText("选择文件夹") }
                        }
                        SetupStep.Ready -> SetupTitle("一切就绪", "开始听歌吧。")
                    }
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(steps.size) { index ->
                    Box(
                        Modifier.size(7.dp).clip(CircleShape)
                            .background(if (index == page) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (page > 0) TextButton(onClick = { page-- }) { TokiText("上一步") }
                Button(onClick = { if (page == steps.lastIndex) onFinish() else page++ }) {
                    TokiText(if (page == steps.lastIndex) "开始使用" else "下一步")
                }
            }
        }
    }
}

@Composable
private fun SetupTitle(title: String, body: String) {
    TokiText(title, style = MaterialTheme.typography.headlineSmall)
    TokiText(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
