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
    val MedalGold = Color(0xFFF2C14E)
    val MedalGoldBorder = Color(0xFFB8860B)
    val MedalSilver = Color(0xFFDADDE1)
    val MedalSilverBorder = Color(0xFF8E949B)
    val MedalBronze = Color(0xFFE2A36B)
    val MedalBronzeBorder = Color(0xFF9C5A27)

    val DawnSky = Color(0xFFFFE6D6)
    val DawnSun = Color(0xFFFC5200)
    val DawnHill = Color(0xFFFDA97F)
    val DuskSky = Color(0xFFFCD2BE)
    val DuskSun = Color(0xFFC9502B)
    val DuskHill = Color(0xFFE58A62)
    val NearHill = Color(0xFF43423F)

    val BarPast = Color(0xFFFDC3A6)
    val BarCurrent = Color(0xFFFC5200)

    // The share image: a top → middle → bottom gradient and the sun/moon circle, per look.
    val ShareDawnTop = Color(0xFFF79A5E)
    val ShareDawnMiddle = Color(0xFFD9562A)
    val ShareDawnBottom = Color(0xFF7A2A17)
    val ShareDawnCircle = Color(0xFFFFE3C4)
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
    val ShareGoldTop = Color(0xFFD9A43A)
    val ShareGoldMiddle = Color(0xFF8A5E1C)
    val ShareGoldBottom = Color(0xFF2E2011)
    val ShareGoldCircle = Color(0xFFFFE7A8)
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
    val TipButton = 96.dp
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
}

object AppShape {
    val Base = RoundedCornerShape(4.dp)
    val SheetTop = RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp)
    val Pill = CircleShape
}
