package com.dalmia.anicca.domain

/** The longest name a sitting can have. `firestore.rules` checks the same number. */
const val NAME_MAX_LENGTH = 60

/** The longest note a sitting can have. `firestore.rules` checks the same number. */
const val NOTE_MAX_LENGTH = 2000

/** A typed note as stored: spaces trimmed at both ends, null when nothing is left. */
fun storedNote(typed: String): String? = typed.trim().ifEmpty { null }

/**
 * A typed name as stored. Null when blank or the same as [defaultName], so the default keeps
 * following the start time and the app's language.
 */
fun storedName(
    typed: String,
    defaultName: String,
): String? = typed.trim().takeIf { it.isNotEmpty() && it != defaultName }
