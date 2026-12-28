package com.locationjoystick.feature.onboarding.impl

import com.locationjoystick.core.model.GuidedPath

data class OnboardingUiState(
    val locationPermissionGranted: Boolean = false,
    val overlayPermissionGranted: Boolean = false,
    val mockLocationEnabled: Boolean = false,
    val isDebugBuild: Boolean = false,
    // Optional step on the path picker; never required to proceed.
    val screenServiceEnabled: Boolean = false,
    // Null until DataStore loads, so an already-answered install never sees the first-run prompt flash.
    val accessibilityDisclosureChoice: String? = null,
    val selectedPath: GuidedPath = GuidedPath.DEFAULT,
    val launchAfterStartPackage: String? = null,
)

val OnboardingUiState.canProceed: Boolean
    get() = locationPermissionGranted && overlayPermissionGranted && mockLocationEnabled

/** One-based number of the first card still open; stays on 3 once all three are done. */
val OnboardingUiState.currentStep: Int
    get() =
        listOf(locationPermissionGranted, overlayPermissionGranted, mockLocationEnabled)
            .indexOfFirst { !it }
            .let { if (it < 0) 3 else it + 1 }

/** Android stops showing the permission dialog after repeated denials, so only app settings can grant it. */
internal fun shouldOpenAppSettings(
    fineGranted: Boolean,
    showRationale: Boolean,
): Boolean = !fineGranted && !showRationale
