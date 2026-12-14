package com.dalmia.vipassana.ui

/**
 * Every screen is screenshot-tested on these configurations, so layouts are checked on a
 * small phone, a large phone and with bigger text. Use with Robolectric's @Config(qualifiers = ...).
 */
object ScreenshotDevices {
    /** Small, older phone (e.g. Pixel 4a class). */
    const val SMALL_PHONE = "w360dp-h640dp-xhdpi"

    /** Large, modern phone (e.g. Pixel 9 Pro XL class). */
    const val LARGE_PHONE = "w412dp-h915dp-xxhdpi"

    /** Default phone with the system font size turned up. Font scale is set in the test. */
    const val DEFAULT_PHONE = "w393dp-h852dp-xxhdpi"
    const val LARGE_FONT_SCALE = 1.3f
}
