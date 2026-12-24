package com.dalmia.anicca.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test
import java.io.File

/** Keeps ui.theme in step with design/system/tokens.json, the design source of truth. */
class TokensMatchDesignSystemTest {
    private val tokens: String =
        listOf("../design/system/tokens.json", "design/system/tokens.json")
            .map(::File)
            .first { it.exists() }
            .readText()

    /** Finds `"kotlin": "AppColors.X"` (or `NightPalette.x`) and returns the hex "value" on the same line. */
    private fun hexFor(kotlinName: String): String {
        val line = tokens.lines().first { it.contains("\"kotlin\": \"$kotlinName\"") }
        return Regex("\"value\":\\s*\"(#[0-9A-Fa-f]{6})\"").find(line)!!.groupValues[1].uppercase()
    }

    private fun Color.hex() = "#%06X".format(toArgb() and 0xFFFFFF)

    @Test
    fun `every colour in both themes matches tokens json`() {
        val colours =
            mapOf(
                "AppColors.Accent" to AppColors.Accent,
                "AppColors.AccentText" to LightPalette.accentText,
                "AppColors.OnAccent" to AppColors.OnAccent,
                "AppColors.Ink" to LightPalette.ink,
                "AppColors.InkSoft" to LightPalette.inkSoft,
                "AppColors.Surface" to LightPalette.surface,
                "AppColors.Background" to LightPalette.background,
                "AppColors.Hairline" to LightPalette.hairline,
                "AppColors.HairlineFaint" to LightPalette.hairlineFaint,
                "AppColors.FutureDay" to LightPalette.futureDay,
                "AppColors.SwitchOffLight" to LightPalette.switchOffLight,
                "AppColors.DestructiveText" to LightPalette.destructiveText,
                "AppColors.HintText" to LightPalette.hintText,
                "NightPalette.accentText" to NightPalette.accentText,
                "NightPalette.ink" to NightPalette.ink,
                "NightPalette.inkSoft" to NightPalette.inkSoft,
                "NightPalette.surface" to NightPalette.surface,
                "NightPalette.background" to NightPalette.background,
                "NightPalette.hairline" to NightPalette.hairline,
                "NightPalette.hairlineFaint" to NightPalette.hairlineFaint,
                "NightPalette.futureDay" to NightPalette.futureDay,
                "NightPalette.switchOffLight" to NightPalette.switchOffLight,
                "NightPalette.destructiveText" to NightPalette.destructiveText,
                "NightPalette.hintText" to NightPalette.hintText,
                "AppColors.DarkBackground" to AppColors.DarkBackground,
                "AppColors.DarkText" to AppColors.DarkText,
                "AppColors.DarkTextDim" to AppColors.DarkTextDim,
                "AppColors.DarkHairline" to AppColors.DarkHairline,
                "AppColors.DarkOutline" to AppColors.DarkOutline,
                "AppColors.DarkSwitchOff" to AppColors.DarkSwitchOff,
                "AppColors.Done" to AppColors.Done,
                "AppColors.Destructive" to AppColors.Destructive,
                "AppColors.MedalFill" to AppColors.MedalFill,
                "AppColors.MedalBorder" to AppColors.MedalBorder,
                "AppColors.MedalShine" to AppColors.MedalShine,
                "AppColors.MedalRibbon" to AppColors.MedalRibbon,
                "AppColors.DawnSky" to AppColors.DawnSky,
                "AppColors.DawnSun" to AppColors.DawnSun,
                "AppColors.DawnHill" to AppColors.DawnHill,
                "AppColors.DuskSky" to AppColors.DuskSky,
                "AppColors.DuskSun" to AppColors.DuskSun,
                "AppColors.DuskHill" to AppColors.DuskHill,
                "AppColors.NearHill" to AppColors.NearHill,
                "AppColors.BarPast" to AppColors.BarPast,
                "AppColors.BarCurrent" to AppColors.BarCurrent,
                "AppColors.Heat1" to AppColors.Heat1,
                "AppColors.Heat2" to AppColors.Heat2,
                "AppColors.Heat3" to AppColors.Heat3,
                "AppColors.Heat4" to AppColors.Heat4,
                "AppColors.ShareDawnTop" to AppColors.ShareDawnTop,
                "AppColors.ShareDawnMiddle" to AppColors.ShareDawnMiddle,
                "AppColors.ShareDawnBottom" to AppColors.ShareDawnBottom,
                "AppColors.ShareDawnCircle" to AppColors.ShareDawnCircle,
                "AppColors.ShareDayTop" to AppColors.ShareDayTop,
                "AppColors.ShareDayMiddle" to AppColors.ShareDayMiddle,
                "AppColors.ShareDayBottom" to AppColors.ShareDayBottom,
                "AppColors.ShareDayCircle" to AppColors.ShareDayCircle,
                "AppColors.ShareDuskTop" to AppColors.ShareDuskTop,
                "AppColors.ShareDuskMiddle" to AppColors.ShareDuskMiddle,
                "AppColors.ShareDuskBottom" to AppColors.ShareDuskBottom,
                "AppColors.ShareDuskCircle" to AppColors.ShareDuskCircle,
                "AppColors.ShareNightTop" to AppColors.ShareNightTop,
                "AppColors.ShareNightMiddle" to AppColors.ShareNightMiddle,
                "AppColors.ShareNightBottom" to AppColors.ShareNightBottom,
                "AppColors.ShareNightCircle" to AppColors.ShareNightCircle,
                "AppColors.ShareDeepTop" to AppColors.ShareDeepTop,
                "AppColors.ShareDeepMiddle" to AppColors.ShareDeepMiddle,
                "AppColors.ShareDeepBottom" to AppColors.ShareDeepBottom,
                "AppColors.ShareDeepCircle" to AppColors.ShareDeepCircle,
            )

        colours.forEach { (name, colour) ->
            assertWithMessage(name).that(colour.hex()).isEqualTo(hexFor(name))
        }
    }

    @Test
    fun `spacing matches tokens json`() {
        val spaces =
            mapOf(
                "AppSpace.XS" to AppSpace.XS.value,
                "AppSpace.SM" to AppSpace.SM.value,
                "AppSpace.MD" to AppSpace.MD.value,
                "AppSpace.LG" to AppSpace.LG.value,
                "AppSpace.XL" to AppSpace.XL.value,
                "AppSpace.XXL" to AppSpace.XXL.value,
            )

        spaces.forEach { (name, dp) ->
            val line = tokens.lines().first { it.contains("\"kotlin\": \"$name\"") }
            val expected = Regex("\"value\":\\s*(\\d+)").find(line)!!.groupValues[1].toFloat()
            assertWithMessage(name).that(dp).isEqualTo(expected)
        }
    }
}
