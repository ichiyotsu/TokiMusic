package com.tokimusic.app.ui.theme

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.ichiyotsu.codesign.blur.CodesignChromeEdge
import io.github.ichiyotsu.codesign.blur.CodesignDockItem
import io.github.ichiyotsu.codesign.blur.CodesignIconDock
import io.github.ichiyotsu.codesign.blur.CodesignGaussianPreset
import io.github.ichiyotsu.codesign.blur.CodesignProgressiveBar
import io.github.ichiyotsu.codesign.blur.codesignBackdropSource
import io.github.ichiyotsu.codesign.blur.codesignGlassSurface
import io.github.ichiyotsu.codesign.blur.rememberCodesignBackdrop

/** Only present in debug APK; controlled pixels with no media/cloud/account content. */
class CodesignRendererFixtureActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.tokimusic.app.data.AppLocale.localizedContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val percentage = intent.getIntExtra("preset", 50)
        if (intent.getBooleanExtra("settings", false)) {
            // Debug-only isolated emulator entry uses the production SettingsPage.
            val vm = androidx.lifecycle.ViewModelProvider(this)[com.tokimusic.app.ui.AppViewModel::class.java]
            setContent {
                var theme by androidx.compose.runtime.remember {
                    androidx.compose.runtime.mutableStateOf(ThemePreferences(reduceMotion = true, lightMode = true))
                }
                TokiMusicTheme(reduceMotion = theme.reduceMotion, lightMode = theme.lightMode,
                    glassVisualization = theme.glassVisualization) {
                    com.tokimusic.app.ui.settings.SettingsPage(
                        vm = vm, theme = theme, onTheme = { theme = it },
                        onClose = { finish() }, pad = false, active = true,
                    )
                }
            }
        } else setContent { CodesignRendererFixture(percentage) }
    }
}

@Composable
private fun CodesignRendererFixture(percent: Int) {
    val source = rememberCodesignBackdrop()
    val preset = CodesignGaussianPreset.forPercent(percent)
    val veil = Color(0xFFF7F7F8)
    Box(Modifier.fillMaxSize()) {
        Canvas(Modifier.matchParentSize().codesignBackdropSource(source)) {
            val stripeWidth = 8.dp.toPx()
            var x = 0f
            var stripe = 0
            while (x < size.width) {
                drawRect(if (stripe % 2 == 0) Color.Red else Color.Blue,
                    topLeft = Offset(x, 0f), size = Size(stripeWidth, size.height))
                x += stripeWidth
                stripe += 1
            }
        }
        CodesignProgressiveBar(source, 160.dp, veil,
            modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
            edge = CodesignChromeEdge.Top, preset = preset)
        // Bottom region intentionally remains clear outside the clipped dock.
        val shape = RoundedCornerShape(50)
        val dockGlass = Modifier.clip(shape).codesignGlassSurface(source, preset, veil, shape)
        Row(Modifier.align(Alignment.BottomCenter).padding(bottom = 32.dp),
            verticalAlignment = Alignment.CenterVertically) {
            CodesignIconDock(
                items = listOf(
                    CodesignDockItem(Icons.Rounded.Home, "Home"),
                    CodesignDockItem(Icons.Rounded.Explore, "Explore"),
                    CodesignDockItem(Icons.Rounded.LibraryMusic, "Library"),
                ),
                selectedIndex = 1,
                onSelect = {},
                glass = dockGlass,
                ink = Color.Black,
                dark = false,
                reduceMotion = true,
                modifier = Modifier.width(208.dp),
                itemWidth = 64.dp,
            )
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(56.dp).then(dockGlass), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Search, contentDescription = "Search", tint = Color.Black,
                    modifier = Modifier.size(24.dp))
            }
        }
    }
}
