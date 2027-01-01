package com.locationjoystick.core.data

import android.content.Context
import android.content.Intent
import app.cash.turbine.test
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.model.FavoriteLocation
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.MockMode
import com.locationjoystick.core.model.RoamEndReason
import com.locationjoystick.core.model.RouteEndReason
import com.locationjoystick.core.routing.RouteReplayEngine
import com.locationjoystick.core.routing.TeleportRouteEngine
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class TeleportUseCaseTest {
    private val settingsRepository = mockk<SettingsRepository>(relaxed = true)
    private val locationRepository = LocationRepository()
    private val roamingRepository = mockk<RoamingRepository>(relaxed = true)
    private val routeReplayEngine = mockk<RouteReplayEngine>(relaxed = true)
    private val teleportRouteEngine = mockk<TeleportRouteEngine>(relaxed = true)
    private val walkCoordinator = mockk<WalkCoordinator>(relaxed = true)
    private val startedIntents = mutableListOf<Intent>()
    private val context = mockk<Context>(relaxed = true)
    private val serviceStarter =
        mockk<MockLocationServiceStarter> {
            every { start(any()) } answers { startedIntents.add(firstArg()) }
        }
    private val useCase =
        TeleportUseCase(
            context,
            settingsRepository,
            locationRepository,
            roamingRepository,
            routeReplayEngine,
            teleportRouteEngine,
            walkCoordinator,
            serviceStarter,
        )

    init {
        every { settingsRepository.getLastLocation() } returns flowOf(null)
        every { settingsRepository.getKeepWidgetOnIdle() } returns flowOf(false)
        every { settingsRepository.getResumeSpoofingOnTeleport() } returns flowOf(true)
        every { settingsRepository.getHideTeleportFeatures() } returns flowOf(false)
    }

    private fun teleportAction() = startedIntents.first { it.hasExtra(AppConstants.ServiceConstants.EXTRA_LAT) }.action

    @Test
    fun `execute resumes a parked widget with Start when the setting is on`() =
        runTest {
            every { settingsRepository.getKeepWidgetOnIdle() } returns flowOf(true)

            useCase.execute(LatLng(10.0, 20.0))

            assertEquals(AppConstants.ServiceConstants.ACTION_START, teleportAction())
            coVerify(exactly = 0) { settingsRepository.recordTeleport(any(), any(), any()) }
        }

    @Test
    fun `execute keeps a parked widget parked when the setting is off`() =
        runTest {
            every { settingsRepository.getKeepWidgetOnIdle() } returns flowOf(true)
            every { settingsRepository.getResumeSpoofingOnTeleport() } returns flowOf(false)

            useCase.execute(LatLng(10.0, 20.0))

            assertEquals(AppConstants.ServiceConstants.ACTION_UPDATE_POSITION, teleportAction())
        }

    @Test
    fun `execute keeps a parked widget parked while teleport features are hidden`() =
        runTest {
            every { settingsRepository.getKeepWidgetOnIdle() } returns flowOf(true)
            every { settingsRepository.getHideTeleportFeatures() } returns flowOf(true)

            useCase.execute(LatLng(10.0, 20.0))

            assertEquals(AppConstants.ServiceConstants.ACTION_UPDATE_POSITION, teleportAction())
        }

    @Test
    fun `execute never resumes a parked widget for a route-start prelude`() =
        runTest {
            every { settingsRepository.getKeepWidgetOnIdle() } returns flowOf(true)

            useCase.execute(LatLng(10.0, 20.0), resetMovement = false)

            assertEquals(AppConstants.ServiceConstants.ACTION_UPDATE_POSITION, teleportAction())
        }

    @Test
    fun `execute keeps a stopped app idle when the widget is not parked`() =
        runTest {
            useCase.execute(LatLng(10.0, 20.0))

            assertEquals(AppConstants.ServiceConstants.ACTION_UPDATE_POSITION, teleportAction())
        }

    @Test
    fun `cooldownFor emits Ready when no teleport has occurred`() =
        runTest {
            every { settingsRepository.getCooldownClock() } returns flowOf(0L)
            every { settingsRepository.getLastLocation() } returns flowOf(null)

            useCase.cooldownFor(LatLng(35.0, 139.0)).test {
                assertEquals(CooldownState.Ready, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `cooldownFor emits Ready when origin equals target`() =
        runTest {
            val target = LatLng(35.0, 139.0)
            every { settingsRepository.getCooldownClock() } returns flowOf(System.currentTimeMillis())
            every { settingsRepository.getLastLocation() } returns flowOf(target)

            useCase.cooldownFor(target).test {
                assertEquals(CooldownState.Ready, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `cooldownFor emits Cooling when teleport was recent and target is far away`() =
        runTest {
            val recentTime = System.currentTimeMillis() - 500L
            every { settingsRepository.getCooldownClock() } returns flowOf(recentTime)
            every { settingsRepository.getLastLocation() } returns flowOf(LatLng(0.0, 0.0))

            useCase.cooldownFor(LatLng(10.0, 10.0)).test {
                assertTrue(awaitItem() is CooldownState.Cooling)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `currentCooldown waits for the stored values instead of answering Ready`() =
        runTest {
            // DataStore reads suspend, unlike flowOf.
            every { settingsRepository.getCooldownClock() } returns
                flow {
                    delay(1)
                    emit(System.currentTimeMillis() - 500L)
                }
            every { settingsRepository.getLastLocation() } returns
                flow {
                    delay(1)
                    emit(LatLng(0.0, 0.0))
                }

            assertTrue(useCase.currentCooldown(LatLng(10.0, 10.0)) is CooldownState.Cooling)
        }

    @Test
    fun `cooldownFor counts from the live position and the last move while spoofing`() =
        runTest {
            // The last teleport is an hour old; the saved position is stale. The walk ended just now.
            every { settingsRepository.getCooldownClock() } returns flowOf(System.currentTimeMillis() - 3_600_000L)
            every { settingsRepository.getLastLocation() } returns flowOf(LatLng(0.0, 0.0))
            locationRepository.sendSpoofingEvent(SpoofingEvent.START)
            locationRepository.moveTo(LatLng(10.0, 10.0))

            // About 3 km from the live position, over 1500 km from the saved one: the 1 km tier.
            useCase.cooldownFor(LatLng(10.0, 10.03)).test {
                val state = awaitItem() as CooldownState.Cooling
                assertEquals(120L, state.totalSeconds)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `cooldownFor counts from the saved position while idle`() =
        runTest {
            every { settingsRepository.getCooldownClock() } returns flowOf(System.currentTimeMillis() - 500L)
            every { settingsRepository.getLastLocation() } returns flowOf(LatLng(0.0, 0.0))
            // An idle tap moves the marker only.
            locationRepository.updatePosition(10.0, 10.0)

            useCase.cooldownFor(LatLng(0.0, 0.03)).test {
                val state = awaitItem() as CooldownState.Cooling
                assertEquals(120L, state.totalSeconds)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `standing wait covers the picked place while idle and only the last jump while spoofing`() =
        runTest {
            every { settingsRepository.getCooldownClock() } returns flowOf(1_000L)
            every { settingsRepository.getLastLocation() } returns flowOf(LatLng(0.0, 0.0))
            every { settingsRepository.getLastCooldownEndTime() } returns flowOf(5_000L)

            useCase.standingWaitEndMs().test {
                assertEquals(5_000L, awaitItem())
                // About 3 km from the spot the game saw last: the 1 km tier, 120 s after the clock.
                locationRepository.updatePosition(0.0, 0.03)
                assertEquals(121_000L, awaitItem())
                locationRepository.sendSpoofingEvent(SpoofingEvent.START)
                assertEquals(5_000L, awaitItem())
            }

            every { settingsRepository.getHideTeleportFeatures() } returns flowOf(true)
            assertEquals(0L, useCase.standingWaitEndMs().first())
        }

    @Test
    fun `cooldownsFor emits Ready for all favorites when no teleport occurred`() =
        runTest {
            every { settingsRepository.getCooldownClock() } returns flowOf(0L)
            every { settingsRepository.getLastLocation() } returns flowOf(null)

            val favorites =
                listOf(
                    FavoriteLocation("1", "Tokyo", LatLng(35.6762, 139.6503), 0L),
                    FavoriteLocation("2", "London", LatLng(51.5074, -0.1278), 0L),
                )

            useCase.cooldownsFor(flowOf(favorites)).test {
                val map = awaitItem()
                assertEquals(2, map.size)
                assertEquals(CooldownState.Ready, map["1"])
                assertEquals(CooldownState.Ready, map["2"])
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `cooldownsFor emits empty map for empty favorites list`() =
        runTest {
            every { settingsRepository.getCooldownClock() } returns flowOf(0L)
            every { settingsRepository.getLastLocation() } returns flowOf(null)

            useCase.cooldownsFor(flowOf(emptyList())).test {
                assertTrue(awaitItem().isEmpty())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `cooldownsFor keys map by favorite id`() =
        runTest {
            every { settingsRepository.getCooldownClock() } returns flowOf(System.currentTimeMillis() - 500L)
            every { settingsRepository.getLastLocation() } returns flowOf(LatLng(0.0, 0.0))

            val favorites =
                listOf(
                    FavoriteLocation("fav-near", "Near", LatLng(0.0001, 0.0001), 0L),
                    FavoriteLocation("fav-far", "Far", LatLng(45.0, 90.0), 0L),
                )

            useCase.cooldownsFor(flowOf(favorites)).test {
                val map = awaitItem()
                assertTrue(map.containsKey("fav-near"))
                assertTrue(map.containsKey("fav-far"))
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `execute stops a route session before jumping`() =
        runTest {
            locationRepository.setMockMode(MockMode.ROUTE_REPLAY)
            locationRepository.setActiveRouteId("route-1")
            locationRepository.beginRoute("route-1", isLooping = false)
            val target = LatLng(10.0, 20.0)

            useCase.execute(target)

            coVerify { routeReplayEngine.stop() }
            coVerify { teleportRouteEngine.stop() }
            verify { walkCoordinator.cancel() }
            assertEquals(MockMode.TELEPORT, locationRepository.currentMode.value)
            assertNull(locationRepository.activeRouteId.value)
            assertNull(locationRepository.routeProgress.value)
            assertEquals(
                RouteEndReason.REPLACED,
                locationRepository.routeStatus.value.lastEnd
                    ?.reason,
            )
            coVerify(exactly = 0) { roamingRepository.stopRoaming(any()) }
        }

    @Test
    fun `execute stops roaming before jumping`() =
        runTest {
            locationRepository.setMockMode(MockMode.ROAMING)
            val target = LatLng(10.0, 20.0)

            useCase.execute(target)

            coVerify { roamingRepository.stopRoaming(RoamEndReason.REPLACED) }
            verify { walkCoordinator.cancel() }
            coVerify(exactly = 0) { routeReplayEngine.stop() }
            coVerify(exactly = 0) { teleportRouteEngine.stop() }
        }

    @Test
    fun `execute skip movement reset when resetMovement is false`() =
        runTest {
            locationRepository.setMockMode(MockMode.ROUTE_REPLAY)
            locationRepository.setActiveRouteId("route-1")

            useCase.execute(LatLng(10.0, 20.0), resetMovement = false)

            coVerify(exactly = 0) { roamingRepository.stopRoaming(any()) }
            coVerify(exactly = 0) { routeReplayEngine.stop() }
            coVerify(exactly = 0) { teleportRouteEngine.stop() }
            verify(exactly = 0) { walkCoordinator.cancel() }
            assertEquals(MockMode.ROUTE_REPLAY, locationRepository.currentMode.value)
            assertEquals("route-1", locationRepository.activeRouteId.value)
        }

    @Test
    fun `execute records nothing while idle because the game never saw the tap`() =
        runTest {
            every { settingsRepository.getLastLocation() } returns flowOf(LatLng(1.0, 2.0))

            useCase.execute(LatLng(10.0, 20.0))

            coVerify(exactly = 0) { settingsRepository.recordTeleport(any(), any(), any()) }
            coVerify(exactly = 0) { settingsRepository.setLastLocation(any()) }
        }

    @Test
    fun `execute records the teleport from the live position while spoofing`() =
        runTest {
            val live = LatLng(1.0, 2.0)
            locationRepository.updatePosition(live.latitude, live.longitude)
            locationRepository.sendSpoofingEvent(SpoofingEvent.START)

            useCase.execute(LatLng(10.0, 20.0))

            coVerify(exactly = 1) { settingsRepository.recordTeleport(live, LatLng(10.0, 20.0), any()) }
            coVerify(exactly = 1) { settingsRepository.setLastLocation(LatLng(10.0, 20.0)) }
        }

    @Test
    fun `execute records spoof history once`() =
        runTest {
            useCase.execute(LatLng(10.0, 20.0))

            coVerify(exactly = 1) { settingsRepository.addSpoofHistory(10.0, 20.0, any()) }
        }

    @Test
    fun `execute does not record spoof history when resetMovement is false`() =
        runTest {
            useCase.execute(LatLng(10.0, 20.0), resetMovement = false)

            coVerify(exactly = 0) { settingsRepository.addSpoofHistory(any(), any(), any()) }
        }

    @Test
    fun `execute does not record spoof history when the service start fails`() =
        runTest {
            every { serviceStarter.start(any()) } throws IllegalStateException("denied")

            useCase.execute(LatLng(10.0, 20.0))

            coVerify(exactly = 0) { settingsRepository.addSpoofHistory(any(), any(), any()) }
        }

    @Test
    fun `execute aborts in-flight replay even when mode is not ROUTE_REPLAY`() =
        runTest {
            locationRepository.setMockMode(MockMode.TELEPORT)
            startedIntents.clear()

            useCase.execute(LatLng(10.0, 20.0))

            // Stub android.jar Intents do not retain action/extras; count is the signal.
            // STOP is first, UPDATE is second (see stopAutomatedMovement).
            assertEquals(2, startedIntents.size)
        }

    @Test
    fun `execute skip movement reset does not send STOP`() =
        runTest {
            locationRepository.setMockMode(MockMode.TELEPORT)
            startedIntents.clear()

            useCase.execute(LatLng(10.0, 20.0), resetMovement = false)

            assertEquals(1, startedIntents.size)
        }
}
