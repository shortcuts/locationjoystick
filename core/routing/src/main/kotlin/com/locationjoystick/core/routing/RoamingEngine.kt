package com.locationjoystick.core.routing

import android.util.Log
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.common.util.buildPlantingSpiralLoop
import com.locationjoystick.core.common.util.haversineDistance
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.RoamArea
import com.locationjoystick.core.model.RoamingConfig
import com.locationjoystick.core.model.RoamingKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.roundToInt
import com.locationjoystick.core.common.util.randomPointInRadius as geoRandomPointInRadius

private const val TAG = "RoamingEngine"

/** Random roaming waypoints and road routing. `MockLocationService` owns it. */
@Singleton
class RoamingEngine
    @Inject
    constructor(
        private val osrmClient: OsrmClient,
        private val routeInterpolator: RouteInterpolator,
        private val routingErrorReporter: RoutingErrorReporter,
        private val dispatcher: kotlinx.coroutines.CoroutineDispatcher = Dispatchers.Default,
    ) : AutoCloseable {
        private val engineScope = CoroutineScope(SupervisorJob() + dispatcher)

        private val state = MutableStateFlow<RoamingState>(RoamingState.Idle)

        /** Live movement speed, read each tick by [walkRouteSegment] so profile changes apply immediately. */
        @Volatile private var currentSpeedMs: Double = 0.0

        fun pauseRoaming() =
            transition { s ->
                when (s) {
                    RoamingState.Idle -> null
                    is RoamingState.Running -> RoamingState.Paused(s.job, null)
                    is RoamingState.Paused -> RoamingState.Paused(s.job, null)
                }
            }

        fun resumeRoaming(from: LatLng? = null) =
            transition { s ->
                when (s) {
                    RoamingState.Idle -> null
                    is RoamingState.Running -> if (from == null) s else RoamingState.Paused(s.job, from)
                    is RoamingState.Paused -> if (from == null) RoamingState.Running(s.job) else RoamingState.Paused(s.job, from)
                }
            }

        private fun transition(next: (RoamingState) -> RoamingState?) {
            state.update { current -> next(current) ?: current.also { Log.w(TAG, "ignored transition from $it") } }
        }

        /**
         * Updates the speed used by the active roaming walk. Takes effect on the next tick.
         */
        fun updateSpeed(speedMs: Double) {
            currentSpeedMs = speedMs
        }

        internal fun randomPointInRadius(
            center: LatLng,
            radiusMeters: Double,
        ): LatLng = geoRandomPointInRadius(center, radiusMeters)

        /**
         * Plans the full roaming route before walking begins.
         *
         * Straight-line mode generates all waypoints upfront. Road-following mode fetches OSRM
         * segments iteratively until the distance budget is met. Falls back to straight-line on any
         * OSRM failure.
         *
         * Returns a single-element list (just the center) when distanceMeters <= 0 so startRoaming
         * completes immediately with no movement.
         */
        suspend fun planRoute(config: RoamingConfig): List<LatLng> =
            // Callers plan from the main thread, and a long roam in a drawn area takes many inside tests.
            withContext(dispatcher) {
                when (config.kind) {
                    RoamingKind.PLANTING -> planPlantingSpiral(config)
                    RoamingKind.WALK_AROUND ->
                        if (config.useRoadSnapping) planRoadFollowingRoute(config) else planStraightLineRoute(config)
                }
            }

        private fun planPlantingSpiral(config: RoamingConfig): List<LatLng> =
            buildPlantingSpiralLoop(
                center = config.centerPosition,
                startRadiusMeters = config.plantingStartRadiusMeters,
                endRadiusMeters = config.plantingEndRadiusMeters,
                spacingMeters = config.plantingSpacingMeters,
                expandOnly = config.plantingExpandOnly,
            )

        private fun straightLegCount(meters: Double): Int =
            max(2, (meters * AppConstants.RoamingConstants.WAYPOINTS_PER_1000M / 1000.0).roundToInt())

        private fun planStraightLineRoute(config: RoamingConfig): List<LatLng> {
            if (config.distanceMeters <= 0.0) return listOf(config.centerPosition)
            val numPoints = straightLegCount(config.distanceMeters)
            val center = config.centerPosition
            val area = config.area
            val points = mutableListOf(center)
            if (area != null && !area.contains(center)) points.add(area.nearestInside(center))
            repeat(if (config.returnToInitialLocation) numPoints - 1 else numPoints) {
                points.addAll(area?.randomStraightLeg(points.last()) ?: listOf(randomPointInRadius(center, config.radiusMeters)))
            }
            if (config.returnToInitialLocation) walkHome(points, returnPoint(center, area), area)
            return points
        }

        /**
         * The points of a straight walk from [from] to the inside point [to], or null when it would leave the area.
         * A road leg can end just outside, so the walk first steps back in there.
         */
        private fun RoamArea.straightLeg(
            from: LatLng,
            to: LatLng,
        ): List<LatLng>? {
            val entry = if (contains(from)) from else nearestInside(from)
            return if (containsSegment(entry, to)) listOfNotNull(entry.takeIf { it != from }, to) else null
        }

        /** A straight walk to a random target. When every target drawn is around a corner, it goes part of the way to the last one. */
        private fun RoamArea.randomStraightLeg(from: LatLng): List<LatLng> {
            repeat(AppConstants.RoamingConstants.MAX_AREA_TARGET_DRAWS) {
                straightLeg(from, randomPointInside())?.let { return it }
            }
            val entry = if (contains(from)) from else nearestInside(from)
            return listOf(entry, partWay(entry, randomPointInside()))
        }

        /** Ends [points] at [home] with a straight walk. While that would leave [area], it first goes back the way it came. */
        private fun walkHome(
            points: MutableList<LatLng>,
            home: LatLng,
            area: RoamArea?,
        ) {
            var walked = points.lastIndex
            while (area != null && walked > 0 && area.straightLeg(points.last(), home) == null) points.add(points[--walked])
            points.addAll(area?.straightLeg(points.last(), home) ?: listOf(home))
        }

        /** The start when it is inside [area] (or there is none); else the nearest point inside, so a return never leaves the area. */
        private fun returnPoint(
            start: LatLng,
            area: RoamArea?,
        ): LatLng = if (area == null || area.contains(start)) start else area.nearestInside(start)

        private suspend fun planRoadFollowingRoute(config: RoamingConfig): List<LatLng> {
            val profile = AppConstants.RoamingConstants.OSRM_PROFILE_FOOT
            val center = config.centerPosition
            val area = config.area
            val radius = config.radiusMeters
            val target = if (config.returnToInitialLocation) config.distanceMeters / 2.0 else config.distanceMeters
            val allWaypoints = mutableListOf(center)
            // A straight walk-in: from an outside start every road leg would fail the excursion check and burn calls.
            if (area != null && !area.contains(center)) allWaypoints.add(area.nearestInside(center))
            var callCount = 0
            var totalSegments = 0
            var fallbackCount = 0
            var droppedInARow = 0

            fun roadsGivenUp() = droppedInARow >= AppConstants.RoamingConstants.MAX_DROPPED_LEGS_IN_A_ROW

            /** Adds one leg to [dest] and returns its length, or null when it strays: a road leg too far outside the area, a straight one at all. */
            suspend fun addLeg(dest: LatLng): Double? {
                val from = allWaypoints.last()
                val (result, fellBack) = fetchSegmentOrFallback(profile, from, dest)
                callCount++
                val leg =
                    when {
                        area == null -> result.waypoints.drop(1)
                        fellBack -> area.straightLeg(from, dest)
                        else ->
                            result.waypoints.drop(1).takeIf { area.staysWithin(listOf(from) + it, RoamArea.MAX_EXCURSION_METERS) }
                    }
                if (leg == null) {
                    droppedInARow++
                    return null
                }
                droppedInARow = 0
                allWaypoints.addAll(leg)
                totalSegments++
                if (fellBack) fallbackCount++
                return result.distanceMeters
            }

            fun randomTarget() = area?.randomPointInside() ?: randomPointInRadius(center, radius)

            suspend fun cover(distance: Double) {
                var covered = 0.0
                while (covered < distance && !roadsGivenUp() && callCount < AppConstants.RoamingConstants.MAX_OSRM_PLANNING_CALLS) {
                    covered += addLeg(randomTarget()) ?: 0.0
                }
                if (area == null || !roadsGivenUp()) return
                // No usable road near the area: walk the rest straight, or the roam would end with nothing walked.
                repeat(straightLegCount(distance)) {
                    if (covered >= distance) return
                    val leg = area.randomStraightLeg(allWaypoints.last())
                    covered += (listOf(allWaypoints.last()) + leg).zipWithNext().sumOf { (a, b) -> haversineDistance(a, b) }
                    allWaypoints.addAll(leg)
                    totalSegments++
                    fallbackCount++
                }
            }

            cover(target)

            if (config.returnToInitialLocation) {
                cover(target)
                // Final leg: follow roads back to the start. It always lands, so a stray leg falls back to a straight walk.
                val home = returnPoint(center, area)
                if (roadsGivenUp() || addLeg(home) == null) {
                    walkHome(allWaypoints, home, area)
                    totalSegments++
                    fallbackCount++
                }
            }

            routingErrorReporter.reportRoadFollowingFallbacks(fallbackCount, totalSegments)

            return allWaypoints
        }

        /**
         * Fetches one OSRM segment, falling back to a straight-line two-point segment
         * (with haversine distance) if the request fails. Keeps the planning loop's
         * already-accumulated road segments intact instead of abandoning the whole route.
         * @return the segment result paired with whether it fell back to straight-line.
         */
        private suspend fun fetchSegmentOrFallback(
            profile: String,
            from: LatLng,
            to: LatLng,
        ): Pair<OsrmRouteResult, Boolean> =
            osrmClient.getRouteWithDistance(profile, listOf(from, to)).fold(
                onSuccess = { it to false },
                onFailure = { e ->
                    Log.w(TAG, "OSRM segment failed, falling back to straight-line segment", e)
                    OsrmRouteResult(
                        waypoints = listOf(from, to),
                        distanceMeters = haversineDistance(from, to),
                    ) to true
                },
            )

        /**
         * Starts a roaming session.
         *
         * Uses [config.plannedWaypoints] directly if non-null; otherwise calls [planRoute] inline.
         * Any previously active session is cancelled and awaited before movement begins.
         *
         * @param onRouteUpdate Called once upfront with the full route, once with emptyList on completion.
         * @param onComplete Called when the session ends naturally (not on cancellation).
         * @return Job that can be used to track/cancel the roaming session.
         */
        fun startRoaming(
            config: RoamingConfig,
            speedMs: Double,
            onRouteUpdate: (List<LatLng>) -> Unit = {},
            onComplete: () -> Unit = {},
            onPositionUpdate: (LatLng) -> Unit,
        ): Job {
            val previous = state.value.jobOrNull
            previous?.cancel()
            currentSpeedMs = speedMs

            val job =
                engineScope.launch(start = CoroutineStart.LAZY) {
                    previous?.join()

                    val route = config.plannedWaypoints?.takeIf { it.size >= 2 } ?: planRoute(config)
                    onRouteUpdate(route)

                    if (route.size >= 2) {
                        if (config.kind == RoamingKind.PLANTING) {
                            val loops =
                                if (config.plantingExpandOnly) {
                                    1
                                } else if (config.plantingInfiniteLoops) {
                                    Int.MAX_VALUE
                                } else {
                                    config.plantingLoopCount.coerceAtLeast(1)
                                }
                            var current = route.first()
                            var loopIndex = 0
                            while (loopIndex < loops && currentCoroutineContext().isActive) {
                                current = walkRouteSegment(route, current, onPositionUpdate)
                                loopIndex++
                            }
                        } else {
                            walkRouteSegment(route, route.first(), onPositionUpdate)
                        }
                    }

                    onRouteUpdate(emptyList())
                    onComplete()
                }
            transition { RoamingState.Running(job) }
            job.start()
            return job
        }

        private suspend fun walkRouteSegment(
            route: List<LatLng>,
            startPosition: LatLng,
            onPositionUpdate: (LatLng) -> Unit,
            onTick: () -> Unit = {},
        ): LatLng {
            var currentPosition = startPosition
            // startPosition is route[0] on the initial call, or the prior loop's landing spot on
            // each planting repeat — either way it's already "here", so target waypoint 1 (the
            // first one ahead), matching RouteReplayEngine's resumeWaypointIndex convention.
            // Targeting index 0 snaps instantly and wastes a tick.
            var waypointIndex = 1
            while (currentCoroutineContext().isActive) {
                currentPosition = awaitRunning() ?: currentPosition
                val result =
                    routeInterpolator.interpolateAlongRoute(
                        waypoints = route,
                        currentPosition = currentPosition,
                        currentWaypointIndex = waypointIndex,
                        speedMs = currentSpeedMs,
                        deltaTimeMs = AppConstants.LocationConstants.UPDATE_INTERVAL_MS,
                    )
                currentPosition = result.position
                waypointIndex = result.nextWaypointIndex
                onPositionUpdate(currentPosition)
                onTick()
                if (result.reachedEnd) break
                delay(AppConstants.LocationConstants.UPDATE_INTERVAL_MS)
            }
            return currentPosition
        }

        /** Suspends while paused. Returns the resume point, or null when the resume gave none. */
        private suspend fun awaitRunning(): LatLng? {
            while (true) {
                state.first { it is RoamingState.Running || it is RoamingState.Paused && it.resumeFrom != null }
                val resumeFrom = takeResumePoint()
                if (resumeFrom != null || state.value is RoamingState.Running) return resumeFrom
            }
        }

        private fun takeResumePoint(): LatLng? {
            var taken: LatLng? = null
            transition { s ->
                when (s) {
                    RoamingState.Idle -> null
                    is RoamingState.Running -> s
                    is RoamingState.Paused ->
                        if (s.resumeFrom == null) {
                            s
                        } else {
                            taken = s.resumeFrom
                            RoamingState.Running(s.job)
                        }
                }
            }
            return taken
        }

        suspend fun stopRoaming() {
            val job = state.value.jobOrNull
            transition { RoamingState.Idle }
            job?.cancelAndJoin()
        }

        fun stop() {
            val job = state.value.jobOrNull
            transition { RoamingState.Idle }
            job?.cancel()
        }

        override fun close() {
            state.value.jobOrNull?.cancel()
            engineScope.cancel()
        }
    }

private sealed interface RoamingState {
    data object Idle : RoamingState

    data class Running(
        val job: Job,
    ) : RoamingState

    data class Paused(
        val job: Job,
        val resumeFrom: LatLng?,
    ) : RoamingState
}

private val RoamingState.jobOrNull: Job?
    get() =
        when (this) {
            RoamingState.Idle -> null
            is RoamingState.Running -> job
            is RoamingState.Paused -> job
        }
