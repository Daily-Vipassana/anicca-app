package com.dalmia.anicca.player

import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.SittingPlan
import com.dalmia.anicca.domain.SittingRepository
import com.dalmia.anicca.domain.SittingSource
import com.dalmia.anicca.domain.TimedSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Clock
import java.util.UUID

/**
 * Owns the one [TimedSession]. Ticks once a second while running, rings the bowls and saves
 * the sitting when it completes. No Android code here: the service and sounds are passed in.
 */
class SittingController(
    private val clock: Clock,
    private val sittings: SittingRepository,
    private val bowls: Bowls,
    private val host: SittingHost,
    private val scope: CoroutineScope,
    private val newId: () -> String = { UUID.randomUUID().toString() },
) : SittingPlayer {
    private val state = MutableStateFlow<PlayerStatus>(PlayerStatus.Idle)
    override val status: StateFlow<PlayerStatus> = state.asStateFlow()

    private var ticker: Job? = null

    override fun start(plan: SittingPlan) {
        val now = clock.instant()
        state.value = PlayerStatus.Active(startedAt = now, session = TimedSession.start(plan, now.toEpochMilli()))
        bowls.playFull()
        host.keepAlive()
        startTicking()
    }

    override fun pause() {
        val active = active() ?: return
        stopTicking()
        apply(active, active.session.pause(nowMs()))
    }

    override fun resume() {
        val active = active() ?: return
        if (!active.session.isPaused) return
        state.value = active.copy(session = active.session.resume(nowMs()))
        startTicking()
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
        val session = active.session.pause(nowMs()).session
        val id = save(active, session)
        state.value = PlayerStatus.Idle
        host.release()
        return id
    }

    override fun discard() {
        if (active() == null) return
        stopTicking()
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
            state.value = active.copy(session = step.session)
            bowls.playFull()
            scope.launch {
                val id = save(active, step.session)
                state.value = PlayerStatus.Completed(id)
                host.release()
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
        sittings.save(
            Sitting(
                id = id,
                startedAt = active.startedAt,
                timeSatSeconds = session.timeSatSeconds,
                source = SittingSource.PLAYER,
                startWithAnapana = session.plan.startWithAnapana,
            ),
        )
        return id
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

    private fun active() = state.value as? PlayerStatus.Active

    private fun nowMs() = clock.millis()

    private companion object {
        const val TICK_MS = 1_000L
    }
}
