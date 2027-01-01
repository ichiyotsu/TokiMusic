package com.tokimusic.app.ui.artist

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.tokimusic.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ArtistWordmarkTest {
    @Test fun sharedNamesNormalizeWithoutSubstringMatching() {
        assertEquals(R.drawable.artist_wordmark_blackpink, artistWordmarkResource(" ＢＬＡＣＫＰＩＮＫ ", 123, null))
        assertEquals(R.drawable.artist_wordmark_blackpink, artistWordmarkResource("블랙핑크", 0, "official"))
        assertNull(artistWordmarkResource("BLACKPINK Tribute", 123, null))
        assertNull(artistWordmarkResource("薛之谦", 5781, null))
    }

    @Test fun expandedCatalogResolvesExactAliasesAcrossSources() {
        assertEquals(R.drawable.artist_wordmark_bts, artistWordmarkResource("防弹少年团", 5, null))
        assertEquals(R.drawable.artist_wordmark_one_ok_rock, artistWordmarkResource("ＯＮＥ ＯＫ ＲＯＣＫ", 0, "singer"))
        assertEquals(R.drawable.artist_wordmark_le_sserafim, artistWordmarkResource("르세라핌", 0, "singer"))
        assertNull(artistWordmarkResource("Queen Tribute", 5, null))
        assertNull(artistWordmarkResource("ITZY", 0, ""))
    }

    @Test fun checkedProviderIdsPreventMatchingAnotherProfile() {
        assertEquals(R.drawable.artist_wordmark_taylor_swift, artistWordmarkResource("Taylor Swift", 44266, null))
        assertEquals(R.drawable.artist_wordmark_taylor_swift, artistWordmarkResource("Taylor Swift", 0, "000qrPik2w6lDr"))
        assertNull(artistWordmarkResource("Taylor Swift", 2, null))
        assertNull(artistWordmarkResource("Taylor Swift", 0, "anotherProfile"))
    }

    @Test fun everyBundledArtworkStillResolvesWithItsOwnIdentity() {
        val names = listOf(
            "YOASOBI" to R.drawable.artist_wordmark_yoasobi,
            "Adele" to R.drawable.artist_wordmark_adele,
            "Billie Eilish" to R.drawable.artist_wordmark_billie_eilish,
            "Taylor Swift" to R.drawable.artist_wordmark_taylor_swift,
            "BLACKPINK" to R.drawable.artist_wordmark_blackpink,
            "Coldplay" to R.drawable.artist_wordmark_coldplay,
            "Metallica" to R.drawable.artist_wordmark_metallica,
            "Radiohead" to R.drawable.artist_wordmark_radiohead,
            "Linkin Park" to R.drawable.artist_wordmark_linkin_park,
            "aespa" to R.drawable.artist_wordmark_aespa,
            "Ariana Grande" to R.drawable.artist_wordmark_ariana_grande,
            "BTS" to R.drawable.artist_wordmark_bts,
            "Daft Punk" to R.drawable.artist_wordmark_daft_punk,
            "ITZY" to R.drawable.artist_wordmark_itzy,
            "IVE" to R.drawable.artist_wordmark_ive,
            "LE SSERAFIM" to R.drawable.artist_wordmark_le_sserafim,
            "Muse" to R.drawable.artist_wordmark_muse,
            "Oasis" to R.drawable.artist_wordmark_oasis,
            "ONE OK ROCK" to R.drawable.artist_wordmark_one_ok_rock,
            "Perfume" to R.drawable.artist_wordmark_perfume,
            "Queen" to R.drawable.artist_wordmark_queen,
            "The Killers" to R.drawable.artist_wordmark_the_killers,
            "Twenty One Pilots" to R.drawable.artist_wordmark_twenty_one_pilots,
        )
        val checkedIds = mapOf(
            "YOASOBI" to 33927412L, "Adele" to 46487L,
            "Billie Eilish" to 11972054L, "Taylor Swift" to 44266L,
        )
        for ((name, drawable) in names) {
            assertEquals(name, drawable, artistWordmarkResource(name, checkedIds[name] ?: 1L, null))
            assertNull(artistWordmarkResource("$name Tribute", checkedIds[name] ?: 1L, null))
        }
        assertEquals(R.drawable.artist_wordmark_taylor_swift,
            artistWordmarkResource(" Taylor\u3000\t Swift ", 44266L, null))
        assertNull(artistWordmarkResource(" Taylor Swift ", 123L, null))
    }

    @Test fun fallbackUsesExpressiveScriptAppropriateTypeWithoutBreakingNativeShapes() {
        assertEquals(ArtistWordmarkScript.Latin, artistWordmarkScript("Édith Piaf"))
        assertEquals(ArtistWordmarkScript.EastAsian, artistWordmarkScript("薛之谦"))
        assertEquals(ArtistWordmarkScript.EastAsian, artistWordmarkScript("毛不易 Mao"))
        assertEquals(ArtistWordmarkScript.EastAsian, artistWordmarkScript("ヨルシカー"))
        assertEquals(ArtistWordmarkScript.EastAsian, artistWordmarkScript("뉴진스"))
        assertEquals(ArtistWordmarkScript.Native, artistWordmarkScript("محمد عبده"))
        assertEquals(ArtistWordmarkScript.Native, artistWordmarkScript("0123"))

        val latin = artistWordmarkTextStyle(TextStyle(), ArtistWordmarkScript.Latin)
        val eastAsian = artistWordmarkTextStyle(TextStyle(), ArtistWordmarkScript.EastAsian)
        val native = artistWordmarkTextStyle(TextStyle(), ArtistWordmarkScript.Native)
        assertEquals(FontWeight.SemiBold, latin.fontWeight)
        assertEquals(FontStyle.Normal, latin.fontStyle)
        assertEquals(ArtistDisplayFamily, latin.fontFamily)
        assertEquals(FontWeight.Black, eastAsian.fontWeight)
        assertEquals(FontFamily.Serif, eastAsian.fontFamily)
        assertEquals(0f, eastAsian.textGeometricTransform!!.skewX, 0.001f)
        assertEquals(1f, native.textGeometricTransform!!.scaleX, 0.001f)
        assertEquals(0f, native.textGeometricTransform!!.skewX, 0.001f)
    }

    @Test fun artworkFrameRespectsPaneAndIntrinsicProportions() {
        val wideLogo = artistWordmarkFrame(320f, 10f)!!
        assertEquals(320f, wideLogo.widthDp, 0.001f)
        assertEquals(32f, wideLogo.heightDp, 0.001f)
        val square = artistWordmarkFrame(320f, 1f)!!
        assertEquals(72f, square.widthDp, 0.001f)
        assertEquals(72f, square.heightDp, 0.001f)
        val tall = artistWordmarkFrame(460f, 0.75f)!!
        assertEquals(66f, tall.widthDp, 0.001f)
        assertEquals(88f, tall.heightDp, 0.001f)
        val tablet = artistWordmarkFrame(800f, 8f)!!
        assertEquals(420f, tablet.widthDp, 0.001f)
        assertEquals(8f, tablet.widthDp / tablet.heightDp, 0.001f)
        assertNull(artistWordmarkFrame(80f, 10f)) // Use readable display text.
        assertNull(artistWordmarkFrame(0f, 2f))
        assertNull(artistWordmarkFrame(Float.NaN, 2f))
        assertNull(artistWordmarkFrame(300f, Float.POSITIVE_INFINITY))
    }

}
