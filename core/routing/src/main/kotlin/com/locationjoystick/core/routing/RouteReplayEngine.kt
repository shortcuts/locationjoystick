package com.locationjoystick.core.routing

import android.util.Log
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.common.util.hopLingerDurationMs
import com.locationjoystick.core.common.util.remainingPathMeters
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.RouteProgress
import com.locationjoystick.core.model.computeRouteProgress
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.concurrent.atomic.AtomicReference
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.coroutineContext

private const val TAG = "RouteReplayEngine"

/**
 * Engine for replaying pre-recorded routes.
 *
 * Interpolates between waypoints at a given speed, supporting:
 * - Forward and backward playback
 * - Looping (restarts at the first waypoint, or walks back along the route when bouncing)
 * - Pause/resume
 * - Dynamic waypoint appending (for recording)
 *
 * Usage:
 * ```
 * routeReplayEngine.start(
 *     waypoints = listOf(LatLng(...), LatLng(...), ...),
 *     speedMs = 1.5,
 *     isLooping = true,
 *     onPositionUpdate = { pos -> /* called each tick */ },
 *     onComplete = { /* called when route ends */ }
 * )
 * ```
 *
 * The engine maintains state for pause/resume support — call [stop] to fully reset.
 * Only one replay can be active at a time.
 */
@Singleton
class RouteReplayEngine
    @Inject
    constructor(
        private val routeInterpolator: RouteInterpolator,
    ) : AutoCloseable,
        RouteReplayer {
        private val jobController = ReplayJobController(TAG)

        /**
         * One atomic reference so appendWaypoint's read-modify-write cannot tear against the
         * replay coroutine on another thread — @Volatile alone would not prevent that.
         */
        private val state = AtomicReference<ReplayState>(ReplayState.Idle)

        /** Whether looping is enabled. */
        @Volatile private var isLooping: Boolean = false

        /** Whether the end of a loop turns around instead of restarting at the first waypoint. */
        @Volatile private var bounceAtEnds: Boolean = false

        /**
         * Indices into the (possibly road-expanded) waypoint list that correspond to the
         * route's real, named stops. Defaults to the identity list (every index is a
         * boundary) when [start] receives no explicit list, matching the pre-existing
         * behavior. Used by [jumpToNextWaypoint]/[jumpToPreviousWaypoint] so Follow-roads
         * expansion never changes which stop "next/previous waypoint" jumps to.
         */
        @Volatile private var boundaryIndices: List<Int> = emptyList()

        /**
         * When true, hop to each named-stop / planting-ring boundary instead of interpolating
         * the connector. Planting still walks each circle; the hop is the skip-to-next-stop.
         */
        @Volatile private var teleportBetweenWaypoints: Boolean = false

        @Volatile private var teleportBetweenDelaySeconds: Int =
            AppConstants.RouteConstants.TELEPORT_BETWEEN_DEFAULT_DELAY_SECONDS

        private fun transition(next: (ReplayState) -> ReplayState?) {
            state.updateAndGet { current -> next(current) ?: current.also { Log.w(TAG, "ignored transition from $it") } }
        }

        /**
         * Starts a new route replay from the first waypoint.
         *
         * @param waypoints List of waypoints in order
         * @param speedMs Movement speed in meters per second
         * @param isLooping Whether to loop back to start when reaching end
         * @param onPositionUpdate Callback invoked each tick with new position
         * @param onComplete Callback invoked when replay finishes or stops
         * @param boundaryIndices Indices of the route's real named stops within [waypoints].
         *   Defaults to every index (identity) when null — the pre-existing behavior for
         *   callers that never expand the waypoint list.
         * @param teleportBetweenWaypoints When true, hop to each named-stop / next-ring
         *   boundary instead of walking the connector. Forced off by hide-teleport at start.
         * @param teleportBetweenDelaySeconds Seconds to linger at each hopped stop (default 8).
         * @param bounceAtEnds When true and [isLooping], walk back along the route at each end
         *   instead of restarting at the first waypoint.
         */
        fun start(
            waypoints: List<LatLng>,
            speedMs: Double,
            isLooping: Boolean = false,
            onPositionUpdate: (LatLng) -> Unit,
            onComplete: () -> Unit,
            boundaryIndices: List<Int>? = null,
            teleportBetweenWaypoints: Boolean = false,
            teleportBetweenDelaySeconds: Int = AppConstants.RouteConstants.TELEPORT_BETWEEN_DEFAULT_DELAY_SECONDS,
            bounceAtEnds: Boolean = false,
        ) {
            this.isLooping = isLooping
            this.bounceAtEnds = isLooping && bounceAtEnds
            this.boundaryIndices = boundaryIndices ?: waypoints.indices.toList()
            this.teleportBetweenWaypoints = teleportBetweenWaypoints
            this.teleportBetweenDelaySeconds = teleportBetweenDelaySeconds
            state.set(
                ReplayState.Playing(
                    ReplaySnapshot(
                        position = waypoints.firstOrNull(),
                        waypoints = waypoints,
                        speedMs = speedMs,
                        lingerBeforeNextHop = teleportBetweenWaypoints,
                    ),
                ),
            )
            launchReplay(onPositionUpdate, onComplete)
            Log.i(
                TAG,
                "Replay started: ${waypoints.size} waypoints at ${speedMs}m/s " +
                    "looping=$isLooping teleportBetween=$teleportBetweenWaypoints " +
                    "delay=${this.teleportBetweenDelaySeconds}s",
            )
        }

        /**
         * Resumes a previously paused replay from the saved position.
         * Use [pause] to pause, then call resume to continue.
         *
         * @param onPositionUpdate Callback invoked each tick with new position
         * @param onComplete Callback invoked when replay finishes
         * @param resumeFrom Position to walk from, when the user moved it while paused
         */
        override fun resume(
            onPositionUpdate: (LatLng) -> Unit,
            onComplete: () -> Unit,
            resumeFrom: LatLng?,
        ) {
            transition { it.resumed(resumeFrom) }
            launchReplay(onPositionUpdate, onComplete)
            Log.i(TAG, "Replay resumed at index ${state.get().snapshot.waypointIndex}")
        }

        /**
         * Pauses the current replay. Call [resume] to continue from current position.
         * State is saved internally for resume.
         */
        override fun pause() {
            jobController.cancel()
            transition { it.paused() }
            Log.i(TAG, "Replay paused at index ${state.get().snapshot.waypointIndex}")
        }

        /**
         * Stops the replay and clears all state.
         * Use this to fully reset after pause or to cancel a running replay.
         */
        override suspend fun stop() {
            jobController.cancelAndJoinActive()
            state.set(ReplayState.Idle)
            bounceAtEnds = false
            boundaryIndices = emptyList()
            teleportBetweenWaypoints = false
            teleportBetweenDelaySeconds = AppConstants.RouteConstants.TELEPORT_BETWEEN_DEFAULT_DELAY_SECONDS
            Log.i(TAG, "Replay stopped")
        }

        /**
         * Updates the speed used by the active (or next-resumed) replay. Takes effect on the
         * next tick — no restart needed.
         * @param speedMs New movement speed in meters per second
         */
        override fun updateSpeed(speedMs: Double): Float {
            state.updateAndGet { it.edited { snapshot -> snapshot.copy(speedMs = speedMs) } ?: it }
            return speedMs.toFloat()
        }

        /** Named-stop progress for the active replay, or null when no replay is loaded. */
        override fun currentProgress(): RouteProgress? {
            val snapshot = state.get().snapshot
            return computeRouteProgress(snapshot.waypointIndex, boundaryIndices)?.let {
                // The return leg counts down from the last stop, so the chip keeps the route's own numbers.
                if (snapshot.legReversed) RouteProgress(it.total + 1 - it.current, it.total) else it
            }
        }

        override fun remainingMeters(): Double? {
            val snapshot = state.get().snapshot
            val position = snapshot.position ?: return null
            if (snapshot.waypoints.isEmpty()) return null
            return remainingPathMeters(position, snapshot.waypoints, snapshot.waypointIndex)
        }

        /**
         * Whether the active replay hops between stops instead of interpolating (planting's
         * teleport-between-waypoints mode). Used by [ReplayOrchestrator.handleResume] to decide
         * whether a plain Resume should snap to the next stop or continue the paused walk.
         */
        fun isTeleportBetweenWaypointsActive(): Boolean = teleportBetweenWaypoints

        /**
         * Appends a waypoint to the current replay (used for recording).
         * @param pos Position to append
         * @param isStop Whether [pos] counts as a stop in [currentProgress]
         */
        fun appendWaypoint(
            pos: LatLng,
            isStop: Boolean = true,
        ) {
            transition { it.edited { snapshot -> snapshot.copy(waypoints = snapshot.waypoints + pos) } }
            if (isStop && state.get() != ReplayState.Idle) {
                boundaryIndices = boundaryIndices + (
                    state
                        .get()
                        .snapshot.waypoints.size - 1
                )
            }
            Log.i(TAG, "Waypoint appended; total=${state.get().snapshot.waypoints.size}")
        }

        /**
         * Jumps directly to waypoint [target] (clamped to the valid range), teleporting there.
         * If the replay was actively running (not paused), resumes interpolation toward the
         * following waypoint from the new position; if paused, only the resume state updates.
         *
         * Pauses first, so a tick still settling cannot overwrite the jump target.
         *
         * @return The waypoint jumped to, or null if no replay is active.
         */
        private fun jumpToWaypoint(
            target: Int,
            onPositionUpdate: (LatLng) -> Unit,
            onComplete: () -> Unit,
        ): LatLng? {
            val waypoints = state.get().snapshot.waypoints
            if (waypoints.isEmpty()) return null
            val clamped = target.coerceIn(0, waypoints.size - 1)
            val wasRunning = state.get().isPlaying
            jobController.cancel()
            state.updateAndGet { it.paused() ?: it }
            state.updateAndGet {
                it.edited { snapshot ->
                    snapshot.copy(
                        position = waypoints[clamped],
                        waypointIndex = clamped + 1,
                        lingerBeforeNextHop = teleportBetweenWaypoints,
                    )
                } ?: it
            }
            if (wasRunning) {
                state.updateAndGet { it.resumed(null) ?: it }
                launchReplay(onPositionUpdate, onComplete)
            }
            Log.i(TAG, "Jumped to waypoint $clamped")
            return waypoints[clamped]
        }

        /** Reverses the saved route in place so the interpolator keeps walking forward from the current end. */
        private fun turnAround() {
            val size =
                state
                    .get()
                    .snapshot.waypoints.size
            state.updateAndGet {
                it.edited { snapshot ->
                    snapshot.copy(waypoints = snapshot.waypoints.reversed(), legReversed = !snapshot.legReversed, waypointIndex = 1)
                } ?: it
            }
            boundaryIndices = boundaryIndices.map { size - 1 - it }.reversed()
        }

        /** Jumps to the waypoint currently being walked toward (index unchanged if already at the last one). */
        override fun jumpToNextWaypoint(
            onPositionUpdate: (LatLng) -> Unit,
            onComplete: () -> Unit,
        ): LatLng? =
            jumpToWaypoint(nextBoundaryAtOrAfter(boundaryIndices, state.get().snapshot.waypointIndex), onPositionUpdate, onComplete)

        /** Jumps to the waypoint before the one last departed from (index unchanged if already at the first one). */
        override fun jumpToPreviousWaypoint(
            onPositionUpdate: (LatLng) -> Unit,
            onComplete: () -> Unit,
        ): LatLng? {
            // The saved index targets the waypoint ahead; step back once to the one just
            // departed, then once more to the one before that.
            val lastDeparted = previousBoundaryBefore(boundaryIndices, state.get().snapshot.waypointIndex)
            return jumpToWaypoint(previousBoundaryBefore(boundaryIndices, lastDeparted), onPositionUpdate, onComplete)
        }

        /**
         * Cancels any active replay job. Call from service onDestroy to stop movement
         * without destroying the scope — the engine is a @Singleton and must remain
         * usable after the service is recreated.
         */
        fun cancelActiveReplay() {
            jobController.cancelActiveReplay()
        }

        /**
         * Releases the engine scope permanently. Only call when the engine will truly
         * never be reused (i.e. process teardown). Do NOT call from service onDestroy
         * since the engine is a @Singleton that outlives any single service instance.
         */
        override fun close() {
            jobController.close()
        }

        private fun launchReplay(
            onPositionUpdate: (LatLng) -> Unit,
            onComplete: () -> Unit,
        ) {
            val saved = state.get().snapshot
            if (saved.waypoints.size < 2) {
                jobController.cancel()
                state.updateAndGet { it.paused() ?: it }
                onComplete()
                return
            }
            var position = saved.position ?: saved.waypoints.first()
            var index = saved.waypointIndex

            jobController.launch {
                while (isActive) {
                    val current = state.get().snapshot
                    val waypoints = current.waypoints
                    val boundaries = boundaryIndices
                    if (current.lingerBeforeNextHop) {
                        state.updateAndGet { it.edited { snapshot -> snapshot.copy(lingerBeforeNextHop = false) } ?: it }
                        lingerAfterHop(position, onPositionUpdate)
                        if (!isActive) return@launch
                        continue
                    }
                    if (shouldTeleportToTargetWaypoint(teleportBetweenWaypoints, index, boundaries) &&
                        index in waypoints.indices
                    ) {
                        position = waypoints[index]
                        index += 1
                        saveProgress(position, index)
                        try {
                            onPositionUpdate(position)
                        } catch (e: Exception) {
                            Log.e(TAG, "onPositionUpdate failed", e)
                        }
                        lingerAfterHop(position, onPositionUpdate)
                        if (index >= waypoints.size) {
                            if (bounceAtEnds) {
                                turnAround()
                                index = 1
                            } else if (isLooping) {
                                position = waypoints.first()
                                index = 1
                                saveProgress(position, index)
                                try {
                                    onPositionUpdate(position)
                                } catch (e: Exception) {
                                    Log.e(TAG, "onPositionUpdate failed", e)
                                }
                                lingerAfterHop(position, onPositionUpdate)
                            } else {
                                state.updateAndGet { it.paused() ?: it }
                                if (isActive) {
                                    try {
                                        onComplete()
                                    } catch (e: Exception) {
                                        Log.e(TAG, "onComplete failed", e)
                                    }
                                }
                                break
                            }
                        }
                        continue
                    }
                    val result =
                        snapCarryIfCrossingBoundary(
                            routeInterpolator.interpolateAlongRoute(
                                waypoints = waypoints,
                                currentPosition = position,
                                currentWaypointIndex = index.coerceAtMost(waypoints.size - 1),
                                speedMs = current.speedMs,
                                deltaTimeMs = AppConstants.LocationConstants.UPDATE_INTERVAL_MS,
                            ),
                            waypoints,
                            teleportBetweenWaypoints,
                            boundaries,
                        )
                    position = result.position
                    // Past the last waypoint, so the final tick publishes the last stop as reached.
                    index = if (result.reachedEnd) waypoints.size else result.nextWaypointIndex
                    saveProgress(position, index)
                    try {
                        onPositionUpdate(position)
                    } catch (e: Exception) {
                        Log.e(TAG, "onPositionUpdate failed", e)
                    }
                    if (result.reachedEnd) {
                        if (bounceAtEnds) {
                            turnAround()
                            index = 1
                        } else if (isLooping) {
                            index = 0
                            saveProgress(position, index)
                        } else {
                            state.updateAndGet { it.paused() ?: it }
                            if (isActive) {
                                try {
                                    onComplete()
                                } catch (e: Exception) {
                                    Log.e(TAG, "onComplete failed", e)
                                }
                            }
                            break
                        }
                    }
                    delay(AppConstants.LocationConstants.UPDATE_INTERVAL_MS)
                }
            }
        }

        private fun saveProgress(
            position: LatLng,
            index: Int,
        ) {
            state.updateAndGet { it.progressed(position, index) ?: it }
        }

        /**
         * Stay at [position] for [teleportBetweenDelaySeconds], still emitting GPS ticks so
         * the mock provider does not go stale. Pause/jump cancel this via [isActive].
         */
        private suspend fun lingerAfterHop(
            position: LatLng,
            onPositionUpdate: (LatLng) -> Unit,
        ) {
            val lingerMs = hopLingerDurationMs(teleportBetweenDelaySeconds)
            var waited = 0L
            while (coroutineContext.isActive && waited < lingerMs) {
                delay(AppConstants.LocationConstants.UPDATE_INTERVAL_MS)
                waited += AppConstants.LocationConstants.UPDATE_INTERVAL_MS
                if (!coroutineContext.isActive || waited >= lingerMs) return
                try {
                    onPositionUpdate(position)
                } catch (e: Exception) {
                    Log.e(TAG, "onPositionUpdate failed", e)
                }
            }
        }
    }

/**
 * Nearest boundary index at or after [idx], clamped to the last boundary. Falls back to [idx]
 * itself when [boundaryIndices] is empty.
 */
private fun nextBoundaryAtOrAfter(
    boundaryIndices: List<Int>,
    idx: Int,
): Int = boundaryIndices.firstOrNull { it >= idx } ?: boundaryIndices.lastOrNull() ?: idx

/** Nearest boundary index strictly before [idx], clamped to the first boundary (or [idx], see above). */
private fun previousBoundaryBefore(
    boundaryIndices: List<Int>,
    idx: Int,
): Int = boundaryIndices.lastOrNull { it < idx } ?: boundaryIndices.firstOrNull() ?: idx
