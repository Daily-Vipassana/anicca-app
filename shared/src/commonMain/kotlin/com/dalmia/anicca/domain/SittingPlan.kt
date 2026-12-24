package com.dalmia.anicca.domain

/** One part of a timed sitting and how long it runs. */
data class PlanSection(
    val section: Section,
    val durationSeconds: Long,
)

/** The minutes chosen for each part on the Sit screen. Each is from [MIN] to [MAX], in steps of [STEP]. */
data class PartMinutes(
    val anapana: Int = 10,
    val vipassana: Int = 45,
    val metta: Int = 10,
) {
    operator fun get(section: Section): Int =
        when (section) {
            Section.ANAPANA -> anapana
            Section.VIPASSANA -> vipassana
            Section.METTA -> metta
        }

    /** A copy with [section] set to [minutes], kept between [MIN] and [MAX]. */
    fun with(
        section: Section,
        minutes: Int,
    ): PartMinutes {
        val kept = minutes.coerceIn(MIN, MAX)
        return when (section) {
            Section.ANAPANA -> copy(anapana = kept)
            Section.VIPASSANA -> copy(vipassana = kept)
            Section.METTA -> copy(metta = kept)
        }
    }

    companion object {
        const val MIN = 5
        const val MAX = 180
        const val STEP = 5
    }
}

/** What a timed sitting runs: Anapana (if the switch is on), Vipassana and Metta, each for its chosen minutes. */
data class SittingPlan(
    val startWithAnapana: Boolean,
    val minutes: PartMinutes = PartMinutes(),
) {
    val sections: List<PlanSection> =
        Section.entries
            .filter { startWithAnapana || it != Section.ANAPANA }
            .map { PlanSection(it, minutes[it] * SECONDS_PER_MINUTE) }

    val totalSeconds: Long get() = sections.sumOf { it.durationSeconds }

    private companion object {
        const val SECONDS_PER_MINUTE = 60L
    }
}
