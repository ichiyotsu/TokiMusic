package com.tokimusic.app.ui.artist

import com.tokimusic.app.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
}
