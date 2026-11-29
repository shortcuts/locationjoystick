package com.locationjoystick.core.location

import com.locationjoystick.core.data.LocationRepository
import com.locationjoystick.core.data.SettingsRepository
import com.locationjoystick.core.data.SpoofingEvent
import com.locationjoystick.core.model.LatLng
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The teleport wait counts from the last step and the last Start, and a killed service must keep them. */
class CooldownClockPersistenceTest {
    private val settings = mockk<SettingsRepository>(relaxed = true)

    private fun newService(): MockLocationService =
        MockLocationService().apply {
            locationRepository = LocationRepository()
            settingsRepository = settings
        }

    @Test
    fun `a Start stamps the clock so later jumps count from the Start, not the Stop`() {
        coEvery { settings.getLastLocation() } returns flowOf(LatLng(0.0, 0.0))
        coEvery { settings.getLastStopTime() } returns flowOf(1_000L)
        val service = newService()

        service.recordStartJump(LatLng(10.0, 10.0))

        assertTrue(service.locationRepository.lastMovedAtMs > 1_000L)
        coVerify(timeout = 2_000) { settings.setLastMovedTime(service.locationRepository.lastMovedAtMs) }
        // The Start jump itself still counts from the Stop time.
        coVerify(timeout = 2_000) { settings.recordTeleport(LatLng(0.0, 0.0), LatLng(10.0, 10.0), 1_000L) }
    }

    @Test
    fun `a Start while already running stamps nothing`() {
        val service = newService()
        service.locationRepository.sendSpoofingEvent(SpoofingEvent.START)

        service.recordStartJump(LatLng(10.0, 10.0))

        assertEquals(0L, service.locationRepository.lastMovedAtMs)
    }

    @Test
    fun `the 5 s save persists the last step with the position`() {
        val service = newService()
        service.locationRepository.moveTo(LatLng(1.0, 1.0))

        service.persistLastPosition(LatLng(1.0, 1.0))

        coVerify(timeout = 2_000) { settings.setLastLocation(LatLng(1.0, 1.0)) }
        coVerify(timeout = 2_000) { settings.setLastMovedTime(service.locationRepository.lastMovedAtMs) }
    }

    @Test
    fun `the save never overwrites the stored step with zero after a restart`() {
        val service = newService()

        service.persistLastPosition(LatLng(1.0, 1.0))

        coVerify(timeout = 2_000) { settings.setLastLocation(LatLng(1.0, 1.0)) }
        Thread.sleep(200)
        coVerify(exactly = 0) { settings.setLastMovedTime(any()) }
    }
}
