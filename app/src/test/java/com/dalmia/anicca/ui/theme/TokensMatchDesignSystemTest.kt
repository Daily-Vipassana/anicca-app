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

    /** Finds `"kotlin": "AppColors.X"` and returns the hex "value" on the same line. */
    private fun hexFor(kotlinName: String): String {
        val line = tokens.lines().first { it.contains("\"kotlin\": \"$kotlinName\"") }
        return Regex("\"value\":\\s*\"(#[0-9A-Fa-f]{6})\"").find(line)!!.groupValues[1].uppercase()
    }

    private fun Color.hex() = "#%06X".format(toArgb() and 0xFFFFFF)

    @Test
    fun `every colour matches tokens json`() {
        val colours =
            mapOf(
                "AppColors.Accent" to AppColors.Accent,
                "AppColors.AccentText" to AppColors.AccentText,
                "AppColors.OnAccent" to AppColors.OnAccent,
                "AppColors.Ink" to AppColors.Ink,
                "AppColors.InkSoft" to AppColors.InkSoft,
                "AppColors.Surface" to AppColors.Surface,
                "AppColors.Background" to AppColors.Background,
                "AppColors.Hairline" to AppColors.Hairline,
                "AppColors.HairlineFaint" to AppColors.HairlineFaint,
                "AppColors.FutureDay" to AppColors.FutureDay,
                "AppColors.SegmentTrack" to AppColors.SegmentTrack,
                "AppColors.SwitchOffLight" to AppColors.SwitchOffLight,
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
