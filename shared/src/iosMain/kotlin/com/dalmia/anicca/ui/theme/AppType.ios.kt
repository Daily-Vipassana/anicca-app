package com.dalmia.anicca.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.platform.Font
import com.dalmia.anicca.shared.resources.Res
import kotlinx.coroutines.runBlocking

/** The same file Android reads as R.font.inter (see compose.resources in shared/build.gradle.kts). */
private val interFile: ByteArray by lazy { runBlocking { Res.readBytes("font/inter.ttf") } }

internal actual fun interFont(
    weight: FontWeight,
    variationSettings: FontVariation.Settings,
): Font = Font("inter-${weight.weight}", interFile, weight, variationSettings = variationSettings)
