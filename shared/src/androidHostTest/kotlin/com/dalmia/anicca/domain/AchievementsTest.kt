package com.dalmia.anicca.domain

import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.TimeZoneContext
import kotlinx.datetime.TransitionHandler
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import org.junit.Test

class AchievementsTest {
    private val zone: TimeZone = TimeZoneContext.System.get("Asia/Kolkata")

    private fun sat(
        local: String,
        minutes: Long = 60,
        id: String = local,
        source: SittingSource = SittingSource.PLAYER,
        startWithAnapana: Boolean? = null,
        parts: Map<Section, Long>? = null,
        noSkips: Boolean? = null,
    ) = Sitting(
        id = id,
        startedAt = LocalDateTime.parse(local).toInstant(zone, TransitionHandler.USE_OFFSET_BEFORE),
        timeSatSeconds = minutes * 60,
        source = source,
        startWithAnapana = startWithAnapana,
        partSeconds = parts,
        noSkips = noSkips,
    )

    /** A timed sitting with these minutes in each part. */
    private fun timed(
        local: String,
        anapana: Long,
        vipassana: Long,
        metta: Long,
    ) = sat(
        local,
        minutes = anapana + vipassana + metta,
        startWithAnapana = true,
        parts =
            mapOf(
                Section.ANAPANA to anapana * 60,
                Section.VIPASSANA to vipassana * 60,
                Section.METTA to metta * 60,
            ),
    )

    private fun kinds(
        all: List<Sitting>,
        id: String,
    ): List<AchievementKind> = achievementsBySitting(all, zone)[id].orEmpty().map { it.kind }

    private val longestKinds = AchievementKind.entries.filter { it.name.startsWith("LONGEST_") }

    // Longest

    @Test
    fun `a sitting longer than every earlier one this month is the longest this month, this year and ever`() {
        val all = listOf(sat("2026-12-01T06:00", 30), sat("2026-12-02T06:00", 60))

        assertThat(kinds(all, "2026-12-02T06:00")).containsAtLeast(
            AchievementKind.LONGEST_MONTH,
            AchievementKind.LONGEST_YEAR,
            AchievementKind.LONGEST_EVER,
        )
    }

    @Test
    fun `ties earn nothing`() {
        val all = listOf(sat("2026-12-01T06:00", 60), sat("2026-12-02T06:00", 60))

        assertThat(kinds(all, "2026-12-02T06:00")).isEmpty()
    }

    @Test
    fun `the first sitting of a month earns no monthly longest`() {
        val all = listOf(sat("2026-11-30T06:00", 10), sat("2026-12-01T06:00", 60))

        val badges = kinds(all, "2026-12-01T06:00")

        assertThat(badges).doesNotContain(AchievementKind.LONGEST_MONTH)
        assertThat(badges).containsAtLeast(AchievementKind.LONGEST_YEAR, AchievementKind.LONGEST_EVER)
    }

    @Test
    fun `the longest this year is not the longest ever when an earlier year had longer`() {
        val all = listOf(sat("2025-06-01T06:00", 200), sat("2026-01-10T06:00", 30), sat("2026-02-10T06:00", 60))

        assertThat(kinds(all, "2026-02-10T06:00").filter { it in longestKinds })
            .containsExactly(AchievementKind.LONGEST_YEAR)
    }

    @Test
    fun `a later longer sitting does not take an earlier sitting's badge`() {
        val all = listOf(sat("2026-12-01T06:00", 30), sat("2026-12-02T06:00", 60), sat("2026-12-03T06:00", 90))

        assertThat(kinds(all, "2026-12-02T06:00")).contains(AchievementKind.LONGEST_MONTH)
        assertThat(kinds(all, "2026-12-03T06:00")).contains(AchievementKind.LONGEST_MONTH)
    }

    @Test
    fun `one longer sitting this month makes it the second longest`() {
        val all = listOf(sat("2026-12-01T06:00", 90), sat("2026-12-02T06:00", 30), sat("2026-12-03T06:00", 60))

        assertThat(kinds(all, "2026-12-03T06:00")).containsExactly(AchievementKind.SECOND_LONGEST_MONTH)
    }

    @Test
    fun `two longer sittings this month make it the third longest, even when they tie`() {
        val all = listOf(sat("2026-12-01T06:00", 90), sat("2026-12-02T06:00", 90), sat("2026-12-03T06:00", 60))

        assertThat(kinds(all, "2026-12-03T06:00")).containsExactly(AchievementKind.THIRD_LONGEST_MONTH)
    }

    @Test
    fun `three longer sittings this month earn no medal`() {
        val all =
            listOf(
                sat("2026-12-01T06:00", 90),
                sat("2026-12-02T06:00", 80),
                sat("2026-12-03T06:00", 70),
                sat("2026-12-04T06:00", 60),
            )

        assertThat(kinds(all, "2026-12-04T06:00")).isEmpty()
    }

    @Test
    fun `a tie with an earlier sitting earns no second longest`() {
        val all = listOf(sat("2026-12-01T06:00", 90), sat("2026-12-02T06:00", 60), sat("2026-12-03T06:00", 60))

        assertThat(kinds(all, "2026-12-03T06:00")).isEmpty()
    }

    // Longest part

    @Test
    fun `a longer part than every earlier timed sitting earns that part's badges`() {
        val all = listOf(timed("2026-12-01T06:00", 5, 5, 5), timed("2026-12-02T06:00", 10, 10, 10))

        assertThat(kinds(all, "2026-12-02T06:00")).containsAtLeast(
            AchievementKind.LONGEST_ANAPANA_MONTH,
            AchievementKind.LONGEST_ANAPANA_YEAR,
            AchievementKind.LONGEST_ANAPANA_EVER,
            AchievementKind.LONGEST_VIPASSANA_MONTH,
            AchievementKind.LONGEST_VIPASSANA_YEAR,
            AchievementKind.LONGEST_VIPASSANA_EVER,
            AchievementKind.LONGEST_METTA_MONTH,
            AchievementKind.LONGEST_METTA_YEAR,
            AchievementKind.LONGEST_METTA_EVER,
        )
    }

    @Test
    fun `a part tie earns nothing for that part`() {
        val all = listOf(timed("2026-12-01T06:00", 10, 45, 10), timed("2026-12-02T06:00", 10, 50, 10))

        assertThat(kinds(all, "2026-12-02T06:00").filter { it in longestKinds }).containsExactly(
            AchievementKind.LONGEST_MONTH,
            AchievementKind.LONGEST_YEAR,
            AchievementKind.LONGEST_EVER,
            AchievementKind.LONGEST_VIPASSANA_MONTH,
            AchievementKind.LONGEST_VIPASSANA_YEAR,
            AchievementKind.LONGEST_VIPASSANA_EVER,
        )
    }

    @Test
    fun `the longest metta this year is not the longest ever when an earlier year had longer`() {
        val all =
            listOf(
                timed("2025-06-01T06:00", 0, 10, 15),
                timed("2026-01-10T06:00", 0, 10, 5),
                timed("2026-02-10T06:00", 0, 5, 10),
            )

        assertThat(kinds(all, "2026-02-10T06:00").filter { it in longestKinds })
            .containsExactly(AchievementKind.LONGEST_METTA_YEAR)
    }

    @Test
    fun `an earlier sitting without anapana counts as zero anapana`() {
        val noAnapana = timed("2026-12-01T06:00", 0, 55, 10)
        val all = listOf(noAnapana, timed("2026-12-02T06:00", 1, 30, 5))

        assertThat(kinds(all, "2026-12-02T06:00").filter { it in longestKinds }).containsExactly(
            AchievementKind.LONGEST_ANAPANA_MONTH,
            AchievementKind.LONGEST_ANAPANA_YEAR,
            AchievementKind.LONGEST_ANAPANA_EVER,
        )
    }

    @Test
    fun `hand-added sittings earn time badges but no part badges`() {
        val all =
            listOf(
                sat("2026-12-01T06:00", 30, source = SittingSource.MANUAL),
                sat("2026-12-02T06:00", 60, source = SittingSource.MANUAL),
                timed("2026-12-03T06:00", 1, 1, 1),
            )

        assertThat(kinds(all, "2026-12-02T06:00")).containsExactly(
            AchievementKind.LONGEST_MONTH,
            AchievementKind.LONGEST_YEAR,
            AchievementKind.LONGEST_EVER,
            AchievementKind.FIRST_HOUR,
        )
        assertThat(kinds(all, "2026-12-03T06:00").filter { it in longestKinds }).isEmpty()
    }

    // Firsts

    @Test
    fun `the very first sitting earns first sitting`() {
        val all = listOf(sat("2026-12-01T06:00", 30), sat("2026-12-02T06:00", 20))

        assertThat(kinds(all, "2026-12-01T06:00")).containsExactly(AchievementKind.FIRST_SITTING)
        assertThat(kinds(all, "2026-12-02T06:00")).doesNotContain(AchievementKind.FIRST_SITTING)
    }

    @Test
    fun `the first hour and first two hours go only to the first sitting to reach them`() {
        val all =
            listOf(
                sat("2026-12-01T06:00", 30),
                sat("2026-12-02T06:00", 60),
                sat("2026-12-03T06:00", 70),
                sat("2026-12-04T06:00", 120),
                sat("2026-12-05T06:00", 130),
            )

        assertThat(kinds(all, "2026-12-02T06:00")).contains(AchievementKind.FIRST_HOUR)
        assertThat(kinds(all, "2026-12-03T06:00")).doesNotContain(AchievementKind.FIRST_HOUR)
        assertThat(kinds(all, "2026-12-04T06:00")).contains(AchievementKind.FIRST_TWO_HOURS)
        assertThat(kinds(all, "2026-12-05T06:00")).doesNotContain(AchievementKind.FIRST_TWO_HOURS)
    }

    @Test
    fun `the first sitting saved as run to the end earns first with no skips`() {
        val skipped = sat("2026-12-01T06:00", 75, noSkips = false)
        val full = sat("2026-12-02T06:00", 30, noSkips = true)
        val fullAgain = sat("2026-12-03T06:00", 30, noSkips = true)
        val all = listOf(skipped, full, fullAgain)

        assertThat(kinds(all, skipped.id)).doesNotContain(AchievementKind.FIRST_NO_SKIPS)
        assertThat(kinds(all, full.id)).contains(AchievementKind.FIRST_NO_SKIPS)
        assertThat(kinds(all, fullAgain.id)).doesNotContain(AchievementKind.FIRST_NO_SKIPS)
    }

    @Test
    fun `a sitting saved as not run to the end earns no first with no skips even if its parts match the old plan`() {
        val sitting =
            sat(
                "2026-12-01T06:00",
                65,
                startWithAnapana = true,
                parts = mapOf(Section.ANAPANA to 600L, Section.VIPASSANA to 2700L, Section.METTA to 600L),
                noSkips = false,
            )

        assertThat(kinds(listOf(sitting), sitting.id)).doesNotContain(AchievementKind.FIRST_NO_SKIPS)
    }

    @Test
    fun `an older timed sitting with every part played in full earns first with no skips`() {
        val skipped = timed("2026-12-01T06:00", 10, 45, 0)
        val full = timed("2026-12-02T06:00", 10, 45, 10)
        val fullAgain = timed("2026-12-03T06:00", 10, 45, 10)
        val fullWithoutAnapana =
            sat(
                "2026-12-04T06:00",
                65,
                startWithAnapana = false,
                parts = mapOf(Section.VIPASSANA to 3300L, Section.METTA to 600L),
            )
        val all = listOf(skipped, full, fullAgain, fullWithoutAnapana)

        assertThat(kinds(all, skipped.id)).doesNotContain(AchievementKind.FIRST_NO_SKIPS)
        assertThat(kinds(all, full.id)).contains(AchievementKind.FIRST_NO_SKIPS)
        assertThat(kinds(all, fullAgain.id)).doesNotContain(AchievementKind.FIRST_NO_SKIPS)
        assertThat(kinds(all, fullWithoutAnapana.id)).doesNotContain(AchievementKind.FIRST_NO_SKIPS)
    }

    @Test
    fun `an older full sitting without anapana counts as no skips at 55 and 10 minutes`() {
        val full =
            sat(
                "2026-12-04T06:00",
                65,
                startWithAnapana = false,
                parts = mapOf(Section.VIPASSANA to 3300L, Section.METTA to 600L),
            )

        assertThat(kinds(listOf(full), full.id)).contains(AchievementKind.FIRST_NO_SKIPS)
    }

    // Showing up

    @Test
    fun `the sitting that completes a morning and an evening on one day earns it once`() {
        val all = listOf(sat("2026-12-01T06:00", 30), sat("2026-12-01T18:00", 20), sat("2026-12-01T19:00", 10))

        assertThat(kinds(all, "2026-12-01T18:00")).contains(AchievementKind.MORNING_AND_EVENING)
        assertThat(kinds(all, "2026-12-01T19:00")).doesNotContain(AchievementKind.MORNING_AND_EVENING)
    }

    @Test
    fun `morning and evening on all seven days of a week earns twice daily for the week`() {
        val monday = LocalDate.parse("2026-12-14")
        val all =
            (0L..6L).flatMap {
                listOf(
                    sat("${monday.plus(it, DateTimeUnit.DAY)}T06:00", 30),
                    sat("${monday.plus(it, DateTimeUnit.DAY)}T18:00", 20),
                )
            }

        assertThat(kinds(all, "2026-12-20T18:00")).contains(AchievementKind.TWICE_DAILY_WEEK)
        assertThat(all.filter { AchievementKind.TWICE_DAILY_WEEK in kinds(all, it.id) }).hasSize(1)
    }

    @Test
    fun `a sitting on all seven days of a week earns every day this week once`() {
        val monday = LocalDate.parse("2026-12-14")
        val all = (0L..6L).map { sat("${monday.plus(it, DateTimeUnit.DAY)}T06:00", 30) } + sat("2026-12-20T07:00", 20)

        assertThat(kinds(all, "2026-12-20T06:00")).contains(AchievementKind.EVERY_DAY_WEEK)
        assertThat(kinds(all, "2026-12-20T07:00")).doesNotContain(AchievementKind.EVERY_DAY_WEEK)
        assertThat(kinds(all, "2026-12-19T06:00")).doesNotContain(AchievementKind.EVERY_DAY_WEEK)
    }

    @Test
    fun `the sitting that makes this month the most days sat earns it once`() {
        val all =
            listOf(
                sat("2026-11-01T06:00", 30),
                sat("2026-11-02T06:00", 30),
                sat("2026-12-01T06:00", 20),
                sat("2026-12-02T06:00", 20),
                sat("2026-12-03T06:00", 20),
                sat("2026-12-04T06:00", 20),
            )

        assertThat(kinds(all, "2026-12-02T06:00")).doesNotContain(AchievementKind.MOST_DAYS_MONTH)
        assertThat(kinds(all, "2026-12-03T06:00")).contains(AchievementKind.MOST_DAYS_MONTH)
        assertThat(kinds(all, "2026-12-04T06:00")).doesNotContain(AchievementKind.MOST_DAYS_MONTH)
    }

    @Test
    fun `the sitting that makes this month the most sittings earns it once`() {
        val all =
            listOf(
                sat("2026-11-01T06:00", 30),
                sat("2026-11-01T18:00", 30),
                sat("2026-12-01T06:00", 20),
                sat("2026-12-01T07:00", 20),
                sat("2026-12-01T08:00", 20),
                sat("2026-12-01T09:00", 20),
            )

        assertThat(kinds(all, "2026-12-01T07:00")).doesNotContain(AchievementKind.MOST_SITTINGS_MONTH)
        assertThat(kinds(all, "2026-12-01T08:00")).containsExactly(AchievementKind.MOST_SITTINGS_MONTH)
        assertThat(kinds(all, "2026-12-01T09:00")).doesNotContain(AchievementKind.MOST_SITTINGS_MONTH)
    }

    @Test
    fun `the first month ever earns no most days or most sittings`() {
        val all = (1..5).map { sat("2026-12-0${it}T06:00", 20) }

        val earned = all.flatMap { kinds(all, it.id) }

        assertThat(earned).containsNoneOf(AchievementKind.MOST_DAYS_MONTH, AchievementKind.MOST_SITTINGS_MONTH)
    }

    // Totals

    @Test
    fun `the sitting that crosses each hours mark earns it`() {
        val all =
            listOf(
                sat("2026-01-01T06:00", 9 * 60),
                sat("2026-01-02T06:00", 60),
                sat("2026-01-03T06:00", 40 * 60),
                sat("2026-01-04T06:00", 50 * 60),
                sat("2026-01-05T06:00", 400 * 60),
                sat("2026-01-06T06:00", 500 * 60),
            )

        val hours = all.map { s -> kinds(all, s.id).filter { it.look == AchievementLook.TOTAL } }

        assertThat(hours)
            .containsExactly(
                emptyList<AchievementKind>(),
                listOf(AchievementKind.HOURS_10),
                listOf(AchievementKind.HOURS_50),
                listOf(AchievementKind.HOURS_100),
                listOf(AchievementKind.HOURS_500),
                listOf(AchievementKind.HOURS_1000),
            ).inOrder()
    }

    @Test
    fun `the 100th, 365th and 1000th sittings earn their counts`() {
        val first = LocalDate.parse("2024-01-01")
        val all = (0L until 1001L).map { sat("${first.plus(it, DateTimeUnit.DAY)}T06:00", 20, id = "s${it + 1}") }
        val badges = achievementsBySitting(all, zone)

        val counted =
            badges.flatMap { (id, list) ->
                list.filter { it.kind.name.startsWith("SITTINGS_") }.map { id to it.kind }
            }

        assertThat(counted).containsExactly(
            "s100" to AchievementKind.SITTINGS_100,
            "s365" to AchievementKind.SITTINGS_365,
            "s1000" to AchievementKind.SITTINGS_1000,
        )
    }

    @Test
    fun `metta hours count only metta and need metta in the sitting`() {
        val all =
            listOf(
                timed("2026-01-01T06:00", 0, 60, 9 * 60),
                sat("2026-01-02T06:00", 120, source = SittingSource.MANUAL),
                timed("2026-01-03T06:00", 0, 60, 0),
                timed("2026-01-04T06:00", 0, 0, 60),
                timed("2026-01-05T06:00", 0, 0, 90 * 60),
            )

        val metta = all.map { s -> kinds(all, s.id).filter { it.name.startsWith("METTA_HOURS") } }

        assertThat(metta)
            .containsExactly(
                emptyList<AchievementKind>(),
                emptyList<AchievementKind>(),
                emptyList<AchievementKind>(),
                listOf(AchievementKind.METTA_HOURS_10),
                listOf(AchievementKind.METTA_HOURS_100),
            ).inOrder()
    }

    // Back after a break

    @Test
    fun `a sitting after a whole empty week earns back after a break`() {
        val all =
            listOf(
                sat("2026-11-30T06:00", 30),
                sat("2026-12-14T06:00", 30),
                sat("2026-12-21T06:00", 30),
            )

        assertThat(kinds(all, "2026-11-30T06:00")).doesNotContain(AchievementKind.BACK_AFTER_BREAK)
        assertThat(kinds(all, "2026-12-14T06:00")).contains(AchievementKind.BACK_AFTER_BREAK)
        assertThat(kinds(all, "2026-12-21T06:00")).doesNotContain(AchievementKind.BACK_AFTER_BREAK)
    }

    @Test
    fun `a sitting the week after the last one is not back after a break`() {
        val all = listOf(sat("2026-12-13T06:00", 30), sat("2026-12-14T06:00", 30))

        assertThat(kinds(all, "2026-12-14T06:00")).doesNotContain(AchievementKind.BACK_AFTER_BREAK)
    }

    // Anniversaries

    @Test
    fun `the first sitting on or after each month mark earns it`() {
        val all =
            listOf(
                sat("2026-01-15T06:00", 30),
                sat("2026-02-14T06:00", 30),
                sat("2026-02-15T06:00", 30),
                sat("2026-02-16T06:00", 30),
                sat("2026-04-20T06:00", 30),
                sat("2026-07-15T06:00", 30),
            )

        val marks = all.map { s -> kinds(all, s.id).filter { it.look == AchievementLook.ANNIVERSARY } }

        assertThat(marks)
            .containsExactly(
                emptyList<AchievementKind>(),
                emptyList<AchievementKind>(),
                listOf(AchievementKind.MONTHS_1),
                emptyList<AchievementKind>(),
                listOf(AchievementKind.MONTHS_3),
                listOf(AchievementKind.MONTHS_6),
            ).inOrder()
    }

    @Test
    fun `one long gap crosses several anniversaries at once`() {
        val all = listOf(sat("2023-03-01T06:00", 30), sat("2026-03-05T06:00", 30))

        val marks =
            achievementsBySitting(all, zone).getValue("2026-03-05T06:00").filter {
                it.kind.look ==
                    AchievementLook.ANNIVERSARY
            }

        assertThat(marks)
            .containsExactly(
                Achievement(AchievementKind.MONTHS_1),
                Achievement(AchievementKind.MONTHS_3),
                Achievement(AchievementKind.MONTHS_6),
                Achievement(AchievementKind.YEARS, years = 1),
                Achievement(AchievementKind.YEARS, years = 2),
                Achievement(AchievementKind.YEARS, years = 3),
            ).inOrder()
    }

    @Test
    fun `each year earns its own anniversary`() {
        val all = listOf(sat("2024-03-01T06:00", 30), sat("2025-03-01T06:00", 30), sat("2026-03-02T06:00", 30))
        val badges = achievementsBySitting(all, zone)

        assertThat(badges.getValue("2025-03-01T06:00")).contains(Achievement(AchievementKind.YEARS, years = 1))
        assertThat(badges.getValue("2026-03-02T06:00")).contains(Achievement(AchievementKind.YEARS, years = 2))
    }

    // General

    @Test
    fun `a sitting at 00 30 local time on the 1st belongs to the new month`() {
        val all = listOf(sat("2026-11-30T10:00", 30), sat("2026-12-01T00:30", 60))

        val badges = kinds(all, "2026-12-01T00:30")

        assertThat(badges).doesNotContain(AchievementKind.LONGEST_MONTH)
        assertThat(badges).contains(AchievementKind.LONGEST_YEAR)
    }

    @Test
    fun `badges are listed in the order of the kinds`() {
        val all = listOf(sat("2026-12-01T06:00", 120))

        assertThat(kinds(all, "2026-12-01T06:00"))
            .containsExactly(AchievementKind.FIRST_SITTING, AchievementKind.FIRST_HOUR, AchievementKind.FIRST_TWO_HOURS)
            .inOrder()
    }

    @Test
    fun `sittings in any order give the same badges`() {
        val all =
            listOf(
                sat("2026-11-01T06:00", 30),
                sat("2026-12-01T06:00", 90),
                sat("2026-12-01T18:00", 40),
                sat("2026-12-03T06:00", 60),
                timed("2026-12-20T06:00", 10, 45, 10),
            )

        assertThat(achievementsBySitting(all.reversed(), zone)).isEqualTo(achievementsBySitting(all, zone))
    }

    @Test
    fun `sittings that start at the same moment are judged in id order`() {
        val all = listOf(sat("2026-12-01T06:00", 60, id = "b"), sat("2026-12-01T06:00", 30, id = "a"))

        assertThat(kinds(all, "a")).contains(AchievementKind.FIRST_SITTING)
        assertThat(kinds(all, "b")).contains(AchievementKind.LONGEST_MONTH)
    }

    @Test
    fun `no sittings give no badges`() {
        assertThat(achievementsBySitting(emptyList(), zone)).isEmpty()
    }
}
