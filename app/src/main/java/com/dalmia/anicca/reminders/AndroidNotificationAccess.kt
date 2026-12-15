package com.dalmia.anicca.reminders

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.dalmia.anicca.domain.NotificationAccess
import com.dalmia.anicca.domain.NotificationRules
import com.dalmia.anicca.domain.NotificationState

/** Reads notification permission and settings from Android, and opens the app's notification settings. */
class AndroidNotificationAccess(
    context: Context,
    private val currentActivity: () -> Activity?,
) : NotificationAccess {
    private val context = context.applicationContext

    override fun state(): NotificationState {
        val missing =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
        return NotificationRules.stateOf(
            notificationsOn = NotificationManagerCompat.from(context).areNotificationsEnabled(),
            permissionMissing = missing,
        )
    }

    override fun shouldExplain(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
        val activity = currentActivity() ?: return false
        return ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
    }

    override fun openSettings() {
        val intent =
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        val activity = currentActivity()
        if (activity != null) {
            activity.startActivity(intent)
        } else {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }
}
