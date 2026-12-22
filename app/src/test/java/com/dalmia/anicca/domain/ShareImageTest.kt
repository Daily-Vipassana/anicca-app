package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class ShareImageTest {
    private val zone = ZoneId.of("Asia/Kolkata")

    private fun sitting(
        id: String,
        local: String,
        minutes: Long = 60,
    ) = Sitting(
        id = id,
        startedAt = LocalDateTime.parse(local).atZone(zone).toInstant(),
        timeSatSeconds = minutes * 60,
        source = SittingSource.PLAYER,
    )

    private fun partAt(time: String) = partOfDay(LocalDateTime.parse("2026-12-15T$time").atZone(zone).toInstant(), zone)

    /** One 60-minute sitting at 06:00 on the Monday of each of the [weeks] weeks before the week of 2026-12-14. */
    private fun earlierWeeks(weeks: Int): List<Sitting> =
        (1..weeks).map { back ->
            val monday = LocalDate.parse("2026-12-14").minusWeeks(back.toLong())
            sitting("w$back", "${monday}T06:00")
        }

    // Part of day

    @Test
    fun `03 59 is still night`() {
        assertThat(partAt("03:59")).isEqualTo(PartOfDay.NIGHT)
    }

    @Test
    fun `04 00 starts the morning`() {
        assertThat(partAt("04:00")).isEqualTo(PartOfDay.MORNING)
    }

    @Test
    fun `11 59 is still morning`() {
        assertThat(partAt("11:59")).isEqualTo(PartOfDay.MORNING)
    }

    @Test
    fun `12 00 starts the afternoon`() {
        assertThat(partAt("12:00")).isEqualTo(PartOfDay.AFTERNOON)
    }

    @Test
    fun `15 59 is still afternoon`() {
        assertThat(partAt("15:59")).isEqualTo(PartOfDay.AFTERNOON)
    }

    @Test
    fun `16 00 starts the evening`() {
        assertThat(partAt("16:00")).isEqualTo(PartOfDay.EVENING)
    }

    @Test
    fun `19 59 is still evening`() {
        assertThat(partAt("19:59")).isEqualTo(PartOfDay.EVENING)
    }

    @Test
    fun `20 00 starts the night`() {
        assertThat(partAt("20:00")).isEqualTo(PartOfDay.NIGHT)
    }

    @Test
    fun `midnight is night`() {
        assertThat(partAt("00:00")).isEqualTo(PartOfDay.NIGHT)
    }

    @Test
    fun `part of day uses the local time of the session`() {
        val instant = LocalDateTime.parse("2026-12-15T06:00").atZone(zone).toInstant()

        val utcPart = partOfDay(instant, ZoneId.of("UTC"))

        assertThat(utcPart).isEqualTo(PartOfDay.NIGHT)
    }

    @Test
    fun `each part of day has its headline`() {
        val headlines =
            listOf("06:00", "12:00", "18:00", "22:00").map {
                val s = sitting("a", "2026-12-15T$it")
                shareImage(s, listOf(s), zone).headline
            }

        assertThat(headlines)
            .containsExactly("Morning Vipassana", "Afternoon Vipassana", "Evening Vipassana", "Night Vipassana")
            .inOrder()
    }

    // Time

    @Test
    fun `a whole hour shows only hours`() {
        assertThat(formatShareTime(3600)).isEqualTo("1h")
    }

    @Test
    fun `under an hour shows only minutes`() {
        assertThat(formatShareTime(2700)).isEqualTo("45m")
    }

    @Test
    fun `hours and minutes show both`() {
        assertThat(formatShareTime(4500)).isEqualTo("1h 15m")
    }

    @Test
    fun `single digit minutes have no leading zero`() {
        assertThat(formatShareTime(7500)).isEqualTo("2h 5m")
    }

    @Test
    fun `seconds are left out`() {
        assertThat(formatShareTime(30 * 60 + 52)).isEqualTo("30m")
    }

    @Test
    fun `under a minute shows the seconds`() {
        assertThat(formatShareTime(34)).isEqualTo("34s")
        assertThat(formatShareTime(59)).isEqualTo("59s")
        assertThat(formatShareTime(60)).isEqualTo("1m")
    }

    @Test
    fun `the image shows the time sat`() {
        val s = sitting("a", "2026-12-15T06:00", minutes = 75)

        assertThat(shareImage(s, listOf(s), zone).time).isEqualTo("1h 15m")
    }

    // Bottom line and theme

    @Test
    fun `the first session ever shows a one week streak and the first session badge`() {
        val first = sitting("a", "2026-12-15T06:00")

        val image = shareImage(first, listOf(first), zone)

        assertThat(image.line).isEqualTo("🔥 1 week streak")
        assertThat(image.theme).isEqualTo(ShareTheme.DAWN)
        assertThat(image.achievements).containsExactly(
            Achievement(AchievementKind.FIRST_SITTING),
            Achievement(AchievementKind.FIRST_HOUR),
        )
    }

    @Test
    fun `a later session in a streak shows the streak`() {
        val today = sitting("today", "2026-12-15T06:00")
        val all = earlierWeeks(5) + today

        val image = shareImage(today, all, zone)

        assertThat(image.line).isEqualTo("🔥 6 week streak")
    }

    @Test
    fun `a one week streak still reads week`() {
        val monday = sitting("mon", "2026-12-14T06:00")
        val tuesday = sitting("tue", "2026-12-15T06:00")

        val image = shareImage(tuesday, listOf(monday, tuesday), zone)

        assertThat(image.line).isEqualTo("🔥 1 week streak")
    }

    @Test
    fun `the first session of the week that makes a 10 week streak is a gold milestone`() {
        val today = sitting("today", "2026-12-15T06:00")
        val all = earlierWeeks(9) + today

        val image = shareImage(today, all, zone)

        assertThat(image.line).isEqualTo("🏆 10 week streak")
        assertThat(image.theme).isEqualTo(ShareTheme.GOLD)
    }

    @Test
    fun `every milestone 4 10 25 and 52 is celebrated`() {
        val lines =
            listOf(4, 10, 25, 52).map { weeks ->
                val today = sitting("today", "2026-12-15T06:00")
                shareImage(today, earlierWeeks(weeks - 1) + today, zone).line
            }

        assertThat(lines)
            .containsExactly("🏆 4 week streak", "🏆 10 week streak", "🏆 25 week streak", "🏆 52 week streak")
            .inOrder()
    }

    @Test
    fun `a streak that is not a milestone is not gold`() {
        val today = sitting("today", "2026-12-15T06:00")

        val image = shareImage(today, earlierWeeks(4) + today, zone)

        assertThat(image.line).isEqualTo("🔥 5 week streak")
        assertThat(image.theme).isEqualTo(ShareTheme.DAWN)
    }

    @Test
    fun `the second session in a milestone week is not a milestone again`() {
        val first = sitting("first", "2026-12-14T06:00", minutes = 60)
        val second = sitting("second", "2026-12-15T06:00", minutes = 30)
        val all = earlierWeeks(9) + first + second

        val image = shareImage(second, all, zone)

        assertThat(image.line).isEqualTo("🔥 10 week streak")
        assertThat(image.theme).isEqualTo(ShareTheme.DAWN)
    }

    @Test
    fun `the streak is counted at the time of the session, not from later sessions`() {
        val old = sitting("old", "2026-12-15T06:00")
        val later = (1..5).map { sitting("later$it", "${LocalDate.parse("2026-12-15").plusWeeks(it.toLong())}T06:00") }
        val all = earlierWeeks(9) + old + later

        val image = shareImage(old, all, zone)

        assertThat(image.line).isEqualTo("🏆 10 week streak")
    }

    @Test
    fun `a gold longest medal gets the deep green look`() {
        val longest = sitting("long", "2026-12-15T18:00", minutes = 125)
        val all = listOf(sitting("mon", "2026-12-14T06:00", minutes = 60), longest)

        val image = shareImage(longest, all, zone)

        assertThat(image.achievements).contains(Achievement(AchievementKind.LONGEST_MONTH))
        assertThat(image.theme).isEqualTo(ShareTheme.DEEP)
        assertThat(image.headline).isEqualTo("Evening Vipassana")
    }

    @Test
    fun `a milestone beats the longest session for the look`() {
        val today = sitting("today", "2026-12-15T06:00", minutes = 90)
        val all = earlierWeeks(9) + today

        val image = shareImage(today, all, zone)

        assertThat(image.achievements).contains(Achievement(AchievementKind.LONGEST_MONTH))
        assertThat(image.line).isEqualTo("🏆 10 week streak")
        assertThat(image.theme).isEqualTo(ShareTheme.GOLD)
    }

    @Test
    fun `a gold longest medal keeps the streak line`() {
        val today = sitting("today", "2026-12-15T06:00", minutes = 90)
        val all = earlierWeeks(5) + sitting("dec14", "2026-12-14T06:00", minutes = 30) + today

        val image = shareImage(today, all, zone)

        assertThat(image.line).isEqualTo("🔥 6 week streak")
        assertThat(image.theme).isEqualTo(ShareTheme.DEEP)
    }

    @Test
    fun `a silver medal alone keeps the part of day look`() {
        val longest = sitting("long", "2026-12-14T06:00", minutes = 90)
        val second = sitting("second", "2026-12-15T06:00", minutes = 60)
        val all = listOf(sitting("short", "2026-12-13T06:00", minutes = 30), longest, second)

        val image = shareImage(second, all, zone)

        assertThat(image.achievements).containsExactly(Achievement(AchievementKind.SECOND_LONGEST_MONTH))
        assertThat(image.theme).isEqualTo(ShareTheme.DAWN)
    }

    @Test
    fun `the image carries the badges the session earned`() {
        val first = sitting("first", "2026-12-01T06:00", minutes = 30)
        val today = sitting("today", "2026-12-15T06:00", minutes = 125)
        val all = listOf(first, today)

        val image = shareImage(today, all, zone)

        assertThat(image.achievements).isEqualTo(achievementsBySitting(all, zone).getValue("today"))
        assertThat(image.achievements).isNotEmpty()
    }

    @Test
    fun `a later longer session does not take the badge from the image`() {
        val longest = sitting("long", "2026-12-15T06:00", minutes = 90)
        val all =
            listOf(sitting("mon", "2026-12-14T06:00", minutes = 60), longest, sitting("later", "2026-12-16T06:00", 120))

        val image = shareImage(longest, all, zone)

        assertThat(image.theme).isEqualTo(ShareTheme.DEEP)
    }

    @Test
    fun `each part of day has its own look`() {
        val themes =
            listOf("06:00", "12:00", "18:00", "22:00").map {
                val s = sitting("a", "2026-12-15T$it")
                shareImage(s, listOf(s), zone).theme
            }

        assertThat(themes)
            .containsExactly(ShareTheme.DAWN, ShareTheme.DAY, ShareTheme.DUSK, ShareTheme.NIGHT)
            .inOrder()
    }

    @Test
    fun `a session missing from the list still counts toward the streak`() {
        val earlier = sitting("a", "2026-10-01T06:00", 90)
        val today = sitting("today", "2026-12-15T22:00", minutes = 30)

        val image = shareImage(today, listOf(earlier), zone)

        assertThat(image.line).isEqualTo("🔥 1 week streak")
        assertThat(image.theme).isEqualTo(ShareTheme.NIGHT)
    }

    @Test
    fun `with no streak the line counts the sessions so far`() {
        val line = shareLine(streakWeeks = 0, firstOfWeek = true, sessionsSoFar = 48)

        assertThat(line).isEqualTo(ShareLine("48 sessions so far"))
    }

    @Test
    fun `a milestone streak that is not the first session of the week is a plain streak`() {
        val line = shareLine(streakWeeks = 4, firstOfWeek = false, sessionsSoFar = 9)

        assertThat(line).isEqualTo(ShareLine("🔥 4 week streak"))
    }
}
