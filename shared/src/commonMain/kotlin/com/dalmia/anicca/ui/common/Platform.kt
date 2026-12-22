package com.dalmia.anicca.ui.common

import androidx.compose.runtime.Composable

/**
 * Asks the phone to allow notifications. [onResult] gets the answer. Null where there is nothing to ask
 * (Android 12 and older allow them without asking).
 */
@Composable
expect fun rememberNotificationAsk(onResult: (granted: Boolean) -> Unit): (() -> Unit)?

/** The phone's languages, most wanted first, as language codes ("hi", "en"). */
expect fun phoneLanguages(): List<String>

/** The languages the screens are showing in, most wanted first, as language codes. */
@Composable
expect fun shownLanguages(): List<String>
