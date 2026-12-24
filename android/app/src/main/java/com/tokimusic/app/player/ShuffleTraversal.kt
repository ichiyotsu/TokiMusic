package com.tokimusic.app.player

import kotlin.random.Random

/** A round starts at the current song and visits each remaining queue index once. */
internal fun createShuffleOrder(queueSize: Int, currentIndex: Int, random: Random = Random): List<Int> {
    if (currentIndex !in 0 until queueSize) return emptyList()
    return listOf(currentIndex) + (0 until queueSize).filterNot { it == currentIndex }.shuffled(random)
}

internal fun shuffleNextIndex(order: List<Int>, currentIndex: Int): Int? {
    val position = order.indexOf(currentIndex)
    return if (position < 0) null else order.getOrNull(position + 1)
}

internal fun shufflePreviousIndex(order: List<Int>, currentIndex: Int): Int? =
    order.getOrNull(order.indexOf(currentIndex) - 1)

/** Keep the planned history; the newly inserted song is the immediate next item. */
internal fun shuffleOrderAfterInsertion(order: List<Int>, insertedAt: Int, currentIndex: Int): List<Int> {
    if (order.isEmpty()) return emptyList()
    val position = order.indexOf(currentIndex)
    val shifted = order.map { if (it >= insertedAt) it + 1 else it }
    return shifted.toMutableList().apply { add(if (position < 0) size else position + 1, insertedAt) }
}
