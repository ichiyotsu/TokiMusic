package com.tokimusic.app.data.qqskill

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

// Deliberately dormant until the optional API-key connection is ready for users.
internal const val QQ_OFFICIAL_SKILL_ENABLED = false

internal data class QqOfficialState(
    val configured: Boolean = false,
    val sourceOff: Boolean = false,
    val loading: Boolean = false,
    val tracks: List<QqDailyTrack> = emptyList(),
    val problem: QqDailyProblem? = null,
)

/** Local, in-memory daily cache. A per-device explicit key opt-in is the only trigger. */
internal class QqOfficialRecommendations(
    private val keys: QqSkillKeyStore,
    private val api: QqDailyMixApi,
    private val scope: CoroutineScope,
    private val sourceEnabled: () -> Boolean,
    private val elapsedMs: () -> Long,
    private val day: () -> Long,
    val featureEnabled: Boolean = QQ_OFFICIAL_SKILL_ENABLED,
) {
    private val _state = MutableStateFlow(QqOfficialState(
        configured = featureEnabled && keys.exists(), sourceOff = !featureEnabled || !sourceEnabled(),
    ))
    val state: StateFlow<QqOfficialState> = _state
    private var request: Job? = null
    private var generation = 0L
    private var lastAttemptMs: Long? = null
    private var lastSuccessDay: Long? = null
    private var lastAttemptWasRateLimited = false

    /** Called only on explicit Save; the credential is never placed in UI state. */
    fun configure(value: String): Boolean {
        if (!featureEnabled || !validQqSkillKey(value)) return false
        cancel()
        val saved = runCatching { keys.save(value) }.isSuccess
        if (!saved) {
            _state.value = QqOfficialState(configured = false, sourceOff = !sourceEnabled(), problem = QqDailyProblem.Storage)
            return false
        }
        lastSuccessDay = null
        _state.value = QqOfficialState(configured = true, sourceOff = !sourceEnabled())
        refresh(force = true)
        return true
    }

    fun clear() {
        cancel()
        val cleared = runCatching { keys.clear() }.isSuccess
        lastSuccessDay = null
        _state.value = QqOfficialState(sourceOff = !featureEnabled || !sourceEnabled(),
            problem = if (cleared) null else QqDailyProblem.Storage)
    }

    fun sourceChanged() {
        if (!featureEnabled || !sourceEnabled()) {
            cancel()
            lastSuccessDay = null
            _state.value = _state.value.copy(sourceOff = true, loading = false, tracks = emptyList(), problem = null)
        } else {
            _state.value = _state.value.copy(sourceOff = false)
            refresh()
        }
    }

    fun cancel() {
        generation++
        request?.cancel()
        request = null
        api.cancel()
    }

    /** No periodic jobs, no automatic retry; at most one request per minute per process. */
    fun refresh(force: Boolean = false) {
        if (!featureEnabled || !sourceEnabled() || !_state.value.configured || request?.isActive == true) return
        if (!force && lastSuccessDay == day()) return
        val now = elapsedMs()
        val wait = if (lastAttemptWasRateLimited) 300_000L else 60_000L
        if (lastAttemptMs?.let { now - it < wait } == true) return
        val token = ++generation
        lastAttemptMs = now
        _state.value = _state.value.copy(loading = true, problem = null)
        request = scope.launch {
            val result = try {
                val key = withContext(Dispatchers.IO) { keys.load() }
                if (key == null) QqDailyResult.Failed(QqDailyProblem.Storage)
                else if (!sourceEnabled() || token != generation) return@launch
                else api.daily(key)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                QqDailyResult.Failed(QqDailyProblem.Storage)
            }
            if (token != generation || !sourceEnabled()) return@launch
            lastAttemptWasRateLimited = result is QqDailyResult.Failed && result.problem == QqDailyProblem.RateLimited
            when (result) {
                is QqDailyResult.Ready -> {
                    lastSuccessDay = day()
                    _state.value = QqOfficialState(configured = true, tracks = result.tracks)
                }
                is QqDailyResult.Failed ->
                    // Retain genuine data already obtained under this same key, never fake an empty success.
                    _state.value = _state.value.copy(loading = false, problem = result.problem)
            }
        }
    }
}
