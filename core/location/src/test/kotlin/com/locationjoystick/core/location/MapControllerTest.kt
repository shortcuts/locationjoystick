package com.locationjoystick.core.location

import android.content.Context
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.data.FavoriteRepository
import com.locationjoystick.core.data.LocationRepository
import com.locationjoystick.core.data.RealLocationRepository
import com.locationjoystick.core.data.RoamingRepository
import com.locationjoystick.core.data.RouteRepository
import com.locationjoystick.core.data.SettingsRepository
import com.locationjoystick.core.data.TeleportUseCase
import com.locationjoystick.core.data.WalkCoordinator
import com.locationjoystick.core.data.WalkToEngine
import com.locationjoystick.core.model.ActiveMode
import com.locationjoystick.core.model.FavoriteLocation
import com.locationjoystick.core.model.GroupState
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.LeaderActivity
import com.locationjoystick.core.model.MockMode
import com.locationjoystick.core.model.MovementState
import com.locationjoystick.core.model.RoamingDefaults
import com.locationjoystick.core.model.RouteProgress
import com.locationjoystick.core.model.SpeedProfile
import com.locationjoystick.core.model.SpeedUnit
import com.locationjoystick.core.routing.OsrmClient
import com.locationjoystick.core.routing.RoutingErrorReporter
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkObject
import io.mockk.unmockkObject
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Test coverage for walk-to natural-arrival cleanup of map polyline / "Add next point" state.
 *
 * Regression test: When walkTo() or walkViaRoads() reaches the target naturally (not cancelled by
 * user), the mode transitions from WALK_TO to TELEPORT, which should trigger cleanup:
 * - routeTrace (map polyline) cleared to null
 * - walkMode set to Idle
 * - "Add next point" state cleared
 *
 * This test validates that the invariant held by observeModeCompletions() in MapController
 * actually fires and resets state correctly on natural arrival.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MapControllerTest {
    private val walkProfile = SpeedProfile(id = "walk", name = "Walk", speedMetersPerSecond = 1.4)

    @Before
    fun setUp() {
        mockkObject(MockLocationIntentBuilder)
        every { MockLocationIntentBuilder.startEphemeralReplay(any(), any(), any(), any()) } returns mockk(relaxed = true)
        every { MockLocationIntentBuilder.appendWaypoint(any(), any(), any()) } returns mockk(relaxed = true)
        every { MockLocationIntentBuilder.cancelRouteReplay(any()) } returns mockk(relaxed = true)
        every { MockLocationIntentBuilder.updatePosition(any(), any(), any(), any(), any()) } returns mockk(relaxed = true)
    }

    @After
    fun tearDown() {
        unmockkObject(MockLocationIntentBuilder)
    }

    @Test
    fun `plain walkTo natural arrival clears polyline and resets walk mode`() =
        runTest {
            val locationRepository = LocationRepository()
            val settingsRepository =
                mockk<SettingsRepository>(relaxed = true) {
                    every { getActiveSpeedProfile() } returns flowOf(walkProfile)
                    every { getRoutesSortMode() } returns flowOf(com.locationjoystick.core.model.SavedItemSortMode.NEWEST_FIRST)
                    every { getFavoritesSortMode() } returns flowOf(com.locationjoystick.core.model.SavedItemSortMode.NEWEST_FIRST)
                    every { getSpeedUnit() } returns flowOf(SpeedUnit.KMH)
                    every { getRecentSearches() } returns flowOf(emptyList())
                    every { getRoamingDefaults() } returns flowOf(RoamingDefaults())
                    every { getSettingsSnapshot() } returns emptyFlow()
                    every { getRememberLastLocation() } returns flowOf(false)
                    every { getHomeFavoriteId() } returns flowOf(null)
                }
            val osrmClient = mockk<OsrmClient>(relaxed = true)
            val walkToEngine = WalkToEngine(settingsRepository, locationRepository)
            val walkCoordinator = WalkCoordinator(locationRepository, walkToEngine)
            val routingErrorReporter = RoutingErrorReporter(mockk<android.content.Context>(relaxed = true))
            val ephemeralController =
                EphemeralReplayController(
                    locationRepository,
                    settingsRepository,
                    walkCoordinator,
                    osrmClient,
                    routingErrorReporter,
                )

            val context = mockk<Context>(relaxed = true)
            val roamingRepository =
                mockk<RoamingRepository>(relaxed = true)
            val routeRepository = mockk<RouteRepository>(relaxed = true) { every { getRoutes() } returns emptyFlow() }
            val favoriteRepository =
                mockk<FavoriteRepository>(relaxed = true) { every { getFavorites() } returns flowOf(emptyList()) }
            val teleportUseCase =
                mockk<TeleportUseCase>(relaxed = true) { every { cooldownsFor(any()) } returns emptyFlow() }
            val startRouteReplayUseCase = mockk<StartRouteReplayUseCase>(relaxed = true)

            val mapController =
                MapController(
                    context = context,
                    locationRepository = locationRepository,
                    routeRepository = routeRepository,
                    favoriteRepository = favoriteRepository,
                    settingsRepository = settingsRepository,
                    roamingRepository = roamingRepository,
                    walkCoordinator = walkCoordinator,
                    teleportUseCase = teleportUseCase,
                    serviceStarter = mockk(relaxed = true),
                    realLocationRepository =
                        mockk<RealLocationRepository> {
                            every { lastKnownRealPosition() } returns null
                            every { hasFinePermission() } returns false
                        },
                    startRouteReplayUseCase = startRouteReplayUseCase,
                    ephemeralReplayController = ephemeralController,
                    osrmClient = osrmClient,
                    routingErrorReporter = routingErrorReporter,
                    groupRepository = mockk(relaxed = true) { every { leaderActivity } returns MutableStateFlow(null) },
                    appScope = backgroundScope,
                )

            // Place target close enough to arrive within a reasonable number of ticks.
            // Target is 0.5m away, which is within WALK_ARRIVAL_THRESHOLD_METERS (1.0m),
            // so arrival should trigger on the first loop iteration.
            val start = LatLng(48.8566, 2.3522)
            val target = LatLng(48.856604498, 2.3522) // ~0.5m north
            locationRepository.setPositionInternal(start)

            // Step 1: Start plain walk-to
            mapController.walkTo(target)

            assertEquals("Mode should be WALK_TO", MockMode.WALK_TO, locationRepository.currentMode.value)
            assertEquals("Walk target should be set", target, locationRepository.walkTarget.value)

            // Step 2: Advance time to allow the walk loop to start and detect arrival.
            // Even though target is within threshold, we need one tick to run the check.
            advanceTimeBy(AppConstants.LocationConstants.UPDATE_INTERVAL_MS + 100)
            advanceUntilIdle()

            // Step 3: Verify cleanup happened
            assertEquals(
                "Mode should transition to TELEPORT on arrival",
                MockMode.TELEPORT,
                locationRepository.currentMode.value,
            )
            assertNull("routeTrace should be cleared to null after arrival", mapController.sharedState.value.routeTrace)
            assertTrue(
                "walkMode should be reset to Idle after arrival",
                mapController.sharedState.value.walkMode == WalkMode.Idle,
            )
            assertNull("walkTarget should be cleared after arrival", locationRepository.walkTarget.value)
        }

    @Test
    fun `walkViaRoads natural arrival clears polyline and resets walk mode`() =
        runTest {
            val locationRepository = LocationRepository()
            val settingsRepository =
                mockk<SettingsRepository>(relaxed = true) {
                    every { getActiveSpeedProfile() } returns flowOf(walkProfile)
                    every { getRoutesSortMode() } returns flowOf(com.locationjoystick.core.model.SavedItemSortMode.NEWEST_FIRST)
                    every { getFavoritesSortMode() } returns flowOf(com.locationjoystick.core.model.SavedItemSortMode.NEWEST_FIRST)
                    every { getSpeedUnit() } returns flowOf(SpeedUnit.KMH)
                    every { getRecentSearches() } returns flowOf(emptyList())
                    every { getRoamingDefaults() } returns flowOf(RoamingDefaults())
                    every { getSettingsSnapshot() } returns emptyFlow()
                    every { getRememberLastLocation() } returns flowOf(false)
                    every { getHomeFavoriteId() } returns flowOf(null)
                }
            // Mock OSRM to return a simple 2-point route
            val osrmClient =
                mockk<OsrmClient>(relaxed = true).also {
                    coEvery { it.getRoute(any(), any()) } answers {
                        // Return the input waypoints as-is (straight path)
                        Result.success(secondArg<List<LatLng>>())
                    }
                }
            val walkToEngine = WalkToEngine(settingsRepository, locationRepository)
            val walkCoordinator = WalkCoordinator(locationRepository, walkToEngine)
            val routingErrorReporter = RoutingErrorReporter(mockk<android.content.Context>(relaxed = true))
            val ephemeralController =
                EphemeralReplayController(
                    locationRepository,
                    settingsRepository,
                    walkCoordinator,
                    osrmClient,
                    routingErrorReporter,
                )

            val context = mockk<Context>(relaxed = true)
            val roamingRepository =
                mockk<RoamingRepository>(relaxed = true)
            val routeRepository = mockk<RouteRepository>(relaxed = true) { every { getRoutes() } returns emptyFlow() }
            val favoriteRepository =
                mockk<FavoriteRepository>(relaxed = true) { every { getFavorites() } returns flowOf(emptyList()) }
            val teleportUseCase =
                mockk<TeleportUseCase>(relaxed = true) { every { cooldownsFor(any()) } returns emptyFlow() }
            val startRouteReplayUseCase = mockk<StartRouteReplayUseCase>(relaxed = true)

            val mapController =
                MapController(
                    context = context,
                    locationRepository = locationRepository,
                    routeRepository = routeRepository,
                    favoriteRepository = favoriteRepository,
                    settingsRepository = settingsRepository,
                    roamingRepository = roamingRepository,
                    walkCoordinator = walkCoordinator,
                    teleportUseCase = teleportUseCase,
                    serviceStarter = mockk(relaxed = true),
                    realLocationRepository =
                        mockk<RealLocationRepository> {
                            every { lastKnownRealPosition() } returns null
                            every { hasFinePermission() } returns false
                        },
                    startRouteReplayUseCase = startRouteReplayUseCase,
                    ephemeralReplayController = ephemeralController,
                    osrmClient = osrmClient,
                    routingErrorReporter = routingErrorReporter,
                    groupRepository = mockk(relaxed = true) { every { leaderActivity } returns MutableStateFlow(null) },
                    appScope = backgroundScope,
                )

            val start = LatLng(48.8566, 2.3522)
            val target = LatLng(48.856604498, 2.3522) // ~0.5m north
            locationRepository.setPositionInternal(start)

            // Step 1: Start walk-via-roads
            mapController.walkViaRoads(target)

            // Wait for OSRM call to complete and walk to fully execute and complete
            // (target is close, so it should complete within a few ticks)
            advanceTimeBy(AppConstants.LocationConstants.UPDATE_INTERVAL_MS * 2)
            advanceUntilIdle()

            // Step 2: Verify cleanup happened
            // By now, the walk should have started, reached the target, and transitioned to TELEPORT.
            // The finally block in launchWalkAlongRoute clears walkTarget, so it will be null here.
            assertEquals(
                "Mode should transition to TELEPORT on arrival",
                MockMode.TELEPORT,
                locationRepository.currentMode.value,
            )
            assertNull("routeTrace should be cleared to null after arrival", mapController.sharedState.value.routeTrace)
            assertTrue(
                "walkMode should be reset to Idle after arrival",
                mapController.sharedState.value.walkMode == WalkMode.Idle,
            )
            assertNull("walkTarget should be cleared after arrival", locationRepository.walkTarget.value)
        }

    @Test
    fun `walkViaRoads flips isRoadRouteFetchInFlight true during OSRM fetch and false after success`() =
        runTest {
            val locationRepository = LocationRepository()
            val settingsRepository =
                mockk<SettingsRepository>(relaxed = true) {
                    every { getActiveSpeedProfile() } returns flowOf(walkProfile)
                    every { getRoutesSortNewestFirst() } returns flowOf(true)
                    every { getFavoritesSortNewestFirst() } returns flowOf(true)
                    every { getSpeedUnit() } returns flowOf(SpeedUnit.KMH)
                    every { getRecentSearches() } returns flowOf(emptyList())
                    every { getRoamingDefaults() } returns flowOf(RoamingDefaults())
                    every { getSettingsSnapshot() } returns emptyFlow()
                    every { getRememberLastLocation() } returns flowOf(false)
                    every { getHomeFavoriteId() } returns flowOf(null)
                }
            val fetchGate = CompletableDeferred<Unit>()
            val osrmClient =
                mockk<OsrmClient>(relaxed = true).also {
                    coEvery { it.getRoute(any(), any()) } coAnswers {
                        fetchGate.await()
                        Result.success(secondArg<List<LatLng>>())
                    }
                }
            val walkToEngine = WalkToEngine(settingsRepository, locationRepository)
            val walkCoordinator = WalkCoordinator(locationRepository, walkToEngine)
            val routingErrorReporter = RoutingErrorReporter(mockk<android.content.Context>(relaxed = true))
            val ephemeralController =
                EphemeralReplayController(
                    locationRepository,
                    settingsRepository,
                    walkCoordinator,
                    osrmClient,
                    routingErrorReporter,
                )

            val context = mockk<Context>(relaxed = true)
            val roamingRepository =
                mockk<RoamingRepository>(relaxed = true)
            val routeRepository = mockk<RouteRepository>(relaxed = true) { every { getRoutes() } returns emptyFlow() }
            val favoriteRepository =
                mockk<FavoriteRepository>(relaxed = true) { every { getFavorites() } returns flowOf(emptyList()) }
            val teleportUseCase =
                mockk<TeleportUseCase>(relaxed = true) { every { cooldownsFor(any()) } returns emptyFlow() }
            val startRouteReplayUseCase = mockk<StartRouteReplayUseCase>(relaxed = true)

            val mapController =
                MapController(
                    context = context,
                    locationRepository = locationRepository,
                    routeRepository = routeRepository,
                    favoriteRepository = favoriteRepository,
                    settingsRepository = settingsRepository,
                    roamingRepository = roamingRepository,
                    walkCoordinator = walkCoordinator,
                    teleportUseCase = teleportUseCase,
                    serviceStarter = mockk(relaxed = true),
                    realLocationRepository =
                        mockk<RealLocationRepository> {
                            every { lastKnownRealPosition() } returns null
                            every { hasFinePermission() } returns false
                        },
                    startRouteReplayUseCase = startRouteReplayUseCase,
                    ephemeralReplayController = ephemeralController,
                    osrmClient = osrmClient,
                    routingErrorReporter = routingErrorReporter,
                    groupRepository = mockk(relaxed = true) { every { leaderActivity } returns MutableStateFlow(null) },
                    appScope = backgroundScope,
                )

            val start = LatLng(48.8566, 2.3522)
            val target = LatLng(48.856604498, 2.3522)
            locationRepository.setPositionInternal(start)

            assertFalse(
                "flag should be false before any fetch starts",
                locationRepository.isRoadRouteFetchInFlight.value,
            )

            mapController.walkViaRoads(target)
            // runCurrent(), not advanceUntilIdle(): backgroundScope's queued work isn't picked up
            // by advanceUntilIdle() in this project's resolved coroutines-test version.
            runCurrent()

            assertTrue(
                "flag should be true while the OSRM fetch is in flight",
                locationRepository.isRoadRouteFetchInFlight.value,
            )

            fetchGate.complete(Unit)
            runCurrent()

            assertFalse(
                "flag should be false again once the fetch completes",
                locationRepository.isRoadRouteFetchInFlight.value,
            )
        }

    @Test
    fun `walkViaRoads clears isRoadRouteFetchInFlight even when the OSRM fetch fails`() =
        runTest {
            val locationRepository = LocationRepository()
            val settingsRepository =
                mockk<SettingsRepository>(relaxed = true) {
                    every { getActiveSpeedProfile() } returns flowOf(walkProfile)
                    every { getRoutesSortNewestFirst() } returns flowOf(true)
                    every { getFavoritesSortNewestFirst() } returns flowOf(true)
                    every { getSpeedUnit() } returns flowOf(SpeedUnit.KMH)
                    every { getRecentSearches() } returns flowOf(emptyList())
                    every { getRoamingDefaults() } returns flowOf(RoamingDefaults())
                    every { getSettingsSnapshot() } returns emptyFlow()
                    every { getRememberLastLocation() } returns flowOf(false)
                    every { getHomeFavoriteId() } returns flowOf(null)
                }
            val osrmClient =
                mockk<OsrmClient>(relaxed = true).also {
                    coEvery { it.getRoute(any(), any()) } returns Result.failure(RuntimeException("boom"))
                }
            val walkToEngine = WalkToEngine(settingsRepository, locationRepository)
            val walkCoordinator = WalkCoordinator(locationRepository, walkToEngine)
            val routingErrorReporter = RoutingErrorReporter(mockk<android.content.Context>(relaxed = true))
            val ephemeralController =
                EphemeralReplayController(
                    locationRepository,
                    settingsRepository,
                    walkCoordinator,
                    osrmClient,
                    routingErrorReporter,
                )

            val context = mockk<Context>(relaxed = true)
            val roamingRepository =
                mockk<RoamingRepository>(relaxed = true)
            val routeRepository = mockk<RouteRepository>(relaxed = true) { every { getRoutes() } returns emptyFlow() }
            val favoriteRepository =
                mockk<FavoriteRepository>(relaxed = true) { every { getFavorites() } returns flowOf(emptyList()) }
            val teleportUseCase =
                mockk<TeleportUseCase>(relaxed = true) { every { cooldownsFor(any()) } returns emptyFlow() }
            val startRouteReplayUseCase = mockk<StartRouteReplayUseCase>(relaxed = true)

            val mapController =
                MapController(
                    context = context,
                    locationRepository = locationRepository,
                    routeRepository = routeRepository,
                    favoriteRepository = favoriteRepository,
                    settingsRepository = settingsRepository,
                    roamingRepository = roamingRepository,
                    walkCoordinator = walkCoordinator,
                    teleportUseCase = teleportUseCase,
                    serviceStarter = mockk(relaxed = true),
                    realLocationRepository =
                        mockk<RealLocationRepository> {
                            every { lastKnownRealPosition() } returns null
                            every { hasFinePermission() } returns false
                        },
                    startRouteReplayUseCase = startRouteReplayUseCase,
                    ephemeralReplayController = ephemeralController,
                    osrmClient = osrmClient,
                    routingErrorReporter = routingErrorReporter,
                    groupRepository = mockk(relaxed = true) { every { leaderActivity } returns MutableStateFlow(null) },
                    appScope = backgroundScope,
                )

            val start = LatLng(48.8566, 2.3522)
            val target = LatLng(48.8567, 2.3523)
            locationRepository.setPositionInternal(start)

            mapController.walkViaRoads(target)
            runCurrent()

            assertFalse(
                "flag should be reset to false even after a failed OSRM fetch",
                locationRepository.isRoadRouteFetchInFlight.value,
            )
        }

    @Test
    fun `restoreLastLocation seeds the position from the real last-known fix when nothing is remembered`() =
        runTest {
            val real = mockk<RealLocationRepository> { every { lastKnownRealPosition() } returns LatLng(1.0, 2.0) }
            val locationRepository = LocationRepository()
            val controller = buildRestoreController(locationRepository, real, backgroundScope)

            controller.restoreLastLocationIfNeeded()
            runCurrent()

            assertEquals(LatLng(1.0, 2.0), locationRepository.currentPosition.value)
        }

    @Test
    fun `restoreLastLocation prefers the remembered location over the real fix`() =
        runTest {
            val real = mockk<RealLocationRepository> { every { lastKnownRealPosition() } returns LatLng(1.0, 2.0) }
            val locationRepository = LocationRepository()
            val controller = buildRestoreController(locationRepository, real, backgroundScope, saved = LatLng(3.0, 4.0))

            controller.restoreLastLocationIfNeeded()
            runCurrent()

            assertEquals(LatLng(3.0, 4.0), locationRepository.currentPosition.value)
        }

    @Test
    fun `restoreLastLocation prefers Home over the remembered location and real fix`() =
        runTest {
            val real = mockk<RealLocationRepository> { every { lastKnownRealPosition() } returns LatLng(1.0, 2.0) }
            val locationRepository = LocationRepository()
            val home = FavoriteLocation(id = "h", name = "Home", position = LatLng(5.0, 6.0), createdAt = 0)
            val controller =
                buildRestoreController(
                    locationRepository,
                    real,
                    backgroundScope,
                    saved = LatLng(3.0, 4.0),
                    homeId = "h",
                    favorites = listOf(home),
                )

            controller.restoreLastLocationIfNeeded()
            runCurrent()

            assertEquals(LatLng(5.0, 6.0), locationRepository.currentPosition.value)
        }

    @Test
    fun `restoreLastLocation ignores a Home id whose favorite is gone`() =
        runTest {
            val real = mockk<RealLocationRepository> { every { lastKnownRealPosition() } returns LatLng(1.0, 2.0) }
            val locationRepository = LocationRepository()
            val controller =
                buildRestoreController(locationRepository, real, backgroundScope, saved = LatLng(3.0, 4.0), homeId = "gone")

            controller.restoreLastLocationIfNeeded()
            runCurrent()

            assertEquals(LatLng(3.0, 4.0), locationRepository.currentPosition.value)
        }

    @Test
    fun `toggleHomeFavorite sets, moves and clears the Home id`() =
        runTest {
            val real = mockk<RealLocationRepository>(relaxed = true)
            val controller = buildRestoreController(LocationRepository(), real, backgroundScope, homeId = "a")
            val settings = lastRestoreSettings!!

            controller.toggleHomeFavorite("b")
            runCurrent()
            coVerify { settings.setHomeFavoriteId("b") }

            controller.toggleHomeFavorite("a")
            runCurrent()
            coVerify { settings.setHomeFavoriteId(null) }
        }

    @Test
    fun `restoreLastLocation leaves position unset when there is no fix`() =
        runTest {
            val real =
                mockk<RealLocationRepository> {
                    every { lastKnownRealPosition() } returns null
                    every { hasFinePermission() } returns false
                }
            val locationRepository = LocationRepository()
            val controller = buildRestoreController(locationRepository, real, backgroundScope)

            controller.restoreLastLocationIfNeeded()
            runCurrent()

            assertNull(locationRepository.currentPosition.value)
        }

    @Test
    fun `restoreLastLocation falls back to the app default when permitted but no fix is found`() =
        runTest {
            val real =
                mockk<RealLocationRepository> {
                    every { lastKnownRealPosition() } returns null
                    every { hasFinePermission() } returns true
                    coEvery { getCurrentPosition() } returns Result.failure(IllegalStateException("no fix"))
                }
            val locationRepository = LocationRepository()
            val controller = buildRestoreController(locationRepository, real, backgroundScope)

            controller.restoreLastLocationIfNeeded()
            runCurrent()

            assertEquals(
                LatLng(AppConstants.MapConstants.DEFAULT_LAT, AppConstants.MapConstants.DEFAULT_LON),
                locationRepository.currentPosition.value,
            )
        }

    @Test
    fun `restoreLastLocation uses a fresh real fix when there is no last-known fix`() =
        runTest {
            val real =
                mockk<RealLocationRepository> {
                    every { lastKnownRealPosition() } returns null
                    every { hasFinePermission() } returns true
                    coEvery { getCurrentPosition() } returns Result.success(LatLng(5.0, 6.0))
                }
            val locationRepository = LocationRepository()
            val controller = buildRestoreController(locationRepository, real, backgroundScope)

            controller.restoreLastLocationIfNeeded()
            runCurrent()

            assertEquals(LatLng(5.0, 6.0), locationRepository.currentPosition.value)
        }

    @Test
    fun `restoreLastLocation shows the default at once and keeps a position moved before the fix arrives`() =
        runTest {
            val fix = CompletableDeferred<Result<LatLng>>()
            val real =
                mockk<RealLocationRepository> {
                    every { lastKnownRealPosition() } returns null
                    every { hasFinePermission() } returns true
                    coEvery { getCurrentPosition() } coAnswers { fix.await() }
                }
            val locationRepository = LocationRepository()
            val controller = buildRestoreController(locationRepository, real, backgroundScope)

            controller.restoreLastLocationIfNeeded()
            runCurrent()
            assertEquals(
                LatLng(AppConstants.MapConstants.DEFAULT_LAT, AppConstants.MapConstants.DEFAULT_LON),
                locationRepository.currentPosition.value,
            )

            locationRepository.setPositionInternal(LatLng(7.0, 8.0))
            fix.complete(Result.success(LatLng(5.0, 6.0)))
            runCurrent()

            assertEquals(LatLng(7.0, 8.0), locationRepository.currentPosition.value)
        }

    @Test
    fun `restoreLastLocation overlapping calls run one lookup and a later call retries`() =
        runTest {
            val real =
                mockk<RealLocationRepository> {
                    every { lastKnownRealPosition() } returns null
                    every { hasFinePermission() } returns false
                }
            val controller = buildRestoreController(LocationRepository(), real, backgroundScope)

            controller.restoreLastLocationIfNeeded() // overlaps the restore started by init
            runCurrent()
            verify(exactly = 1) { real.lastKnownRealPosition() }

            controller.restoreLastLocationIfNeeded() // first restore finished with no fix: retry runs
            runCurrent()
            verify(exactly = 2) { real.lastKnownRealPosition() }
        }

    @Test
    fun `sharedState mirrors the leader activity only while following`() =
        runTest {
            val location = LocationRepository()
            val leader = MutableStateFlow<LeaderActivity?>(LeaderActivity.Roaming(false))
            val controller = buildRestoreController(location, mockk(relaxed = true), backgroundScope, leaderActivity = leader)
            runCurrent()
            assertFalse(controller.sharedState.value.mirroredLeader)

            location.setMockMode(MockMode.FOLLOWER)
            runCurrent()
            assertEquals(MovementState.Running(ActiveMode.ROAMING), controller.sharedState.value.movement)
            assertTrue(controller.sharedState.value.mirroredLeader)

            leader.value = LeaderActivity.Roaming(true)
            runCurrent()
            assertEquals(MovementState.Paused(ActiveMode.ROAMING), controller.sharedState.value.movement)

            location.setMockMode(MockMode.TELEPORT)
            runCurrent()
            assertFalse(controller.sharedState.value.mirroredLeader)
        }

    @Test
    fun `controls do nothing while the leader activity is mirrored`() =
        runTest {
            val location = LocationRepository()
            val context = mockk<Context>(relaxed = true)
            val roaming = mockk<RoamingRepository>(relaxed = true)
            val leader = MutableStateFlow<LeaderActivity?>(LeaderActivity.Route(false, RouteProgress(3, 8)))
            val controller =
                buildRestoreController(
                    location,
                    mockk(relaxed = true),
                    backgroundScope,
                    leaderActivity = leader,
                    context = context,
                    roamingRepository = roaming,
                )
            location.setMockMode(MockMode.FOLLOWER)
            runCurrent()

            controller.pauseRoaming()
            controller.resumeRoaming()
            controller.stopRoaming()
            controller.pauseRouteReplay()
            controller.resumeRouteReplay()
            controller.stopRouteReplay()
            controller.jumpToNextWaypoint()
            controller.jumpToPreviousWaypoint()
            controller.appendWaypointToRoute(LatLng(1.0, 2.0))
            controller.pauseWalk()
            controller.stopWalk()
            runCurrent()

            verify(exactly = 0) { context.startService(any()) }
            verify(exactly = 0) { roaming.pauseRoaming() }
            verify(exactly = 0) { roaming.resumeRoaming() }
            coVerify(exactly = 0) { roaming.stopRoaming(any()) }
        }

    @Test
    fun `known start position is saved then home then real and never the default centre`() =
        runTest {
            val real = LatLng(5.0, 6.0)
            val saved = LatLng(1.0, 2.0)
            val home = FavoriteLocation("h", "Home", LatLng(3.0, 4.0), 0L)
            listOf(
                Triple(saved, real, saved to "saved"),
                Triple(null, real, home.position to "home"),
            ).forEach { (savedPos, realPos, expected) ->
                val controller =
                    buildRestoreController(
                        LocationRepository(),
                        mockk(relaxed = true) { every { lastKnownRealPosition() } returns realPos },
                        backgroundScope,
                        saved = savedPos,
                        homeId = "h",
                        favorites = listOf(home),
                    )
                assertEquals(expected, controller.knownStartPosition())
            }
            listOf(real to (real to "real"), null to null).forEach { (realPos, expected) ->
                val controller =
                    buildRestoreController(
                        LocationRepository(),
                        mockk(relaxed = true) {
                            every { lastKnownRealPosition() } returns realPos
                            every { hasFinePermission() } returns true
                        },
                        backgroundScope,
                    )
                assertEquals(expected, controller.knownStartPosition())
            }
        }

    private fun buildRestoreController(
        locationRepository: LocationRepository,
        realLocationRepository: RealLocationRepository,
        scope: kotlinx.coroutines.CoroutineScope,
        saved: LatLng? = null,
        homeId: String? = null,
        favorites: List<FavoriteLocation> = emptyList(),
        homeFlow: MutableStateFlow<String?> = MutableStateFlow(homeId),
        leaderActivity: MutableStateFlow<LeaderActivity?> = MutableStateFlow(null),
        context: Context = mockk<Context>(relaxed = true),
        roamingRepository: RoamingRepository = mockk<RoamingRepository>(relaxed = true),
    ): MapController {
        val settingsRepository =
            mockk<SettingsRepository>(relaxed = true) {
                every { getActiveSpeedProfile() } returns flowOf(walkProfile)
                every { getRoutesSortMode() } returns flowOf(com.locationjoystick.core.model.SavedItemSortMode.NEWEST_FIRST)
                every { getFavoritesSortMode() } returns flowOf(com.locationjoystick.core.model.SavedItemSortMode.NEWEST_FIRST)
                every { getSpeedUnit() } returns flowOf(SpeedUnit.KMH)
                every { getRecentSearches() } returns flowOf(emptyList())
                every { getRoamingDefaults() } returns flowOf(RoamingDefaults())
                every { getSettingsSnapshot() } returns emptyFlow()
                every { getRememberLastLocation() } returns flowOf(saved != null)
                every { getLastLocation() } returns flowOf(saved)
                every { getHomeFavoriteId() } returns homeFlow
            }
        val osrmClient = mockk<OsrmClient>(relaxed = true)
        val walkCoordinator = WalkCoordinator(locationRepository, WalkToEngine(settingsRepository, locationRepository))
        val routingErrorReporter = RoutingErrorReporter(mockk<Context>(relaxed = true))
        return MapController(
            context = context,
            locationRepository = locationRepository,
            routeRepository = mockk<RouteRepository>(relaxed = true) { every { getRoutes() } returns emptyFlow() },
            favoriteRepository =
                mockk<FavoriteRepository>(relaxed = true) { every { getFavorites() } returns flowOf(favorites) },
            settingsRepository = settingsRepository,
            roamingRepository = roamingRepository,
            walkCoordinator = walkCoordinator,
            teleportUseCase = mockk<TeleportUseCase>(relaxed = true) { every { cooldownsFor(any()) } returns emptyFlow() },
            serviceStarter = mockk(relaxed = true),
            realLocationRepository = realLocationRepository,
            startRouteReplayUseCase = mockk<StartRouteReplayUseCase>(relaxed = true),
            ephemeralReplayController =
                EphemeralReplayController(locationRepository, settingsRepository, walkCoordinator, osrmClient, routingErrorReporter),
            osrmClient = osrmClient,
            routingErrorReporter = routingErrorReporter,
            groupRepository =
                mockk(relaxed = true) {
                    every { this@mockk.leaderActivity } returns leaderActivity
                    every { groupState } returns MutableStateFlow(GroupState.None)
                },
            appScope = scope,
        ).also { lastRestoreSettings = settingsRepository }
    }

    private var lastRestoreSettings: SettingsRepository? = null
}
