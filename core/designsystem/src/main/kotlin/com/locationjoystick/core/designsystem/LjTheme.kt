package com.locationjoystick.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import com.locationjoystick.core.model.GuidedPath

val LocalGuidedPath = staticCompositionLocalOf { GuidedPath.DEFAULT }

/** True when the user hid cooldown hints. Read by the cooldown badges, so each theme root sets it once. */
val LocalHideCooldownHints = staticCompositionLocalOf { false }

@Composable
fun LjTheme(
    guidedPath: GuidedPath,
    darkTheme: Boolean = true,
    hideCooldownHints: Boolean = false,
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalGuidedPath provides guidedPath, LocalHideCooldownHints provides hideCooldownHints) {
        MaterialTheme(
            colorScheme = if (darkTheme) LjDarkColorScheme else LjLightColorScheme,
            typography = LjTypography,
            shapes = LjShapes,
            content = content,
        )
    }
}
