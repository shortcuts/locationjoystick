package com.locationjoystick.core.data

import com.locationjoystick.core.common.util.calculateBearing
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.MockLocationState
import com.locationjoystick.core.model.MockMode
import com.locationjoystick.core.model.MovementState
import com.locationjoystick.core.model.RoamEndReason
import com.locationjoystick.core.model.RoamingConfig
import com.locationjoystick.core.model.RoamingKind
import com.locationjoystick.core.model.RouteEndReason
import com.locationjoystick.core.model.isActive
import com.locationjoystick.core.model.isPaused
import com.locationjoystick.core.routing.RoamingEngine
import com.locationjoystick.core.routing.RouteReplayEngine
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class RoamingRepositoryTest {
    private lateinit var fakeRoamingEngine: RoamingEngine
    private lateinit var fakeRouteReplayEngine: RouteReplayEngine
    private lateinit var fakeLocationRepository: LocationRepository
    private lateinit var repository: RoamingRepository

    @Before
    fun setUp() {
        fakeRoamingEngine = mockk(relaxed = true)
        fakeRouteReplayEngine = mockk(relaxed = true)
        fakeLocationRepository = LocationRepository()
        repository = RoamingRepository(fakeRoamingEngine, fakeLocationRepository, fakeRouteReplayEngine)
    }

    // movement

    @Test
    fun `roaming movement is inactive initially`() =
        runTest {
            assertFalse(fakeLocationRepository.currentMovement().isActive(MockMode.ROAMING))
        }

    @Test
    fun `roaming movement is active after startRoaming`() =
        runTest {
            val config = createDefaultConfig()
            repository.startRoaming(config, speedMs = 1.4)

            assertTrue(fakeLocationRepository.currentMovement().isActive(MockMode.ROAMING))

            repository.stopRoaming()
        }

    @Test
    fun `stopRoaming returns movement to Manual TELEPORT`() =
        runTest {
            val config = createDefaultConfig()
            repository.startRoaming(config, speedMs = 1.4)
            repository.stopRoaming()

            assertEquals(MovementState.Manual(MockMode.TELEPORT), fakeLocationRepository.currentMovement())
        }

    @Test
    fun `startRoaming is a no-op while a route is playing`() =
        runTest {
            fakeLocationRepository.setMockMode(MockMode.ROUTE_REPLAY)
            fakeLocationRepository.sendSpoofingEvent(SpoofingEvent.START)
            val config = createDefaultConfig()

            val started = repository.startRoaming(config, speedMs = 1.4)

            assertFalse(started)
            assertFalse(fakeLocationRepository.currentMovement().isActive(MockMode.ROAMING))
            assertEquals(MockMode.ROUTE_REPLAY, fakeLocationRepository.currentMode.first())
            verify(exactly = 0) { fakeRoamingEngine.startRoaming(any(), any(), any(), any(), any()) }
            coVerify(exactly = 0) { fakeRouteReplayEngine.stop() }
        }

    @Test
    fun `startRoaming stops a paused route then starts roaming`() =
        runTest {
            fakeLocationRepository.setMockMode(MockMode.ROUTE_REPLAY)
            fakeLocationRepository.sendSpoofingEvent(SpoofingEvent.START)
            fakeLocationRepository.pauseReplay()
            fakeLocationRepository.setActiveRouteId("route-1")
            fakeLocationRepository.beginRoute("route-1", isLooping = false)
            fakeLocationRepository.setRouteWaypoints(listOf(LatLng(1.0, 2.0), LatLng(3.0, 4.0)))
            val config = createDefaultConfig()

            val started = repository.startRoaming(config, speedMs = 1.4)

            assertTrue(started)
            coVerify(exactly = 1) { fakeRouteReplayEngine.stop() }
            verify(exactly = 1) { fakeRoamingEngine.startRoaming(any(), any(), any(), any(), any()) }
            assertEquals(MockMode.ROAMING, fakeLocationRepository.currentMode.first())
            assertEquals(MockLocationState.RUNNING, fakeLocationRepository.mockLocationState.first())
            assertEquals(null, fakeLocationRepository.activeRouteId.first())
            assertEquals(null, fakeLocationRepository.routeWaypoints.first())
            assertEquals(
                RouteEndReason.REPLACED,
                fakeLocationRepository.routeStatus.value.lastEnd
                    ?.reason,
            )
            repository.stopRoaming()
        }

    // startRoaming

    @Test
    fun `startRoaming sets MockMode to ROAMING`() =
        runTest {
            val config = createDefaultConfig()
            repository.startRoaming(config, speedMs = 1.4)

            assertEquals(MockMode.ROAMING, fakeLocationRepository.currentMode.first())

            repository.stopRoaming()
        }

    @Test
    fun `startRoaming delegates to roamingEngine`() =
        runTest {
            val config = createDefaultConfig()
            repository.startRoaming(config, speedMs = 1.4)

            verify {
                fakeRoamingEngine.startRoaming(
                    config = config,
                    speedMs = 1.4,
                    onRouteUpdate = any(),
                    onComplete = any(),
                    onPositionUpdate = any(),
                )
            }

            repository.stopRoaming()
        }

    @Test
    fun `startRoaming cancels previous active job`() =
        runTest {
            val config = createDefaultConfig()
            repository.startRoaming(config, speedMs = 1.4)
            repository.startRoaming(config, speedMs = 2.0)

            verify(exactly = 2) {
                fakeRoamingEngine.startRoaming(any(), any(), any(), any(), any())
            }

            repository.stopRoaming()
        }

    @Test
    fun `startRoaming onPositionUpdate calls setPositionInternal`() =
        runTest {
            val config = createDefaultConfig()
            var capturedCallback: ((LatLng) -> Unit)? = null
            every {
                fakeRoamingEngine.startRoaming(any(), any(), any(), any(), any())
            } answers {
                capturedCallback = arg(4)
                Job()
            }

            repository.startRoaming(config, speedMs = 1.4)

            val testPosition = LatLng(48.8566, 2.3522)
            capturedCallback?.invoke(testPosition)

            assertEquals(testPosition, fakeLocationRepository.currentPosition.first())
            assertTrue("a roam step is movement the game sees", fakeLocationRepository.lastMovedAtMs > 0L)

            repository.stopRoaming()
        }

    @Test
    fun `startRoaming onPositionUpdate publishes travel-direction bearing between ticks`() =
        runTest {
            val config = createDefaultConfig()
            var capturedCallback: ((LatLng) -> Unit)? = null
            every {
                fakeRoamingEngine.startRoaming(any(), any(), any(), any(), any())
            } answers {
                capturedCallback = arg(4)
                Job()
            }

            repository.startRoaming(config, speedMs = 1.4)

            val p1 = LatLng(48.8566, 2.3522)
            val p2 = LatLng(48.86, 2.36)
            capturedCallback?.invoke(p1)
            capturedCallback?.invoke(p2)

            val expected = calculateBearing(p1.latitude, p1.longitude, p2.latitude, p2.longitude).toFloat()
            assertEquals(expected, fakeLocationRepository.currentBearing.value)

            repository.stopRoaming()
        }

    @Test
    fun `startRoaming sets currentSpeedMps on LocationRepository`() =
        runTest {
            val config = createDefaultConfig()
            repository.startRoaming(config, speedMs = 1.4)

            assertEquals(1.4f, fakeLocationRepository.currentSpeedMps.value)

            repository.stopRoaming()
        }

    // updateSpeed

    @Test
    fun `updateSpeed propagates to LocationRepository currentSpeedMps`() =
        runTest {
            val config = createDefaultConfig()
            repository.startRoaming(config, speedMs = 1.4)

            repository.updateSpeed(2.0)

            assertEquals(2.0f, fakeLocationRepository.currentSpeedMps.value)

            repository.stopRoaming()
        }

    // stopRoaming

    @Test
    fun `stopRoaming calls roamingEngine stopRoaming`() =
        runTest {
            val config = createDefaultConfig()
            repository.startRoaming(config, speedMs = 1.4)
            repository.stopRoaming()

            coVerifyOrder {
                fakeRoamingEngine.startRoaming(any(), any(), any(), any(), any())
                fakeRoamingEngine.stopRoaming()
            }
        }

    @Test
    fun `stopRoaming sets MockMode to TELEPORT`() =
        runTest {
            val config = createDefaultConfig()
            repository.startRoaming(config, speedMs = 1.4)
            repository.stopRoaming()

            assertEquals(MockMode.TELEPORT, fakeLocationRepository.currentMode.first())
        }

    @Test
    fun `stopRoaming without startRoaming does not throw`() =
        runTest {
            repository.stopRoaming()
        }

    @Test
    fun `stopRoaming zeroes currentSpeedMps`() =
        runTest {
            val config = createDefaultConfig()
            repository.startRoaming(config, speedMs = 1.4)
            repository.stopRoaming()

            assertEquals(0f, fakeLocationRepository.currentSpeedMps.value)
        }

    // onComplete callback

    @Test
    fun `roaming completion leaves roaming and sets MockMode to TELEPORT`() =
        runTest {
            val config = createDefaultConfig()

            var capturedOnComplete: (() -> Unit)? = null
            every {
                fakeRoamingEngine.startRoaming(any(), any(), any(), any(), any())
            } answers {
                capturedOnComplete = arg(3)
                Job()
            }

            repository.startRoaming(config, speedMs = 1.4)

            assertTrue(fakeLocationRepository.currentMovement().isActive(MockMode.ROAMING))
            assertEquals(MockMode.ROAMING, fakeLocationRepository.currentMode.first())

            capturedOnComplete?.invoke()

            assertFalse(fakeLocationRepository.currentMovement().isActive(MockMode.ROAMING))
            assertEquals(MockMode.TELEPORT, fakeLocationRepository.currentMode.first())
        }

    @Test
    fun `completion callback fires when loop exits naturally`() =
        runTest {
            val config = createDefaultConfig()

            var capturedOnComplete: (() -> Unit)? = null
            every {
                fakeRoamingEngine.startRoaming(any(), any(), any(), any(), any())
            } answers {
                capturedOnComplete = arg(3)
                Job()
            }

            repository.startRoaming(config, speedMs = 1.4)

            // Simulate natural completion (remainingMeters <= 0 path)
            capturedOnComplete?.invoke()

            assertFalse(fakeLocationRepository.currentMovement().isActive(MockMode.ROAMING))
            assertFalse(fakeLocationRepository.currentMovement().isPaused(MockMode.ROAMING))
            assertEquals(MockMode.TELEPORT, fakeLocationRepository.currentMode.first())
        }

    @Test
    fun `roaming completion zeroes currentSpeedMps`() =
        runTest {
            val config = createDefaultConfig()

            var capturedOnComplete: (() -> Unit)? = null
            every {
                fakeRoamingEngine.startRoaming(any(), any(), any(), any(), any())
            } answers {
                capturedOnComplete = arg(3)
                Job()
            }

            repository.startRoaming(config, speedMs = 1.4)
            capturedOnComplete?.invoke()

            assertEquals(0f, fakeLocationRepository.currentSpeedMps.value)
        }

    // pauseRoaming / resumeRoaming

    @Test
    fun `starting a new roam clears the previous pause state`() =
        runTest {
            repository.startRoaming(createDefaultConfig(), speedMs = 1.4)
            repository.pauseRoaming()
            assertTrue(fakeLocationRepository.currentMovement().isPaused(MockMode.ROAMING))

            repository.startRoaming(createDefaultConfig(), speedMs = 1.4)

            assertTrue(fakeLocationRepository.currentMovement().isActive(MockMode.ROAMING))
            assertFalse(fakeLocationRepository.currentMovement().isPaused(MockMode.ROAMING))
            assertEquals(MockMode.ROAMING, fakeLocationRepository.currentMode.value)
        }

    @Test
    fun `pauseRoaming pauses the roaming movement state`() =
        runTest {
            repository.startRoaming(createDefaultConfig(), speedMs = 1.4)
            repository.pauseRoaming()
            assertTrue(fakeLocationRepository.currentMovement().isPaused(MockMode.ROAMING))
        }

    @Test
    fun `resumeRoaming resumes the roaming movement state`() =
        runTest {
            repository.startRoaming(createDefaultConfig(), speedMs = 1.4)
            repository.pauseRoaming()
            repository.resumeRoaming()
            assertFalse(fakeLocationRepository.currentMovement().isPaused(MockMode.ROAMING))
        }

    @Test
    fun `pauseRoaming delegates to roamingEngine`() =
        runTest {
            repository.pauseRoaming()
            verify { fakeRoamingEngine.pauseRoaming() }
        }

    @Test
    fun `resumeRoaming delegates to roamingEngine`() =
        runTest {
            repository.resumeRoaming()
            verify { fakeRoamingEngine.resumeRoaming() }
        }

    // resetOnServiceDestroy

    @Test
    fun `resetOnServiceDestroy clears roaming movement`() =
        runTest {
            val config = createDefaultConfig()
            repository.startRoaming(config, speedMs = 1.4)
            repository.pauseRoaming()

            repository.resetOnServiceDestroy()

            assertFalse(fakeLocationRepository.currentMovement().isActive(MockMode.ROAMING))
            assertFalse(fakeLocationRepository.currentMovement().isPaused(MockMode.ROAMING))
        }

    @Test
    fun `resetOnServiceDestroy sets MockMode to TELEPORT`() =
        runTest {
            val config = createDefaultConfig()
            repository.startRoaming(config, speedMs = 1.4)
            repository.resetOnServiceDestroy()

            assertEquals(MockMode.TELEPORT, fakeLocationRepository.currentMode.first())
        }

    // planRoute

    @Test
    fun `planRoute delegates to engine and returns result`() =
        runTest {
            val center = LatLng(48.8566, 2.3522)
            val destination = LatLng(48.86, 2.36)
            val expected = listOf(center, destination)
            val config = createDefaultConfig()
            coEvery { fakeRoamingEngine.planRoute(config) } returns expected

            val result = repository.planRoute(config)

            assertEquals(expected, result)
        }

    // roam status

    private var capturedRouteUpdate: ((List<LatLng>) -> Unit)? = null
    private var capturedComplete: (() -> Unit)? = null

    private fun captureCallbacks() {
        every { fakeRoamingEngine.startRoaming(any(), any(), any(), any(), any()) } answers {
            capturedRouteUpdate = arg(2)
            capturedComplete = arg(3)
            Job()
        }
    }

    private fun lastEndReason() =
        fakeLocationRepository.roamStatus.value.lastEnd
            ?.reason

    @Test
    fun `completion records COMPLETED and ends the session`() =
        runTest {
            captureCallbacks()
            repository.startRoaming(createDefaultConfig(), speedMs = 1.4)

            capturedComplete?.invoke()

            assertEquals(RoamEndReason.COMPLETED, lastEndReason())
            assertEquals(null, fakeLocationRepository.roamStatus.value.progress)
        }

    @Test
    fun `stopRoaming records STOPPED by default and the given reason otherwise`() =
        runTest {
            repository.startRoaming(createDefaultConfig(), speedMs = 1.4)
            repository.stopRoaming()
            assertEquals(RoamEndReason.STOPPED, lastEndReason())

            repository.startRoaming(createDefaultConfig(), speedMs = 1.4)
            repository.stopRoaming(RoamEndReason.ERROR)
            assertEquals(RoamEndReason.ERROR, lastEndReason())
        }

    @Test
    fun `a second startRoaming records REPLACED for the first session`() =
        runTest {
            repository.startRoaming(createDefaultConfig(), speedMs = 1.4)
            repository.startRoaming(createDefaultConfig(), speedMs = 1.4)

            assertEquals(RoamEndReason.REPLACED, lastEndReason())
            assertTrue(fakeLocationRepository.roamStatus.value.progress != null)
        }

    @Test
    fun `stopRoaming with no roam records nothing`() =
        runTest {
            repository.stopRoaming()

            assertEquals(null, fakeLocationRepository.roamStatus.value.lastEnd)
        }

    @Test
    fun `a stop after completion keeps the COMPLETED end`() =
        runTest {
            captureCallbacks()
            repository.startRoaming(createDefaultConfig(), speedMs = 1.4)
            capturedComplete?.invoke()

            repository.stopRoaming()

            assertEquals(RoamEndReason.COMPLETED, lastEndReason())
        }

    @Test
    fun `walk around route update sets the planned length from the waypoints`() =
        runTest {
            captureCallbacks()
            repository.startRoaming(createDefaultConfig(), speedMs = 1.4)

            capturedRouteUpdate?.invoke(listOf(LatLng(0.0, 0.0), LatLng(0.0, 0.001)))

            assertEquals(
                111.19,
                fakeLocationRepository.roamStatus.value.progress!!
                    .plannedMeters!!,
                0.01,
            )
        }

    @Test
    fun `planting route update leaves the planned length unknown`() =
        runTest {
            captureCallbacks()
            repository.startRoaming(createDefaultConfig().copy(kind = RoamingKind.PLANTING), speedMs = 1.4)

            capturedRouteUpdate?.invoke(listOf(LatLng(0.0, 0.0), LatLng(0.0, 0.001)))

            assertEquals(
                null,
                fakeLocationRepository.roamStatus.value.progress!!
                    .plannedMeters,
            )
        }

    private fun createDefaultConfig(): RoamingConfig =
        RoamingConfig(
            centerPosition = LatLng(48.8566, 2.3522),
            radiusMeters = 500.0,
            distanceMeters = 1000.0,
            useRoadSnapping = false,
            speedProfileId = "walk",
            returnToInitialLocation = false,
        )
}
