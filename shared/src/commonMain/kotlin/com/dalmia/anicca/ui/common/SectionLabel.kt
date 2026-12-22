package com.dalmia.anicca.ui.common

import com.dalmia.anicca.domain.Section
import com.dalmia.anicca.shared.resources.Res
import com.dalmia.anicca.shared.resources.section_anapana
import com.dalmia.anicca.shared.resources.section_metta
import com.dalmia.anicca.shared.resources.section_vipassana
import org.jetbrains.compose.resources.StringResource

/** The section's name as shown on screen. */
fun Section.label(): StringResource =
    when (this) {
        Section.ANAPANA -> Res.string.section_anapana
        Section.VIPASSANA -> Res.string.section_vipassana
        Section.METTA -> Res.string.section_metta
    }
