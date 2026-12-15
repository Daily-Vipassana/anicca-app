package com.dalmia.anicca.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

// Every value here mirrors design/system/tokens.json. TokensMatchDesignSystemTest keeps them in sync.
// Screens use these names only: no hex values or loose dp numbers in screen code.

object AppColors {
    val Accent = Color(0xFFFC5200)
    val AccentText = Color(0xFFC2410C)
    val OnAccent = Color(0xFFFFFFFF)
    val Ink = Color(0xFF21211F)
    val InkSoft = Color(0xFF43423F)
    val Surface = Color(0xFFFFFFFF)
    val Background = Color(0xFFF2F1EE)
    val Hairline = Color(0xFFE0E0DE)
    val HairlineFaint = Color(0xFFF0EFEC)
    val FutureDay = Color(0xFFECEBE7)
    val SegmentTrack = Color(0xFFE6E5E1)
    val SwitchOffLight = Color(0xFFC8C7C2)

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

    val ScrimDark = Color(0x99000000)
    val ScrimLight = Color(0x73000000)
}

/** The design is flat (design-system.md: "Elevation: none"). For Material parts that default to a shadow. */
object AppElevation {
    val None = 0.dp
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
    val PlayerButton = 88.dp
    val StartButton = 96.dp
    val SwitchRow = 68.dp
    val PlanRow = 52.dp
    val SectionIcon = 24.dp
    val AvatarSmall = 32.dp
    val AvatarLarge = 96.dp
    val SkyStrip = 96.dp
    val SkyHero = 300.dp
    val ProgressTrack = 3.dp
    val Hairline = 1.dp
    val Icon = 24.dp
    val WelcomeLogoWidth = 80.dp
    val WelcomeLogoHeight = 98.dp
    val TopBarLogoWidth = 18.dp
    val TopBarLogoHeight = 22.dp
    val StreakFlameWidth = 44.dp
    val StreakFlameHeight = 54.dp
    val CalendarFlameWidth = 72.dp
    val CalendarFlameHeight = 88.dp
    val WeekFlameWidth = 14.dp
    val WeekFlameHeight = 18.dp
    val DayBubbleSlot = 30.dp
    val TodayRing = 2.dp
    val CalendarRow = 42.dp
    val CalendarFlameColumn = 28.dp
    val ChevronSmall = 18.dp
    val MenuIcon = 20.dp
    val MenuWidth = 180.dp
    val ChartHeight = 140.dp
    val ChartBarGap = 6.dp
    val MedalIcon = 36.dp
    val SegmentHeight = 40.dp
    val ShareStoryWidth = 252.dp
    val ShareStoryHeight = 448.dp
    val ShareStorySky = 220.dp
    val SharePost = 320.dp
    val SharePostSky = 112.dp
}

object AppShape {
    val Base = RoundedCornerShape(4.dp)
    val SheetTop = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
    val Pill = CircleShape
}
