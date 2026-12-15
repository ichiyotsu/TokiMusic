package com.tokimusic.app.data.api

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QqSingerWordmarkTest {
    private val joker = "002J4UUk29y8BY"
    private val taylor = "000qrPik2w6lDr"
    private val png = "https://music-conf-cdn.y.qq.com/ocs/pp/15c266/example/wordmark.png"

    private fun header(mid: String, type: Int, source: String) = JSONObject()
        .put("SingerMid", mid)
        .put("SingerNameSpecialDisplay", JSONObject().put("DisplayType", type).put("PicFile", source))

    @Test fun sameArtistLinkRequiresBothProviderIdAndRecognizedName() {
        assertEquals(joker, linkedQqWordmarkMid(5781L, "薛之谦"))
        assertEquals(joker, linkedQqWordmarkMid(5781L, "薛之謙"))
        assertNull(linkedQqWordmarkMid(1L, "薛之谦"))
        assertNull(linkedQqWordmarkMid(5781L, "其他歌手"))
    }

    @Test fun acceptsAnyMatchingArtistWithStandaloneCdnArtwork() {
        assertEquals(png, qqSingerWordmarkUrl(header(joker, 2, png), joker))
        assertEquals(png, qqSingerWordmarkUrl(header(taylor, 2, png), taylor))
    }

    @Test fun missingArtworkAndMismatchedArtistUseTheFallback() {
        assertNull(qqSingerWordmarkUrl(null, joker))
        assertNull(qqSingerWordmarkUrl(header(joker, 0, png), joker))
        assertNull(qqSingerWordmarkUrl(header(joker, 2, ""), joker))
        assertNull(qqSingerWordmarkUrl(header(joker, 2, png), taylor))
    }

    @Test fun acceptsNeitherUntrustedOriginsNorNonImageResources() {
        val rejected = listOf(
            png.replace("https:", "http:"),
            png.replace("music-conf-cdn.y.qq.com", "music-conf-cdn.y.qq.com.example.net"),
            png.replace("music-conf-cdn.y.qq.com", "user@music-conf-cdn.y.qq.com"),
            png.replace("/ocs/pp/", "/other/"),
            png.replace("wordmark.png", "page.html"),
            "file:///tmp/artist.png",
        )
        rejected.forEach { assertNull(it, qqSingerWordmarkUrl(header(joker, 2, it), joker)) }
    }
}
