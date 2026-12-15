package com.dalmia.anicca.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.dalmia.anicca.MainActivity
import com.dalmia.anicca.R
import com.dalmia.anicca.domain.ReminderMessage
import com.dalmia.anicca.domain.ReminderSlot
import com.dalmia.anicca.ui.theme.AppColors

/** Posts a reminder on the "reminders" channel. Tapping it opens the app. */
class ReminderNotifier(
    private val context: Context,
) {
    fun post(
        slot: ReminderSlot,
        message: ReminderMessage,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        createChannel()
        val (title, body) = words(message)
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_flame)
                .setColor(AppColors.Accent.toArgb())
                .setContentTitle(title)
                .setContentText(body)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setAutoCancel(true)
                .setContentIntent(openApp())
                .build()
        NotificationManagerCompat.from(context).notify(notificationId(slot), notification)
    }

    private fun words(message: ReminderMessage): Pair<String, String> =
        when (message) {
            is ReminderMessage.Sit -> {
                when (message.slot) {
                    ReminderSlot.MORNING -> {
                        context.getString(R.string.reminder_morning_title) to
                            context.getString(R.string.reminder_morning_body)
                    }

                    ReminderSlot.EVENING -> {
                        context.getString(R.string.reminder_evening_title) to
                            context.getString(R.string.reminder_evening_body)
                    }
                }
            }

            is ReminderMessage.KeepStreak -> {
                context.resources.getQuantityString(R.plurals.reminder_streak_title, message.weeks, message.weeks) to
                    context.getString(R.string.reminder_streak_body)
            }
        }

    private fun createChannel() {
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.reminder_channel),
                NotificationManager.IMPORTANCE_DEFAULT,
            )
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun openApp(): PendingIntent {
        val intent =
            Intent
                .makeMainActivity(ComponentName(context, MainActivity::class.java))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    companion object {
        const val CHANNEL_ID = "reminders"

        fun notificationId(slot: ReminderSlot): Int = slot.ordinal + 1
    }
}
