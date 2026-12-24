package com.dalmia.anicca.player

import com.dalmia.anicca.domain.SittingPlan
import com.dalmia.anicca.domain.TimedSession
import kotlinx.coroutines.flow.StateFlow
import kotlin.time.Instant

/** Where the one timed sitting is. */
sealed interface PlayerStatus {
    /** No sitting going. */
    data object Idle : PlayerStatus

    /** A sitting running or paused. [saving] once it has ended, until it is saved: every command is ignored. */
    data class Active(
        val startedAt: Instant,
        val session: TimedSession,
        val saving: Boolean = false,
    ) : PlayerStatus

    /** The last section ran out and the sitting was saved with this id. */
    data class Completed(
        val sittingId: String,
    ) : PlayerStatus
}

/** Runs the timed sitting. The UI sends commands and watches [status]. */
interface SittingPlayer {
    val status: StateFlow<PlayerStatus>

    fun start(plan: SittingPlan)

    fun pause()

    fun resume()

    fun skipToNext()

    /** Ends the sitting now and saves it. Returns the saved sitting's id, or null if none was going. */
    suspend fun finish(): String?

    /** Ends the sitting now without saving it. */
    fun discard()

    /** The UI has shown the completed sitting; back to [PlayerStatus.Idle]. */
    fun acknowledgeCompleted()
}

/** The two bell sounds. */
interface Bowls {
    /** The full bell sound: at the start and at the natural end. */
    fun playFull()

    /** The soft bell sound: at each section change. */
    fun playSoft()

    /** Silences any bell sound still ringing. */
    fun stop()
}

/** Keeps the app alive (foreground service) while a sitting is going. */
interface SittingHost {
    fun keepAlive()

    fun release()
}
