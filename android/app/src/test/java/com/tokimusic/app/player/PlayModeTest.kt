package com.tokimusic.app.player

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/** 0.1.12 播放器升级：播放模式切换、随机下一首、随机起始下标。 */
class PlayModeTest {

    @Test
    fun tappingInactivePillActivatesIt() {
        assertEquals(PlayMode.Shuffle, nextModeAfterTap(PlayMode.Sequential, PlayMode.Shuffle))
        assertEquals(PlayMode.Reverse, nextModeAfterTap(PlayMode.Sequential, PlayMode.Reverse))
        assertEquals(PlayMode.RepeatAll, nextModeAfterTap(PlayMode.Shuffle, PlayMode.RepeatAll))
        assertEquals(PlayMode.RepeatOne, nextModeAfterTap(PlayMode.RepeatAll, PlayMode.RepeatOne))
    }

    @Test
    fun tappingActivePillReturnsToSequential() {
        assertEquals(PlayMode.Sequential, nextModeAfterTap(PlayMode.Shuffle, PlayMode.Shuffle))
        assertEquals(PlayMode.Sequential, nextModeAfterTap(PlayMode.Reverse, PlayMode.Reverse))
        assertEquals(PlayMode.Sequential, nextModeAfterTap(PlayMode.RepeatAll, PlayMode.RepeatAll))
        assertEquals(PlayMode.Sequential, nextModeAfterTap(PlayMode.RepeatOne, PlayMode.RepeatOne))
    }

    @Test
    fun queueSegmentAlwaysSelectsExactlyOne() {
        // 0124 第 5 项 + 本轮（0135）：三段 = 顺序 / 随机 / 循环
        // （RepeatOne）；RepeatAll 与 Reverse 已无顶栏入口，归顺序段
        // ——任何状态下恰有一段选中。
        assertEquals(0, queueModeSegment(PlayMode.Sequential))
        assertEquals(1, queueModeSegment(PlayMode.Shuffle))
        assertEquals(2, queueModeSegment(PlayMode.RepeatOne))
        assertEquals(0, queueModeSegment(PlayMode.RepeatAll))
        assertEquals(0, queueModeSegment(PlayMode.Reverse))
    }

    @Test
    fun singleButtonTogglesSequentialAndShuffle() {
        // 0.1.14 第 7 项：歌单页单按钮位是“随机开 / 关”——随机时回顺
        // 序，其余（顺序 / 倒序 / 列表循环 / 单曲循环）都切到随机。
        assertEquals(PlayMode.Shuffle, nextModeAfterSingleButtonTap(PlayMode.Sequential))
        assertEquals(PlayMode.Sequential, nextModeAfterSingleButtonTap(PlayMode.Shuffle))
        assertEquals(PlayMode.Shuffle, nextModeAfterSingleButtonTap(PlayMode.Reverse))
        assertEquals(PlayMode.Shuffle, nextModeAfterSingleButtonTap(PlayMode.RepeatAll))
        assertEquals(PlayMode.Shuffle, nextModeAfterSingleButtonTap(PlayMode.RepeatOne))
    }

    @Test
    fun tappingSequentialPillStaysSequential() {
        // 0.1.13 第 17 项：顺序播放 pill 是模式之一；点已激活的
        // 顺序 pill 回顺序（不变），点其他模式再点顺序切回顺序。
        assertEquals(PlayMode.Sequential, nextModeAfterTap(PlayMode.Sequential, PlayMode.Sequential))
        assertEquals(PlayMode.Sequential, nextModeAfterTap(PlayMode.Shuffle, PlayMode.Sequential))
        assertEquals(PlayMode.Sequential, nextModeAfterTap(PlayMode.Reverse, PlayMode.Sequential))
        assertEquals(PlayMode.Sequential, nextModeAfterTap(PlayMode.RepeatAll, PlayMode.Sequential))
        assertEquals(PlayMode.Sequential, nextModeAfterTap(PlayMode.RepeatOne, PlayMode.Sequential))
    }

    @Test
    fun allModesAreMutuallyExclusive() {
        // 0.1.13 第 17 / 25 项 + 0.1.18 第 10 项：五个模式同一时间只能
        // 选一个——点任一 pill 得到且只得到该模式（单一 playMode 状态保证）。
        val modes = listOf(PlayMode.Sequential, PlayMode.Shuffle, PlayMode.Reverse, PlayMode.RepeatAll, PlayMode.RepeatOne)
        for (current in modes) {
            for (tapped in modes) {
                val next = nextModeAfterTap(current, tapped)
                assertTrue(next in modes)
                if (current == tapped) assertEquals(PlayMode.Sequential, next)
                else assertEquals(tapped, next)
            }
        }
    }

    @Test
    fun shuffleRoundIsACompletePermutationAndStopsAtEnd() {
        for (size in 1..30) {
            for (start in 0 until size) {
                val order = createShuffleOrder(size, start, Random(size * 31 + start))
                assertEquals(start, order.first())
                assertEquals((0 until size).toSet(), order.toSet())
                assertEquals(size, order.size)
                val played = mutableListOf<Int>()
                var index: Int? = start
                while (index != null) {
                    val current = index
                    played.add(current)
                    index = nextIndexForMode(PlayMode.Shuffle, size, current, order)
                }
                assertEquals(order, played)
                assertNull(shuffleNextIndex(order, order.last()))
                assertNull(shufflePreviousIndex(order, start))
                if (size > 1) assertEquals(start, shufflePreviousIndex(order, order[1]))
            }
        }
        assertTrue(createShuffleOrder(0, 0).isEmpty())
        assertTrue(createShuffleOrder(5, -1).isEmpty())
    }

    @Test
    fun insertedNextTrackPreservesExistingShuffleHistoryAndIsNext() {
        val order = listOf(2, 0, 4, 1, 3)
        // At original index 0, insert new index 1 after current in original queue.
        val inserted = shuffleOrderAfterInsertion(order, 1, 0)
        assertEquals(listOf(3, 0, 1, 5, 2, 4), inserted)
        assertEquals((0 until 6).toSet(), inserted.toSet())
        assertEquals(1, shuffleNextIndex(inserted, 0))
        assertEquals(3, shufflePreviousIndex(inserted, 0))
    }

    @Test
    fun reverseNextGoesToPreviousIndexAndStopsAtFirst() {
        assertEquals(2, nextReverseIndex(queueSize = 5, currentIndex = 3))
        assertEquals(0, nextReverseIndex(queueSize = 5, currentIndex = 1))
        assertNull(nextReverseIndex(queueSize = 5, currentIndex = 0))
    }

    @Test
    fun reversePreviousGoesToNextIndexAndStopsAtLast() {
        assertEquals(4, prevReverseIndex(queueSize = 5, currentIndex = 3))
        assertEquals(1, prevReverseIndex(queueSize = 5, currentIndex = 0))
        assertNull(prevReverseIndex(queueSize = 5, currentIndex = 4))
        assertNull(prevReverseIndex(queueSize = 1, currentIndex = 0))
    }

    // ---- 本轮（0135）：nextIndexForMode 五模式「下一首」决策 ----

    @Test
    fun nextForSequentialAdvancesAndStopsAtEnd() {
        assertEquals(1, nextIndexForMode(PlayMode.Sequential, queueSize = 5, currentIndex = 0))
        assertEquals(4, nextIndexForMode(PlayMode.Sequential, queueSize = 5, currentIndex = 3))
        assertNull(nextIndexForMode(PlayMode.Sequential, queueSize = 5, currentIndex = 4))
        assertNull(nextIndexForMode(PlayMode.Sequential, queueSize = 1, currentIndex = 0))
    }

    @Test
    fun shuffleUsesTheExactPlannedRoute() {
        val order = listOf(0, 1, 4, 5, 3, 2)
        assertEquals(1, nextIndexForMode(PlayMode.Shuffle, 6, 0, order))
        assertEquals(4, nextIndexForMode(PlayMode.Shuffle, 6, 1, order))
        assertEquals(5, nextIndexForMode(PlayMode.Shuffle, 6, 4, order))
        assertEquals(3, nextIndexForMode(PlayMode.Shuffle, 6, 5, order))
        assertEquals(2, nextIndexForMode(PlayMode.Shuffle, 6, 3, order))
        assertNull(nextIndexForMode(PlayMode.Shuffle, 6, 2, order))
        assertNull(nextIndexForMode(PlayMode.Shuffle, 1, 0, listOf(0)))
    }

    @Test
    fun nextForReverseGoesBackAndStopsAtHead() {
        assertEquals(2, nextIndexForMode(PlayMode.Reverse, queueSize = 5, currentIndex = 3))
        assertEquals(0, nextIndexForMode(PlayMode.Reverse, queueSize = 5, currentIndex = 1))
        assertNull(nextIndexForMode(PlayMode.Reverse, queueSize = 5, currentIndex = 0))
        assertNull(nextIndexForMode(PlayMode.Reverse, queueSize = 1, currentIndex = 0))
    }

    @Test
    fun nextForRepeatAllWrapsAround() {
        assertEquals(3, nextIndexForMode(PlayMode.RepeatAll, queueSize = 5, currentIndex = 2))
        assertEquals(0, nextIndexForMode(PlayMode.RepeatAll, queueSize = 5, currentIndex = 4))
        // 单曲：回绕到自己（重播）。
        assertEquals(0, nextIndexForMode(PlayMode.RepeatAll, queueSize = 1, currentIndex = 0))
    }

    @Test
    fun nextForRepeatOneIsAlwaysCurrent() {
        // 用户原话：循环模式只能选中当前歌曲反复播放——任何位置、
        // 包括队尾与单曲，目标都是当前曲自己。
        for (size in 1..6) {
            for (i in 0 until size) {
                assertEquals(i, nextIndexForMode(PlayMode.RepeatOne, queueSize = size, currentIndex = i))
            }
        }
    }

    @Test
    fun nextForInvalidInputsIsNull() {
        // 空队列 / 下标越界：五种模式一律不动。
        val modes = listOf(PlayMode.Sequential, PlayMode.Shuffle, PlayMode.Reverse, PlayMode.RepeatAll, PlayMode.RepeatOne)
        for (mode in modes) {
            assertNull(nextIndexForMode(mode, queueSize = 0, currentIndex = 0))
            assertNull(nextIndexForMode(mode, queueSize = 5, currentIndex = -1))
            assertNull(nextIndexForMode(mode, queueSize = 5, currentIndex = 5))
        }
    }

    @Test
    fun shuffleStartIndexStaysInRange() {
        val random = Random(123)
        repeat(200) {
            assertTrue(shuffleStartIndex(queueSize = 8, random = random) in 0 until 8)
        }
        assertEquals(0, shuffleStartIndex(queueSize = 0))
    }

    @Test
    fun expandedQueueModesAreExclusiveAndKeepOtherModesHonest() {
        val expected = listOf(PlayMode.Sequential, PlayMode.RepeatOne, PlayMode.Shuffle)
        assertEquals(expected, expandedQueuePlayModes)
        for (current in PlayMode.entries) {
            assertEquals(expected.indexOf(current), expandedQueueModeIndex(current))
            for (target in expected.indices) {
                val selected = expandedQueueModeAfterTap(target)
                assertEquals(expected[target], selected)
                assertEquals(1, expected.count { it == selected })
                assertEquals(target, expandedQueueModeIndex(selected!!))
                assertEquals(selected, expandedQueueModeAfterTap(target))
            }
        }
        assertNull(expandedQueueModeAfterTap(-1))
        assertNull(expandedQueueModeAfterTap(expected.size))
    }

    @Test
    fun syntheticSixSongQueueSequenceSingleAndShuffleAreDistinct() {
        val original = listOf(1, 2, 3, 4, 5, 6)
        assertEquals(0, queueStartIndexForMode(PlayMode.Sequential, original.size))
        assertTrue(queueStartIndexForMode(PlayMode.Shuffle, original.size, Random(24)) in original.indices)
        val played = mutableListOf<Int>()
        var index: Int? = 0
        while (index != null) {
            val current = index
            played += original[current]
            index = nextIndexForMode(PlayMode.Sequential, original.size, current)
        }
        assertEquals(original, played)
        var single = 3
        repeat(20) { single = nextIndexForMode(PlayMode.RepeatOne, original.size, single)!! }
        assertEquals(4, original[single])
        val route = listOf(0, 1, 4, 5, 3, 2)
        assertEquals(listOf(1, 2, 5, 6, 4, 3), route.map(original::get))
        assertEquals(listOf(1, 2, 3, 4, 5, 6), original)
    }

    @Test
    fun mediaSessionDirectionalControlsFollowSameShuffleAndRepeatOne() {
        val next = androidx.media3.common.Player.COMMAND_SEEK_TO_NEXT
        val prev = androidx.media3.common.Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM
        val route = listOf(0, 1, 4, 5, 3, 2)
        assertEquals(4, sessionDirectionalSeekTarget(PlayMode.Shuffle, 6, 1, next, route))
        assertEquals(1, sessionDirectionalSeekTarget(PlayMode.Shuffle, 6, 4, prev, route))
        assertNull(sessionDirectionalSeekTarget(PlayMode.Shuffle, 6, 2, next, route))
        assertNull(sessionDirectionalSeekTarget(PlayMode.Shuffle, 6, 0, prev, route))
        assertEquals(3, sessionDirectionalSeekTarget(PlayMode.RepeatOne, 6, 3, next))
        assertEquals(3, sessionDirectionalSeekTarget(PlayMode.RepeatOne, 6, 3, prev))
        assertNull(sessionDirectionalSeekTarget(PlayMode.RepeatOne, 0, 0, next))
    }
}
