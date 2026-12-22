package com.dalmia.anicca.domain

/**
 * Ending a sitting this short asks first (Save / Continue / Delete).
 * The UI never mentions the threshold.
 */
fun shouldAskBeforeEnding(timeSatSeconds: Long): Boolean = timeSatSeconds < ASK_BEFORE_ENDING_UNDER_SECONDS

private const val ASK_BEFORE_ENDING_UNDER_SECONDS = 10 * 60L
