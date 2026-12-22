package com.dalmia.anicca.player

import com.dalmia.anicca.domain.Analytics
import com.dalmia.anicca.domain.AppEvent
import com.dalmia.anicca.domain.PausedSitting
import com.dalmia.anicca.domain.PausedSittingRepository
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingPlan
import com.dalmia.anicca.domain.SittingRepository
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.domain.TimedSession
import com.dalmia.anicca.domain.minutesSat
import com.dalmia.anicca.domain.toPaused
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.uuid.Uuid

/**
 * Owns the one [TimedSession]. Ticks once a second while running, rings the bowls and saves
 * the sitting when it completes. A paused sitting is kept on the phone, so it survives the app
 * being closed. No Android code here: the service and sounds are passed in.
 */
class SittingController(
    private val clock: Clock,
    private val sittings: SittingRepository,
    private val paused: PausedSittingRepository,
    private val bowls: Bowls,
    private val host: SittingHost,
    private val scope: CoroutineScope,
    private val analytics: Analytics,
    private val newId: () -> String = { Uuid.random().toString() },
) : SittingPlayer {
    private val state = MutableStateFlow<PlayerStatus>(PlayerStatus.Idle)
    override val status: StateFlow<PlayerStatus> = state.asStateFlow()

    private var ticker: Job? = null

    override fun start(plan: SittingPlan) {
        val now = clock.now()
        state.value =
            PlayerStatus.Active(startedAt = now, session = TimedSession.start(plan, now.toEpochMilliseconds()))
        bowls.playFull()
        host.keepAlive()
        startTicking()
        forgetKept()
        analytics.log(AppEvent.SITTING_STARTED, null)
    }

    override fun pause() {
        val active = active() ?: return
        stopTicking()
        apply(active, active.session.pause(nowMs()))
        val now = active() ?: return
        if (now.session.isPaused) scope.launch { paused.save(now.session.toPaused(now.startedAt)) }
    }

    override fun resume() {
        val active = active() ?: return
        if (!active.session.isPaused) return
        state.value = active.copy(session = active.session.resume(nowMs()))
        startTicking()
        forgetKept()
    }

    override fun resumeKept(kept: PausedSitting) {
        if (active() != null) return resume()
        state.value =
            PlayerStatus.Active(startedAt = kept.startedAt, session = TimedSession.fromPaused(kept).resume(nowMs()))
        host.keepAlive()
        startTicking()
        forgetKept()
    }

    override fun skipToNext() {
        val active = active() ?: return
        apply(active, active.session.skipToNext(nowMs()))
    }

    /** Brings the session up to now. Called every second while running. */
    fun tick() {
        val active = active() ?: return
        apply(active, active.session.advance(nowMs()))
    }

    override suspend fun finish(): String? {
        val active = active() ?: return null
        stopTicking()
        bowls.stop()
        val session = active.session.pause(nowMs()).session
        val id = save(active, session)
        analytics.log(AppEvent.SITTING_ENDED_SAVED, minutesSat(session.timeSatSeconds))
        state.value = PlayerStatus.Idle
        host.release()
        forgetKept()
        return id
    }

    /** Also throws away a sitting kept on the phone, when the app was closed since. */
    override fun discard() {
        forgetKept()
        val active = active() ?: return
        stopTicking()
        bowls.stop()
        val session = active.session.pause(nowMs()).session
        analytics.log(AppEvent.SITTING_ENDED_DELETED, minutesSat(session.timeSatSeconds))
        state.value = PlayerStatus.Idle
        host.release()
    }

    override fun acknowledgeCompleted() {
        if (state.value is PlayerStatus.Completed) state.value = PlayerStatus.Idle
    }

    private fun apply(
        active: PlayerStatus.Active,
        step: TimedSession.Step,
    ) {
        if (step.completed) {
            stopTicking()
            state.value = active.copy(session = step.session, saving = true)
            bowls.playFull()
            scope.launch {
                val id = save(active, step.session)
                analytics.log(AppEvent.SITTING_FINISHED, minutesSat(step.session.timeSatSeconds))
                state.value = PlayerStatus.Completed(id)
                host.release()
                paused.clear()
            }
            return
        }
        state.value = active.copy(session = step.session)
        if (step.sectionChanged) bowls.playSoft()
    }

    private suspend fun save(
        active: PlayerStatus.Active,
        session: TimedSession,
    ): String {
        val id = newId()
        state.value = active.copy(session = session, saving = true)
        try {
            sittings.add(
                Sitting(
                    id = id,
                    startedAt = active.startedAt,
                    timeSatSeconds = session.timeSatSeconds,
                    source = SittingSource.PLAYER,
                    startWithAnapana = session.plan.startWithAnapana,
                    partSeconds = session.partSeconds,
                ),
            )
        } finally {
            state.value = active.copy(session = session)
        }
        return id
    }

    private fun forgetKept() {
        scope.launch { paused.clear() }
    }

    private fun startTicking() {
        ticker?.cancel()
        ticker =
            scope.launch {
                while (isActive) {
                    delay(TICK_MS)
                    tick()
                }
            }
    }

    private fun stopTicking() {
        ticker?.cancel()
        ticker = null
    }

    private fun active() = (state.value as? PlayerStatus.Active)?.takeUnless { it.saving }

    private fun nowMs() = clock.now().toEpochMilliseconds()

    private companion object {
        const val TICK_MS = 1_000L
    }
}
