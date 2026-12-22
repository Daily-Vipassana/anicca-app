package com.dalmia.anicca.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.dalmia.anicca.domain.nextMidnight
import kotlinx.coroutines.delay
import java.time.Clock
import java.time.Instant

/**
 * The time now, for screens that show "today", the week or the streak: refreshed when the app comes back
 * and at each local midnight while the screen stays open.
 */
@Composable
fun rememberNow(clock: Clock): Instant {
    var now by remember(clock) { mutableStateOf(clock.instant()) }
    LifecycleResumeEffect(clock) {
        now = clock.instant()
        onPauseOrDispose {}
    }
    LaunchedEffect(now) {
        delay(nextMidnight(now, clock.zone).toEpochMilli() - now.toEpochMilli())
        now = clock.instant()
    }
    return now
}
