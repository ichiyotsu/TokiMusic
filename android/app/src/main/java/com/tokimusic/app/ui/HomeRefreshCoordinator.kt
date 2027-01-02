package com.tokimusic.app.ui

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

internal enum class HomeRefreshOutcome {
    Succeeded, Failed, TimedOut, Cancelled, StillCancelling,
}

/** One logical refresh and a separately scheduled deadline. All calls are on
 * the view-model dispatcher. A blocking IO call may ignore coroutine
 * cancellation temporarily, so the deadline must not wait for its finally.
 * Cancel that worker, invalidate its data generation and release the real
 * busy flag independently. Do not pile up new pulls while it unwinds.
 */
internal class HomeRefreshCoordinator(
    private val scope: CoroutineScope,
    private val timeoutMs: Long,
    private val busy: (Boolean) -> Unit,
    private val invalidate: () -> Unit,
    private val finished: (HomeRefreshOutcome) -> Unit,
) {
    private data class Attempt(
        val id: Long,
        val completion: CompletableDeferred<Unit>,
        val worker: Job,
        val watchdog: Job,
    )

    private var nextId = 0L
    private var active: Attempt? = null
    private var draining: Job? = null

    fun start(work: suspend () -> Boolean): Job {
        active?.let { return it.completion }
        if (!scope.isActive) return completed()
        if (draining?.isCompleted == false) {
            finished(HomeRefreshOutcome.StillCancelling)
            return completed()
        }
        draining = null
        val id = ++nextId
        val completion = CompletableDeferred<Unit>()
        val worker = scope.launch(start = CoroutineStart.LAZY) {
            val outcome = try {
                if (work()) HomeRefreshOutcome.Succeeded else HomeRefreshOutcome.Failed
            } catch (cancelled: CancellationException) {
                finish(id, HomeRefreshOutcome.Cancelled, stopWorker = false)
                throw cancelled
            } catch (_: Exception) {
                HomeRefreshOutcome.Failed
            }
            finish(id, outcome, stopWorker = false)
        }
        val watchdog = scope.launch(start = CoroutineStart.LAZY) {
            delay(timeoutMs)
            finish(id, HomeRefreshOutcome.TimedOut, stopWorker = true)
        }
        active = Attempt(id, completion, worker, watchdog)
        busy(true)
        watchdog.start()
        worker.start()
        return completion
    }

    /** Source/account replacement is authoritative; its new generation can
     * fetch independently while a cancelled old source's call unwinds. */
    fun cancelForContextChange() {
        active?.let { finish(it.id, HomeRefreshOutcome.Cancelled, stopWorker = true) }
        draining = null
    }

    private fun finish(id: Long, outcome: HomeRefreshOutcome, stopWorker: Boolean) {
        val attempt = active?.takeIf { it.id == id } ?: return
        active = null
        attempt.watchdog.cancel()
        if (stopWorker) {
            invalidate()
            if (outcome == HomeRefreshOutcome.TimedOut) draining = attempt.worker
            attempt.worker.cancel()
        }
        try {
            busy(false)
            finished(outcome)
        } finally {
            attempt.completion.complete(Unit)
        }
    }

    private fun completed(): Job = CompletableDeferred<Unit>().also { it.complete(Unit) }
}

/** A genuine provider failure is null; an empty successful response can clear
 * a section. Disabled sources never retain old content. */
internal fun <T> refreshedSourceSection(
    enabled: Boolean,
    existing: List<T>,
    fetched: List<T>?,
    transform: (List<T>) -> List<T> = { it },
): List<T> = if (!enabled) emptyList() else if (fetched == null) existing else transform(fetched)

internal suspend fun <T> homeSectionOrNull(fetch: suspend () -> T): T? = try {
    val result = fetch()
    kotlinx.coroutines.currentCoroutineContext().ensureActive()
    result
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    null
}
