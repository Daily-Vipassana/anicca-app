package com.dalmia.anicca.data

/** Writes a warning to the phone's log. */
internal expect fun logWarning(
    tag: String,
    message: String,
    error: Throwable,
)
