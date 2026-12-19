package com.dalmia.anicca.ui.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.dalmia.anicca.R

// Mirrors the "type" block of design/system/tokens.json.

private fun inter(weight: Int) =
    Font(
        R.font.inter,
        weight = FontWeight(weight),
        variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
    )

object AppType {
    val Family =
        FontFamily(
            inter(300),
            inter(400),
            inter(500),
            inter(600),
            inter(700),
        )

    /** Tabular figures, for every number that changes (timers, durations, counts). */
    private const val TABULAR = "tnum"

    private fun style(
        size: Int,
        weight: Int,
        letterSpacing: Double? = null,
        lineHeight: Double? = null,
        tabular: Boolean = false,
    ) = TextStyle(
        fontFamily = Family,
        fontSize = size.sp,
        fontWeight = FontWeight(weight),
        letterSpacing = letterSpacing?.sp ?: TextStyle.Default.letterSpacing,
        lineHeight = lineHeight?.em ?: TextStyle.Default.lineHeight,
        fontFeatureSettings = if (tabular) TABULAR else null,
    )

    val TimerHero = style(88, 600, letterSpacing = -2.0, lineHeight = 1.05, tabular = true)
    val StatHero = style(40, 600, tabular = true)
    val Wordmark = style(40, 700)
    val ScreenTitle = style(30, 700)
    val Stat = style(24, 600, tabular = true)
    val SheetTitle = style(22, 700)
    val CardTitle = style(19, 700)
    val SectionName = style(18, 500)
    val SectionNameCurrent = style(18, 700)
    val Title = style(17, 600)
    val Body = style(16, 400)
    val Label = style(15, 500, tabular = true)
    val Meta = style(14, 500)
    val Caption = style(12, 400)
    val Overline = style(12, 600, letterSpacing = 1.5)
    val Tab = style(11, 600)
    val FlameNumber = style(15, 700, tabular = true)

    /** The smallest the number on a flame gets when it has to shrink to fit. */
    val FlameNumberMin = 8.sp
    val FlameNumberLarge = style(25, 700, tabular = true)
    val ShareTime = style(78, 700, lineHeight = 1.05, tabular = true)
    val ShareHeadline = style(25, 600)
    val ShareLine = style(23, 600)
    val ShareBrand = style(17, 700)

    /** The phone's own serif font: the bottom bar tips are the only text not in Inter. */
    val Tip =
        TextStyle(fontFamily = FontFamily.Serif, fontSize = 26.sp, fontWeight = FontWeight(400), lineHeight = 1.25.em)
}
