package com.dalmia.anicca.player

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.dalmia.anicca.AniccaApp
import com.dalmia.anicca.MainActivity
import com.dalmia.anicca.R
import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.localized
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * Keeps the app alive while a sitting is going, so the timer and bell sounds work with the screen off.
 * It also keeps the processor awake: without that, a locked phone sleeps and the bell sounds ring
 * only when it is unlocked.
 * Shows one quiet notification ("Sitting · Vipassana") with Pause or Resume.
 * The sitting itself lives in [SittingController]; this service only hosts it.
 */
class SittingService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private val player get() = (application as AniccaApp).container.player
    private val awake by lazy {
        getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "anicca:sitting")
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        // ponytail: 12 hours covers the longest sitting (9 hours) with pauses; let go in onDestroy.
        awake.acquire(AWAKE_MAX_MS)
        createChannel(localized())
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification(section = null, paused = false),
            if (Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.Q
            ) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            } else {
                0
            },
        )
        scope.launch {
            player.status.collectLatest { status ->
                if (status is PlayerStatus.Active) {
                    val manager = getSystemService(NotificationManager::class.java)
                    manager.notify(
                        NOTIFICATION_ID,
                        notification(status.session.current.section, status.session.isPaused),
                    )
                } else {
                    ServiceCompat.stopForeground(this@SittingService, ServiceCompat.STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            }
        }
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        when (intent?.action) {
            ACTION_PAUSE -> player.pause()
            ACTION_RESUME -> player.resume()
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        scope.cancel()
        if (awake.isHeld) awake.release()
        super.onDestroy()
    }

    private fun notification(
        section: Section?,
        paused: Boolean,
    ): Notification {
        val open =
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                PendingIntent.FLAG_IMMUTABLE,
            )
        val text = localized()
        val title =
            when (section) {
                null -> text.getString(R.string.player_notification_title)
                else -> text.getString(R.string.player_notification_section, text.getString(section.label()))
            }
        val action =
            if (paused) {
                NotificationCompat.Action(0, text.getString(R.string.player_resume), serviceIntent(ACTION_RESUME))
            } else {
                NotificationCompat.Action(0, text.getString(R.string.player_pause), serviceIntent(ACTION_PAUSE))
            }
        return NotificationCompat
            .Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_diya)
            .setContentTitle(if (paused) text.getString(R.string.player_paused) else title)
            .setContentIntent(open)
            .setOngoing(true)
            .setSilent(true)
            .addAction(action)
            .build()
    }

    private fun serviceIntent(action: String) =
        PendingIntent.getService(
            this,
            action.hashCode(),
            Intent(this, SittingService::class.java).setAction(action),
            PendingIntent.FLAG_IMMUTABLE,
        )

    companion object {
        private const val CHANNEL_ID = "sitting"
        private const val NOTIFICATION_ID = 1
        private const val ACTION_PAUSE = "pause"
        private const val ACTION_RESUME = "resume"
        private const val AWAKE_MAX_MS = 12 * 60 * 60 * 1000L

        private fun createChannel(context: Context) {
            val channel =
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.player_notification_channel),
                    NotificationManager.IMPORTANCE_LOW,
                )
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }
}

/** Starts the service when a sitting starts. It stops itself when the sitting ends. */
class ServiceSittingHost(
    private val context: Context,
) : SittingHost {
    override fun keepAlive() {
        ContextCompat.startForegroundService(context, Intent(context, SittingService::class.java))
    }

    override fun release() = Unit
}

/** The section's name as shown on screen. */
fun Section.label(): Int =
    when (this) {
        Section.ANAPANA -> R.string.section_anapana
        Section.VIPASSANA -> R.string.section_vipassana
        Section.METTA -> R.string.section_metta
    }
