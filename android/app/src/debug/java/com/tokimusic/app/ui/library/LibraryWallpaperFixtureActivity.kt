package com.tokimusic.app.ui.library

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.tokimusic.app.ui.theme.TokiMusicTheme

/** Debug only: uses a generated MediaStore photo and production library UI. */
class LibraryWallpaperFixtureActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.tokimusic.app.data.AppLocale.localizedContext(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val vm = androidx.lifecycle.ViewModelProvider(this)[com.tokimusic.app.ui.AppViewModel::class.java]
        setContent {
            TokiMusicTheme(reduceMotion = true, lightMode = true) {
                LibraryWallpaperFixture(vm, intent.getBooleanExtra("reuse_wallpaper", false))
            }
        }
    }
}

/** Production library, with one generated test photo and no account/music input. */
@Composable
private fun LibraryWallpaperFixture(vm: com.tokimusic.app.ui.AppViewModel, reuse: Boolean) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val store = vm.store.libraryBackground
    var ready by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (!reuse) {
            val uri = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val resolver = context.contentResolver
                val imageUri = requireNotNull(resolver.insert(
                    android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    android.content.ContentValues().apply {
                        put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, "tokimusic-debug-wallpaper.png")
                        put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
                        put(android.provider.MediaStore.Images.Media.IS_PENDING, 1)
                    },
                ))
                val bitmap = android.graphics.Bitmap.createBitmap(720, 1600, android.graphics.Bitmap.Config.ARGB_8888)
                try {
                    val canvas = android.graphics.Canvas(bitmap)
                    val paint = android.graphics.Paint()
                    for (x in 0 until 720 step 16) {
                        paint.color = if ((x / 16) % 2 == 0) android.graphics.Color.RED else android.graphics.Color.BLUE
                        canvas.drawRect(x.toFloat(), 0f, (x + 16).toFloat(), 1600f, paint)
                    }
                    resolver.openOutputStream(imageUri)!!.use {
                        check(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it))
                    }
                } finally {
                    bitmap.recycle()
                }
                resolver.update(imageUri, android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Images.Media.IS_PENDING, 0)
                }, null, null)
                imageUri
            }
            try {
                check(store.replaceImage(uri))
                val revision = store.imageRevision
                val bytes = store.imageFile.readBytes()
                // Invalid selection must not destroy current wallpaper.
                check(!store.replaceImage(android.net.Uri.parse("content://${context.packageName}.invalid/missing")))
                check(store.imageRevision == revision && store.imageFile.readBytes().contentEquals(bytes))
            } finally {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    context.contentResolver.delete(uri, null, null)
                }
            }
            store.update(com.tokimusic.app.data.LibraryBackgroundPreferences(imageOpacity = 100, rowOpacity = 35, rowBlurDp = 32))
        }
        check(store.imageRevision != null && store.imageFile.isFile)
        check(store.preferences.imageOpacity == 100 && store.preferences.rowOpacity == 35 && store.preferences.rowBlurDp == 32)
        ready = true
        android.util.Log.i("LibraryWallpaperFixture", "Private copy and library preferences verified; reuse=$reuse")
    }
    if (ready) {
        var section by androidx.compose.runtime.remember {
            androidx.compose.runtime.mutableStateOf<com.tokimusic.app.ui.library.LibrarySection?>(null)
        }
        com.tokimusic.app.ui.library.LibraryScreen(
            vm = vm, topPadding = 28.dp, bottomPadding = 24.dp,
            onOpenSettings = {}, onOpenPlaylist = {}, section = section,
            onOpenSection = { section = it }, onCloseSection = { section = null },
        )
    }
}
