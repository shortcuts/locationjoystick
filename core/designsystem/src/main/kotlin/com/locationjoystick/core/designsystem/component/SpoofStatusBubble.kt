package com.locationjoystick.core.designsystem.component

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.locationjoystick.core.designsystem.LjSpacing
import com.locationjoystick.core.designsystem.R
import com.locationjoystick.core.designsystem.tabular
import kotlinx.coroutines.delay
import java.util.Date

/** Advised wait for a spot tapped while spoofing is off. */
data class NewLocationWait(
    val remainingSeconds: Long,
    val minimumSeconds: Long,
    val distanceMeters: Double,
)

/**
 * Cooldown summary after a Stop: the tapped spot's wait when [showNewLocation] is set, else the last jump's.
 * Draws nothing once the last jump's wait is over and no spot is tapped, so an old Stop leaves no bubble behind.
 */
@Composable
fun SpoofStatusBubble(
    stopMs: Long,
    showNewLocation: Boolean,
    newLocationWait: NewLocationWait?,
    savedCooldownEndMs: Long,
    savedMinimumSeconds: Long,
    modifier: Modifier = Modifier,
) {
    val now by produceState(System.currentTimeMillis()) {
        while (true) {
            delay(1000L)
            value = System.currentTimeMillis()
        }
    }
    if (!showNewLocation && now >= savedCooldownEndMs) return
    val getString = rememberCooldownStringLookup()
    val timeFormat = DateFormat.getTimeFormat(LocalContext.current)
    val waitLine =
        when {
            !showNewLocation ->
                getString(R.string.cooldown_saved_location_label, arrayOf(cooldownDurationLabel(savedMinimumSeconds, getString)))
            newLocationWait == null -> getString(R.string.cooldown_new_location_ready, emptyArray())
            else ->
                getString(
                    R.string.cooldown_new_location_label,
                    arrayOf(
                        formatDistance(newLocationWait.distanceMeters, getString),
                        cooldownDurationLabel(newLocationWait.minimumSeconds, getString),
                    ),
                )
        }
    val remainingSeconds =
        if (showNewLocation) newLocationWait?.remainingSeconds ?: 0L else (savedCooldownEndMs - now + 999L) / 1000L
    val agoSeconds = ((now - stopMs) / 1000L).coerceAtLeast(0L)
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
    ) {
        Column(Modifier.padding(horizontal = LjSpacing.smMd, vertical = LjSpacing.xs)) {
            BubbleLine(
                getString(
                    R.string.cooldown_last_spoofed_label,
                    arrayOf(timeFormat.format(Date(stopMs)), cooldownDurationLabel(agoSeconds, getString)),
                ),
            )
            BubbleLine(waitLine)
            if (remainingSeconds > 0L) {
                val endText = timeFormat.format(Date(roundUpToMinuteMs(now + remainingSeconds * 1000L)))
                BubbleLine(
                    getString(R.string.cooldown_next_spoof_label, arrayOf(endText, cooldownDurationLabel(remainingSeconds, getString))),
                )
            }
        }
    }
}

/** The clock shows no seconds, so a time rounded down would invite a start before the wait ends. */
internal fun roundUpToMinuteMs(ms: Long): Long = (ms + 59_999L) / 60_000L * 60_000L

@Composable
private fun BubbleLine(text: String) =
    Text(text = text, style = MaterialTheme.typography.bodySmall.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant)
