@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)

package com.dalmia.anicca.player

import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.domain.TimedSession
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.home_app_name
import com.dalmia.anicca.ui.common.label
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import platform.AVFAudio.AVAudioEngine
import platform.AVFAudio.AVAudioFile
import platform.AVFAudio.AVAudioPCMBuffer
import platform.AVFAudio.AVAudioPlayerNode
import platform.AVFAudio.AVAudioPlayerNodeCompletionDataPlayedBack
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.AVAudioSessionInterruptionNotification
import platform.AVFAudio.AVAudioSessionInterruptionTypeBegan
import platform.AVFAudio.AVAudioSessionInterruptionTypeKey
import platform.AVFAudio.AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation
import platform.AVFAudio.AVAudioTime
import platform.AVFAudio.setActive
import platform.Foundation.NSBundle
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSNumber
import platform.Foundation.NSOperationQueue
import platform.MediaPlayer.MPMediaItemArtwork
import platform.MediaPlayer.MPMediaItemPropertyArtist
import platform.MediaPlayer.MPMediaItemPropertyArtwork
import platform.MediaPlayer.MPMediaItemPropertyPlaybackDuration
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess
import platform.UIKit.UIApplication
import platform.UIKit.UIImage
import platform.UIKit.beginReceivingRemoteControlEvents
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import kotlin.math.abs
import kotlin.time.Clock

/**
 * The iPhone's sound for a timed sitting: the whole sitting plays as one track with the bell sounds at
 * their minutes ([bowlsOnTrack]), so iOS keeps the app running with the screen locked.
 * The track only follows [SittingPlayer.status]; the shared Bowls calls stay silent on iOS.
 * Also shows the sitting on the lock screen, where play and pause control it, and pauses it
 * when a phone call or another app takes the sound.
 */
class IosSittingAudio(
    private val player: SittingPlayer,
    scope: CoroutineScope,
) {
    private val engine = AVAudioEngine()
    private val node = AVAudioPlayerNode()
    private val full by lazy { load("bowl_start") }
    private val soft by lazy { load("bowl_change") }
    private var connected = false

    /** Where on the track the sound started, or null while silent. */
    private var playFromMs: Long? = null
    private var playStartedAtMs = 0L

    /** Bumped on every new start or stop, so the end of an old track does not stop a new one. */
    private var generation = 0
    private var last: TimedSession? = null
    private var title: Pair<Section, String>? = null
    private var appName: String? = null

    /** The app icon on the lock screen card, from Assets.xcassets. */
    private val artwork by lazy {
        UIImage.imageNamed("NowPlayingArtwork")?.let { image -> MPMediaItemArtwork(image.size) { _ -> image } }
    }

    init {
        scope.launch { player.status.collect { sync(it) } }
        // Lets iPhone show the sitting on the lock screen and in Control Center.
        UIApplication.sharedApplication.beginReceivingRemoteControlEvents()
        val commands = MPRemoteCommandCenter.sharedCommandCenter()
        commands.playCommand.addTargetWithHandler {
            player.resume()
            MPRemoteCommandHandlerStatusSuccess
        }
        commands.pauseCommand.addTargetWithHandler {
            player.pause()
            MPRemoteCommandHandlerStatusSuccess
        }
        commands.togglePlayPauseCommand.addTargetWithHandler {
            if (last?.isPaused == true) player.resume() else player.pause()
            MPRemoteCommandHandlerStatusSuccess
        }
        NSNotificationCenter.defaultCenter.addObserverForName(
            AVAudioSessionInterruptionNotification,
            AVAudioSession.sharedInstance(),
            NSOperationQueue.mainQueue,
        ) { note ->
            val type = (note?.userInfo?.get(AVAudioSessionInterruptionTypeKey) as? NSNumber)?.unsignedLongValue
            // Stays paused after the call: the person resumes.
            if (type == AVAudioSessionInterruptionTypeBegan) player.pause()
        }
    }

    private suspend fun sync(status: PlayerStatus) {
        val now = Clock.System.now().toEpochMilliseconds()
        if (status !is PlayerStatus.Active) {
            // A sitting that ran to its end keeps ringing its last bell sound; the track stops itself after it.
            if (last?.isComplete == false) stop()
            last = null
            title = null
            MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo = null
            return
        }
        val session = status.session
        // A skip lands a few ms into the next section: its bell sound must still ring.
        val skipped = session.skipped.size > (last?.skipped?.size ?: session.skipped.size)
        last = session
        val position = trackPositionMs(session, now)
        if (session.isRunning) {
            val from = playFromMs
            // Skip, a new sitting, or sound stopped by iOS: start the track again from where the session is.
            if (skipped || from == null || !engine.running || abs(from + now - playStartedAtMs - position) > DRIFT_MS) {
                play(session, position, now, lateFromMs = if (skipped) sectionStartMs(session) else 0)
            }
        } else if (!session.isComplete && playFromMs != null) {
            node.pause()
            engine.pause()
            playFromMs = null
            showNowPlaying(session, position, rate = 0.0)
        }
        if (title?.first != session.current.section) {
            showNowPlaying(session, position, rate = if (session.isRunning) 1.0 else 0.0)
        }
    }

    private suspend fun play(
        session: TimedSession,
        positionMs: Long,
        nowMs: Long,
        lateFromMs: Long = 0,
    ) {
        val gen = ++generation
        val audio = AVAudioSession.sharedInstance()
        audio.setCategory(AVAudioSessionCategoryPlayback, null)
        audio.setActive(true, null)
        if (!connected) {
            engine.attachNode(node)
            engine.connect(node, engine.mainMixerNode, full.format)
            connected = true
        }
        node.stop()
        // Tried again on the next tick: playing on a stopped engine would crash the app.
        if (!engine.running && !engine.startAndReturnError(null)) return
        val rate = full.format.sampleRate
        val bowls = bowlsFrom(session.plan, positionMs, lateFromMs)
        val onEnd: (Long) -> Unit = { dispatch_async(dispatch_get_main_queue()) { endOfTrack(gen) } }
        bowls.forEachIndexed { i, (atMs, bowl) ->
            val at = AVAudioTime.timeWithSampleTime((atMs * rate / MS_PER_SECOND).toLong(), rate)
            node.scheduleBuffer(
                if (bowl == Bowl.FULL) full else soft,
                at,
                0uL,
                AVAudioPlayerNodeCompletionDataPlayedBack,
                onEnd.takeIf { i == bowls.lastIndex },
            )
        }
        node.play()
        playFromMs = positionMs
        playStartedAtMs = nowMs
        showNowPlaying(session, positionMs, rate = 1.0)
    }

    /** The last bell sound has rung out. Stops the sound unless a newer track or a running sitting has it. */
    private fun endOfTrack(gen: Int) {
        if (gen == generation && last?.isRunning != true) stop()
    }

    private fun stop() {
        generation++
        node.stop()
        engine.stop()
        playFromMs = null
        AVAudioSession.sharedInstance().setActive(false, AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation, null)
    }

    private suspend fun showNowPlaying(
        session: TimedSession,
        positionMs: Long,
        rate: Double,
    ) {
        val name =
            title?.takeIf { it.first == session.current.section }?.second
                ?: getString(session.current.section.label()).also { title = session.current.section to it }
        val app = appName ?: getString(Res.string.home_app_name).also { appName = it }
        MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo =
            listOfNotNull(
                MPMediaItemPropertyTitle to name,
                MPMediaItemPropertyArtist to app,
                artwork?.let { MPMediaItemPropertyArtwork to it },
                MPMediaItemPropertyPlaybackDuration to NSNumber(double = session.plan.totalSeconds.toDouble()),
                MPNowPlayingInfoPropertyElapsedPlaybackTime to NSNumber(double = positionMs / MS_PER_SECOND.toDouble()),
                MPNowPlayingInfoPropertyPlaybackRate to NSNumber(double = rate),
            ).toMap<Any?, Any>()
    }

    private fun load(name: String): AVAudioPCMBuffer {
        val url = requireNotNull(NSBundle.mainBundle.URLForResource(name, "caf")) { "$name.caf is not in the app" }
        val file = AVAudioFile(forReading = url, error = null)
        val buffer = AVAudioPCMBuffer(pCMFormat = file.processingFormat, frameCapacity = file.length.toUInt())
        file.readIntoBuffer(buffer, null)
        return buffer
    }

    private companion object {
        /** How far the sound may be from the session before it starts again from the right place. */
        const val DRIFT_MS = 1_500L
        const val MS_PER_SECOND = 1_000L
    }
}
