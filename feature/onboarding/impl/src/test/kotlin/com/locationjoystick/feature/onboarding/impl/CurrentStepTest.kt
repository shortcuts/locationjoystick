package com.locationjoystick.feature.onboarding.impl

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CurrentStepTest {
    @Test
    fun `mock location chosen first still shows step 1 while location is open`() {
        assertEquals(1, OnboardingUiState(mockLocationEnabled = true).currentStep)
    }

    @Test
    fun `location granted shows step 2`() {
        assertEquals(2, OnboardingUiState(locationPermissionGranted = true).currentStep)
    }

    @Test
    fun `setup finishes without the overlay permission but not without the mock location app`() {
        val location = OnboardingUiState(locationPermissionGranted = true, developerOptionsEnabled = true)
        assertFalse(location.canProceed)
        assertTrue(location.copy(mockLocationEnabled = true).canProceed)
    }
}
