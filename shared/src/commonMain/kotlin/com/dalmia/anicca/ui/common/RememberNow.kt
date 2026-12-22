package com.dalmia.anicca.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.dalmia.anicca.domain.ZonedClock
import com.dalmia.anicca.domain.nextMidnight
import kotlinx.coroutines.delay
import kotlin.time.Instant

/**
 * The time now, for screens that show "today", the week or the streak: refreshed when the app comes back
 * and at each local midnight while the screen stays open.
 */
@Composable
fun rememberNow(clock: ZonedClock): Instant {
    var now by remember(clock) { mutableStateOf(clock.now()) }
    LifecycleResumeEffect(clock) {
        now = clock.now()
        onPauseOrDispose {}
    }
    LaunchedEffect(now) {
        delay(nextMidnight(now, clock.zone) - now)
        now = clock.now()
    }
    return now
}
