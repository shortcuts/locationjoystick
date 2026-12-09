package com.locationjoystick.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay

private const val STOP_CONFIRM_WINDOW_MS = 3_000L

/**
 * Two-tap guard for a Stop that cannot be undone. The first tap arms it, the second within
 * the window stops. Every surface that stops a route replay shares it, so the gesture is the same.
 */
@Stable
class StopConfirm {
    var armed by mutableStateOf(false)
        private set

    fun tap(onStop: () -> Unit) {
        if (armed) {
            armed = false
            onStop()
        } else {
            armed = true
        }
    }

    fun disarm() {
        armed = false
    }
}

@Composable
fun rememberStopConfirm(): StopConfirm {
    val confirm = remember { StopConfirm() }
    LaunchedEffect(confirm.armed) {
        if (confirm.armed) {
            delay(STOP_CONFIRM_WINDOW_MS)
            confirm.disarm()
        }
    }
    return confirm
}
