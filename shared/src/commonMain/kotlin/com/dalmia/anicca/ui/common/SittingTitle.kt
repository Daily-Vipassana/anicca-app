package com.dalmia.anicca.ui.common

import com.dalmia.anicca.domain.Sitting
import com.dalmia.anicca.domain.partOfDay
import com.dalmia.anicca.domain.storedName
import com.dalmia.anicca.domain.storedNote
import kotlinx.datetime.TimeZone
import kotlin.time.Instant

/** The default name for a sitting that starts at [startedAt]: "Morning Sitting" and the like. */
fun defaultName(
    res: AppStrings,
    startedAt: Instant,
    zone: TimeZone,
): String = partOfDay(startedAt, zone).title(res)

/** The name a sitting shows: the one the person gave it, else the default name. */
fun Sitting.displayName(
    res: AppStrings,
    zone: TimeZone,
): String = name ?: defaultName(res, startedAt, zone)

/** This sitting with the typed name and note as stored: a name equal to its default name is left out. */
fun Sitting.withNameAndNote(
    typedName: String,
    typedNote: String,
    res: AppStrings,
    zone: TimeZone,
): Sitting = copy(name = storedName(typedName, defaultName(res, startedAt, zone)), note = storedNote(typedNote))
