package com.dalmia.anicca.domain

import java.time.YearMonth
import java.time.ZoneId

/**
 * Rare achievements a sitting can earn. A sitting shows at most one: the first that applies,
 * in the order below. Add a new medal by adding an entry here and a rule in [MEDAL_RULES].
 */
enum class Medal {
    /** Strictly longer than every other sitting in the same calendar month (local time), with at least 2 that month. */
    LONGEST_THIS_MONTH,
}

/** The medal [sitting] earns among [all] sittings (which may or may not include it), or null. */
fun medalFor(
    sitting: Sitting,
    all: List<Sitting>,
    zone: ZoneId,
): Medal? {
    val others = all.filterNot { it.id == sitting.id }
    return MEDAL_RULES.firstOrNull { it.earns(sitting, others, zone) }?.medal
}

/** One medal and when a sitting earns it, given every other sitting. */
private class MedalRule(
    val medal: Medal,
    val earns: (sitting: Sitting, others: List<Sitting>, zone: ZoneId) -> Boolean,
)

/** Checked in order; the first medal earned wins. */
private val MEDAL_RULES: List<MedalRule> =
    listOf(
        MedalRule(Medal.LONGEST_THIS_MONTH) { sitting, others, zone ->
            val month = sitting.month(zone)
            val sameMonth = others.filter { it.month(zone) == month }
            sameMonth.isNotEmpty() && sameMonth.all { sitting.timeSatSeconds > it.timeSatSeconds }
        },
    )

private fun Sitting.month(zone: ZoneId): YearMonth = YearMonth.from(startedAt.atZone(zone))
