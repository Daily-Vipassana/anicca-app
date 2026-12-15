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
    ) {
        firebase.logEvent(event.eventName, minutes?.let { Bundle().apply { putLong("minutes", it) } })
    }
}
