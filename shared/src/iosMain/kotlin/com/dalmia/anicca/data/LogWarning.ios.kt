package com.dalmia.anicca.data

internal actual fun logWarning(
    tag: String,
    message: String,
    error: Throwable,
) {
    println("$tag: $message: $error")
}
