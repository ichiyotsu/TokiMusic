package com.tokimusic.app.ui.artist

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.tokimusic.app.R
import com.tokimusic.app.ui.components.DetailTitle
import java.text.Normalizer
import java.util.Locale

private class ArtistWordmark(
    @DrawableRes val image: Int,
    val names: Set<String>,
    val neteaseId: Long? = null,
    val qqMid: String? = null,
)

private fun wordmarkName(name: String): String =
    Normalizer.normalize(name, Normalizer.Form.NFKC).trim().lowercase(Locale.ROOT)

private val artistWordmarks = listOf(
    ArtistWordmark(R.drawable.artist_wordmark_yoasobi, setOf("YOASOBI"), neteaseId = 33927412L),
    ArtistWordmark(R.drawable.artist_wordmark_adele, setOf("Adele", "阿黛尔", "愛黛兒"), neteaseId = 46487L),
    ArtistWordmark(R.drawable.artist_wordmark_billie_eilish, setOf("Billie Eilish", "比莉·艾利什"), neteaseId = 11972054L),
    ArtistWordmark(R.drawable.artist_wordmark_taylor_swift, setOf("Taylor Swift", "泰勒·斯威夫特", "泰勒絲"), neteaseId = 44266L, qqMid = "000qrPik2w6lDr"),
    ArtistWordmark(R.drawable.artist_wordmark_blackpink, setOf("BLACKPINK", "블랙핑크")),
    ArtistWordmark(R.drawable.artist_wordmark_coldplay, setOf("Coldplay", "酷玩乐队", "酷玩樂團")),
    ArtistWordmark(R.drawable.artist_wordmark_metallica, setOf("Metallica", "金属乐队", "金屬製品樂團")),
    ArtistWordmark(R.drawable.artist_wordmark_radiohead, setOf("Radiohead", "电台司令", "電台司令")),
    ArtistWordmark(R.drawable.artist_wordmark_linkin_park, setOf("Linkin Park", "林肯公园", "聯合公園")),
    ArtistWordmark(R.drawable.artist_wordmark_aespa, setOf("aespa", "에스파")),
).flatMap { entry -> entry.names.map { wordmarkName(it) to entry } }.toMap()

/** Exact names only; where a provider ID has been checked, it must also match. */
@DrawableRes
internal fun artistWordmarkResource(name: String, neteaseId: Long, qqMid: String?): Int? {
    val match = artistWordmarks[wordmarkName(name)] ?: return null
    if (qqMid == null && (neteaseId <= 0 || match.neteaseId?.let { it != neteaseId } == true)) return null
    if (qqMid != null && (qqMid.isBlank() || match.qqMid?.let { it != qqMid } == true)) return null
    return match.image
}

@Composable
internal fun ArtistWordmarkTitle(name: String, neteaseId: Long, qqMid: String?, color: Color) {
    val resource = artistWordmarkResource(name, neteaseId, qqMid)
    if (resource == null) {
        DetailTitle(name, color)
        return
    }
    val painter = painterResource(resource)
    val intrinsic = painter.intrinsicSize
    val aspect = intrinsic.width / intrinsic.height
    if (!aspect.isFinite() || aspect <= 0f) {
        DetailTitle(name, color)
        return
    }
    BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        val width = minOf(maxWidth, 288.dp, 56.dp * aspect)
        Image(
            painter = painter,
            contentDescription = name,
            modifier = Modifier.width(width).height(width / aspect),
            alignment = Alignment.CenterStart,
            contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(color),
        )
    }
}
