package com.locationjoystick.core.location

import com.locationjoystick.core.data.LocationRepository
import com.locationjoystick.core.data.SpoofingEvent
import com.locationjoystick.core.model.LatLng
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Test

class SuspendedHoldPositionTest {
    private fun newService(): MockLocationService =
        MockLocationService().apply {
            locationRepository = LocationRepository()
            altitudeAnchor =
                AltitudeAnchorCoordinator(
                    elevationRepository = mockk(relaxed = true),
                    settingsRepository = mockk(relaxed = true),
                    locationRepository = locationRepository,
                )
        }

    @Test
    fun `teleport replaces the position a suspended pause holds`() {
        val service = newService()
        service.locationRepository.sendSpoofingEvent(SpoofingEvent.START)

        service.updatePosition(1.0, 2.0, isTeleport = true)

        assertEquals(LatLng(1.0, 2.0), service.captureSnapshot(nowMs = 0L).heldPosition)
    }
}
