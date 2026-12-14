package com.dalmia.anicca.domain

/** One part of a timed sitting and how long it runs. */
data class PlanSection(
    val section: Section,
    val durationSeconds: Long,
)

/**
 * What a timed sitting runs, picked with the one switch on the Sit screen.
 * Both plans are 1h 5m: Anapana 10 · Vipassana 45 · Metta 10, or Vipassana 55 · Metta 10.
 */
data class SittingPlan(
    val startWithAnapana: Boolean,
) {
    val sections: List<PlanSection> =
        if (startWithAnapana) {
            listOf(
                PlanSection(Section.ANAPANA, 10 * SECONDS_PER_MINUTE),
                PlanSection(Section.VIPASSANA, 45 * SECONDS_PER_MINUTE),
                PlanSection(Section.METTA, 10 * SECONDS_PER_MINUTE),
            )
        } else {
            listOf(
                PlanSection(Section.VIPASSANA, 55 * SECONDS_PER_MINUTE),
                PlanSection(Section.METTA, 10 * SECONDS_PER_MINUTE),
            )
        }

    val totalSeconds: Long get() = sections.sumOf { it.durationSeconds }

    private companion object {
        const val SECONDS_PER_MINUTE = 60L
    }
}
