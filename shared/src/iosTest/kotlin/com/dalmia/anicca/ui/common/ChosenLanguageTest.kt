package com.dalmia.anicca.ui.common

import androidx.compose.ui.unit.LayoutDirection
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.share_save
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import platform.Foundation.NSUserDefaults
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ChosenLanguageTest {
    @AfterTest
    fun backToThePhonesLanguage() {
        NSUserDefaults.standardUserDefaults.removeObjectForKey("AppleLanguages")
    }

    private fun saveImage() = runBlocking { getString(Res.string.share_save) }

    @Test
    fun `the text comes in the saved language`() {
        applyLanguage("hi")
        assertEquals("इमेज सेव करें", saveImage())

        applyLanguage("en")
        assertEquals("Save image", saveImage())
    }

    @Test
    fun `a language iOS has no name for still switches the text`() {
        applyLanguage("sat")
        assertEquals("ᱪᱤᱛᱟᱹᱨ ᱥᱟᱺᱪᱟᱣ", saveImage())
        assertEquals("sat", appLanguageTag().substringBefore('-'))
    }

    @Test
    fun `none saved leaves the app's language as it was`() {
        applyLanguage("ur")
        applyLanguage(null)

        assertEquals("تصویر محفوظ کریں", saveImage())
    }

    @Test
    fun `Urdu is laid out right to left and Hindi left to right`() {
        assertEquals(LayoutDirection.Rtl, layoutDirection("ur"))
        assertEquals(LayoutDirection.Ltr, layoutDirection("hi-IN"))
    }
}
