package com.locationjoystick.feature.widget.impl

import android.content.Context
import android.graphics.Rect
import android.view.WindowManager
import android.view.WindowMetrics
import androidx.lifecycle.LifecycleOwner
import androidx.savedstate.SavedStateRegistryOwner
import androidx.test.core.app.ApplicationProvider
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.data.LocationRepository
import com.locationjoystick.core.data.RoadRouteFetch
import com.locationjoystick.core.data.SettingsRepository
import com.locationjoystick.core.location.MapController
import com.locationjoystick.core.location.MapSharedState
import com.locationjoystick.core.location.WalkMode
import com.locationjoystick.core.model.ActiveMode
import com.locationjoystick.core.model.GroundCalibration
import com.locationjoystick.core.model.GroundFlowFit
import com.locationjoystick.core.model.GroundMap
import com.locationjoystick.core.model.GuidedPath
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.MockMode
import com.locationjoystick.core.model.MovementState
import com.locationjoystick.core.model.StoredGroundCalibration
import com.locationjoystick.core.model.TapToWalkMove
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class TapToWalkControllerTest {
    private val feet = LatLng(40.0, -74.0)
    private val provisional = GroundMap(GroundFlowFit.provisional(), 1080.0, 2400.0)
    private val storedCalibration = GroundCalibration(90.0, 7.5, 3.1, -0.0022, 540.0, 1510.0)
    private val storedScreen = StoredGroundCalibration(storedCalibration, 1080, 2400, 0L, 0, 0.0)

    private val walkTargetFlow = MutableStateFlow<LatLng?>(null)
    private val roadRouteFetchFlow = MutableStateFlow<RoadRouteFetch>(RoadRouteFetch.Idle)
    private val movementFlow = MutableStateFlow<MovementState>(MovementState.Manual(MockMode.TELEPORT))
    private val groundCalibrationFlow = MutableStateFlow<StoredGroundCalibration?>(null)
    private val walkFitFlow = MutableStateFlow<GroundCalibration?>(null)
    private val movesFlow = MutableStateFlow(TapToWalkMove.DEFAULT)
    private val hideTeleportFlow = MutableStateFlow(false)
    private val sharedStateFlow = MutableStateFlow(MapSharedState())
    private val mapController = mockk<MapController>(relaxed = true) { every { sharedState } returns sharedStateFlow }
    private val overlay = mockk<TapToWalkOverlay>(relaxed = true)
    private lateinit var controller: TapToWalkController
    private var walkStarts = 0

    @Before
    fun setUp() {
        val windowManager =
            mockk<WindowManager> {
                every { maximumWindowMetrics } returns
                    mockk<WindowMetrics> { every { bounds } returns Rect(0, 0, 1080, 2400) }
            }
        val settingsRepository =
            mockk<SettingsRepository> {
                every { getTapToWalkOverlayEnabled() } returns flowOf(false)
                every { getGuidedPath() } returns flowOf(GuidedPath.DEFAULT)
                every { getTapToWalkMoves() } returns movesFlow
                every { getHideTeleportFeatures() } returns hideTeleportFlow
                every { getGroundCalibration() } returns groundCalibrationFlow
                every { getAccessibilityDisclosureChoice() } returns
                    flowOf(AppConstants.AccessibilityConstants.DISCLOSURE_UNANSWERED)
            }
        val locationRepository =
            mockk<LocationRepository> {
                every { walkTarget } returns walkTargetFlow
                every { roadRouteFetch } returns roadRouteFetchFlow
                every { movement } returns movementFlow
                every { currentMovement() } answers { movementFlow.value }
            }
        controller =
            TapToWalkController(
                context = ApplicationProvider.getApplicationContext<Context>(),
                windowManager = windowManager,
                lifecycleOwner = mockk<LifecycleOwner>(relaxed = true),
                savedStateRegistryOwner = mockk<SavedStateRegistryOwner>(relaxed = true),
                scope = CoroutineScope(UnconfinedTestDispatcher()),
                settingsRepository = settingsRepository,
                locationRepository = locationRepository,
                mapController = mapController,
                walkFit = walkFitFlow,
                onWalkStart = { walkStarts++ },
                onShowDisclosure = {},
            )
    }

    private fun tapAbove(distancePx: Double) = GroundTap(feet, 540.0, 1510.0 - distancePx)

    @Test
    fun walkGroundTap_resolvedTap_callsWalkToOnce() {
        val tap = tapAbove(300.0)
        val expected = TapToWalkOverlay.computeGroundWalkTarget(feet, provisional, tap.x, tap.y)!!

        controller.moveTo(tap, TapToWalkMove.WALK)

        verify(exactly = 1) { mapController.walkTo(expected) }
    }

    @Test
    fun newCalibration_whileTapIsWalked_reaimsTapFromTapTimePosition() {
        val tap = tapAbove(300.0)
        val first = TapToWalkOverlay.computeGroundWalkTarget(feet, provisional, tap.x, tap.y)!!
        controller.moveTo(tap, TapToWalkMove.WALK)
        walkTargetFlow.value = first

        groundCalibrationFlow.value = storedScreen

        val reaimed = TapToWalkOverlay.computeGroundWalkTarget(feet, GroundMap(storedCalibration, 1080.0, 2400.0), tap.x, tap.y)!!
        verify(exactly = 1) { mapController.walkTo(reaimed) }
    }

    @Test
    fun walkFit_whileTapIsWalked_reaimsTapFromTapTimePosition() {
        val tap = tapAbove(300.0)
        controller.moveTo(tap, TapToWalkMove.WALK)
        walkTargetFlow.value = TapToWalkOverlay.computeGroundWalkTarget(feet, provisional, tap.x, tap.y)!!

        walkFitFlow.value = storedCalibration

        val reaimed = TapToWalkOverlay.computeGroundWalkTarget(feet, GroundMap(storedCalibration, 1080.0, 2400.0), tap.x, tap.y)!!
        verify(exactly = 1) { mapController.walkTo(reaimed) }
    }

    @Test
    fun walkFit_whileTheWalkIsPaused_reaimsOnlyOnResume() {
        val tap = tapAbove(300.0)
        controller.moveTo(tap, TapToWalkMove.WALK)
        walkTargetFlow.value = TapToWalkOverlay.computeGroundWalkTarget(feet, provisional, tap.x, tap.y)!!
        movementFlow.value = MovementState.Paused(ActiveMode.WALK_TO)

        walkFitFlow.value = storedCalibration

        verify(exactly = 1) { mapController.walkTo(any()) }
        movementFlow.value = MovementState.Running(ActiveMode.WALK_TO)
        val reaimed = TapToWalkOverlay.computeGroundWalkTarget(feet, GroundMap(storedCalibration, 1080.0, 2400.0), tap.x, tap.y)!!
        verify(exactly = 1) { mapController.walkTo(reaimed) }
    }

    @Test
    fun walkFit_afterATapReplacedARoam_reaimsTheWalk() {
        for (move in listOf(TapToWalkMove.WALK, TapToWalkMove.VIA_ROADS)) {
            walkFitFlow.value = null
            walkTargetFlow.value = null
            sharedStateFlow.value = MapSharedState()
            movementFlow.value = MovementState.Running(ActiveMode.ROAMING)
            val tap = tapAbove(300.0)
            controller.moveTo(tap, move)

            // The roam stops, and the walk starts, before the walk target is visible.
            movementFlow.value = MovementState.Manual(MockMode.TELEPORT)
            movementFlow.value = MovementState.Running(ActiveMode.WALK_TO)
            val first = TapToWalkOverlay.computeGroundWalkTarget(feet, provisional, tap.x, tap.y)!!
            walkTargetFlow.value = first
            sharedStateFlow.value = MapSharedState(walkMode = WalkMode.Walking(target = first, start = feet))
            walkFitFlow.value = storedCalibration

            val reaimed = TapToWalkOverlay.computeGroundWalkTarget(feet, GroundMap(storedCalibration, 1080.0, 2400.0), tap.x, tap.y)!!
            verify(exactly = 1) { if (move == TapToWalkMove.WALK) mapController.walkTo(reaimed) else mapController.walkViaRoads(reaimed) }
        }
    }

    @Test
    fun walkThatStopped_whileRunningOrPaused_endsTheWalkState() {
        for (walk in listOf(MovementState.Running(ActiveMode.WALK_TO), MovementState.Paused(ActiveMode.WALK_TO))) {
            val tap = tapAbove(300.0)
            controller.moveTo(tap, TapToWalkMove.WALK)
            walkTargetFlow.value = TapToWalkOverlay.computeGroundWalkTarget(feet, provisional, tap.x, tap.y)!!
            movementFlow.value = walk

            walkTargetFlow.value = null
            movementFlow.value = MovementState.Manual(MockMode.TELEPORT)

            assertEquals(TapToWalkState.Hidden, controller.state.value)
        }
    }

    @Test
    fun walkFit_winsOverTheStoredMapForANewTap() {
        val turned = storedCalibration.copy(headingDeg = -150.0)
        groundCalibrationFlow.value = storedScreen
        walkFitFlow.value = turned
        val tap = tapAbove(300.0)

        controller.moveTo(tap, TapToWalkMove.WALK)

        val expected = TapToWalkOverlay.computeGroundWalkTarget(feet, GroundMap(turned, 1080.0, 2400.0), tap.x, tap.y)!!
        verify(exactly = 1) { mapController.walkTo(expected) }
    }

    @Test
    fun walkedTap_startsAMeasuredWalk_butAReaimAndATeleportDoNot() {
        val tap = tapAbove(300.0)
        controller.moveTo(tap, TapToWalkMove.WALK)
        walkTargetFlow.value = TapToWalkOverlay.computeGroundWalkTarget(feet, provisional, tap.x, tap.y)!!
        walkFitFlow.value = storedCalibration
        controller.moveTo(tap, TapToWalkMove.TELEPORT)

        assertEquals(1, walkStarts)
    }

    @Test
    fun newCalibration_afterWalkTargetChanged_leavesWalkAlone() {
        val tap = tapAbove(300.0)
        controller.moveTo(tap, TapToWalkMove.WALK)
        walkTargetFlow.value = LatLng(41.0, -74.0)

        groundCalibrationFlow.value = storedScreen

        verify(exactly = 1) { mapController.walkTo(any()) }
    }

    @Test
    fun onGroundTap_oneMove_runsOnlyThatMove() {
        val tap = tapAbove(300.0)
        val target = TapToWalkOverlay.computeGroundWalkTarget(feet, provisional, tap.x, tap.y)!!
        movesFlow.value = setOf(TapToWalkMove.VIA_ROADS)

        assertEquals(TapDecision.Done, controller.onGroundTap(tap))

        verify(exactly = 1) { mapController.walkViaRoads(target) }
        verify(exactly = 0) { mapController.walkTo(any()) }
        verify(exactly = 0) { mapController.teleportTo(any()) }
    }

    @Test
    fun onGroundTap_teleportOnly_teleportsAndNeverWalks() {
        val tap = tapAbove(300.0)
        val target = TapToWalkOverlay.computeGroundWalkTarget(feet, provisional, tap.x, tap.y)!!
        movesFlow.value = setOf(TapToWalkMove.TELEPORT)

        assertEquals(TapDecision.Done, controller.onGroundTap(tap))

        verify(exactly = 1) { mapController.teleportTo(target) }
        verify(exactly = 0) { mapController.walkTo(any()) }
    }

    @Test
    fun onGroundTap_twoMoves_choosesWithoutMoving() {
        val tap = tapAbove(300.0)
        val target = TapToWalkOverlay.computeGroundWalkTarget(feet, provisional, tap.x, tap.y)!!
        movesFlow.value = setOf(TapToWalkMove.WALK, TapToWalkMove.TELEPORT)

        val decision = controller.onGroundTap(tap)

        assertEquals(TapDecision.Choose(target, listOf(TapToWalkMove.WALK, TapToWalkMove.TELEPORT)), decision)
        verify(exactly = 0) { mapController.walkTo(any()) }
        verify(exactly = 0) { mapController.teleportTo(any()) }
    }

    @Test
    fun onGroundTap_hideTeleport_dropsTeleportFromTheChoice() {
        movesFlow.value = setOf(TapToWalkMove.WALK, TapToWalkMove.TELEPORT)
        hideTeleportFlow.value = true

        assertEquals(TapDecision.Done, controller.onGroundTap(tapAbove(300.0)))

        verify(exactly = 1) { mapController.walkTo(any()) }
        verify(exactly = 0) { mapController.teleportTo(any()) }
    }

    @Test
    fun onGroundTap_pastHorizon_doesNothing() {
        movesFlow.value = setOf(TapToWalkMove.WALK, TapToWalkMove.VIA_ROADS)

        assertEquals(TapDecision.Done, controller.onGroundTap(GroundTap(feet, 540.0, -100000.0)))

        verify(exactly = 0) { mapController.walkTo(any()) }
        verify(exactly = 0) { mapController.walkViaRoads(any()) }
    }

    @Test
    fun moveTo_usesTheMapStoredSinceTheTap() {
        val tap = tapAbove(300.0)
        groundCalibrationFlow.value = storedScreen

        controller.moveTo(tap, TapToWalkMove.WALK)

        val expected = TapToWalkOverlay.computeGroundWalkTarget(feet, GroundMap(storedCalibration, 1080.0, 2400.0), tap.x, tap.y)!!
        verify(exactly = 1) { mapController.walkTo(expected) }
    }

    @Test
    fun newCalibration_whileRoadWalk_reroutesToTheCorrectedTarget() {
        val tap = tapAbove(300.0)
        val first = TapToWalkOverlay.computeGroundWalkTarget(feet, provisional, tap.x, tap.y)!!
        controller.moveTo(tap, TapToWalkMove.VIA_ROADS)
        sharedStateFlow.value = MapSharedState(walkMode = WalkMode.Walking(target = first, start = feet, isViaRoads = true))

        groundCalibrationFlow.value = storedScreen

        val reaimed = TapToWalkOverlay.computeGroundWalkTarget(feet, GroundMap(storedCalibration, 1080.0, 2400.0), tap.x, tap.y)!!
        verify(exactly = 1) { mapController.walkViaRoads(reaimed) }
        verify(exactly = 0) { mapController.walkTo(any()) }
    }

    @Test
    fun newCalibration_whileTheRouterAnswers_keepsTheRoadWalkForALaterMap() {
        val tap = tapAbove(300.0)
        val first = TapToWalkOverlay.computeGroundWalkTarget(feet, provisional, tap.x, tap.y)!!
        controller.moveTo(tap, TapToWalkMove.VIA_ROADS)
        roadRouteFetchFlow.value = RoadRouteFetch.WalkFetch(Job())
        groundCalibrationFlow.value = storedScreen.copy(calibration = GroundFlowFit.provisional())
        roadRouteFetchFlow.value = RoadRouteFetch.Idle
        sharedStateFlow.value = MapSharedState(walkMode = WalkMode.Walking(target = first, start = feet, isViaRoads = true))

        walkFitFlow.value = storedCalibration

        val reaimed = TapToWalkOverlay.computeGroundWalkTarget(feet, GroundMap(storedCalibration, 1080.0, 2400.0), tap.x, tap.y)!!
        verify(exactly = 1) { mapController.walkViaRoads(reaimed) }
    }

    @Test
    fun newCalibration_afterRoadWalkReplaced_leavesItAlone() {
        controller.moveTo(tapAbove(300.0), TapToWalkMove.VIA_ROADS)
        sharedStateFlow.value = MapSharedState(walkMode = WalkMode.Walking(target = LatLng(41.0, -74.0), start = feet, isViaRoads = true))

        groundCalibrationFlow.value = storedScreen

        verify(exactly = 1) { mapController.walkViaRoads(any()) }
    }

    @Test
    fun newCalibration_afterTeleport_neverReaims() {
        controller.moveTo(tapAbove(300.0), TapToWalkMove.TELEPORT)

        groundCalibrationFlow.value = storedScreen

        verify(exactly = 1) { mapController.teleportTo(any()) }
        verify(exactly = 0) { mapController.walkTo(any()) }
        verify(exactly = 0) { mapController.walkViaRoads(any()) }
    }

    private fun twoMoves() {
        movesFlow.value = setOf(TapToWalkMove.WALK, TapToWalkMove.TELEPORT)
    }

    @Test
    fun onGroundTap_twoMoves_leavesTheStateChoosing() {
        controller.state.value = TapToWalkState.Shown(overlay)
        twoMoves()

        controller.onGroundTap(tapAbove(300.0))

        assertTrue(controller.state.value is TapToWalkState.Choosing)
    }

    @Test
    fun moveTo_fromChoosing_walksAndDismissesTheOverlay() {
        controller.state.value = TapToWalkState.Shown(overlay)
        twoMoves()
        val tap = tapAbove(300.0)
        controller.onGroundTap(tap)

        controller.moveTo(tap, TapToWalkMove.WALK)

        assertTrue(controller.state.value is TapToWalkState.Walking)
        verify(exactly = 1) { overlay.dismiss() }
    }

    @Test
    fun moveTo_teleportFromChoosing_dismissesWithoutWalking() {
        controller.state.value = TapToWalkState.Shown(overlay)
        twoMoves()
        val tap = tapAbove(300.0)
        controller.onGroundTap(tap)

        controller.moveTo(tap, TapToWalkMove.TELEPORT)

        assertFalse(controller.state.value is TapToWalkState.Walking)
        verify(exactly = 1) { overlay.dismiss() }
    }

    @Test
    fun onGroundTap_oneMove_dismissesTheOverlay() {
        controller.state.value = TapToWalkState.Shown(overlay)
        movesFlow.value = setOf(TapToWalkMove.WALK)

        controller.onGroundTap(tapAbove(300.0))

        verify(exactly = 1) { overlay.dismiss() }
    }
}
