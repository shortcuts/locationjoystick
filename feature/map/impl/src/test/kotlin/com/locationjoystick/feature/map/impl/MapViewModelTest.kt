package com.locationjoystick.feature.map.impl

import android.content.Context
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.data.CaptureCoordinatesRepository
import com.locationjoystick.core.data.DeepLinkRepository
import com.locationjoystick.core.data.FavoriteRepository
import com.locationjoystick.core.data.GpxOpenRepository
import com.locationjoystick.core.data.LaunchAfterLinkUseCase
import com.locationjoystick.core.data.LaunchAfterStartUseCase
import com.locationjoystick.core.data.LocationRepository
import com.locationjoystick.core.data.RealLocationRepository
import com.locationjoystick.core.data.RoamingRepository
import com.locationjoystick.core.data.RouteRepository
import com.locationjoystick.core.data.SettingsRepository
import com.locationjoystick.core.data.TeleportUseCase
import com.locationjoystick.core.data.WalkCoordinator
import com.locationjoystick.core.location.EphemeralReplayController
import com.locationjoystick.core.location.MapController
import com.locationjoystick.core.location.StartRouteReplayUseCase
import com.locationjoystick.core.map.maplibre.SavedPlaceHit
import com.locationjoystick.core.model.ActiveMode
import com.locationjoystick.core.model.FavoriteLocation
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.LeaderActivity
import com.locationjoystick.core.model.LoopMode
import com.locationjoystick.core.model.MockLocationState
import com.locationjoystick.core.model.MockMode
import com.locationjoystick.core.model.MovementState
import com.locationjoystick.core.model.RoamArea
import com.locationjoystick.core.model.RoamAreaEditState
import com.locationjoystick.core.model.RoamingDefaults
import com.locationjoystick.core.model.Route
import com.locationjoystick.core.model.RouteProgress
import com.locationjoystick.core.model.RouteStartConfig
import com.locationjoystick.core.model.SavedItemSortMode
import com.locationjoystick.core.model.SpeedProfile
import com.locationjoystick.core.routing.OsrmClient
import com.locationjoystick.core.routing.RoutingErrorReporter
import com.locationjoystick.core.testing.FakePreferencesDataStore
import io.mockk.clearMocks
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModelTest {
    private val testDispatcher = StandardTestDispatcher()

    private lateinit var context: Context
    private lateinit var locationRepository: LocationRepository
    private lateinit var routeRepository: RouteRepository
    private lateinit var favoriteRepository: FavoriteRepository
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var roamingRepository: RoamingRepository
    private lateinit var startRouteReplayUseCase: StartRouteReplayUseCase
    private lateinit var walkCoordinator: WalkCoordinator
    private lateinit var teleportUseCase: TeleportUseCase
    private lateinit var ephemeralReplayController: EphemeralReplayController
    private lateinit var osrmClient: OsrmClient
    private lateinit var deepLinkRepository: DeepLinkRepository
    private lateinit var gpxOpenRepository: GpxOpenRepository
    private lateinit var captureCoordinatesRepository: CaptureCoordinatesRepository
    private lateinit var launchAfterLinkUseCase: LaunchAfterLinkUseCase
    private val launchAfterStartUseCase: LaunchAfterStartUseCase = mockk(relaxed = true)
    private lateinit var realLocationRepository: RealLocationRepository
    private lateinit var mapController: MapController
    private lateinit var viewModel: MapViewModel

    private val walkTargetFlow = MutableStateFlow<LatLng?>(null)
    private val movementFlow = MutableStateFlow<MovementState>(MovementState.Manual(MockMode.JOYSTICK))
    private val reportedSpeedMpsFlow = MutableStateFlow<Float?>(null)
    private val pendingWaypointsFlow = MutableStateFlow<List<LatLng>>(emptyList())

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)

        context = mockk(relaxed = true)
        locationRepository = mockk(relaxed = true)
        routeRepository = mockk()
        favoriteRepository = mockk()
        settingsRepository = mockk(relaxed = true)
        roamingRepository = mockk(relaxed = true)
        startRouteReplayUseCase = mockk(relaxed = true)
        walkCoordinator = mockk(relaxed = true)
        every { walkCoordinator.startWalk(any(), any(), any(), any()) } returns true
        every { walkCoordinator.startWalkAlongRoute(any(), any(), any(), any()) } returns true
        teleportUseCase = mockk(relaxed = true)
        ephemeralReplayController = mockk(relaxed = true)
        osrmClient = mockk(relaxed = true)
        deepLinkRepository = mockk(relaxed = true)
        gpxOpenRepository = GpxOpenRepository()
        captureCoordinatesRepository = CaptureCoordinatesRepository(FakePreferencesDataStore())
        launchAfterLinkUseCase = mockk(relaxed = true)
        realLocationRepository = mockk(relaxed = true)
        coEvery { realLocationRepository.getCurrentPosition() } returns Result.failure(IllegalStateException("No GPS"))
        every { realLocationRepository.lastKnownRealPosition() } returns null

        every { locationRepository.currentPosition } returns MutableStateFlow(null)
        every { locationRepository.mockLocationState } returns MutableStateFlow(MockLocationState.IDLE)
        every { locationRepository.movement } returns movementFlow
        every { locationRepository.currentMovement() } answers { movementFlow.value }
        every { locationRepository.reportedSpeedMps } returns reportedSpeedMpsFlow
        every { locationRepository.walkTarget } returns walkTargetFlow
        every { locationRepository.currentMode } returns MutableStateFlow(MockMode.JOYSTICK)
        every { locationRepository.routeWaypoints } returns MutableStateFlow(null)
        every { locationRepository.isRoadRouteFetchInFlight } returns MutableStateFlow(false)
        every { locationRepository.routeProgress } returns MutableStateFlow<RouteProgress?>(null)
        every { ephemeralReplayController.pendingWaypoints } returns pendingWaypointsFlow
        every { routeRepository.getRoutes() } returns flowOf(emptyList<Route>())
        every { favoriteRepository.getFavorites() } returns flowOf(emptyList<FavoriteLocation>())
        every { settingsRepository.getActiveSpeedProfile() } returns
            flowOf(SpeedProfile(id = "walk", name = "Walk", speedMetersPerSecond = 1.39))
        every { settingsRepository.getRememberLastLocation() } returns flowOf(false)
        every { settingsRepository.getLastLocation() } returns flowOf(null)
        every { settingsRepository.getHomeFavoriteId() } returns flowOf(null)
        every { settingsRepository.getLastTeleportTime() } returns flowOf(0L)
        every { settingsRepository.getLastCooldownEndTime() } returns flowOf(0L)
        every { settingsRepository.getHideTeleportFeatures() } returns flowOf(false)
        every { settingsRepository.getShowRouteJumpButtons() } returns flowOf(false)
        every { settingsRepository.getShowSavedOnMap() } returns flowOf(true)

        viewModel = createViewModel()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val leaderActivityFlow = MutableStateFlow<LeaderActivity?>(null)

    private fun createMapController(): MapController =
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
            realLocationRepository = realLocationRepository,
            startRouteReplayUseCase = startRouteReplayUseCase,
            ephemeralReplayController = ephemeralReplayController,
            osrmClient = osrmClient,
            routingErrorReporter = RoutingErrorReporter(mockk<android.content.Context>(relaxed = true)),
            groupRepository = mockk(relaxed = true) { every { leaderActivity } returns leaderActivityFlow },
            appScope = CoroutineScope(testDispatcher),
        )

    private fun createViewModel(): MapViewModel {
        mapController = createMapController()
        return MapViewModel(
            mapController = mapController,
            roamingRepository = roamingRepository,
            deepLinkRepository = deepLinkRepository,
            gpxOpenRepository = gpxOpenRepository,
            teleportUseCase = teleportUseCase,
            settingsRepository = settingsRepository,
            captureCoordinatesRepository = captureCoordinatesRepository,
            launchAfterLinkUseCase = launchAfterLinkUseCase,
            launchAfterStartUseCase = launchAfterStartUseCase,
        )
    }

    @Test
    fun `tapToTeleport_whenNotSpoofing_movesMarkerAndOffersStart`() =
        runTest {
            // isSpoofing == false (default IDLE state)
            val position = LatLng(48.8566, 2.3522)

            viewModel.onAction(MapAction.TapToTeleport(position, "Paris"))
            testDispatcher.scheduler.advanceUntilIdle()

            coVerify { teleportUseCase.execute(position) }
            assertTrue(viewModel.uiState.value.isPendingTapSheetOpen)
            assertEquals("Paris", viewModel.uiState.value.pendingTapName)
        }

    @Test
    fun `startHere closes the sheet and opens the after-start app`() =
        runTest {
            val position = LatLng(48.8566, 2.3522)
            viewModel.onAction(MapAction.TapToTeleport(position))

            viewModel.onAction(MapAction.StartHere(position))
            testDispatcher.scheduler.advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isPendingTapSheetOpen)
            coVerify(exactly = 1) { launchAfterStartUseCase.launch() }
            coVerify(exactly = 0) { launchAfterLinkUseCase.launch() }
        }

    @Test
    fun `startHere_afterLinkPin_opensOnlyTheLinkApp`() =
        runTest {
            val position = LatLng(48.8566, 2.3522)
            every { deepLinkRepository.pendingCoords } returns flowOf(position)
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onAction(MapAction.StartHere(position))
            testDispatcher.scheduler.advanceUntilIdle()

            coVerify(exactly = 1) { launchAfterLinkUseCase.launch() }
            coVerify(exactly = 0) { launchAfterStartUseCase.launch() }
        }

    @Test
    fun `start sheet closes when the tap itself started spoofing`() =
        runTest {
            val state = MutableStateFlow(MockLocationState.IDLE)
            every { locationRepository.mockLocationState } returns state
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()
            viewModel.onAction(MapAction.TapToTeleport(LatLng(1.0, 2.0)))

            state.value = MockLocationState.RUNNING
            testDispatcher.scheduler.advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isPendingTapSheetOpen)
        }

    @Test
    fun `tapToTeleport_whenSpoofing_setsPendingPosition`() =
        runTest {
            every { locationRepository.mockLocationState } returns MutableStateFlow(MockLocationState.RUNNING)
            every { locationRepository.currentPosition } returns MutableStateFlow(null)
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            val position = LatLng(48.8566, 2.3522)
            viewModel.onAction(MapAction.TapToTeleport(position))

            assertEquals(position, viewModel.uiState.value.pendingTapPosition)
        }

    @Test
    fun `tapToTeleport_withPausedMirroredRoute_opensChoiceSheet`() =
        runTest {
            every { locationRepository.mockLocationState } returns MutableStateFlow(MockLocationState.RUNNING)
            every { locationRepository.currentMode } returns MutableStateFlow(MockMode.FOLLOWER)
            leaderActivityFlow.value = LeaderActivity.Route(paused = true, progress = null)
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            val position = LatLng(48.8566, 2.3522)
            viewModel.onAction(MapAction.TapToTeleport(position))

            assertEquals(position, viewModel.uiState.value.pendingTapPosition)
        }

    @Test
    fun `confirmTeleport_teleportsAndClearsPending`() =
        runTest {
            every { locationRepository.mockLocationState } returns MutableStateFlow(MockLocationState.RUNNING)
            every { locationRepository.currentPosition } returns MutableStateFlow(null)
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            val position = LatLng(48.8566, 2.3522)
            viewModel.onAction(MapAction.TapToTeleport(position))
            assertEquals(position, viewModel.uiState.value.pendingTapPosition)

            viewModel.onAction(MapAction.ConfirmTeleport(position))

            assertNull(viewModel.uiState.value.pendingTapPosition)
        }

    @Test
    fun `confirmTeleport_afterLinkPin_launchesAfterLinkAppOnce`() =
        runTest {
            val position = LatLng(48.8566, 2.3522)
            every { deepLinkRepository.pendingCoords } returns flowOf(position)
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onAction(MapAction.ConfirmTeleport(position))
            viewModel.onAction(MapAction.ConfirmTeleport(position))
            testDispatcher.scheduler.advanceUntilIdle()

            coVerify(exactly = 1) { launchAfterLinkUseCase.launch() }
        }

    @Test
    fun `confirmTeleport_afterTapPin_doesNotLaunchAfterLinkApp`() =
        runTest {
            every { locationRepository.mockLocationState } returns MutableStateFlow(MockLocationState.RUNNING)
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()
            val position = LatLng(48.8566, 2.3522)

            viewModel.onAction(MapAction.TapToTeleport(position))
            viewModel.onAction(MapAction.ConfirmTeleport(position))
            testDispatcher.scheduler.advanceUntilIdle()

            coVerify(exactly = 0) { launchAfterLinkUseCase.launch() }
        }

    @Test
    fun `confirmTeleport_afterLinkPinCleared_doesNotLaunchAfterLinkApp`() =
        runTest {
            val position = LatLng(48.8566, 2.3522)
            every { deepLinkRepository.pendingCoords } returns flowOf(position)
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onAction(MapAction.ClearPinnedPoint)
            viewModel.onAction(MapAction.ConfirmTeleport(position))
            testDispatcher.scheduler.advanceUntilIdle()

            coVerify(exactly = 0) { launchAfterLinkUseCase.launch() }
        }

    @Test
    fun `walkViaRoads_afterLinkPin_launchesAfterLinkApp`() =
        runTest {
            val position = LatLng(48.8566, 2.3522)
            every { deepLinkRepository.pendingCoords } returns flowOf(position)
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onAction(MapAction.WalkViaRoadsTo(position))
            testDispatcher.scheduler.advanceUntilIdle()

            coVerify(exactly = 1) { launchAfterLinkUseCase.launch() }
        }

    @Test
    fun `clearPendingTap_closesSheetButKeepsPin`() =
        runTest {
            every { locationRepository.mockLocationState } returns MutableStateFlow(MockLocationState.RUNNING)
            every { locationRepository.currentPosition } returns MutableStateFlow(null)
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onAction(MapAction.TapToTeleport(LatLng(1.0, 2.0)))
            assertEquals(LatLng(1.0, 2.0), viewModel.uiState.value.pendingTapPosition)
            assertEquals(true, viewModel.uiState.value.isPendingTapSheetOpen)

            viewModel.onAction(MapAction.ClearPendingTap)

            assertEquals(LatLng(1.0, 2.0), viewModel.uiState.value.pendingTapPosition)
            assertEquals(false, viewModel.uiState.value.isPendingTapSheetOpen)
        }

    @Test
    fun `tapToTeleport_preservesExactCoordinates`() =
        runTest {
            every { locationRepository.mockLocationState } returns MutableStateFlow(MockLocationState.RUNNING)
            every { locationRepository.currentPosition } returns MutableStateFlow(null)
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            val position = LatLng(51.5074, -0.1278)
            viewModel.onAction(MapAction.TapToTeleport(position))

            val pending = viewModel.uiState.value.pendingTapPosition
            org.junit.Assert.assertNotNull(pending)
            assertEquals(position.latitude, pending!!.latitude, 0.00001)
            assertEquals(position.longitude, pending.longitude, 0.00001)
        }

    @Test
    fun `confirmTeleport_preservesExactCoordinates`() =
        runTest {
            every { locationRepository.mockLocationState } returns MutableStateFlow(MockLocationState.RUNNING)
            every { locationRepository.currentPosition } returns MutableStateFlow(null)
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            val position = LatLng(48.8566, 2.3522)
            viewModel.onAction(MapAction.TapToTeleport(position))
            viewModel.onAction(MapAction.ConfirmTeleport(position))

            // Position should be cleared after confirm
            assertNull(viewModel.uiState.value.pendingTapPosition)
        }

    @Test
    fun `multiple taps update pending position sequentially`() =
        runTest {
            every { locationRepository.mockLocationState } returns MutableStateFlow(MockLocationState.RUNNING)
            every { locationRepository.currentPosition } returns MutableStateFlow(null)
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            val pos1 = LatLng(0.0, 0.0)
            val pos2 = LatLng(1.0, 1.0)
            val pos3 = LatLng(2.0, 2.0)

            viewModel.onAction(MapAction.TapToTeleport(pos1))
            assertEquals(pos1, viewModel.uiState.value.pendingTapPosition)

            viewModel.onAction(MapAction.TapToTeleport(pos2))
            assertEquals(pos2, viewModel.uiState.value.pendingTapPosition)

            viewModel.onAction(MapAction.TapToTeleport(pos3))
            assertEquals(pos3, viewModel.uiState.value.pendingTapPosition)
        }

    @Test
    fun `clearPendingTap_closesSheetAndKeepsPin`() =
        runTest {
            every { locationRepository.mockLocationState } returns MutableStateFlow(MockLocationState.RUNNING)
            every { locationRepository.currentPosition } returns MutableStateFlow(null)
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            val position = LatLng(10.5, 20.5)
            viewModel.onAction(MapAction.TapToTeleport(position))
            assertEquals(position, viewModel.uiState.value.pendingTapPosition)
            assertEquals(true, viewModel.uiState.value.isPendingTapSheetOpen)

            viewModel.onAction(MapAction.ClearPendingTap)
            assertEquals(position, viewModel.uiState.value.pendingTapPosition)
            assertEquals(false, viewModel.uiState.value.isPendingTapSheetOpen)
        }

    // Walk lifecycle tests

    @Test
    fun `pauseWalk_pausesWalkCoordinator`() =
        runTest {
            viewModel.onAction(MapAction.PauseWalk)
            verify { walkCoordinator.pause() }
        }

    @Test
    fun `resumeWalk_resumesWalkCoordinator`() =
        runTest {
            viewModel.onAction(MapAction.ResumeWalk)
            verify { walkCoordinator.resume() }
        }

    @Test
    fun `stopWalk_callsSetWalkTargetNullAndClearsUiState`() =
        runTest {
            val target = LatLng(1.0, 2.0)
            viewModel.onAction(MapAction.LongPressTapToWalk(target))
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onAction(MapAction.StopWalk)
            testDispatcher.scheduler.advanceUntilIdle()

            verify { walkCoordinator.cancel() }
            assertNull(viewModel.uiState.value.walkTarget)
            assertNull(viewModel.uiState.value.walkStart)
        }

    @Test
    fun `walkLoop_breaksWhenWalkTargetClearedExternally`() =
        runTest {
            val target = LatLng(48.0, 2.0)
            every { locationRepository.currentMode } returns MutableStateFlow(MockMode.WALK_TO)

            viewModel.onAction(MapAction.LongPressTapToWalk(target))
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(target, viewModel.uiState.value.walkTarget)

            // StopWalk (e.g. triggered by widget) cancels coordinator and clears UI state
            viewModel.onAction(MapAction.StopWalk)
            testDispatcher.scheduler.advanceUntilIdle()

            verify { walkCoordinator.cancel() }
            assertNull(viewModel.uiState.value.walkTarget)
            assertNull(viewModel.uiState.value.walkStart)
        }

    @Test
    fun `walkLoop_remainsActiveWhilePausedExternally`() =
        runTest {
            val target = LatLng(48.0, 2.0)
            every { locationRepository.currentMode } returns MutableStateFlow(MockMode.WALK_TO)

            viewModel.onAction(MapAction.LongPressTapToWalk(target))
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(target, viewModel.uiState.value.walkTarget)

            // Pause externally (widget)
            movementFlow.value = MovementState.Paused(ActiveMode.WALK_TO)
            testDispatcher.scheduler.advanceTimeBy(100)

            // Walk must still be active — not terminated
            assertEquals(target, viewModel.uiState.value.walkTarget)

            // Cancel the walk job to prevent infinite loop in test
            viewModel.onAction(MapAction.StopWalk)
        }

    @Test
    fun `uiState_currentSpeedMps_followsLocationRepositorySpeed`() =
        runTest {
            testDispatcher.scheduler.advanceUntilIdle()
            assertNull(viewModel.uiState.value.currentSpeedMps)

            reportedSpeedMpsFlow.value = 1.5f
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(1.5f, viewModel.uiState.value.currentSpeedMps)
        }

    // Ephemeral waypoint tests

    @Test
    fun `addEphemeralWaypoint_firstPoint_cancelsCoordinatorAndBuildsThreePointList`() =
        runTest {
            val currentPos = LatLng(48.8, 2.3)
            val walkTarget = LatLng(48.9, 2.4)
            val newPoint = LatLng(49.0, 2.5)
            val resultWaypoints = listOf(currentPos, walkTarget, newPoint)

            every { locationRepository.currentPosition } returns MutableStateFlow(currentPos)
            coEvery { ephemeralReplayController.addWaypoint(any(), any(), any(), any(), any()) } answers {
                pendingWaypointsFlow.value = resultWaypoints
                resultWaypoints
            }
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onAction(MapAction.LongPressTapToWalk(walkTarget))
            viewModel.onAction(MapAction.AddEphemeralWaypoint(newPoint))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = viewModel.uiState.value
            assertNull(state.walkTarget)
            assertEquals(3, state.ephemeralWaypoints.size)
            assertEquals(currentPos, state.ephemeralWaypoints[0])
            assertEquals(walkTarget, state.ephemeralWaypoints[1])
            assertEquals(newPoint, state.ephemeralWaypoints[2])
        }

    @Test
    fun `addEphemeralWaypoint_secondPoint_appendsToExistingList`() =
        runTest {
            val currentPos = LatLng(48.8, 2.3)
            val walkTarget = LatLng(48.9, 2.4)
            val firstExtra = LatLng(49.0, 2.5)
            val secondExtra = LatLng(49.1, 2.6)
            val list3 = listOf(currentPos, walkTarget, firstExtra)
            val list4 = listOf(currentPos, walkTarget, firstExtra, secondExtra)

            every { locationRepository.currentPosition } returns MutableStateFlow(currentPos)
            var callCount = 0
            coEvery { ephemeralReplayController.addWaypoint(any(), any(), any(), any(), any()) } answers {
                callCount++
                val result = if (callCount == 1) list3 else list4
                pendingWaypointsFlow.value = result
                result
            }
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onAction(MapAction.LongPressTapToWalk(walkTarget))
            viewModel.onAction(MapAction.AddEphemeralWaypoint(firstExtra))
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(3, viewModel.uiState.value.ephemeralWaypoints.size)

            viewModel.onAction(MapAction.AddEphemeralWaypoint(secondExtra))
            testDispatcher.scheduler.advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(4, state.ephemeralWaypoints.size)
            assertEquals(secondExtra, state.ephemeralWaypoints.last())
        }

    @Test
    fun `hideTeleportFeatures reflects settings repository flow`() =
        runTest {
            val flow = MutableStateFlow(false)
            every { settingsRepository.getHideTeleportFeatures() } returns flow

            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(false, viewModel.uiState.value.hideTeleportFeatures)

            flow.value = true
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(true, viewModel.uiState.value.hideTeleportFeatures)
        }

    @Test
    fun `showRouteJumpButtons reflects settings repository flow`() =
        runTest {
            val flow = MutableStateFlow(false)
            every { settingsRepository.getShowRouteJumpButtons() } returns flow

            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(false, viewModel.uiState.value.showRouteJumpButtons)

            flow.value = true
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(true, viewModel.uiState.value.showRouteJumpButtons)
        }

    // Issue 8: restore last location on init

    @Test
    fun `init_restoresLastLocation_whenRememberEnabledAndNoCurrentPosition`() =
        runTest {
            val lastPos = LatLng(48.8566, 2.3522)
            every { locationRepository.currentPosition } returns MutableStateFlow(null)
            every { settingsRepository.getRememberLastLocation() } returns flowOf(true)
            every { settingsRepository.getLastLocation() } returns flowOf(lastPos)

            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            verify { locationRepository.setPositionInternal(lastPos) }
        }

    @Test
    fun `init_doesNotRestoreLastLocation_whenCurrentPositionAlreadySet`() =
        runTest {
            val currentPos = LatLng(51.5074, -0.1278)
            every { locationRepository.currentPosition } returns MutableStateFlow(currentPos)
            every { settingsRepository.getRememberLastLocation() } returns flowOf(true)
            every { settingsRepository.getLastLocation() } returns flowOf(LatLng(0.0, 0.0))

            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            verify(exactly = 0) { locationRepository.setPositionInternal(any()) }
        }

    @Test
    fun `init_doesNotRestoreLastLocation_whenRememberDisabled`() =
        runTest {
            every { locationRepository.currentPosition } returns MutableStateFlow(null)
            every { settingsRepository.getRememberLastLocation() } returns flowOf(false)
            every { settingsRepository.getLastLocation() } returns flowOf(LatLng(48.8566, 2.3522))

            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            verify(exactly = 0) { locationRepository.setPositionInternal(any()) }
        }

    @Test
    fun `stopWalk_clearsEphemeralWaypoints`() =
        runTest {
            val currentPos = LatLng(48.8, 2.3)
            val walkTarget = LatLng(48.9, 2.4)
            val extra = LatLng(49.0, 2.5)
            val resultWaypoints = listOf(currentPos, walkTarget, extra)

            every { locationRepository.currentPosition } returns MutableStateFlow(currentPos)
            coEvery { ephemeralReplayController.addWaypoint(any(), any(), any(), any(), any()) } answers {
                pendingWaypointsFlow.value = resultWaypoints
                resultWaypoints
            }
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onAction(MapAction.LongPressTapToWalk(walkTarget))
            viewModel.onAction(MapAction.AddEphemeralWaypoint(extra))
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(3, viewModel.uiState.value.ephemeralWaypoints.size)

            viewModel.onAction(MapAction.StopWalk)
            testDispatcher.scheduler.advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(emptyList<LatLng>(), state.ephemeralWaypoints)
            assertNull(state.walkTarget)
        }

    // Walk controls expansion tests

    @Test
    fun `toggleWalkControls_expandsAndCollapsesControls`() =
        runTest {
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onAction(MapAction.ToggleWalkControls)
            assertEquals(true, viewModel.uiState.value.isWalkControlsExpanded)

            viewModel.onAction(MapAction.ToggleWalkControls)
            assertEquals(false, viewModel.uiState.value.isWalkControlsExpanded)
        }

    @Test
    fun `stopWalk_resetsWalkControlsExpanded`() =
        runTest {
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onAction(MapAction.ToggleWalkControls)
            assertEquals(true, viewModel.uiState.value.isWalkControlsExpanded)

            viewModel.onAction(MapAction.StopWalk)
            assertEquals(false, viewModel.uiState.value.isWalkControlsExpanded)
        }

    @Test
    fun `ephemeralReplay_ephemeralWaypointsNotEmpty_whenInEphemeralReplayMode`() =
        runTest {
            val currentPos = LatLng(48.8, 2.3)
            val walkTarget = LatLng(48.9, 2.4)
            val extra = LatLng(49.0, 2.5)
            val waypoints = listOf(currentPos, walkTarget, extra)

            every { locationRepository.currentPosition } returns MutableStateFlow(currentPos)
            coEvery { ephemeralReplayController.addWaypoint(any(), any(), any(), any(), any()) } answers {
                pendingWaypointsFlow.value = waypoints
                waypoints
            }
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onAction(MapAction.LongPressTapToWalk(walkTarget))
            viewModel.onAction(MapAction.AddEphemeralWaypoint(extra))
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(
                true,
                viewModel.uiState.value.ephemeralWaypoints
                    .isNotEmpty(),
            )
        }

    // WalkViaRoadsTo tests

    @Test
    fun `walkViaRoadsTo_onOsrmSuccess_callsStartWalkAlongRouteNotStartWalk`() =
        runTest {
            val currentPos = LatLng(48.8566, 2.3522)
            val target = LatLng(48.8600, 2.3600)
            val osrmWaypoints = listOf(currentPos, LatLng(48.858, 2.354), LatLng(48.860, 2.358), target)

            every { locationRepository.currentPosition } returns MutableStateFlow(currentPos)
            every { locationRepository.mockLocationState } returns MutableStateFlow(MockLocationState.RUNNING)
            coEvery { osrmClient.getRoute(any(), any()) } returns Result.success(osrmWaypoints)

            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onAction(MapAction.WalkViaRoadsTo(target))
            testDispatcher.scheduler.advanceUntilIdle()

            verify { walkCoordinator.startWalkAlongRoute(osrmWaypoints, any(), any(), any()) }
            verify(exactly = 0) { walkCoordinator.startWalk(any(), any(), any(), any()) }
        }

    @Test
    fun `walkViaRoadsTo_onOsrmFailure_fallsBackToStraightWalk`() =
        runTest {
            val currentPos = LatLng(48.8566, 2.3522)
            val target = LatLng(48.8600, 2.3600)

            every { locationRepository.currentPosition } returns MutableStateFlow(currentPos)
            every { locationRepository.mockLocationState } returns MutableStateFlow(MockLocationState.RUNNING)
            coEvery { osrmClient.getRoute(any(), any()) } returns Result.failure(RuntimeException("network error"))

            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onAction(MapAction.WalkViaRoadsTo(target))
            testDispatcher.scheduler.advanceUntilIdle()

            verify { walkCoordinator.startWalk(target, any(), any(), any()) }
            verify(exactly = 0) { walkCoordinator.startWalkAlongRoute(any(), any(), any(), any()) }
        }

    // Sheet visibility tests

    @Test
    fun `OpenFavoritesPicker sets showFavoritesSheet true`() =
        runTest {
            viewModel.onAction(MapAction.OpenFavoritesPicker)
            assertEquals(true, viewModel.uiState.value.showFavoritesSheet)
        }

    @Test
    fun `CloseFavoritesPicker sets showFavoritesSheet false`() =
        runTest {
            viewModel.onAction(MapAction.OpenFavoritesPicker)
            viewModel.onAction(MapAction.CloseFavoritesPicker)
            assertEquals(false, viewModel.uiState.value.showFavoritesSheet)
        }

    @Test
    fun `OpenRoutesSheet sets showRoutesSheet true`() =
        runTest {
            viewModel.onAction(MapAction.OpenRoutesSheet)
            assertEquals(true, viewModel.uiState.value.showRoutesSheet)
        }

    @Test
    fun `CloseRoutesSheet sets showRoutesSheet false`() =
        runTest {
            viewModel.onAction(MapAction.OpenRoutesSheet)
            viewModel.onAction(MapAction.CloseRoutesSheet)
            assertEquals(false, viewModel.uiState.value.showRoutesSheet)
        }

    @Test
    fun `OpenRoamingSheet sets showRoamingSheet true and populates draft`() =
        runTest {
            viewModel.onAction(MapAction.OpenRoamingSheet)
            assertEquals(true, viewModel.uiState.value.showRoamingSheet)
            assertNotNull(viewModel.uiState.value.roamingDraft)
            assertEquals(
                "bike",
                viewModel.uiState.value.roamingDraft
                    ?.plantingSpeedProfileId,
            )
            assertEquals(
                "walk",
                viewModel.uiState.value.roamingDraft
                    ?.speedProfileId,
            )
        }

    @Test
    fun `DismissRoamingSheet clears showRoamingSheet and draft`() =
        runTest {
            viewModel.onAction(MapAction.OpenRoamingSheet)
            viewModel.onAction(MapAction.DismissRoamingSheet)
            assertEquals(false, viewModel.uiState.value.showRoamingSheet)
            assertNull(viewModel.uiState.value.roamingDraft)
        }

    // Camera tests

    @Test
    fun `UserStartedPanning sets isUserPanning true`() =
        runTest {
            viewModel.onAction(MapAction.UserStartedPanning)
            assertEquals(true, viewModel.uiState.value.isUserPanning)
        }

    @Test
    fun `RecenterCamera while spoofing clears isUserPanning`() =
        runTest {
            every { locationRepository.mockLocationState } returns MutableStateFlow(MockLocationState.RUNNING)
            viewModel = createViewModel()
            advanceUntilIdle()
            viewModel.onAction(MapAction.UserStartedPanning)
            viewModel.onAction(MapAction.RecenterCamera())
            assertEquals(false, viewModel.uiState.value.isUserPanning)
        }

    @Test
    fun `RecenterCamera while stopped jumps to the marker at once without a GPS query`() =
        runTest {
            val marker = LatLng(1.0, 2.0)
            every { locationRepository.currentPosition } returns MutableStateFlow(marker)
            viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.onAction(MapAction.RecenterCamera())

            assertEquals(marker, viewModel.uiState.value.pendingCameraTarget)
            assertEquals(true, viewModel.uiState.value.isUserPanning)
            coVerify(exactly = 0) { realLocationRepository.getCurrentPosition() }
        }

    @Test
    fun `RecenterCamera while stopped falls back to fallbackPosition when no marker`() =
        runTest {
            val fallback = LatLng(10.0, 20.0)
            every { locationRepository.currentPosition } returns MutableStateFlow(null)
            viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.onAction(MapAction.RecenterCamera(fallback))

            assertEquals(fallback, viewModel.uiState.value.pendingCameraTarget)
        }

    @Test
    fun `RecenterCamera while stopped does nothing without marker or fallback`() =
        runTest {
            every { locationRepository.currentPosition } returns MutableStateFlow(null)
            viewModel = createViewModel()
            advanceUntilIdle()

            viewModel.onAction(MapAction.RecenterCamera())

            assertNull(viewModel.uiState.value.pendingCameraTarget)
        }

    @Test
    fun `CameraTargetConsumed clears pendingCameraTarget`() =
        runTest {
            every { locationRepository.mockLocationState } returns MutableStateFlow(MockLocationState.RUNNING)
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onAction(MapAction.TapToTeleport(LatLng(1.0, 2.0)))
            // pendingCameraTarget is set alongside pendingTapPosition for deep links;
            // after consuming, it should be null
            viewModel.onAction(MapAction.CameraTargetConsumed)
            assertNull(viewModel.uiState.value.pendingCameraTarget)
        }

    // Route controls tests

    @Test
    fun `ToggleRouteControls expands and collapses`() =
        runTest {
            viewModel.onAction(MapAction.ToggleRouteControls)
            assertEquals(true, viewModel.uiState.value.isRouteControlsExpanded)

            viewModel.onAction(MapAction.ToggleRouteControls)
            assertEquals(false, viewModel.uiState.value.isRouteControlsExpanded)
        }

    @Test
    fun `StopRouteReplay clears isRouteControlsExpanded`() =
        runTest {
            viewModel.onAction(MapAction.ToggleRouteControls)
            assertEquals(true, viewModel.uiState.value.isRouteControlsExpanded)

            viewModel.onAction(MapAction.StopRouteReplay)
            assertEquals(false, viewModel.uiState.value.isRouteControlsExpanded)
        }

    @Test
    fun `StartRouteReplay calls startRouteReplayUseCase and closes routes sheet`() =
        runTest {
            viewModel.onAction(MapAction.OpenRoutesSheet)
            assertEquals(true, viewModel.uiState.value.showRoutesSheet)

            viewModel.onAction(
                MapAction.StartRouteReplay(routeId = "route-1", config = RouteStartConfig()),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            coVerify {
                startRouteReplayUseCase.execute(
                    "route-1",
                    RouteStartConfig(),
                )
            }
            assertEquals(false, viewModel.uiState.value.showRoutesSheet)
        }

    @Test
    fun `StartRouteReplay remembers the sheet options`() =
        runTest {
            viewModel.onAction(
                MapAction.StartRouteReplay(
                    routeId = "route-1",
                    config =
                        RouteStartConfig(
                            loopMode = LoopMode.WALK_BACK,
                            isReverse = true,
                            followRoadsToStart = true,
                            teleportBetweenDelaySeconds = 12,
                        ),
                ),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            coVerify {
                settingsRepository.setRouteStartConfig(
                    RouteStartConfig(
                        loopMode = LoopMode.WALK_BACK,
                        isReverse = true,
                        followRoadsToStart = true,
                        teleportBetweenDelaySeconds = 12,
                    ),
                )
            }
        }

    @Test
    fun `remembered start config reaches ui state`() =
        runTest {
            val config = RouteStartConfig(isReverse = true)
            every { settingsRepository.getRouteStartConfig() } returns flowOf(config)
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(config, viewModel.uiState.value.lastRouteStartConfig)
        }

    @Test
    fun `StartRouteReplay with followRoadsToStart keeps routes sheet open`() =
        runTest {
            viewModel.onAction(MapAction.OpenRoutesSheet)
            assertEquals(true, viewModel.uiState.value.showRoutesSheet)

            viewModel.onAction(
                MapAction.StartRouteReplay(routeId = "route-1", config = RouteStartConfig(followRoadsToStart = true)),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            coVerify {
                startRouteReplayUseCase.execute(
                    "route-1",
                    RouteStartConfig(followRoadsToStart = true),
                )
            }
            assertEquals(true, viewModel.uiState.value.showRoutesSheet)
        }

    @Test
    fun `ConfirmTeleport from routes sheet calls mapController teleportTo and keeps routes sheet open`() =
        runTest {
            viewModel.onAction(MapAction.OpenRoutesSheet)
            assertEquals(true, viewModel.uiState.value.showRoutesSheet)

            val position = LatLng(1.0, 2.0)
            viewModel.onAction(MapAction.ConfirmTeleport(position))
            testDispatcher.scheduler.advanceUntilIdle()

            coVerify { teleportUseCase.execute(position) }
            assertEquals(true, viewModel.uiState.value.showRoutesSheet)
        }

    @Test
    fun `PauseRouteReplay sends intent`() =
        runTest {
            viewModel.onAction(MapAction.PauseRouteReplay)
            verify { context.startService(any()) }
        }

    @Test
    fun `StopRouteReplay sends intent`() =
        runTest {
            viewModel.onAction(MapAction.StopRouteReplay)
            verify { context.startService(any()) }
        }

    // Roaming controls tests

    @Test
    fun `ToggleRoamingControls expands and collapses`() =
        runTest {
            viewModel.onAction(MapAction.ToggleRoamingControls)
            assertEquals(true, viewModel.uiState.value.isRoamingControlsExpanded)

            viewModel.onAction(MapAction.ToggleRoamingControls)
            assertEquals(false, viewModel.uiState.value.isRoamingControlsExpanded)
        }

    @Test
    fun `StopRoaming clears isRoamingControlsExpanded`() =
        runTest {
            viewModel.onAction(MapAction.ToggleRoamingControls)
            assertEquals(true, viewModel.uiState.value.isRoamingControlsExpanded)

            viewModel.onAction(MapAction.StopRoaming)
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(false, viewModel.uiState.value.isRoamingControlsExpanded)
        }

    @Test
    fun `PauseRoaming calls roamingRepository pauseRoaming`() =
        runTest {
            viewModel.onAction(MapAction.PauseRoaming)
            verify { roamingRepository.pauseRoaming() }
        }

    @Test
    fun `ResumeRoaming calls roamingRepository resumeRoaming`() =
        runTest {
            viewModel.onAction(MapAction.ResumeRoaming)
            verify { roamingRepository.resumeRoaming() }
        }

    // Roaming draft mutations

    @Test
    fun `UpdateRoamingRadius updates draft radiusMeters`() =
        runTest {
            viewModel.onAction(MapAction.OpenRoamingSheet)
            viewModel.onAction(MapAction.UpdateRoamingRadius(500.0))
            assertEquals(
                500.0,
                viewModel.uiState.value.roamingDraft
                    ?.radiusMeters,
            )
        }

    @Test
    fun `UpdateRoamingDistance updates draft distanceMeters`() =
        runTest {
            viewModel.onAction(MapAction.OpenRoamingSheet)
            viewModel.onAction(MapAction.UpdateRoamingDistance(2000.0))
            assertEquals(
                2000.0,
                viewModel.uiState.value.roamingDraft
                    ?.distanceMeters,
            )
        }

    @Test
    fun `UpdateRoamingKind switches to planting and clears preview`() =
        runTest {
            viewModel.onAction(MapAction.OpenRoamingSheet)
            viewModel.onAction(MapAction.UpdateRoamingKind(com.locationjoystick.core.model.RoamingKind.PLANTING))
            assertEquals(
                com.locationjoystick.core.model.RoamingKind.PLANTING,
                viewModel.uiState.value.roamingDraft
                    ?.kind,
            )
            assertEquals(null, viewModel.uiState.value.roamingPreviewWaypoints)
        }

    @Test
    fun `SelectPlantingSpeedProfile updates draft plantingSpeedProfileId`() =
        runTest {
            viewModel.onAction(MapAction.OpenRoamingSheet)
            viewModel.onAction(MapAction.SelectPlantingSpeedProfile("run"))
            assertEquals(
                "run",
                viewModel.uiState.value.roamingDraft
                    ?.plantingSpeedProfileId,
            )
        }

    @Test
    fun `drawing and finishing a roam area saves it and brings the sheet back, clearing saves null`() =
        runTest {
            val area = RoamArea(listOf(LatLng(48.85, 2.35), LatLng(48.86, 2.35), LatLng(48.86, 2.37)))
            viewModel.onAction(MapAction.OpenRoamingSheet)
            viewModel.onAction(MapAction.EditRoamArea)
            assertTrue(viewModel.uiState.value.isRoamingSheetMinimized)
            assertEquals(RoamAreaEditState.Drawing(), viewModel.uiState.value.roamAreaEdit)
            assertTrue("a following camera would move the map under the finger", viewModel.uiState.value.isUserPanning)

            viewModel.onAction(MapAction.RoamAreaDrawn(area.points))
            viewModel.onAction(MapAction.FinishRoamArea)
            advanceUntilIdle()
            assertEquals(RoamAreaEditState.Off, viewModel.uiState.value.roamAreaEdit)
            assertFalse(viewModel.uiState.value.isRoamingSheetMinimized)
            assertEquals(
                area,
                viewModel.uiState.value.roamingDraft
                    ?.area,
            )
            coVerify { settingsRepository.updateRoamingDefaults(RoamingDefaults(area = area)) }

            viewModel.onAction(MapAction.ClearRoamArea)
            advanceUntilIdle()
            assertNull(
                viewModel.uiState.value.roamingDraft
                    ?.area,
            )
            coVerify { settingsRepository.updateRoamingDefaults(RoamingDefaults(area = null)) }
        }

    @Test
    fun `a drawing too short for a line is refused, and one with too many points is thinned out`() =
        runTest {
            viewModel.onAction(MapAction.OpenRoamingSheet)
            viewModel.onAction(MapAction.EditRoamArea)
            viewModel.onAction(MapAction.RoamAreaDrawn(emptyList()))
            assertEquals(RoamAreaEditState.Drawing(rejected = true), viewModel.uiState.value.roamAreaEdit)

            val circle = List(1000) { LatLng(48.85 + 0.01 * sin(it * 0.00628), 2.35 + 0.01 * cos(it * 0.00628)) }
            viewModel.onAction(MapAction.RoamAreaDrawn(circle))
            val drawn = (viewModel.uiState.value.roamAreaEdit as RoamAreaEditState.Review).area
            assertEquals(200, drawn.points.size)
        }

    @Test
    fun `cancelling the roam area editor keeps the saved area and brings the sheet back`() =
        runTest {
            viewModel.onAction(MapAction.OpenRoamingSheet)
            viewModel.onAction(MapAction.EditRoamArea)
            viewModel.onAction(MapAction.CancelRoamArea)
            assertEquals(RoamAreaEditState.Off, viewModel.uiState.value.roamAreaEdit)
            assertFalse(viewModel.uiState.value.isRoamingSheetMinimized)
            coVerify(exactly = 0) { settingsRepository.updateRoamingDefaults(any()) }
        }

    @Test
    fun `UpdatePlantingStartRadius updates draft`() =
        runTest {
            viewModel.onAction(MapAction.OpenRoamingSheet)
            viewModel.onAction(MapAction.UpdatePlantingStartRadius(8.0))
            assertEquals(
                8.0,
                viewModel.uiState.value.roamingDraft
                    ?.plantingStartRadiusMeters,
            )
        }

    @Test
    fun `UpdatePlantingSpacing clears roaming preview`() =
        runTest {
            val center = LatLng(48.8, 2.3)
            every { locationRepository.currentPosition } returns MutableStateFlow(center)
            coEvery { roamingRepository.planRoute(any()) } returns listOf(center, LatLng(48.9, 2.4))
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onAction(MapAction.OpenRoamingSheet)
            viewModel.onAction(MapAction.UpdateRoamingKind(com.locationjoystick.core.model.RoamingKind.PLANTING))
            viewModel.onAction(MapAction.GenerateRoamingPreview)
            testDispatcher.scheduler.advanceUntilIdle()
            assertNotNull(viewModel.uiState.value.roamingPreviewWaypoints)

            viewModel.onAction(MapAction.UpdatePlantingSpacing(5))
            testDispatcher.scheduler.advanceUntilIdle()
            assertNull(viewModel.uiState.value.roamingPreviewWaypoints)
        }

    @Test
    fun `clearing the roam area drops a preview still being planned for it`() =
        runTest {
            val center = LatLng(48.8, 2.3)
            val oldPlan = CompletableDeferred<List<LatLng>>()
            every { locationRepository.currentPosition } returns MutableStateFlow(center)
            // A plan past its last suspension point still returns after a cancel.
            coEvery { roamingRepository.planRoute(any()) } coAnswers { withContext(NonCancellable) { oldPlan.await() } }
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onAction(MapAction.OpenRoamingSheet)
            viewModel.onAction(MapAction.GenerateRoamingPreview)
            testDispatcher.scheduler.advanceUntilIdle()
            viewModel.onAction(MapAction.ClearRoamArea)
            assertFalse(viewModel.uiState.value.isRoamingPreviewLoading)

            oldPlan.complete(listOf(center, LatLng(48.9, 2.4)))
            testDispatcher.scheduler.advanceUntilIdle()
            assertNull(viewModel.uiState.value.roamingPreviewWaypoints)
        }

    @Test
    fun `MinimizeRoamingSheet sets isRoamingSheetMinimized true`() =
        runTest {
            viewModel.onAction(MapAction.OpenRoamingSheet)
            viewModel.onAction(MapAction.MinimizeRoamingSheet)
            assertEquals(true, viewModel.uiState.value.isRoamingSheetMinimized)
        }

    @Test
    fun `ExpandRoamingSheet clears isRoamingSheetMinimized`() =
        runTest {
            viewModel.onAction(MapAction.OpenRoamingSheet)
            viewModel.onAction(MapAction.MinimizeRoamingSheet)
            viewModel.onAction(MapAction.ExpandRoamingSheet)
            assertEquals(false, viewModel.uiState.value.isRoamingSheetMinimized)
        }

    // Favorites interaction tests

    @Test
    fun `SelectFavorite when not spoofing closes favorites sheet`() =
        runTest {
            val favorite = FavoriteLocation("1", "Tokyo", LatLng(35.6762, 139.6503), 0L)
            viewModel.onAction(MapAction.OpenFavoritesPicker)
            viewModel.onAction(MapAction.SelectFavorite(favorite))
            testDispatcher.scheduler.advanceUntilIdle()
            assertEquals(false, viewModel.uiState.value.showFavoritesSheet)
        }

    @Test
    fun `SelectFavorite when spoofing sets favoriteTarget and cameraTarget`() =
        runTest {
            every { locationRepository.mockLocationState } returns MutableStateFlow(MockLocationState.RUNNING)
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            val favorite = FavoriteLocation("1", "Tokyo", LatLng(35.6762, 139.6503), 0L)
            viewModel.onAction(MapAction.OpenFavoritesPicker)
            viewModel.onAction(MapAction.SelectFavorite(favorite))

            assertEquals(favorite, viewModel.uiState.value.favoriteTarget)
            assertEquals(favorite.position, viewModel.uiState.value.pendingCameraTarget)
        }

    @Test
    fun `DeselectFavorite clears favoriteTarget`() =
        runTest {
            every { locationRepository.mockLocationState } returns MutableStateFlow(MockLocationState.RUNNING)
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onAction(MapAction.OpenFavoritesPicker)
            viewModel.onAction(MapAction.SelectFavorite(FavoriteLocation("1", "X", LatLng(1.0, 2.0), 0L)))
            viewModel.onAction(MapAction.DeselectFavorite)

            assertNull(viewModel.uiState.value.favoriteTarget)
        }

    // Misc actions

    @Test
    fun `addRecentSearch calls settingsRepository addRecentSearch`() =
        runTest {
            viewModel.addRecentSearch("Tokyo", 35.6762, 139.6503)
            testDispatcher.scheduler.advanceUntilIdle()
            coVerify { settingsRepository.addRecentSearch("Tokyo", 35.6762, 139.6503) }
        }

    @Test
    fun `SaveCurrentLocation with current position calls favoriteRepository`() =
        runTest {
            val currentPos = LatLng(35.6762, 139.6503)
            every { locationRepository.currentPosition } returns MutableStateFlow(currentPos)
            coEvery { favoriteRepository.addFavorite(any(), any(), any(), any()) } returns Result.success(Unit)
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onAction(MapAction.SaveCurrentLocation("Tokyo"))
            testDispatcher.scheduler.advanceUntilIdle()

            coVerify { favoriteRepository.addFavorite(any(), eq("Tokyo"), eq(currentPos), any()) }
        }

    @Test
    fun `ClearMap resets roaming sheet state and leaves a walk running`() =
        runTest {
            viewModel.onAction(MapAction.LongPressTapToWalk(LatLng(1.0, 2.0)))
            testDispatcher.scheduler.advanceUntilIdle()
            clearMocks(walkCoordinator, answers = false)
            viewModel.onAction(MapAction.OpenRoamingSheet)
            assertEquals(true, viewModel.uiState.value.showRoamingSheet)

            viewModel.onAction(MapAction.ClearMap)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(false, viewModel.uiState.value.showRoamingSheet)
            assertNull(viewModel.uiState.value.roamingDraft)
            verify(exactly = 0) { walkCoordinator.cancel() }
        }

    @Test
    fun `OpenPasteCoordinates sets showPasteCoordinatesSheet true`() =
        runTest {
            viewModel.onAction(MapAction.OpenPasteCoordinates)
            assertEquals(true, viewModel.uiState.value.showPasteCoordinatesSheet)
        }

    @Test
    fun `ClosePasteCoordinates sets showPasteCoordinatesSheet false`() =
        runTest {
            viewModel.onAction(MapAction.OpenPasteCoordinates)
            viewModel.onAction(MapAction.ClosePasteCoordinates)
            assertEquals(false, viewModel.uiState.value.showPasteCoordinatesSheet)
        }

    @Test
    fun `pending GPX open fills the paste sheet with points and filename`() =
        runTest {
            viewModel = createViewModel()
            gpxOpenRepository.setPending(
                listOf(LatLng(1.25, 2.5), LatLng(3.0, 4.0)),
                "morning ride",
            )
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertTrue(state.showPasteCoordinatesSheet)
            assertEquals(PasteSheetTitle.GPX, state.pasteSheetTitle)
            assertEquals("morning ride", state.pasteInitialRouteName)
            assertTrue(state.pasteInitialText.contains("1.250000, 2.500000"))
            assertTrue(state.pasteFormNonce > 0)
        }

    @Test
    fun `toggling draw line flips the mode and a finished line opens the paste sheet and ends the mode`() =
        runTest {
            viewModel = createViewModel()
            viewModel.onAction(MapAction.ToggleDrawLine)
            assertTrue(viewModel.uiState.value.isDrawLineActive)

            viewModel.onAction(MapAction.DrawLineFinished(listOf(LatLng(1.25, 2.5), LatLng(3.0, 4.0))))

            val state = viewModel.uiState.value
            assertFalse(state.isDrawLineActive)
            assertTrue(state.showPasteCoordinatesSheet)
            assertEquals(PasteSheetTitle.DEFAULT, state.pasteSheetTitle)
            assertEquals("1.250000, 2.500000\n3.000000, 4.000000", state.pasteInitialText)
        }

    @Test
    fun `pending GPX open is still delivered to a second map ViewModel`() =
        runTest {
            viewModel = createViewModel()
            gpxOpenRepository.setPending(
                listOf(LatLng(1.25, 2.5), LatLng(3.0, 4.0)),
                "morning ride",
            )
            advanceUntilIdle()
            assertTrue(viewModel.uiState.value.showPasteCoordinatesSheet)

            val second = createViewModel()
            advanceUntilIdle()

            assertTrue(second.uiState.value.showPasteCoordinatesSheet)
            assertEquals(PasteSheetTitle.GPX, second.uiState.value.pasteSheetTitle)
            assertEquals("morning ride", second.uiState.value.pasteInitialRouteName)
        }

    @Test
    fun `ClosePasteCoordinates consumes pending GPX so a later map does not reopen it`() =
        runTest {
            viewModel = createViewModel()
            gpxOpenRepository.setPending(
                listOf(LatLng(1.25, 2.5)),
                "morning ride",
            )
            advanceUntilIdle()
            viewModel.onAction(MapAction.ClosePasteCoordinates)
            advanceUntilIdle()

            val second = createViewModel()
            advanceUntilIdle()
            assertEquals(false, second.uiState.value.showPasteCoordinatesSheet)
        }

    @Test
    fun `second GPX open with the same points refreshes the paste sheet`() =
        runTest {
            viewModel = createViewModel()
            val points = listOf(LatLng(1.25, 2.5), LatLng(3.0, 4.0))
            gpxOpenRepository.setPending(points, "morning ride")
            advanceUntilIdle()
            val nonce = viewModel.uiState.value.pasteFormNonce

            gpxOpenRepository.setPending(points, "morning ride")
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.showPasteCoordinatesSheet)
            assertTrue(viewModel.uiState.value.pasteFormNonce > nonce)
        }

    @Test
    fun `teleportFromPastedCoordinates consumes pending GPX`() =
        runTest {
            viewModel = createViewModel()
            gpxOpenRepository.setPending(listOf(LatLng(1.25, 2.5)), "morning ride")
            advanceUntilIdle()
            viewModel.teleportFromPastedCoordinates(LatLng(1.25, 2.5))
            advanceUntilIdle()

            val second = createViewModel()
            advanceUntilIdle()
            assertEquals(false, second.uiState.value.showPasteCoordinatesSheet)
        }

    @Test
    fun `OpenCaptureCoordinates sets showCaptureCoordinatesSheet true and closes paste`() =
        runTest {
            viewModel.onAction(MapAction.OpenPasteCoordinates)
            viewModel.onAction(MapAction.OpenCaptureCoordinates)
            advanceUntilIdle()
            assertEquals(true, viewModel.uiState.value.showCaptureCoordinatesSheet)
            assertEquals(false, viewModel.uiState.value.showPasteCoordinatesSheet)
        }

    @Test
    fun `CloseCaptureCoordinates sets showCaptureCoordinatesSheet false`() =
        runTest {
            viewModel.onAction(MapAction.OpenCaptureCoordinates)
            advanceUntilIdle()
            viewModel.onAction(MapAction.CloseCaptureCoordinates)
            advanceUntilIdle()
            assertEquals(false, viewModel.uiState.value.showCaptureCoordinatesSheet)
        }

    @Test
    fun `PinCoordinateTarget pins point opens confirm sheet and closes paste`() =
        runTest {
            viewModel.onAction(MapAction.OpenPasteCoordinates)
            val position = LatLng(11.0127769, 79.48065)

            viewModel.onAction(MapAction.PinCoordinateTarget(position))

            assertEquals(position, viewModel.uiState.value.pendingTapPosition)
            assertEquals(position, viewModel.uiState.value.pendingCameraTarget)
            assertEquals(true, viewModel.uiState.value.isPendingTapSheetOpen)
            assertEquals(false, viewModel.uiState.value.showPasteCoordinatesSheet)
        }

    @Test
    fun `applyPastedCoordinates valid text pins first pair`() =
        runTest {
            val saved = viewModel.applyPastedCoordinates("11.0127769, 79.48065")

            assertTrue(saved)
            val pending = viewModel.uiState.value.pendingTapPosition
            org.junit.Assert.assertNotNull(pending)
            assertEquals(11.0127769, pending!!.latitude, 1e-9)
            assertEquals(79.48065, pending.longitude, 1e-9)
            assertEquals(true, viewModel.uiState.value.isPendingTapSheetOpen)
        }

    @Test
    fun `applyPastedCoordinates invalid text does not move`() =
        runTest {
            val saved = viewModel.applyPastedCoordinates("not a coordinate")

            assertFalse(saved)
            assertNull(viewModel.uiState.value.pendingTapPosition)
            assertEquals(false, viewModel.uiState.value.isPendingTapSheetOpen)
        }

    @Test
    fun `applyPastedCoordinates uses first valid pair`() =
        runTest {
            val saved =
                viewModel.applyPastedCoordinates(
                    "hello\n11.0127769, 79.48065\n48.8566, 2.3522",
                )

            assertTrue(saved)
            val pending = viewModel.uiState.value.pendingTapPosition
            org.junit.Assert.assertNotNull(pending)
            assertEquals(11.0127769, pending!!.latitude, 1e-9)
            assertEquals(79.48065, pending.longitude, 1e-9)
        }

    @Test
    fun `teleportFromPastedCoordinates teleports first point and closes paste without pinning`() =
        runTest {
            viewModel.onAction(MapAction.OpenPasteCoordinates)
            val point = LatLng(11.0127769, 79.48065)

            viewModel.teleportFromPastedCoordinates(point)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(false, viewModel.uiState.value.showPasteCoordinatesSheet)
            assertNull(viewModel.uiState.value.pendingTapPosition)
            assertEquals(false, viewModel.uiState.value.isPendingTapSheetOpen)
            coVerify { teleportUseCase.execute(point) }
        }

    @Test
    fun `walkFromPastedCoordinates starts walk and closes paste without pinning`() =
        runTest {
            viewModel.onAction(MapAction.OpenPasteCoordinates)
            val point = LatLng(11.0127769, 79.48065)

            viewModel.walkFromPastedCoordinates(point, viaRoads = false)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(false, viewModel.uiState.value.showPasteCoordinatesSheet)
            assertNull(viewModel.uiState.value.pendingTapPosition)
            assertEquals(false, viewModel.uiState.value.isPendingTapSheetOpen)
            verify { walkCoordinator.startWalk(eq(point), any(), any(), any()) }
        }

    @Test
    fun `walkFromPastedCoordinates via roads closes paste without pinning`() =
        runTest {
            viewModel.onAction(MapAction.OpenPasteCoordinates)
            val point = LatLng(11.0127769, 79.48065)

            viewModel.walkFromPastedCoordinates(point, viaRoads = true)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(false, viewModel.uiState.value.showPasteCoordinatesSheet)
            assertNull(viewModel.uiState.value.pendingTapPosition)
            assertEquals(false, viewModel.uiState.value.isPendingTapSheetOpen)
        }

    @Test
    fun `savePastedFavorite saves named favorite`() =
        runTest {
            coEvery { favoriteRepository.addFavorite(any(), any(), any(), any()) } returns Result.success(Unit)
            viewModel.onAction(MapAction.OpenPasteCoordinates)
            val point = LatLng(11.0127769, 79.48065)

            viewModel.savePastedFavorite("Thanjavur", point)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(false, viewModel.uiState.value.showPasteCoordinatesSheet)
            assertNull(viewModel.uiState.value.pendingTapPosition)
            coVerify {
                favoriteRepository.addFavorite(
                    any(),
                    eq("Thanjavur"),
                    eq(point),
                    any(),
                )
            }
        }

    @Test
    fun `savePastedRoute writes a named uuid route and closes paste`() =
        runTest {
            val points = listOf(LatLng(11.0, 79.0), LatLng(12.0, 80.0))
            val saved =
                Route(
                    id = "uuid-1",
                    name = "Saved Route 1",
                    waypoints = emptyList(),
                )
            coEvery { routeRepository.insertNamedPastedRoute("Saved Route 1", points) } returns Result.success(saved)
            viewModel.onAction(MapAction.OpenPasteCoordinates)

            viewModel.savePastedRoute("Saved Route 1", points)
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(false, viewModel.uiState.value.showPasteCoordinatesSheet)
            coVerify { routeRepository.insertNamedPastedRoute("Saved Route 1", points) }
            coVerify(exactly = 0) { routeRepository.upsertPasteTempRoute(any()) }
        }

    @Test
    fun `startPastedRoute upserts reserved temp id then starts replay`() =
        runTest {
            val points = listOf(LatLng(11.0, 79.0), LatLng(12.0, 80.0))
            val temp =
                Route(
                    id = AppConstants.RouteConstants.PASTE_TEMP_ROUTE_ID,
                    name = AppConstants.RouteConstants.PASTE_TEMP_ROUTE_NAME,
                    waypoints = emptyList(),
                )
            coEvery { routeRepository.upsertPasteTempRoute(points) } returns Result.success(temp)
            viewModel.onAction(MapAction.OpenPasteCoordinates)

            viewModel.startPastedRoute(
                points,
                RouteStartConfig(loopMode = LoopMode.RESTART, followRoadsToStart = true, teleportBetweenWaypoints = true),
            )
            testDispatcher.scheduler.advanceUntilIdle()

            assertEquals(false, viewModel.uiState.value.showPasteCoordinatesSheet)
            coVerify { routeRepository.upsertPasteTempRoute(points) }
            coVerify {
                startRouteReplayUseCase.execute(
                    routeId = AppConstants.RouteConstants.PASTE_TEMP_ROUTE_ID,
                    config =
                        RouteStartConfig(
                            loopMode = LoopMode.RESTART,
                            isReverse = false,
                            isReturnToLocation = false,
                            followRoadsToStart = true,
                            isPlanting = false,
                            teleportBetweenWaypoints = true,
                            teleportBetweenDelaySeconds = AppConstants.RouteConstants.TELEPORT_BETWEEN_DEFAULT_DELAY_SECONDS,
                        ),
                )
            }
        }

    @Test
    fun `startPastedRoute ignores a single point`() =
        runTest {
            viewModel.startPastedRoute(listOf(LatLng(11.0, 79.0)), RouteStartConfig())
            testDispatcher.scheduler.advanceUntilIdle()

            coVerify(exactly = 0) { routeRepository.upsertPasteTempRoute(any()) }
            coVerify(exactly = 0) { startRouteReplayUseCase.execute(any(), any()) }
        }

    @Test
    fun `SaveFavoriteAt persists given position`() =
        runTest {
            coEvery { favoriteRepository.addFavorite(any(), any(), any(), any()) } returns Result.success(Unit)
            val position = LatLng(48.8566, 2.3522)

            viewModel.onAction(MapAction.SaveFavoriteAt("Paris", position))
            testDispatcher.scheduler.advanceUntilIdle()

            coVerify { favoriteRepository.addFavorite(any(), eq("Paris"), eq(position), any()) }
        }

    @Test
    fun `PinCoordinateTarget over the routes sheet closes it`() =
        runTest {
            viewModel.onAction(MapAction.OpenRoutesSheet)

            viewModel.onAction(MapAction.PinCoordinateTarget(LatLng(1.0, 2.0)))

            assertEquals(ActiveSheet.PendingTap, viewModel.uiState.value.activeSheet)
            assertEquals(false, viewModel.uiState.value.showRoutesSheet)
        }

    @Test
    fun `PinCoordinateTarget over the favorites sheet closes it`() =
        runTest {
            viewModel.onAction(MapAction.OpenFavoritesPicker)

            viewModel.onAction(MapAction.PinCoordinateTarget(LatLng(1.0, 2.0)))

            assertEquals(ActiveSheet.PendingTap, viewModel.uiState.value.activeSheet)
        }

    @Test
    fun `SaveFavoriteAt keeps the tap sheet open`() =
        runTest {
            coEvery { favoriteRepository.addFavorite(any(), any(), any(), any()) } returns Result.success(Unit)
            viewModel.onAction(MapAction.PinCoordinateTarget(LatLng(1.0, 2.0)))

            viewModel.onAction(MapAction.SaveFavoriteAt("Paris", LatLng(1.0, 2.0)))

            assertEquals(ActiveSheet.PendingTap, viewModel.uiState.value.activeSheet)
        }

    @Test
    fun `a pin replaces a minimized roaming sheet`() =
        runTest {
            viewModel.onAction(MapAction.OpenRoamingSheet)
            viewModel.onAction(MapAction.MinimizeRoamingSheet)

            viewModel.onAction(MapAction.PinCoordinateTarget(LatLng(1.0, 2.0)))

            assertEquals(ActiveSheet.PendingTap, viewModel.uiState.value.activeSheet)
        }

    @Test
    fun `ClearMap leaves the routes sheet open`() =
        runTest {
            viewModel.onAction(MapAction.OpenRoutesSheet)

            viewModel.onAction(MapAction.ClearMap)

            assertEquals(ActiveSheet.Routes(), viewModel.uiState.value.activeSheet)
        }

    @Test
    fun `SavedPlaceTapped opens the tapped favorite or route and ignores an id no longer saved`() =
        runTest {
            val favorite = FavoriteLocation(id = "f", name = "Home", position = LatLng(1.0, 2.0))
            every { favoriteRepository.getFavorites() } returns flowOf(listOf(favorite))
            every { routeRepository.getRoutes() } returns flowOf(listOf(Route(id = "r", name = "Loop")))
            every { settingsRepository.getFavoritesSortMode() } returns flowOf(SavedItemSortMode.NEWEST_FIRST)
            every { settingsRepository.getRoutesSortMode() } returns flowOf(SavedItemSortMode.NEWEST_FIRST)
            every { settingsRepository.getFavoritesManualOrder() } returns flowOf(emptyList())
            every { settingsRepository.getRoutesManualOrder() } returns flowOf(emptyList())
            viewModel = createViewModel()
            testDispatcher.scheduler.advanceUntilIdle()

            viewModel.onAction(MapAction.SavedPlaceTapped(SavedPlaceHit.Favorite("f")))
            assertEquals(ActiveSheet.Favorites(favorite), viewModel.uiState.value.activeSheet)

            viewModel.onAction(MapAction.SavedPlaceTapped(SavedPlaceHit.Route("r")))
            assertEquals(ActiveSheet.Routes("r"), viewModel.uiState.value.activeSheet)

            viewModel.onAction(MapAction.CloseRoutesSheet)
            viewModel.onAction(MapAction.SavedPlaceTapped(SavedPlaceHit.Favorite("gone")))
            assertEquals(ActiveSheet.None, viewModel.uiState.value.activeSheet)
        }
}
