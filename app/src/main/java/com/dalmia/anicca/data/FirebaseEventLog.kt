package com.dalmia.anicca.data

import android.content.Context
import android.os.Bundle
import com.dalmia.anicca.domain.Analytics
import com.dalmia.anicca.domain.AppEvent
import com.google.firebase.analytics.FirebaseAnalytics

/** Sends events to Google Analytics for Firebase. */
class FirebaseEventLog(
    context: Context,
) : Analytics {
    private val firebase = FirebaseAnalytics.getInstance(context)

    override fun log(
        event: AppEvent,
        minutes: Long?,
        reminder: String?,
    ) {
        val details =
            Bundle().apply {
                minutes?.let { putLong("minutes", it) }
                reminder?.let { putString("reminder", it) }
            }
        firebase.logEvent(event.eventName, details)
    }
}
