package com.tokimusic.app.ui.artist

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import coil.size.Scale
import com.tokimusic.app.R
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
    ArtistWordmark(R.drawable.artist_wordmark_ariana_grande, setOf("Ariana Grande", "爱莉安娜·格兰德", "亞莉安娜·格蘭德")),
    ArtistWordmark(R.drawable.artist_wordmark_bts, setOf("BTS", "防弹少年团", "防彈少年團", "방탄소년단")),
    ArtistWordmark(R.drawable.artist_wordmark_daft_punk, setOf("Daft Punk", "蠢朋克")),
    ArtistWordmark(R.drawable.artist_wordmark_itzy, setOf("ITZY", "있지")),
    ArtistWordmark(R.drawable.artist_wordmark_ive, setOf("IVE", "아이브")),
    ArtistWordmark(R.drawable.artist_wordmark_le_sserafim, setOf("LE SSERAFIM", "르세라핌")),
    ArtistWordmark(R.drawable.artist_wordmark_muse, setOf("Muse", "缪斯乐队", "謬思合唱團")),
    ArtistWordmark(R.drawable.artist_wordmark_oasis, setOf("Oasis", "绿洲乐队", "綠洲合唱團")),
    ArtistWordmark(R.drawable.artist_wordmark_one_ok_rock, setOf("ONE OK ROCK")),
    ArtistWordmark(R.drawable.artist_wordmark_perfume, setOf("Perfume", "パフューム")),
    ArtistWordmark(R.drawable.artist_wordmark_queen, setOf("Queen", "皇后乐队", "皇后合唱團")),
    ArtistWordmark(R.drawable.artist_wordmark_the_killers, setOf("The Killers", "杀手乐队", "殺手樂團")),
    ArtistWordmark(R.drawable.artist_wordmark_twenty_one_pilots, setOf("Twenty One Pilots")),
).flatMap { entry -> entry.names.map { wordmarkName(it) to entry } }.toMap()

/** Exact names only; where a provider ID has been checked, it must also match. */
@DrawableRes
internal fun artistWordmarkResource(name: String, neteaseId: Long, qqMid: String?): Int? {
    val match = artistWordmarks[wordmarkName(name)] ?: return null
    if (qqMid == null && (neteaseId <= 0 || match.neteaseId?.let { it != neteaseId } == true)) return null
    if (qqMid != null && (qqMid.isBlank() || match.qqMid?.let { it != qqMid } == true)) return null
    return match.image
}

private fun Painter.wordmarkAspect(): Float? {
    val size = intrinsicSize
    return (size.width / size.height).takeIf { it.isFinite() && it > 0f }
}

@Composable
internal fun ArtistWordmarkTitle(
    name: String,
    neteaseId: Long,
    qqMid: String?,
    color: Color,
    qqWordmarkUrl: String? = null,
) {
    // Only provider-verified artwork reaches this renderer. Keep the offline
    // title visible until Coil actually decodes the remote artwork.
    val remote = if (qqWordmarkUrl != null) {
        val context = LocalContext.current
        val request = remember(context, qqWordmarkUrl) {
            ImageRequest.Builder(context).data(qqWordmarkUrl).size(864, 168).scale(Scale.FIT).build()
        }
        key(qqWordmarkUrl) {
            rememberAsyncImagePainter(request).let {
                if (it.state is AsyncImagePainter.State.Success && it.wordmarkAspect() != null) it else null
            }
        }
    } else null
    val resource = if (remote == null) artistWordmarkResource(name, neteaseId, qqMid) else null
    val painter = remote ?: resource?.let { painterResource(it) }
    val aspect = painter?.wordmarkAspect()
    BoxWithConstraints(
        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).semantics(mergeDescendants = true) { heading() },
        contentAlignment = Alignment.CenterStart,
    ) {
        if (painter != null && aspect != null) {
            val width = minOf(maxWidth, 288.dp, 56.dp * aspect)
            Image(
                painter = painter,
                contentDescription = name,
                modifier = Modifier.width(width).height(width / aspect),
                alignment = Alignment.CenterStart,
                contentScale = ContentScale.Fit,
                colorFilter = ColorFilter.tint(color),
            )
        } else {
            // A native text treatment for every artist (including offline).
            // It is not represented as an official/provider-supplied logo.
            val compact = remember(name) { name.codePointCount(0, name.length) > 18 }
            BasicText(
                text = name,
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = color,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Black,
                    fontSize = if (compact) 32.sp else 42.sp,
                    letterSpacing = (-0.018).em,
                    lineHeight = 1.12.em,
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
