package com.dalmia.anicca.domain

/** Whether reminders can show, as Android sees it right now. */
enum class NotificationState {
    /** Reminders can show. */
    ALLOWED,

    /** The permission is missing (Android 13+). Asking may show Android's question. */
    ASK,

    /** Notifications are off for the app in Android settings. Only the person can turn them on there. */
    BLOCKED,
}

/** What to do next when someone turns a reminder on. */
enum class NotificationStep { TURN_ON, TURN_OFF, ASK, OPEN_SETTINGS }

/** The Android side of notifications. Implemented in `reminders`; screen tests use a fake. */
interface NotificationAccess {
    fun state(): NotificationState

    /** Android's shouldShowRequestPermissionRationale: true after one "no", false before the first ask and once Android stops asking. */
    fun shouldExplain(): Boolean

    /** Opens Android's notification settings for this app. */
    fun openSettings()
}

/** When to ask for notifications, when to send the person to settings, and when a reminder can go on. */
object NotificationRules {
    fun stateOf(
        notificationsOn: Boolean,
        permissionMissing: Boolean,
    ): NotificationState =
        when {
            permissionMissing -> NotificationState.ASK
            notificationsOn -> NotificationState.ALLOWED
            else -> NotificationState.BLOCKED
        }

    fun whenSwitchedOn(state: NotificationState): NotificationStep =
        when (state) {
            NotificationState.ALLOWED -> NotificationStep.TURN_ON
            NotificationState.ASK -> NotificationStep.ASK
            NotificationState.BLOCKED -> NotificationStep.OPEN_SETTINGS
        }

    /**
     * After Android's question. A "no" with nothing to explain before or after means Android
     * answered by itself without showing the question, so the only way left is settings.
     * A "no" the person just gave (explain changed) only turns the reminder off.
     */
    fun afterAsk(
        granted: Boolean,
        explainBefore: Boolean,
        explainAfter: Boolean,
    ): NotificationStep =
        when {
            granted -> NotificationStep.TURN_ON
            !explainBefore && !explainAfter -> NotificationStep.OPEN_SETTINGS
            else -> NotificationStep.TURN_OFF
        }

    /** Back from settings: the reminder to turn on now, or null to leave it off. */
    fun onReturn(
        pending: ReminderSlot?,
        state: NotificationState,
    ): ReminderSlot? = pending?.takeIf { state == NotificationState.ALLOWED }
}
