@file:OptIn(
    kotlinx.cinterop.ExperimentalForeignApi::class,
    kotlinx.cinterop.BetaInteropApi::class,
)

package com.dalmia.anicca.reminders

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.text.intl.Locale
import com.dalmia.anicca.AppContainer
import com.dalmia.anicca.domain.Analytics
import com.dalmia.anicca.domain.AppEvent
import com.dalmia.anicca.domain.NotificationAccess
import com.dalmia.anicca.domain.NotificationState
import com.dalmia.anicca.domain.ReminderMessage
import com.dalmia.anicca.domain.ReminderSlot
import com.dalmia.anicca.domain.Reminders
import com.dalmia.anicca.domain.UpcomingReminder
import com.dalmia.anicca.domain.reminderName
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.reminder_evening_body
import com.dalmia.anicca.shared.resources.reminder_evening_title
import com.dalmia.anicca.shared.resources.reminder_morning_body
import com.dalmia.anicca.shared.resources.reminder_morning_title
import com.dalmia.anicca.shared.resources.reminder_streak_body
import com.dalmia.anicca.shared.resources.reminder_streak_title
import com.dalmia.anicca.ui.common.formatText
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.ResourceEnvironment
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getPluralString
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.rememberResourceEnvironment
import platform.Foundation.NSCalendar
import platform.Foundation.NSCalendarIdentifierGregorian
import platform.Foundation.NSDateComponents
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.Foundation.NSTimeZone
import platform.Foundation.NSURL
import platform.Foundation.resetSystemTimeZone
import platform.UIKit.UIApplication
import platform.UIKit.UIApplicationOpenNotificationSettingsURLString
import platform.UIKit.UIApplicationOpenSettingsURLString
import platform.UIKit.UIApplicationSignificantTimeChangeNotification
import platform.UIKit.UIApplicationWillEnterForegroundNotification
import platform.UIKit.UIDevice
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNAuthorizationStatus
import platform.UserNotifications.UNAuthorizationStatusDenied
import platform.UserNotifications.UNAuthorizationStatusNotDetermined
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotification
import platform.UserNotifications.UNNotificationPresentationOptionBanner
import platform.UserNotifications.UNNotificationPresentationOptionList
import platform.UserNotifications.UNNotificationPresentationOptionSound
import platform.UserNotifications.UNNotificationPresentationOptions
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNNotificationResponse
import platform.UserNotifications.UNNotificationSound
import platform.UserNotifications.UNUserNotificationCenter
import platform.UserNotifications.UNUserNotificationCenterDelegateProtocol
import platform.darwin.DISPATCH_TIME_NOW
import platform.darwin.NSEC_PER_SEC
import platform.darwin.NSObject
import platform.darwin.dispatch_async
import platform.darwin.dispatch_get_main_queue
import platform.darwin.dispatch_semaphore_create
import platform.darwin.dispatch_semaphore_signal
import platform.darwin.dispatch_semaphore_wait
import platform.darwin.dispatch_time
import kotlin.coroutines.resume

/*
 * The iPhone's reminders. iOS runs no app code when a reminder fires, so the app sets the next
 * days' reminders ahead, each with its text already decided by Reminders.upcoming, and sets them
 * again whenever that text or time could change.
 */

private val center get() = UNUserNotificationCenter.currentNotificationCenter()

private const val REMINDER_KEY = "reminder"

/** One id per slot and day, so setting the same reminder again replaces it. */
internal fun reminderId(
    slot: ReminderSlot,
    date: LocalDate,
): String = "reminder-${slot.name.lowercase()}-$date"

/** Every id the app could have set, from yesterday (a time zone change can move "today") to the last day ahead. */
internal fun idsToClear(today: LocalDate): List<String> =
    (-1..Reminders.UPCOMING_DAYS).flatMap { day ->
        ReminderSlot.entries.map { reminderId(it, today.plus(day, DateTimeUnit.DAY)) }
    }

internal fun stateOf(status: UNAuthorizationStatus): NotificationState =
    when (status) {
        UNAuthorizationStatusNotDetermined -> NotificationState.ASK
        UNAuthorizationStatusDenied -> NotificationState.BLOCKED
        else -> NotificationState.ALLOWED
    }

/** iOS's answer right now. iOS answers on another thread within moments; this waits up to a second. */
private fun authorizationStatus(): UNAuthorizationStatus {
    val done = dispatch_semaphore_create(0)
    var status = UNAuthorizationStatusNotDetermined
    center.getNotificationSettingsWithCompletionHandler { settings ->
        settings?.let { status = it.authorizationStatus }
        dispatch_semaphore_signal(done)
    }
    dispatch_semaphore_wait(done, dispatch_time(DISPATCH_TIME_NOW, NSEC_PER_SEC.toLong()))
    return status
}

/** iOS's question. iOS shows it only once; after that it answers by itself with the saved answer. */
private fun askForNotifications(onResult: (granted: Boolean) -> Unit) {
    center.requestAuthorizationWithOptions(UNAuthorizationOptionAlert or UNAuthorizationOptionSound) { granted, _ ->
        dispatch_async(dispatch_get_main_queue()) { onResult(granted) }
    }
}

private suspend fun askForNotifications(): Boolean =
    suspendCancellableCoroutine { done -> askForNotifications { done.resume(it) } }

/** The iPhone's notification permission, for the reminder switches on Profile. */
class IosNotificationAccess : NotificationAccess {
    override fun state() = stateOf(authorizationStatus())

    // NotificationRules.afterAsk reads a "no" with nothing to explain before or after as "the phone
    // answered by itself". iOS only asks while the answer is not known, so a "no" there is always the
    // person's own: report true once they said no, and the switch just turns off.
    override fun shouldExplain() = authorizationStatus() == UNAuthorizationStatusDenied

    override fun openSettings() {
        val notificationSettings =
            UIDevice.currentDevice.systemVersion
                .substringBefore('.')
                .toInt() >= IOS_16
        val page =
            if (notificationSettings) {
                UIApplicationOpenNotificationSettingsURLString
            } else {
                UIApplicationOpenSettingsURLString
            }
        NSURL.URLWithString(page)?.let {
            UIApplication.sharedApplication.openURL(it, emptyMap<Any?, Any>(), null)
        }
    }
}

private const val IOS_16 = 16

/** The iPhone side of rememberNotificationAsk. */
@Composable
fun rememberIosNotificationAsk(onResult: (granted: Boolean) -> Unit): () -> Unit {
    val latest by rememberUpdatedState(onResult)
    return remember { { askForNotifications { latest(it) } } }
}

/** Counts a tap on a reminder, and shows a reminder that fires while the app is open, as Android does. */
private class ReminderTaps(
    private val analytics: Analytics,
) : NSObject(),
    UNUserNotificationCenterDelegateProtocol {
    @kotlinx.cinterop.ObjCSignatureOverride
    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        didReceiveNotificationResponse: UNNotificationResponse,
        withCompletionHandler: () -> Unit,
    ) {
        val reminder = didReceiveNotificationResponse.notification.request.content.userInfo[REMINDER_KEY] as? String
        if (reminder != null) analytics.log(AppEvent.REMINDER_OPENED, reminder = reminder)
        withCompletionHandler()
    }

    @kotlinx.cinterop.ObjCSignatureOverride
    override fun userNotificationCenter(
        center: UNUserNotificationCenter,
        willPresentNotification: UNNotification,
        withCompletionHandler: (UNNotificationPresentationOptions) -> Unit,
    ) {
        withCompletionHandler(
            UNNotificationPresentationOptionBanner or UNNotificationPresentationOptionList or
                UNNotificationPresentationOptionSound,
        )
    }
}

// iOS keeps only a weak link to its delegate.
private var taps: ReminderTaps? = null

/**
 * Counts taps on reminders as REMINDER_OPENED. Call when the app starts, before it finishes
 * launching, so a tap that starts the app is counted too.
 */
fun countReminderTaps(analytics: Analytics) {
    taps = ReminderTaps(analytics).also { center.delegate = it }
}

/** The text in the language the screens show. */
private class ReminderWords(
    val locale: Locale,
    val environment: ResourceEnvironment,
) {
    suspend fun of(message: ReminderMessage): Pair<String, String> =
        when (message) {
            is ReminderMessage.Sit -> {
                when (message.slot) {
                    ReminderSlot.MORNING -> {
                        text(Res.string.reminder_morning_title) to
                            text(Res.string.reminder_morning_body)
                    }

                    ReminderSlot.EVENING -> {
                        text(Res.string.reminder_evening_title) to
                            text(Res.string.reminder_evening_body)
                    }
                }
            }

            is ReminderMessage.KeepStreak -> {
                val title = getPluralString(environment, Res.plurals.reminder_streak_title, message.weeks)
                formatText(locale, title, arrayOf(message.weeks)) to text(Res.string.reminder_streak_body)
            }
        }

    private suspend fun text(id: StringResource) = getString(environment, id)
}

private suspend fun request(
    reminder: UpcomingReminder,
    zone: TimeZone,
    words: ReminderWords,
): UNNotificationRequest {
    val (title, body) = words.of(reminder.message)
    val content =
        UNMutableNotificationContent().apply {
            setTitle(title)
            setBody(body)
            setSound(UNNotificationSound.defaultSound)
            setUserInfo(mapOf(REMINDER_KEY to reminderName(reminder.message)))
        }
    val local = reminder.at.toLocalDateTime(zone)
    val time =
        NSDateComponents().apply {
            // The numbers are Western-calendar ones: say so, or a phone set to another calendar (Buddhist, in
            // Thailand) reads 2026 as its own year and the reminder is in the past.
            calendar = NSCalendar(calendarIdentifier = NSCalendarIdentifierGregorian)
            year = local.year.toLong()
            month = local.month.ordinal.toLong() + 1
            day = local.day.toLong()
            hour = local.hour.toLong()
            minute = local.minute.toLong()
        }
    val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(time, repeats = false)
    return UNNotificationRequest.requestWithIdentifier(reminderId(reminder.slot, reminder.date), content, trigger)
}

/** Once when collected, then each time the app comes back to the front or the time zone, the clock or the day changes. */
private fun phoneChanges(): Flow<Unit> =
    callbackFlow {
        val names = listOf(UIApplicationWillEnterForegroundNotification, UIApplicationSignificantTimeChangeNotification)
        val observers =
            names.map {
                NSNotificationCenter.defaultCenter.addObserverForName(it, null, NSOperationQueue.mainQueue) { _ ->
                    // iOS keeps the first time zone it read until told to read it again.
                    NSTimeZone.resetSystemTimeZone()
                    trySend(Unit)
                }
            }
        send(Unit)
        awaitClose { observers.forEach { NSNotificationCenter.defaultCenter.removeObserver(it) } }
    }

/**
 * Keeps the iPhone's reminders set, in the language the screens show. Sets them again when the app
 * starts or comes back, the reminder settings or the sittings change, the person signs in or out
 * (out: none are set), the language changes, and the time zone or the day changes.
 * Also asks for notifications once after sign-in; a "no" turns both reminders off, as on Android.
 */
@Composable
fun KeepRemindersSet(container: AppContainer) {
    val words = ReminderWords(LocalLocale.current, rememberResourceEnvironment())
    val allowed = remember { MutableStateFlow(0) }
    LaunchedEffect(container) {
        container.auth.user
            .filterNotNull()
            .first()
        if (stateOf(authorizationStatus()) != NotificationState.ASK) return@LaunchedEffect
        if (askForNotifications()) {
            allowed.value++
        } else {
            val settings = container.reminderSettings.settings().first()
            container.reminderSettings.save(
                settings.copy(
                    morning = settings.morning.copy(enabled = false),
                    evening = settings.evening.copy(enabled = false),
                ),
            )
        }
    }
    LaunchedEffect(container, words.locale, words.environment) {
        combine(
            container.auth.user,
            container.reminderSettings.settings(),
            container.sittings.sittings(),
            phoneChanges(),
            allowed,
        ) { user, settings, sittings, _, _ -> Triple(user != null, settings, sittings) }
            .collectLatest { (signedIn, settings, sittings) ->
                val now = container.clock.now()
                val zone = container.clock.zone
                val upcoming = if (signedIn) Reminders.upcoming(settings, now, zone, sittings) else emptyList()
                val requests = upcoming.map { request(it, zone, words) }
                // No waiting from here on, so a newer run never mixes its reminders with this one's.
                center.removePendingNotificationRequestsWithIdentifiers(idsToClear(now.toLocalDateTime(zone).date))
                requests.forEach { center.addNotificationRequest(it, null) }
            }
    }
}
