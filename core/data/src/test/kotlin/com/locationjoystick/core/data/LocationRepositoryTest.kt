package com.locationjoystick.core.data

import app.cash.turbine.test
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.model.ActiveMode
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.MockLocationState
import com.locationjoystick.core.model.MockMode
import com.locationjoystick.core.model.MovementState
import com.locationjoystick.core.model.RouteEndReason
import com.locationjoystick.core.model.RouteProgress
import com.locationjoystick.core.model.isPaused
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LocationRepositoryTest {
    private val repository = LocationRepository()

    @Test
    fun `only movement and markSeen stamp the last step the game saw`() {
        // Teleports, idle taps and the Start position write the position without a step.
        repository.setPositionInternal(LatLng(1.0, 1.0))
        repository.updatePosition(2.0, 2.0)
        repository.updatePosition(LatLng(3.0, 3.0))
        repository.sendSpoofingEvent(SpoofingEvent.START)
        assertEquals(0L, repository.lastMovedAtMs)

        repository.markSeen()
        val seen = repository.lastMovedAtMs
        assertTrue(seen > 0L)
        assertEquals(LatLng(3.0, 3.0), repository.currentPosition.value)

        repository.moveTo(LatLng(4.0, 4.0))
        assertTrue(repository.lastMovedAtMs >= seen)
        assertEquals(LatLng(4.0, 4.0), repository.currentPosition.value)
    }

    @Test
    fun `setPositionInternal emits new position via observePosition`() =
        runTest {
            val position = LatLng(10.0, 20.0)

            repository.observePosition().test {
                // consume initial null emission
                awaitItem()

                repository.setPositionInternal(position)

                assertEquals(position, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setPositionInternal preserves exact coordinates`() =
        runTest {
            val position = LatLng(48.8566, 2.3522)

            repository.observePosition().test {
                awaitItem() // initial
                repository.setPositionInternal(position)
                val emitted = awaitItem()
                org.junit.Assert.assertNotNull(emitted)

                assertEquals(position.latitude, emitted!!.latitude, 0.00001)
                assertEquals(position.longitude, emitted.longitude, 0.00001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setPositionInternal multiple updates emit all values`() =
        runTest {
            val pos1 = LatLng(0.0, 0.0)
            val pos2 = LatLng(1.0, 1.0)
            val pos3 = LatLng(2.0, 2.0)

            repository.observePosition().test {
                awaitItem() // initial
                repository.setPositionInternal(pos1)
                assertEquals(pos1, awaitItem())

                repository.setPositionInternal(pos2)
                assertEquals(pos2, awaitItem())

                repository.setPositionInternal(pos3)
                assertEquals(pos3, awaitItem())

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setPositionInternal different positions are distinct`() =
        runTest {
            val pos1 = LatLng(0.0, 0.0)
            val pos2 = LatLng(0.00001, 0.0) // ~1.1m away

            repository.observePosition().test {
                awaitItem()
                repository.setPositionInternal(pos1)
                val first = awaitItem()

                repository.setPositionInternal(pos2)
                val second = awaitItem()

                assertEquals(first, pos1)
                assertEquals(second, pos2)
                assertTrue("should be different positions", first != second)
                cancelAndIgnoreRemainingEvents()
            }
        }

    // setBearingInternal

    @Test
    fun `setBearingInternal emits new bearing via currentBearing`() =
        runTest {
            repository.currentBearing.test {
                assertNull(awaitItem())

                repository.setBearingInternal(90.0f)

                assertEquals(90.0f, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setSpeedInternal emits new speed via currentSpeedMps`() =
        runTest {
            repository.currentSpeedMps.test {
                assertNull(awaitItem())

                repository.setSpeedInternal(1.4f)

                assertEquals(1.4f, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // setReportedSpeed

    @Test
    fun `setReportedSpeed emits new speed via reportedSpeedMps`() =
        runTest {
            repository.reportedSpeedMps.test {
                assertNull(awaitItem())

                repository.setReportedSpeed(2.5f)

                assertEquals(2.5f, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `STOP event zeroes reportedSpeedMps`() {
        repository.setReportedSpeed(2f)

        repository.sendSpoofingEvent(SpoofingEvent.STOP)

        assertEquals(0f, repository.reportedSpeedMps.value)
    }

    @Test
    fun `START keeps the odometer and STOP zeroes it`() {
        repository.sendSpoofingEvent(SpoofingEvent.START)
        repository.addOdometer(5.0)
        repository.sendSpoofingEvent(SpoofingEvent.START)
        assertEquals(5.0, repository.odometerMeters.value, 0.0)

        repository.sendSpoofingEvent(SpoofingEvent.STOP)
        assertEquals(0.0, repository.odometerMeters.value, 0.0)
    }

    // setReportedAltitude

    @Test
    fun `setReportedAltitude emits new altitude via reportedAltitudeMeters`() =
        runTest {
            repository.reportedAltitudeMeters.test {
                assertNull(awaitItem())

                repository.setReportedAltitude(123.4)

                assertEquals(123.4, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // updatePosition

    @Test
    fun `updatePosition with lat and lon sets position`() =
        runTest {
            repository.observePosition().test {
                awaitItem() // initial null
                repository.updatePosition(48.8566, 2.3522)
                val emitted = awaitItem()
                assertNotNull(emitted)
                assertEquals(48.8566, emitted!!.latitude, 0.00001)
                assertEquals(2.3522, emitted.longitude, 0.00001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `updatePosition with LatLng sets position`() =
        runTest {
            val pos = LatLng(51.5, -0.1)
            repository.observePosition().test {
                awaitItem()
                repository.updatePosition(pos)
                assertEquals(pos, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // startSpoofing

    @Test
    fun `startSpoofing with null position sets default`() =
        runTest {
            repository.observeState().test {
                assertEquals(MockLocationState.IDLE, awaitItem())

                repository.sendSpoofingEvent(SpoofingEvent.START)

                assertEquals(MockLocationState.RUNNING, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `startSpoofing with null position sets default coordinates`() =
        runTest {
            repository.observePosition().test {
                awaitItem() // initial null

                repository.sendSpoofingEvent(SpoofingEvent.START)

                val pos = awaitItem()
                assertNotNull(pos)
                assertEquals(AppConstants.MapConstants.DEFAULT_LAT, pos!!.latitude, 0.00001)
                assertEquals(AppConstants.MapConstants.DEFAULT_LON, pos.longitude, 0.00001)
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `startSpoofing with existing position does not overwrite`() =
        runTest {
            val existing = LatLng(10.0, 20.0)
            repository.setPositionInternal(existing)

            repository.observePosition().test {
                assertEquals(existing, awaitItem())

                repository.sendSpoofingEvent(SpoofingEvent.START)

                // Position should remain unchanged (no new emission since position wasn't modified)
                // Just verify the current value is still the existing position
                assertEquals(existing, repository.currentPosition.value)
                cancelAndIgnoreRemainingEvents()
            }
        }

    // stopSpoofing

    @Test
    fun `stopSpoofing sets state to IDLE`() =
        runTest {
            repository.sendSpoofingEvent(SpoofingEvent.START)

            repository.observeState().test {
                assertEquals(MockLocationState.RUNNING, awaitItem())

                repository.sendSpoofingEvent(SpoofingEvent.STOP)

                assertEquals(MockLocationState.IDLE, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `stopSpoofing is idempotent when called multiple times`() =
        runTest {
            repository.sendSpoofingEvent(SpoofingEvent.START)

            // Double-call mirrors the onDestroy + onComplete race fixed in MockLocationService.
            repository.sendSpoofingEvent(SpoofingEvent.STOP)
            repository.sendSpoofingEvent(SpoofingEvent.STOP)

            assertEquals(MockLocationState.IDLE, repository.mockLocationState.value)
        }

    @Test
    fun `stopSpoofing can be called without a coroutine scope`() {
        // Regression guard: stopSpoofing must NOT be suspend. If re-added as suspend,
        // the serviceScope.cancel race in MockLocationService.onDestroy() leaves
        // mockLocationState stuck at RUNNING after service destruction.
        val repo = LocationRepository()
        repo.sendSpoofingEvent(SpoofingEvent.STOP) // direct synchronous call — would not compile if suspend
        assertEquals(MockLocationState.IDLE, repo.mockLocationState.value)
    }

    // pauseReplay

    @Test
    fun `pauseReplay in a running replay emits PAUSED and Paused`() =
        runTest {
            repository.setMockMode(MockMode.ROUTE_REPLAY)
            repository.sendSpoofingEvent(SpoofingEvent.START)

            repository.observeState().test {
                assertEquals(MockLocationState.RUNNING, awaitItem())

                repository.pauseReplay()

                assertEquals(MockLocationState.PAUSED, awaitItem())
                assertEquals(MovementState.Paused(ActiveMode.ROUTE_REPLAY), repository.currentMovement())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `pauseReplay during a replay fetch holds the pause`() {
        repository.sendSpoofingEvent(SpoofingEvent.START)
        repository.beginRoadRouteFetch()

        repository.pauseReplay()

        assertEquals(MovementState.PausePending(MockMode.TELEPORT, ActiveMode.ROUTE_REPLAY), repository.currentMovement())
        assertEquals(MockLocationState.PAUSED, repository.mockLocationState.value)
    }

    @Test
    fun `a second pauseReplay changes nothing`() {
        repository.setMockMode(MockMode.ROUTE_REPLAY)
        repository.sendSpoofingEvent(SpoofingEvent.START)
        repository.pauseReplay()

        repository.pauseReplay()

        assertEquals(MovementState.Paused(ActiveMode.ROUTE_REPLAY), repository.currentMovement())
    }

    @Test
    fun `pauseReplay with no replay or replay fetch is rejected`() {
        repository.sendSpoofingEvent(SpoofingEvent.START)

        repository.pauseReplay()

        assertEquals(MovementState.Manual(MockMode.TELEPORT), repository.currentMovement())
        assertEquals(MockLocationState.RUNNING, repository.mockLocationState.value)
    }

    @Test
    fun `a paused replay keeps the state IDLE while spoofing is stopped`() {
        repository.setMockMode(MockMode.ROUTE_REPLAY)
        repository.pauseReplay()

        assertEquals(MovementState.Paused(ActiveMode.ROUTE_REPLAY), repository.currentMovement())
        assertEquals(MockLocationState.IDLE, repository.mockLocationState.value)
    }

    @Test
    fun `stopSpoofing clears a replay pause`() {
        repository.setMockMode(MockMode.ROUTE_REPLAY)
        repository.sendSpoofingEvent(SpoofingEvent.START)
        repository.pauseReplay()

        repository.sendSpoofingEvent(SpoofingEvent.STOP)
        repository.sendSpoofingEvent(SpoofingEvent.START)

        assertEquals(MovementState.Running(ActiveMode.ROUTE_REPLAY), repository.currentMovement())
        assertEquals(MockLocationState.RUNNING, repository.mockLocationState.value)
    }

    @Test
    fun `failing spoofing clears a pending replay pause`() {
        repository.sendSpoofingEvent(SpoofingEvent.START)
        repository.beginRoadRouteFetch()
        repository.pauseReplay()

        repository.sendSpoofingEvent(SpoofingEvent.FAIL)

        assertEquals(MovementState.Manual(MockMode.TELEPORT), repository.currentMovement())
    }

    @Test
    fun `START sets the default position when none is set`() {
        assertTrue(repository.sendSpoofingEvent(SpoofingEvent.START))

        assertEquals(
            LatLng(AppConstants.MapConstants.DEFAULT_LAT, AppConstants.MapConstants.DEFAULT_LON),
            repository.currentPosition.value,
        )
    }

    @Test
    fun `STOP zeroes the reported speed`() {
        repository.setReportedSpeed(3f)

        repository.sendSpoofingEvent(SpoofingEvent.STOP)

        assertEquals(0f, repository.reportedSpeedMps.value)
    }

    // sendSpoofingEvent FAIL

    @Test
    fun `reportError sets state to ERROR`() =
        runTest {
            repository.sendSpoofingEvent(SpoofingEvent.START)

            repository.observeState().test {
                assertEquals(MockLocationState.RUNNING, awaitItem())

                repository.sendSpoofingEvent(SpoofingEvent.FAIL)

                assertEquals(MockLocationState.ERROR, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // setWalkTarget

    @Test
    fun `setWalkTarget emits walk target`() =
        runTest {
            val target = LatLng(48.8566, 2.3522)

            repository.walkTarget.test {
                assertNull(awaitItem())

                repository.setWalkTarget(target)

                assertEquals(target, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setWalkTarget with null clears walk target and resets pause`() =
        runTest {
            val target = LatLng(48.8566, 2.3522)
            repository.setWalkTarget(target)
            repository.pauseMovement()

            repository.setWalkTarget(null)

            assertNull(repository.walkTarget.value)
            assertEquals(MovementState.Manual(MockMode.TELEPORT), repository.currentMovement())
        }

    // movement transitions

    @Test
    fun `pauseMovement pauses walk and roam`() {
        listOf(MockMode.WALK_TO, MockMode.ROAMING).forEach {
            repository.setMockMode(it)
            repository.pauseMovement()
            assertEquals(MovementState.Paused(ActiveMode.valueOf(it.name)), repository.currentMovement())
        }
    }

    @Test
    fun `resumeMovement resumes a paused walk and roam`() {
        listOf(MockMode.WALK_TO, MockMode.ROAMING).forEach {
            repository.setMockMode(it)
            repository.pauseMovement()
            repository.resumeMovement()
            assertEquals(MovementState.Running(ActiveMode.valueOf(it.name)), repository.currentMovement())
        }
    }

    @Test
    fun `pauseMovement is rejected in manual modes and leaves state unchanged`() {
        listOf(MockMode.TELEPORT, MockMode.JOYSTICK, MockMode.FOLLOWER).forEach {
            repository.setMockMode(it)
            repository.pauseMovement()
            assertEquals(MovementState.Manual(it), repository.currentMovement())
        }
    }

    @Test
    fun `pauseMovement pauses route replay`() {
        repository.setMockMode(MockMode.ROUTE_REPLAY)
        repository.pauseMovement()
        assertEquals(MovementState.Paused(ActiveMode.ROUTE_REPLAY), repository.currentMovement())
    }

    @Test
    fun `resumeMovement is rejected when not paused`() {
        repository.setMockMode(MockMode.WALK_TO)
        repository.resumeMovement()
        assertEquals(MovementState.Running(ActiveMode.WALK_TO), repository.currentMovement())
    }

    @Test
    fun `setMockMode resets pause`() {
        repository.setMockMode(MockMode.ROAMING)
        repository.pauseMovement()
        repository.setMockMode(MockMode.ROAMING)
        assertEquals(MovementState.Running(ActiveMode.ROAMING), repository.currentMovement())
    }

    @Test
    fun `entering replay again resets its pause`() =
        runTest {
            repository.setMockMode(MockMode.ROUTE_REPLAY)
            repository.sendSpoofingEvent(SpoofingEvent.START)
            repository.pauseReplay()
            assertEquals(MovementState.Paused(ActiveMode.ROUTE_REPLAY), repository.movement.first())

            repository.setMockMode(MockMode.ROUTE_REPLAY)
            assertEquals(MovementState.Running(ActiveMode.ROUTE_REPLAY), repository.movement.first())
            assertEquals(MockLocationState.RUNNING, repository.mockLocationState.value)
        }

    // setMockMode

    @Test
    fun `setMockMode emits current mode`() =
        runTest {
            repository.currentMode.test {
                // Initial value is TELEPORT
                assertEquals(MockMode.TELEPORT, awaitItem())

                repository.setMockMode(MockMode.JOYSTICK)

                assertEquals(MockMode.JOYSTICK, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setMockMode route replay mode`() =
        runTest {
            repository.setMockMode(MockMode.ROUTE_REPLAY)

            repository.currentMode.test {
                assertEquals(MockMode.ROUTE_REPLAY, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setMockMode roaming mode`() =
        runTest {
            repository.setMockMode(MockMode.ROAMING)

            repository.currentMode.test {
                assertEquals(MockMode.ROAMING, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // setActiveRouteId

    @Test
    fun `a walk that starts over a replay ends the route as replaced`() {
        repository.beginRoute("route-123", isLooping = false)

        repository.setWalkTarget(LatLng(1.0, 2.0))

        assertEquals(
            RouteEndReason.REPLACED,
            repository.routeStatus.value.lastEnd
                ?.reason,
        )
    }

    @Test
    fun `setActiveRouteId emits route id`() =
        runTest {
            repository.activeRouteId.test {
                assertNull(awaitItem())

                repository.setActiveRouteId("route-123")

                assertEquals("route-123", awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setActiveRouteId with null clears route id`() =
        runTest {
            repository.setActiveRouteId("route-123")

            repository.activeRouteId.test {
                assertEquals("route-123", awaitItem())

                repository.setActiveRouteId(null)

                assertNull(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // setIsReplayBackward

    @Test
    fun `setIsReplayBackward emits backward state`() =
        runTest {
            repository.isReplayBackward.test {
                assertEquals(false, awaitItem())

                repository.setIsReplayBackward(true)

                assertEquals(true, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // setRouteWaypoints

    @Test
    fun `setRouteWaypoints emits waypoints`() =
        runTest {
            val waypoints = listOf(LatLng(0.0, 0.0), LatLng(1.0, 1.0))

            repository.routeWaypoints.test {
                assertNull(awaitItem())

                repository.setRouteWaypoints(waypoints)

                assertEquals(waypoints, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setRouteWaypoints with null clears waypoints`() =
        runTest {
            val waypoints = listOf(LatLng(0.0, 0.0))
            repository.setRouteWaypoints(waypoints)

            repository.routeWaypoints.test {
                assertEquals(waypoints, awaitItem())

                repository.setRouteWaypoints(null)

                assertNull(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // setRouteProgress

    @Test
    fun `setRouteProgress emits progress`() =
        runTest {
            val progress = RouteProgress(current = 2, total = 10)

            repository.routeProgress.test {
                assertNull(awaitItem())

                repository.setRouteProgress(progress)

                assertEquals(progress, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setRouteProgress with null clears progress`() =
        runTest {
            repository.setRouteProgress(RouteProgress(1, 5))

            repository.routeProgress.test {
                assertEquals(RouteProgress(1, 5), awaitItem())

                repository.setRouteProgress(null)

                assertNull(awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    // observeState

    @Test
    fun `observeState emits initial IDLE state`() =
        runTest {
            repository.observeState().test {
                assertEquals(MockLocationState.IDLE, awaitItem())
                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `observeState emits all state transitions`() =
        runTest {
            repository.observeState().test {
                assertEquals(MockLocationState.IDLE, awaitItem())

                repository.sendSpoofingEvent(SpoofingEvent.START)
                assertEquals(MockLocationState.RUNNING, awaitItem())

                repository.setMockMode(MockMode.ROUTE_REPLAY)
                repository.pauseReplay()
                assertEquals(MockLocationState.PAUSED, awaitItem())

                repository.setMockMode(MockMode.ROUTE_REPLAY)
                assertEquals(MockLocationState.RUNNING, awaitItem())

                repository.sendSpoofingEvent(SpoofingEvent.FAIL)
                assertEquals(MockLocationState.ERROR, awaitItem())

                repository.sendSpoofingEvent(SpoofingEvent.STOP)
                assertEquals(MockLocationState.IDLE, awaitItem())

                cancelAndIgnoreRemainingEvents()
            }
        }

    @Test
    fun `setWalkTarget non-null sets mode to WALK_TO`() =
        runTest {
            repository.setWalkTarget(LatLng(48.0, 2.0))
            assertEquals(MockMode.WALK_TO, repository.currentMode.value)
        }

    @Test
    fun `setWalkTarget null resets mode to TELEPORT and clears pause`() =
        runTest {
            repository.setWalkTarget(LatLng(1.0, 2.0))
            repository.pauseMovement()
            repository.setWalkTarget(null)
            assertEquals(MockMode.TELEPORT, repository.currentMode.value)
            assertFalse(repository.currentMovement().isPaused)
        }

    @Test
    fun `setWalkTarget null does not clobber non-WALK_TO mode`() =
        runTest {
            // Simulate: route replay was started and somehow walkTarget is being cleared
            repository.setMockMode(MockMode.ROUTE_REPLAY)
            // Clearing a null target that was never set should not change mode
            repository.setWalkTarget(null)
            assertEquals(MockMode.ROUTE_REPLAY, repository.currentMode.value)
        }

    @Test
    fun `beginRoadRouteFetch moves idle to fetching and end returns to idle`() {
        assertEquals(RoadRouteFetch.Idle, repository.roadRouteFetch.value)
        repository.beginRoadRouteFetch()
        assertEquals(RoadRouteFetch.ReplayFetch, repository.roadRouteFetch.value)
        assertTrue(repository.isRoadRouteFetchInFlight.value)
        repository.endRoadRouteFetch()
        assertEquals(RoadRouteFetch.Idle, repository.roadRouteFetch.value)
        assertFalse(repository.isRoadRouteFetchInFlight.value)
    }

    @Test
    fun `cancelWalkRoadRouteFetch cancels the walk job and goes idle`() {
        val job = Job()
        repository.beginRoadRouteFetch(job)
        assertEquals(RoadRouteFetch.WalkFetch(job), repository.roadRouteFetch.value)
        repository.cancelWalkRoadRouteFetch()
        assertTrue(job.isCancelled)
        assertEquals(RoadRouteFetch.Idle, repository.roadRouteFetch.value)
    }

    @Test
    fun `cancelWalkRoadRouteFetch is rejected for a replay fetch`() {
        repository.beginRoadRouteFetch()
        repository.cancelWalkRoadRouteFetch()
        assertEquals(RoadRouteFetch.ReplayFetch, repository.roadRouteFetch.value)
    }

    @Test
    fun `endRoadRouteFetch keeps a fetch owned by another job`() {
        val job = Job()
        repository.beginRoadRouteFetch(job)
        repository.endRoadRouteFetch()
        assertEquals(RoadRouteFetch.WalkFetch(job), repository.roadRouteFetch.value)
        repository.endRoadRouteFetch(job)
        assertEquals(RoadRouteFetch.Idle, repository.roadRouteFetch.value)
    }

    @Test
    fun `endRoadRouteFetch with a job keeps a replay fetch`() {
        repository.beginRoadRouteFetch()
        repository.endRoadRouteFetch(Job())
        assertEquals(RoadRouteFetch.ReplayFetch, repository.roadRouteFetch.value)
    }

    @Test
    fun `pauseWalkFetch and resumeWalkFetch toggle the held pause`() {
        val job = Job()
        repository.beginRoadRouteFetch(job)
        assertFalse(repository.currentMovement().isPaused(MockMode.WALK_TO))

        assertTrue(repository.pauseWalkFetch())
        assertEquals(MovementState.PausePending(MockMode.TELEPORT, ActiveMode.WALK_TO), repository.currentMovement())
        assertTrue(repository.currentMovement().isPaused(MockMode.WALK_TO))

        assertTrue(repository.resumeWalkFetch())
        assertEquals(MovementState.Manual(MockMode.TELEPORT), repository.currentMovement())
        assertFalse(repository.currentMovement().isPaused(MockMode.WALK_TO))
    }

    @Test
    fun `a held walk pause becomes Paused when the walk starts`() {
        repository.beginRoadRouteFetch(Job())
        repository.pauseWalkFetch()

        repository.setMockMode(MockMode.WALK_TO)

        assertEquals(MovementState.Paused(ActiveMode.WALK_TO), repository.currentMovement())
    }

    @Test
    fun `cancelWalkRoadRouteFetch clears a held walk pause`() {
        repository.beginRoadRouteFetch(Job())
        repository.pauseWalkFetch()

        repository.cancelWalkRoadRouteFetch()

        assertEquals(MovementState.Manual(MockMode.TELEPORT), repository.currentMovement())
    }

    @Test
    fun `endRoadRouteFetch clears a held pause for that fetch`() {
        val job = Job()
        repository.beginRoadRouteFetch(job)
        repository.pauseWalkFetch()

        repository.endRoadRouteFetch(job)

        assertEquals(MovementState.Manual(MockMode.TELEPORT), repository.currentMovement())
    }

    @Test
    fun `walk fetch pause is rejected from idle and replay fetch`() {
        assertFalse(repository.pauseWalkFetch())
        assertEquals(RoadRouteFetch.Idle, repository.roadRouteFetch.value)
        repository.beginRoadRouteFetch()
        assertFalse(repository.pauseWalkFetch())
        assertFalse(repository.resumeWalkFetch())
        assertEquals(RoadRouteFetch.ReplayFetch, repository.roadRouteFetch.value)
    }

    @Test
    fun `pausing twice is rejected and ending the fetch clears the held pause`() {
        val job = Job()
        repository.beginRoadRouteFetch(job)
        repository.pauseWalkFetch()
        assertFalse(repository.pauseWalkFetch())
        repository.endRoadRouteFetch(job)
        assertFalse(repository.currentMovement().isPaused(MockMode.WALK_TO))
    }
}
