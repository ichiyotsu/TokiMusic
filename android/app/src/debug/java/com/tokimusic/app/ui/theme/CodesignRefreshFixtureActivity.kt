package com.tokimusic.app.ui.theme

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.tokimusic.app.ui.HomeRefreshCoordinator
import io.github.ichiyotsu.codesign.blur.CodesignPullToRefresh
import io.github.ichiyotsu.codesign.blur.CodesignRefreshLabels
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay

/** Debug-only synthetic scroll fixture; never touches music/accounts. */
class CodesignRefreshFixtureActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val timeoutFixture = intent.getBooleanExtra("timeoutFixture", false)
        setContent {
            TokiMusicTheme(lightMode = true, accentArgb = 0xFF3F6AA1.toInt()) {
                CodesignRefreshFixture(timeoutFixture)
            }
        }
    }
}

@Composable
private fun CodesignRefreshFixture(timeoutFixture: Boolean) {
    var refreshing by remember { mutableStateOf(false) }
    var count by remember { mutableStateOf(0) }
    var showBody by remember { mutableStateOf(true) }
    val mode = if (timeoutFixture) "timeout" else "normal"
    val scope = rememberCoroutineScope()
    val finishFirst = remember { CompletableDeferred<Unit>() }
    val controller = remember(scope, mode) {
        HomeRefreshCoordinator(
            scope = scope,
            timeoutMs = if (timeoutFixture) 1_500 else 45_000,
            busy = { refreshing = it },
            invalidate = { android.util.Log.i("CodesignRefreshFixture", "mode=$mode invalidated=$count") },
            finished = { android.util.Log.i("CodesignRefreshFixture", "mode=$mode finished=$count outcome=$it") },
        )
    }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        if (showBody) {
            CodesignPullToRefresh(
                isRefreshing = refreshing,
                onRefresh = {
                    if (!refreshing) {
                        count++
                        val attempt = count
                        android.util.Log.i("CodesignRefreshFixture", "mode=$mode request=$attempt")
                        controller.start {
                            when {
                                timeoutFixture && attempt == 1 -> awaitCancellation()
                                timeoutFixture -> { delay(250); true }
                                attempt == 1 -> { finishFirst.await(); true }
                                else -> { delay(250); false }
                            }
                        }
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
        } else {
            Text("Fixture alternate page", Modifier.align(Alignment.Center))
        }
        Box(
            Modifier.fillMaxWidth().height(160.dp).background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center,
        ) {
            Text("Fixture fixed chrome")
            Text("Fixture switch", Modifier.align(Alignment.BottomStart)
                .clickable { showBody = !showBody }.padding(12.dp))
            if (!timeoutFixture) Text("Fixture finish", Modifier.align(Alignment.BottomEnd)
                .clickable { finishFirst.complete(Unit) }.padding(12.dp))
        }
    }
}
