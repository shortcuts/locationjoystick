package com.locationjoystick.core.designsystem.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.locationjoystick.core.designsystem.R

/** Remaining time such as "12m 20s", in the duration format the cooldown labels use. */
@Composable
fun etaLabel(seconds: Long): String {
    val lookup = rememberCooldownStringLookup()
    return remember(seconds, lookup) { cooldownDurationLabel(seconds, lookup) }
}

@Composable
fun etaContentDescription(seconds: Long): String = stringResource(R.string.eta_badge_content_description, etaLabel(seconds))
