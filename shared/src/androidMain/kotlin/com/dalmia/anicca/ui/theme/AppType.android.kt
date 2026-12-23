package com.dalmia.anicca.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.dalmia.anicca.shared.R

internal actual fun interFont(
    weight: FontWeight,
    variationSettings: FontVariation.Settings,
): Font = Font(R.font.inter, weight = weight, variationSettings = variationSettings)
