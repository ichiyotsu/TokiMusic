package com.tokimusic.app.ui

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeRefreshCoordinatorTest {
    @Test fun repeatedPullJoinsOneWorkAndASecondCompletedPullStartsAgain() = runBlocking {
        val states = mutableListOf<Boolean>()
        val results = mutableListOf<HomeRefreshOutcome>()
        val controller = HomeRefreshCoordinator(this, 2_000, { states.add(it) }, {}, { results.add(it) })
        val hold = CompletableDeferred<Unit>()
        var calls = 0
        val first = controller.start { calls++; hold.await(); true }
        assertSame(first, controller.start { calls++; true })
        hold.complete(Unit)
        withTimeout(1_000) { first.join() }
        withTimeout(1_000) { controller.start { calls++; true }.join() }
        assertEquals(2, calls)
        assertEquals(listOf(true, false, true, false), states)
        assertEquals(listOf(HomeRefreshOutcome.Succeeded, HomeRefreshOutcome.Succeeded), results)
    }

    @Test fun actualFailureAndExceptionAlwaysClearBusy() = runBlocking {
        val states = mutableListOf<Boolean>()
        val results = mutableListOf<HomeRefreshOutcome>()
        val controller = HomeRefreshCoordinator(this, 2_000, { states.add(it) }, {}, { results.add(it) })
        withTimeout(1_000) { controller.start { false }.join() }
        withTimeout(1_000) { controller.start { error("synthetic") }.join() }
        assertEquals(listOf(true, false, true, false), states)
        assertEquals(listOf(HomeRefreshOutcome.Failed, HomeRefreshOutcome.Failed), results)
    }

    @Test fun deadlineReleasesUiEvenWhenIoDoesNotImmediatelyCancel() = runBlocking {
        val states = mutableListOf<Boolean>()
        val results = mutableListOf<HomeRefreshOutcome>()
        var invalidations = 0
        val controller = HomeRefreshCoordinator(this, 100, { states.add(it) }, { invalidations++ }, { results.add(it) })
        val nonCooperative = CompletableDeferred<Unit>()
        var calls = 0
        val enteringIo = CompletableDeferred<Unit>()
        try {
            val first = controller.start {
                calls++
                withContext(NonCancellable) {
                    enteringIo.complete(Unit)
                    nonCooperative.await()
                }
                true
            }
            withTimeout(1_000) { enteringIo.await(); first.join() }
            assertEquals(listOf(true, false), states)
            assertEquals(HomeRefreshOutcome.TimedOut, results.single())
            assertEquals(1, invalidations)
            val retryWhileDraining = controller.start { calls++; true }
            assertTrue(retryWhileDraining.isCompleted)
            assertEquals(1, calls)
            assertEquals(HomeRefreshOutcome.StillCancelling, results.last())
            // New source/account explicitly invalidates old results and can
            // start fresh even if an old blocking source has not unwound.
            controller.cancelForContextChange()
            withTimeout(1_000) { controller.start { calls++; true }.join() }
            assertEquals(listOf(true, false, true, false), states)
            assertEquals(HomeRefreshOutcome.Succeeded, results.last())
            assertEquals(2, calls)
        } finally {
            nonCooperative.complete(Unit)
        }
    }

    @Test fun sourceChangeCancelsOldRefreshWithoutClobberingNewBusyFlag() = runBlocking {
        val states = mutableListOf<Boolean>()
        val results = mutableListOf<HomeRefreshOutcome>()
        var invalidations = 0
        val controller = HomeRefreshCoordinator(this, 2_000, { states.add(it) }, { invalidations++ }, { results.add(it) })
        val old = controller.start { CompletableDeferred<Unit>().await(); true }
        controller.cancelForContextChange()
        val next = controller.start { true }
        withTimeout(1_000) { old.join(); next.join() }
        assertEquals(listOf(true, false, true, false), states)
        assertEquals(listOf(HomeRefreshOutcome.Cancelled, HomeRefreshOutcome.Succeeded), results)
        assertEquals(1, invalidations)
    }
}
