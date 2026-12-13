package com.tokimusic.app.ui.settings

import com.tokimusic.app.R
import org.junit.Assert.assertEquals
import org.junit.Test

/** 成就页加入天数（2026-12-11 第 8 项后只留本地 TokiMusic 陪伴）。 */
class AchievementsTest {

    private val now = 1_000_000_000_000L
    private val day = 86_400_000L

    @Test
    fun emptyWhenNeverLoggedIn() {
        assertEquals(emptyList<JoinedDayEntry>(), joinedDaysEntries(0L, now))
    }

    @Test
    fun tokiMusicOnly() {
        val entries = joinedDaysEntries(now - 3 * day, now)
        assertEquals(listOf(JoinedDayEntry("TokiMusic", R.drawable.ic_launcher_foreground, 3, "2001-09-06")), entries)
    }

    @Test
    fun formatJoinDateIsUtcYmd() {
        assertEquals("2001-09-09", formatJoinDate(now))
        assertEquals("1970-01-01", formatJoinDate(0L))
    }

    @Test
    fun achievementDetailCarriesNameProgressAndState() {
        val toki = achievementDetail(JoinedDayEntry("TokiMusic", R.drawable.ic_launcher_foreground, 42))
        assertEquals("TokiMusic 陪伴", toki.title)
        assertEquals("已加入 42 天", toki.progressText)
        assertEquals("已达成", toki.statusText)
    }
}
