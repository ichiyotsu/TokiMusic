package com.tokimusic.app.ui.theme

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.ichiyotsu.codesign.blur.CodesignPullToRefresh
import io.github.ichiyotsu.codesign.blur.CodesignRefreshLabels
import kotlinx.coroutines.delay

/** Debug-only synthetic scroll/gesture fixture; never touches music or account data. */
class CodesignRefreshFixtureActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        setContent {
            TokiMusicTheme(lightMode = true, accentArgb = 0xFF3F6AA1.toInt()) { CodesignRefreshFixture() }
        }
    }
}

@Composable
private fun CodesignRefreshFixture() {
    var refreshing by remember { mutableStateOf(false) }
    var count by remember { mutableStateOf(0) }
    LaunchedEffect(refreshing) {
        if (refreshing) {
            delay(20_000)
            refreshing = false
            android.util.Log.i("CodesignRefreshFixture", "finished=$count")
        }
    }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        CodesignPullToRefresh(
            isRefreshing = refreshing,
            onRefresh = {
                if (!refreshing) {
                    count++
                    refreshing = true
                    android.util.Log.i("CodesignRefreshFixture", "request=$count")
                }
            },
            labels = CodesignRefreshLabels("Fixture pull", "Fixture release", "Fixture refreshing", "Fixture complete"),
            bodyContentTop = 186.dp,
            chromeBottom = 160.dp,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = 186.dp),
            ) {
                items(30) { index ->
                    Box(Modifier.fillMaxWidth().height(60.dp), contentAlignment = Alignment.Center) {
                        Text("Fixture row ${index + 1}")
                    }
                }
            }
        }
        // This persistent chrome is deliberately a sibling of the refresh body.
        Box(
            Modifier.fillMaxWidth().height(160.dp).background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center,
        ) {
            Text("Fixture fixed chrome")
        }
    }
}
