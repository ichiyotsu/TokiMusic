package com.tokimusic.app.ui.player

import com.tokimusic.app.data.lyric.LyricLine
import com.tokimusic.app.data.lyric.LyricWord
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * 本轮（0127）第 11 条：MiniPlayer 第一行实时歌词的回退规则。
 */
class MiniPlayerLyricTextTest {
    @Test fun playerMetadataKeepsSongAndArtistSeparateRegardlessOfLyrics() {
        val song = com.tokimusic.app.data.model.Song(1, "Song",
            listOf(com.tokimusic.app.data.model.Artist(1, "Artist")))
        assertEquals("Song" to "Artist", playerTitleMetadata(song))
        assertEquals("Song" to "", playerTitleMetadata(song.copy(artists = emptyList())))
    }

    @Test fun insLyricMetadataGapUsesTitleSizeAndProtectsShortPlayer() {
        assertEquals(60f, insLyricsToTitleGapDp(24f, false), 0.01f)
        assertEquals(19.2f, insLyricsToTitleGapDp(24f, true), 0.01f)
        assertEquals(72f, insLyricsToTitleGapDp(48f, false), 0.01f)
        assertEquals(20f, insLyricsToTitleGapDp(48f, true), 0.01f)
    }

    @Test fun insShowsCurrentAndNextTimedRowsWithoutFabricatingBlanks() {
        assertEquals(listOf(0, 1), insInlineLyricIndices(lines, 500))
        assertEquals(listOf(0, 1), insInlineLyricIndices(lines, 1_000))
        assertEquals(listOf(1), insInlineLyricIndices(lines, 5_000))
        assertEquals(emptyList<Int>(), insInlineLyricIndices(lines, 9_000))
        assertEquals(emptyList<Int>(), insInlineLyricIndices(emptyList(), 0))
        val three = listOf(line(1_000, "one"), line(5_000, "two"), line(9_000, "three"))
        assertEquals(listOf(1, 2), insInlineLyricIndices(three, 5_000))
    }

    private fun line(startMs: Long, text: String) =
        LyricLine(startMs, 1_000, listOf(LyricWord(startMs, 1_000, text)))

    private val lines = listOf(
        line(1_000, "第一句"),
        line(5_000, "第二句"),
        line(9_000, ""),
    )

    @Test fun noLyricsFallsBackToTitle() {
        assertEquals("歌名", miniPlayerLyricText(emptyList(), 3_000, "歌名"))
    }

    @Test fun beforeFirstLineFallsBackToTitle() {
        assertEquals("歌名", miniPlayerLyricText(lines, 500, "歌名"))
    }

    @Test fun currentLineFollowsPosition() {
        assertEquals("第一句", miniPlayerLyricText(lines, 1_000, "歌名"))
        assertEquals("第一句", miniPlayerLyricText(lines, 4_999, "歌名"))
        assertEquals("第二句", miniPlayerLyricText(lines, 5_000, "歌名"))
        assertEquals("第二句", miniPlayerLyricText(lines, 8_999, "歌名"))
    }

    @Test fun blankLineFallsBackToTitle() {
        // 间奏空行：回退歌名，第一行不留空。
        assertEquals("歌名", miniPlayerLyricText(lines, 9_500, "歌名"))
    }
}
