package com.dalmia.anicca.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Typeface
import android.graphics.drawable.Icon
import android.os.Build
import android.text.SpannableString
import android.text.Spanned
import android.text.style.StyleSpan
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.dalmia.anicca.AniccaApp
import com.dalmia.anicca.MainActivity
import com.dalmia.anicca.R
import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.ThemeMode
import com.dalmia.anicca.domain.nextMidnight
import com.dalmia.anicca.ui.theme.AppColors
import com.dalmia.anicca.ui.theme.LightPalette
import com.dalmia.anicca.ui.theme.NightPalette
import com.dalmia.anicca.ui.theme.Palette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

/**
 * The home screen widget: the weekly streak and this week's days.
 * While the app runs, AppContainer redraws it on every change to the sittings or the theme.
 * When the app is closed, this receiver redraws it when it is added, at midnight and after a clock change.
 */
class StreakWidget : AppWidgetProvider() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        if (intent.action !in REFRESH_ACTIONS) return super.onReceive(context, intent)
        val container = (context.applicationContext as AniccaApp).container
        val pending = goAsync()
        scope.launch {
            try {
                // Firestore answers from the phone's copy, but a cold start can still hang: keep what is shown then.
                val sittings = withTimeoutOrNull(READ_TIMEOUT_MS) { container.sittings.sittings().first() }
                val mode = container.themeSettings.mode().first()
                if (sittings != null) {
                    show(context, sittings, mode)
                } else {
                    // Try again soon, so a slow start just after midnight does not leave yesterday showing.
                    scheduleRefresh(context, Instant.now().plus(RETRY_AFTER))
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_REFRESH = "com.dalmia.anicca.widget.REFRESH"
        private const val READ_TIMEOUT_MS = 8_000L
        private val RETRY_AFTER = Duration.ofMinutes(15)
        private const val BIG_NUMBER = 100
        private const val FLAME_NUMBER_SP = 18f
        private const val FLAME_NUMBER_SMALL_SP = 13f

        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val REFRESH_ACTIONS =
            setOf(
                AppWidgetManager.ACTION_APPWIDGET_UPDATE,
                ACTION_REFRESH,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED,
            )

        private val DAY_IDS =
            listOf(
                R.id.widget_day_0,
                R.id.widget_day_1,
                R.id.widget_day_2,
                R.id.widget_day_3,
                R.id.widget_day_4,
                R.id.widget_day_5,
                R.id.widget_day_6,
            )
        private val DATE_IDS =
            listOf(
                R.id.widget_date_0,
                R.id.widget_date_1,
                R.id.widget_date_2,
                R.id.widget_date_3,
                R.id.widget_date_4,
                R.id.widget_date_5,
                R.id.widget_date_6,
            )
        private val LETTER_IDS =
            listOf(
                R.id.widget_letter_0,
                R.id.widget_letter_1,
                R.id.widget_letter_2,
                R.id.widget_letter_3,
                R.id.widget_letter_4,
                R.id.widget_letter_5,
                R.id.widget_letter_6,
            )

        /** Redraws every placed widget. Does nothing when none is placed. */
        fun show(
            context: Context,
            sittings: List<Sitting>,
            mode: ThemeMode,
            now: Instant = Instant.now(),
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, StreakWidget::class.java))
            if (ids.isEmpty()) return
            // Read fresh, so a new time zone is picked up.
            val zone = ZoneId.systemDefault()
            manager.updateAppWidget(ids, views(context, widgetState(sittings, now, zone), mode))
            scheduleRefresh(context, nextMidnight(now, zone))
        }

        internal fun views(
            context: Context,
            state: WidgetState,
            mode: ThemeMode,
        ): RemoteViews {
            val themes = Themes.of(context, mode)
            val views = RemoteViews(context.packageName, R.layout.widget_streak)
            views.color(themes, R.id.widget_background, "setColorFilter") { it.surface }
            views.color(themes, R.id.widget_title, "setTextColor") { it.ink }
            views.setTextViewText(
                R.id.widget_title,
                context.resources.getString(R.string.home_streak, state.weeks),
            )
            views.setTextViewText(R.id.widget_flame_number, state.weeks.toString())
            views.setTextViewTextSize(
                R.id.widget_flame_number,
                TypedValue.COMPLEX_UNIT_SP,
                if (state.weeks >= BIG_NUMBER) FLAME_NUMBER_SMALL_SP else FLAME_NUMBER_SP,
            )
            views.flame(context, themes, state.weeks > 0)

            val letters = context.resources.getStringArray(R.array.home_day_letters)
            state.days.forEachIndexed { index, day ->
                val dayId = DAY_IDS[index]
                views.setImageViewResource(dayId, day.icon())
                when (day) {
                    WidgetDay.TODAY -> views.color(themes, dayId, "setColorFilter") { AppColors.Accent }
                    WidgetDay.FUTURE -> views.color(themes, dayId, "setColorFilter") { it.futureDay }
                    WidgetDay.MISSED -> views.color(themes, dayId, "setColorFilter") { it.hairline }
                    WidgetDay.DONE, WidgetDay.DONE_TODAY -> Unit
                }
                // Days still open (today until done, and the days to come) show their date inside the ring.
                val open = day == WidgetDay.TODAY || day == WidgetDay.FUTURE
                views.setTextViewText(DATE_IDS[index], if (open) state.dates[index].toString() else "")
                views.color(themes, DATE_IDS[index], "setTextColor") { it.ink }

                val dayName = DayOfWeek.of(index + 1).getDisplayName(TextStyle.FULL, Locale.getDefault())
                val done = day == WidgetDay.DONE || day == WidgetDay.DONE_TODAY
                views.setContentDescription(
                    dayId,
                    context.getString(if (done) R.string.widget_day_done else R.string.widget_day_not_done, dayName),
                )

                val letterId = LETTER_IDS[index]
                val today = day == WidgetDay.TODAY || day == WidgetDay.DONE_TODAY
                views.setTextViewText(letterId, if (today) bold(letters[index]) else letters[index])
                views.color(themes, letterId, "setTextColor") { it.ink }
            }

            val openApp =
                PendingIntent.getActivity(
                    context,
                    0,
                    Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            views.setOnClickPendingIntent(R.id.widget_root, openApp)
            return views
        }

        internal fun refreshIntent(context: Context): Intent =
            Intent(context, StreakWidget::class.java).setAction(ACTION_REFRESH)

        /** Not exact and not waking the phone: the widget only needs to be right by the time someone looks. */
        private fun scheduleRefresh(
            context: Context,
            at: Instant,
        ) {
            val alarms = context.getSystemService(AlarmManager::class.java) ?: return
            val pending =
                PendingIntent.getBroadcast(
                    context,
                    0,
                    refreshIntent(context),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                )
            alarms.set(AlarmManager.RTC, at.toEpochMilli(), pending)
        }

        private fun WidgetDay.icon(): Int =
            when (this) {
                WidgetDay.DONE -> R.drawable.ic_widget_day_done
                WidgetDay.DONE_TODAY -> R.drawable.ic_widget_day_done_today
                WidgetDay.TODAY, WidgetDay.FUTURE -> R.drawable.ic_widget_day_ring
                WidgetDay.MISSED -> R.drawable.ic_widget_day_missed
            }

        private fun bold(text: String): CharSequence =
            SpannableString(text).apply {
                setSpan(StyleSpan(Typeface.BOLD), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }

        private fun RemoteViews.flame(
            context: Context,
            themes: Themes,
            lit: Boolean,
        ) {
            fun res(palette: Palette): Int =
                when {
                    lit && palette == NightPalette -> R.drawable.ic_streak_flame_night
                    lit -> R.drawable.ic_streak_flame
                    palette == NightPalette -> R.drawable.ic_streak_flame_empty_night
                    else -> R.drawable.ic_streak_flame_empty
                }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setIcon(
                    R.id.widget_flame,
                    "setImageIcon",
                    Icon.createWithResource(context, res(themes.light)),
                    Icon.createWithResource(context, res(themes.night)),
                )
            } else {
                setImageViewResource(R.id.widget_flame, res(themes.light))
            }
        }

        private fun RemoteViews.color(
            themes: Themes,
            id: Int,
            method: String,
            pick: (Palette) -> Color,
        ) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                setColorInt(id, method, pick(themes.light).toArgb(), pick(themes.night).toArgb())
            } else {
                setInt(id, method, pick(themes.light).toArgb())
            }
        }
    }
}

/**
 * The palette for when the phone is in light mode, and for when it is in dark mode.
 * Android 12 and later switch between them by themselves, so "Device" follows the phone without a redraw.
 * Older phones get the one that fits the phone right now.
 */
private data class Themes(
    val light: Palette,
    val night: Palette,
) {
    companion object {
        fun of(
            context: Context,
            mode: ThemeMode,
        ): Themes {
            fun palette(phoneDark: Boolean) = if (mode.isDark(phoneDark)) NightPalette else LightPalette
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) return Themes(palette(false), palette(true))
            val phoneDark =
                context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK ==
                    Configuration.UI_MODE_NIGHT_YES
            return palette(phoneDark).let { Themes(it, it) }
        }
    }
}
