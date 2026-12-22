package com.dalmia.anicca.domain

/**
 * Google sign-in gives a small photo address ending in `=s96-c` (96 pixels).
 * Asks for a photo of [pixels] instead, so the avatar stays sharp. Other addresses are left as they are.
 */
fun sizedProfilePhoto(
    url: String?,
    pixels: Int,
): String? {
    if (url.isNullOrBlank()) return null
    val sizePart = Regex("=s\\d+(-c)?$")
    return if (sizePart.containsMatchIn(url)) url.replace(sizePart, "=s$pixels-c") else url
}
