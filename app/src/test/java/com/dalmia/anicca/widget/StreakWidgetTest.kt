package com.dalmia.anicca.widget

import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.Typeface
import android.text.Spanned
import android.text.style.StyleSpan
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.dalmia.anicca.AniccaApp
import com.dalmia.anicca.R
import com.dalmia.anicca.domain.DayMark
import com.dalmia.anicca.domain.StreakWeek
import com.dalmia.anicca.domain.ThemeMode
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.time.Instant

@RunWith(AndroidJUnit4::class)
class StreakWidgetTest {
    private val app: AniccaApp = ApplicationProvider.getApplicationContext()

    private val state =
        StreakWeek(
            weeks = 6,
            days =
                listOf(
                    DayMark.DONE,
                    DayMark.DONE_TODAY,
                    DayMark.FUTURE,
                    DayMark.FUTURE,
                    DayMark.FUTURE,
                    DayMark.FUTURE,
                    DayMark.FUTURE,
                ),
            dates = (21..27).toList(),
        )

    private fun drawn(state: StreakWeek) = StreakWidget.views(app, state, ThemeMode.DEVICE).apply(app, FrameLayout(app))

    @Test
    fun `the widget shows the streak in weeks on the fire`() {
        val view = drawn(state)

        assertThat(view.findViewById<TextView>(R.id.widget_fire_number).text.toString()).isEqualTo("6")
        assertThat(view.findViewById<TextView>(R.id.widget_weeks).text.toString()).isEqualTo("Weeks")
        assertThat(view.findViewById<android.view.View>(R.id.widget_streak).contentDescription)
            .isEqualTo("6 week streak")
    }

    @Test
    @GraphicsMode(GraphicsMode.Mode.NATIVE)
    @Config(fontScale = 1.3f)
    fun `Weeks is not cut off in a one row widget with large text`() {
        val root = drawn(state)
        val dp = app.resources.displayMetrics.density
        // ponytail: 72dp is about the shortest row launchers give a one-row widget.
        root.measure(
            View.MeasureSpec.makeMeasureSpec((320 * dp).toInt(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec((72 * dp).toInt(), View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)

        val weeks = root.findViewById<TextView>(R.id.widget_weeks)
        assertThat(weeks.height).isAtLeast(weeks.layout.height)
    }

    @Test
    fun `each day circle fits inside its column on a narrow widget`() {
        val root = drawn(state)
        val dp = app.resources.displayMetrics.density
        // ponytail: 320dp is about the narrowest a 4-wide widget gets.
        root.measure(
            View.MeasureSpec.makeMeasureSpec((320 * dp).toInt(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec((72 * dp).toInt(), View.MeasureSpec.EXACTLY),
        )
        root.layout(0, 0, root.measuredWidth, root.measuredHeight)

        val today = root.findViewById<View>(R.id.widget_day_1)
        val picture = today.parent as View
        val column = picture.parent as View
        assertThat(picture.width).isAtMost(column.width)
    }

    @Test
    fun `a one week streak says Week`() {
        val view = drawn(state.copy(weeks = 1))

        assertThat(view.findViewById<TextView>(R.id.widget_weeks).text.toString()).isEqualTo("Week")
    }

    @Test
    fun `a three digit streak gets a smaller number on the flame`() {
        val small = drawn(state.copy(weeks = 104)).findViewById<TextView>(R.id.widget_fire_number).textSize
        val normal = drawn(state).findViewById<TextView>(R.id.widget_fire_number).textSize

        assertThat(small).isLessThan(normal)
    }

    @Test
    fun `each day says whether it was done, for screen readers`() {
        val view = drawn(state)

        assertThat(view.findViewById<android.view.View>(R.id.widget_day_0).contentDescription).isEqualTo("Monday, done")
        assertThat(view.findViewById<android.view.View>(R.id.widget_day_2).contentDescription)
            .isEqualTo("Wednesday, not done")
    }

    @Test
    fun `days still to come show their date, done days do not`() {
        val view = drawn(state)

        assertThat(view.findViewById<TextView>(R.id.widget_date_0).text.toString()).isEmpty()
        assertThat(view.findViewById<TextView>(R.id.widget_date_1).text.toString()).isEmpty()
        assertThat(view.findViewById<TextView>(R.id.widget_date_2).text.toString()).isEqualTo("23")
    }

    @Test
    fun `today shows its date until it is done`() {
        val view = drawn(state.copy(days = listOf(DayMark.DONE, DayMark.TODAY) + List(5) { DayMark.FUTURE }))

        assertThat(view.findViewById<TextView>(R.id.widget_date_1).text.toString()).isEqualTo("22")
    }

    @Test
    fun `today keeps its white tick when the widget redraws after a session`() {
        // The home screen redraws on top of the widget it already shows, so the colour from before stays unless cleared.
        val widget = drawn(state.copy(days = listOf(DayMark.DONE, DayMark.TODAY) + List(5) { DayMark.FUTURE }))
        StreakWidget.views(app, state, ThemeMode.DEVICE).reapply(app, widget)

        assertThat(widget.findViewById<ImageView>(R.id.widget_day_1).colorFilter)
            .isAnyOf(null, PorterDuffColorFilter(Color.TRANSPARENT, PorterDuff.Mode.SRC_ATOP))
    }

    @Test
    fun `only today's letter is bold`() {
        val view = drawn(state)

        fun bold(id: Int): Boolean {
            val text = view.findViewById<TextView>(id).text as? Spanned ?: return false
            return text.getSpans(0, text.length, StyleSpan::class.java).any { it.style == Typeface.BOLD }
        }
        assertThat(bold(R.id.widget_letter_1)).isTrue()
        assertThat(bold(R.id.widget_letter_0)).isFalse()
    }

    @Test
    fun `the widget redraws when placed, at midnight and after a clock change`() {
        fun receivers(intent: Intent) =
            app.packageManager
                .queryBroadcastReceivers(intent.setPackage(app.packageName), PackageManager.MATCH_ALL)
                .map { it.activityInfo.name }

        listOf(
            "android.appwidget.action.APPWIDGET_UPDATE",
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        ).forEach { assertThat(receivers(Intent(it))).contains(StreakWidget::class.java.name) }
        assertThat(StreakWidget.refreshIntent(app).component?.className).isEqualTo(StreakWidget::class.java.name)
    }

    @Test
    fun `when reading the sessions takes too long, the widget tries again in 15 minutes`() {
        val now = Instant.parse("2026-12-22T00:05:00Z")
        runBlocking {
            StreakWidget.refresh(app, flow { awaitCancellation() }, flowOf(ThemeMode.DEVICE), timeoutMs = 10, now = now)
        }

        val alarms = shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms
        assertThat(
            alarms.map { it.triggerAtMs },
        ).containsExactly(now.plus(StreakWidget.RETRY_AFTER).toEpochMilliseconds())
    }
}
