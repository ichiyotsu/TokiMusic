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

    @Test fun checkedProviderIdsPreventMatchingAnotherProfile() {
        assertEquals(R.drawable.artist_wordmark_taylor_swift, artistWordmarkResource("Taylor Swift", 44266, null))
        assertEquals(R.drawable.artist_wordmark_taylor_swift, artistWordmarkResource("Taylor Swift", 0, "000qrPik2w6lDr"))
        assertNull(artistWordmarkResource("Taylor Swift", 2, null))
        assertNull(artistWordmarkResource("Taylor Swift", 0, "anotherProfile"))
    }
}
