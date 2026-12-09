package com.locationjoystick.feature.onboarding.impl

import org.junit.Assert.assertEquals
import org.junit.Test

class CurrentStepTest {
    @Test
    fun `overlay granted first still shows step 1 while location is open`() {
        assertEquals(1, OnboardingUiState(overlayPermissionGranted = true).currentStep)
    }

    @Test
    fun `location granted shows step 2`() {
        assertEquals(2, OnboardingUiState(locationPermissionGranted = true).currentStep)
    }

    @Test
    fun `mock location open after the other two shows step 3`() {
        val state = OnboardingUiState(locationPermissionGranted = true, overlayPermissionGranted = true)
        assertEquals(3, state.currentStep)
    }
}
