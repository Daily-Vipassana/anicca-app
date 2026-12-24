package com.dalmia.anicca.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource

// Every value here mirrors design/system/tokens.json. TokensMatchDesignSystemTest keeps them in sync.
// Screens use these names only: no hex values or loose dp numbers in screen code.

/** The colours that change with the theme. Sit and player stay black in both. */
@Immutable
data class Palette(
    val ink: Color,
    val inkSoft: Color,
    val surface: Color,
    val background: Color,
    val hairline: Color,
    val hairlineFaint: Color,
    val futureDay: Color,
    val switchOffLight: Color,
    val accentText: Color,
    val destructiveText: Color,
    val hintText: Color,
)

val LightPalette =
    Palette(
        ink = Color(0xFF21211F),
        inkSoft = Color(0xFF43423F),
        surface = Color(0xFFFFFFFF),
        background = Color(0xFFF2F1EE),
        hairline = Color(0xFFE0E0DE),
        hairlineFaint = Color(0xFFF0EFEC),
        futureDay = Color(0xFFECEBE7),
        switchOffLight = Color(0xFFC8C7C2),
        accentText = Color(0xFFC2410C),
        destructiveText = Color(0xFFB42318),
        hintText = Color(0xFF6E6D68),
    )

val NightPalette =
    Palette(
        ink = Color(0xFFFFFFFF),
        inkSoft = Color(0xFF5A5954),
        surface = Color(0xFF2A2927),
        background = Color(0xFF1C1C1A),
        hairline = Color(0xFF3D3C39),
        hairlineFaint = Color(0xFF3D3C39),
        futureDay = Color(0xFF3D3C39),
        switchOffLight = Color(0xFF55544F),
        accentText = Color(0xFFFF7A45),
        destructiveText = Color(0xFFF97066),
        hintText = Color(0xFF9A9994),
    )

/** The palette AniccaTheme picks. Wrap a part in LightPalette to keep it light in both themes. */
val LocalPalette = staticCompositionLocalOf { LightPalette }

/** [night] in the dark theme, else [light]. For pictures that have a `_night` copy. */
@Composable
@ReadOnlyComposable
fun themedDrawable(
    light: DrawableResource,
    night: DrawableResource,
): DrawableResource = if (LocalPalette.current == NightPalette) night else light

object AppColors {
    val Accent = Color(0xFFFC5200)
    val OnAccent = Color(0xFFFFFFFF)

    // These follow the theme, so they can only be read inside a composable.
    val AccentText: Color
        @Composable @ReadOnlyComposable
        get() = LocalPalette.current.accentText
    val Ink: Color
        @Composable @ReadOnlyComposable
        get() = LocalPalette.current.ink
    val InkSoft: Color
        @Composable @ReadOnlyComposable
        get() = LocalPalette.current.inkSoft
    val Surface: Color
        @Composable @ReadOnlyComposable
        get() = LocalPalette.current.surface
    val Background: Color
        @Composable @ReadOnlyComposable
        get() = LocalPalette.current.background
    val Hairline: Color
        @Composable @ReadOnlyComposable
        get() = LocalPalette.current.hairline
    val HairlineFaint: Color
        @Composable @ReadOnlyComposable
        get() = LocalPalette.current.hairlineFaint
    val FutureDay: Color
        @Composable @ReadOnlyComposable
        get() = LocalPalette.current.futureDay
    val SwitchOffLight: Color
        @Composable @ReadOnlyComposable
        get() = LocalPalette.current.switchOffLight
    val DestructiveText: Color
        @Composable @ReadOnlyComposable
        get() = LocalPalette.current.destructiveText
    val HintText: Color
        @Composable @ReadOnlyComposable
        get() = LocalPalette.current.hintText

    val DarkBackground = Color(0xFF000000)
    val DarkText = Color(0xFFFFFFFF)
    val DarkTextDim = Color(0xFFD6D5D0)
    val DarkHairline = Color(0xFF33322F)
    val DarkOutline = Color(0xFF5A5954)
    val DarkSwitchOff = Color(0xFF4A4945)

    val Done = Color(0xFF22A35A)
    val Destructive = Color(0xFFB42318)

    val MedalFill = Color(0xFFFFF4D6)
    val MedalBorder = Color(0xFFE8B12C)
    val MedalShine = Color(0xFFF6D57A)
    val MedalRibbon = Color(0xFFC9502B)

    val DawnSky = Color(0xFFFFE6D6)
    val DawnSun = Color(0xFFFC5200)
    val DawnHill = Color(0xFFFDA97F)
    val DuskSky = Color(0xFFFCD2BE)
    val DuskSun = Color(0xFFC9502B)
    val DuskHill = Color(0xFFE58A62)
    val NearHill = Color(0xFF43423F)

    val BarPast = Color(0xFFFDC3A6)
    val BarCurrent = Color(0xFFFC5200)

    // Day shades on the Progress month calendar and year grid, from no time to the most.
    val Heat1 = Color(0xFFFDC3A6)
    val Heat2 = Color(0xFFFDA97F)
    val Heat3 = Color(0xFFFC5200)
    val Heat4 = Color(0xFFC9502B)

    // The share image: a top → middle → bottom gradient and the sun/moon circle, per look.
    val ShareDawnTop = Color(0xFFC9952F)
    val ShareDawnMiddle = Color(0xFF8F5F14)
    val ShareDawnBottom = Color(0xFF3A270B)
    val ShareDawnCircle = Color(0xFFFFF3CF)
    val ShareDayTop = Color(0xFF5FA8C9)
    val ShareDayMiddle = Color(0xFF2F6F93)
    val ShareDayBottom = Color(0xFF173A52)
    val ShareDayCircle = Color(0xFFFFF4CC)
    val ShareDuskTop = Color(0xFFB4547A)
    val ShareDuskMiddle = Color(0xFF6B3A73)
    val ShareDuskBottom = Color(0xFF2A1F45)
    val ShareDuskCircle = Color(0xFFFFC48F)
    val ShareNightTop = Color(0xFF2A2F5C)
    val ShareNightMiddle = Color(0xFF161A38)
    val ShareNightBottom = Color(0xFF0B0D1E)
    val ShareNightCircle = Color(0xFFF2EAD8)
    val ShareDeepTop = Color(0xFF3E7A6A)
    val ShareDeepMiddle = Color(0xFF1F4D47)
    val ShareDeepBottom = Color(0xFF0B2423)
    val ShareDeepCircle = Color(0xFFD8EFE6)

    val ScrimDark = Color(0x99000000)
    val ScrimLight = Color(0x73000000)
}

/** The design is flat (design-system.md: "Elevation: none"). For Material parts that default to a shadow. */
object AppElevation {
    val None = 0.dp

    /** Session cards on Home: raised, so they read as tappable. */
    val Card = 3.dp
}

object AppSpace {
    val XS = 4.dp
    val SM = 8.dp
    val MD = 12.dp
    val LG = 16.dp
    val XL = 24.dp
    val XXL = 32.dp
}

object AppSize {
    val TouchMin = 44.dp
    val ButtonHeight = 52.dp
    val BigButtonHeight = 56.dp
    val SitTab = 64.dp
    val StepValue = 64.dp
    val PlayerButton = 88.dp
    val StartButton = 96.dp
    val TipButton = 96.dp
    val SwitchRow = 68.dp
    val PlanRow = 52.dp
    val SectionIcon = 24.dp
    val AvatarSmall = 32.dp
    val AvatarLarge = 96.dp
    val SkyStrip = 96.dp
    val SkyHero = 300.dp
    val SkyBanner = 160.dp
    val SkyForm = 120.dp
    val ProgressTrack = 3.dp
    val Hairline = 1.dp
    val Icon = 24.dp
    val WelcomeLogoWidth = 80.dp
    val WelcomeLogoHeight = 98.dp
    val TopBarLogoWidth = 18.dp
    val TopBarLogoHeight = 22.dp
    val DayCircle = 38.dp
    val WeekFireWidth = 44.dp
    val WeekFireHeight = 50.dp
    val TodayRing = 2.dp
    val CalendarRow = 42.dp
    val CalendarDay = 26.dp
    val CalendarDot = 4.dp
    val CalendarMonthColumn = 52.dp
    val ChevronSmall = 18.dp
    val MenuIcon = 20.dp
    val MenuWidth = 180.dp
    val ChartHeight = 140.dp
    val ChartBarGap = 6.dp
    val MedalIcon = 36.dp
    val BadgeSmall = 30.dp
    val BadgeShare = 34.dp
    val BadgeOutline = 2.dp
    val PetalLength = 18.dp
    val PetalWidth = 12.dp
    val PetalSway = 12.dp
    val ShareImageWidth = 320.dp
    val ShareImageHeight = 400.dp
    val ShareCircle = 50.dp
    val ShareLogoWidth = 14.dp
    val ShareLogoHeight = 17.dp
    val DayCell = 36.dp
    val ChartLine = 3.dp
    val ChartDashedLine = 1.5.dp
}

object AppShape {
    val Base = RoundedCornerShape(4.dp)
    val SheetTop = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
    val Pill = CircleShape
}
