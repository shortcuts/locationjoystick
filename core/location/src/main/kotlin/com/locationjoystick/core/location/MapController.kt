package com.locationjoystick.core.location

import android.content.Context
import android.content.Intent
import android.util.Log
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.common.di.ApplicationScope
import com.locationjoystick.core.data.CooldownState
import com.locationjoystick.core.data.FavoriteRepository
import com.locationjoystick.core.data.GroupRepository
import com.locationjoystick.core.data.LocationRepository
import com.locationjoystick.core.data.MockLocationServiceStarter
import com.locationjoystick.core.data.RealLocationRepository
import com.locationjoystick.core.data.RoadRouteFetch
import com.locationjoystick.core.data.RoamingRepository
import com.locationjoystick.core.data.RouteRepository
import com.locationjoystick.core.data.SettingsRepository
import com.locationjoystick.core.data.TeleportUseCase
import com.locationjoystick.core.data.WalkCoordinator
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.MockLocationState
import com.locationjoystick.core.model.MockMode
import com.locationjoystick.core.model.MovementState
import com.locationjoystick.core.model.RoamEndReason
import com.locationjoystick.core.model.RoamingConfig
import com.locationjoystick.core.model.RoamingDefaults
import com.locationjoystick.core.model.RouteProgress
import com.locationjoystick.core.model.RouteStartConfig
import com.locationjoystick.core.model.isActive
import com.locationjoystick.core.model.isRoutePlaying
import com.locationjoystick.core.model.sortedBySavedItemMode
import com.locationjoystick.core.model.speedProfileIdForKind
import com.locationjoystick.core.model.toConfig
import com.locationjoystick.core.model.visibleLeaderActivity
import com.locationjoystick.core.routing.OsrmClient
import com.locationjoystick.core.routing.OsrmFailureReason
import com.locationjoystick.core.routing.RoutingErrorReporter
import com.locationjoystick.core.routing.classifyOsrmFailure
import com.locationjoystick.core.routing.osrmFailureMessage
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.job
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "MapController"

/**
 * Where the map opens when no position is known. It sits a centimetre off the default centre, so a user who picks
 * exactly that centre, such as a Paris favorite, still counts as having chosen a place.
 */
internal val PLACEHOLDER_POSITION =
    LatLng(AppConstants.MapConstants.DEFAULT_LAT + 1e-7, AppConstants.MapConstants.DEFAULT_LON)

private data class LocationStateSnapshot(
    val position: LatLng?,
    val state: MockLocationState,
    val movement: MovementState,
    val routeProgress: RouteProgress?,
)

/**
 * Application-scoped owner of all shared map state. Both [MapScreen] and [MapFloatingView] read
 * from [sharedState] — there is no per-surface copy of routes, favorites, position, or walk mode.
 *
 * [MapViewModel] and [WidgetPanelPresenter] are thin adapters: they collect [sharedState] and
 * layer their own per-surface UI state (sheet visibility, camera position, etc.) on top.
 */
@Singleton
class MapController
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val locationRepository: LocationRepository,
        private val routeRepository: RouteRepository,
        private val favoriteRepository: FavoriteRepository,
        private val settingsRepository: SettingsRepository,
        private val roamingRepository: RoamingRepository,
        private val walkCoordinator: WalkCoordinator,
        private val teleportUseCase: TeleportUseCase,
        private val serviceStarter: MockLocationServiceStarter,
        private val realLocationRepository: RealLocationRepository,
        private val startRouteReplayUseCase: StartRouteReplayUseCase,
        private val ephemeralReplayController: EphemeralReplayController,
        private val osrmClient: OsrmClient,
        private val routingErrorReporter: RoutingErrorReporter,
        private val groupRepository: GroupRepository,
        @param:ApplicationScope private val appScope: CoroutineScope,
    ) {
        @Suppress("ktlint:standard:property-naming")
        private val _sharedState = MutableStateFlow(MapSharedState())

        /** [_sharedState] with the leader's activity layered on while following; controller logic keeps reading the local state. */
        val sharedState: StateFlow<MapSharedState> =
            combine(
                _sharedState,
                combine(groupRepository.leaderActivity, locationRepository.currentMode, ::visibleLeaderActivity),
            ) { local, activity -> local.withLeaderActivity(activity) }
                .stateIn(appScope, SharingStarted.Eagerly, _sharedState.value)

        fun isSpoofingLocally(): Boolean = _sharedState.value.isSpoofing

        private fun isMirroring(action: String): Boolean =
            sharedState.value.mirroredLeader.also {
                if (it) {
                    Log.d(
                        TAG,
                        "$action ignored: the follower only looks at the leader's activity",
                    )
                }
            }

        val completionMessages = locationRepository.completionEvents

        val currentSpeedMps get() = locationRepository.reportedSpeedMps

        val remainingMeters get() = locationRepository.remainingMeters

        val isSpoofing: StateFlow<Boolean> =
            locationRepository.mockLocationState
                .map { it != MockLocationState.IDLE }
                .stateIn(appScope, SharingStarted.Eagerly, false)

        val routingErrors: SharedFlow<String> = routingErrorReporter.errors

        private var restoreJob: Job? = null

        /** Deduplicates requests to turn Follow leader off while the setting is being persisted. */
        private var followerExitJob: Job? = null
        private val followerResume = FollowerResumeCoordinator(context, locationRepository, groupRepository, appScope)

        init {
            observeLocationState()
            observeRoutes()
            observeFavorites()
            observeRouteWaypoints()
            observeEphemeralWaypoints()
            observeRoadRouteFetchInFlight()
            observeSpeedUnit()
            observeJitterRadiusOverlay()
            observeFavoriteCooldowns()
            observeRecentSearches()
            observeRoamingDefaults()
            observeMapFabFeatures()
            observeModeCompletions()
            followerResume.observeDeparture()
            restoreLastLocationIfNeeded()
        }

        // ── Observations ─────────────────────────────────────────────────────────

        private fun observeLocationState() {
            appScope.launch {
                combine(
                    locationRepository.currentPosition,
                    locationRepository.mockLocationState,
                    locationRepository.movement,
                    locationRepository.routeProgress,
                ) { position, state, movement, progress ->
                    LocationStateSnapshot(position, state, movement, progress)
                }.collect { snap ->
                    _sharedState.update {
                        it.copy(
                            currentPosition = snap.position,
                            mockLocationState = snap.state,
                            movement = snap.movement,
                            routeProgress = snap.routeProgress,
                        )
                    }
                }
            }
        }

        private fun observeRoutes() {
            appScope.launch {
                combine(
                    routeRepository.getRoutes(),
                    settingsRepository.getRoutesSortMode(),
                    settingsRepository.getRoutesManualOrder(),
                ) { routes, sortMode, manualOrder -> routes.sortedBySavedItemMode(sortMode, manualOrder, { it.id }) { it.name } }
                    .collect { sorted -> _sharedState.update { it.copy(routes = sorted) } }
            }
        }

        private fun observeFavorites() {
            appScope.launch {
                combine(
                    favoriteRepository.getFavorites(),
                    settingsRepository.getFavoritesSortMode(),
                    settingsRepository.getFavoritesManualOrder(),
                ) { favorites, sortMode, manualOrder -> favorites.sortedBySavedItemMode(sortMode, manualOrder, { it.id }) { it.name } }
                    .collect { sorted -> _sharedState.update { it.copy(favorites = sorted) } }
            }
            appScope.launch {
                settingsRepository.getHomeFavoriteId().collect { id -> _sharedState.update { it.copy(homeFavoriteId = id) } }
            }
        }

        private fun observeRouteWaypoints() {
            appScope.launch {
                locationRepository.routeWaypoints.collect { waypoints ->
                    if (waypoints != null) ephemeralReplayController.clearPendingWaypoints()
                    _sharedState.update { it.copy(routeTrace = waypoints) }
                }
            }
        }

        private fun observeEphemeralWaypoints() {
            appScope.launch {
                ephemeralReplayController.pendingWaypoints.collect { waypoints ->
                    _sharedState.update { current ->
                        when {
                            waypoints.isNotEmpty() && current.ephemeralWaypoints != waypoints -> {
                                val followRoads = (current.walkMode as? WalkMode.EphemeralReplay)?.followRoads ?: false
                                current.copy(walkMode = WalkMode.EphemeralReplay(waypoints, followRoads))
                            }

                            waypoints.isEmpty() && current.walkMode is WalkMode.EphemeralReplay -> {
                                current.copy(walkMode = WalkMode.Idle)
                            }

                            else -> {
                                current
                            }
                        }
                    }
                }
            }
        }

        private fun observeRoadRouteFetchInFlight() {
            appScope.launch {
                locationRepository.isRoadRouteFetchInFlight.collect { inFlight ->
                    _sharedState.update { it.copy(isRoadRouteFetchInFlight = inFlight) }
                }
            }
        }

        private fun observeSpeedUnit() {
            appScope.launch {
                settingsRepository.getSpeedUnit().collect { unit ->
                    _sharedState.update { it.copy(speedUnit = unit) }
                }
            }
        }

        private fun observeJitterRadiusOverlay() {
            appScope.launch {
                combine(
                    locationRepository.debugStats,
                    settingsRepository.getDebugStatsEnabled(),
                ) { stats, enabled -> (stats?.jitterRadiusMeters ?: 0.0) to enabled }
                    .distinctUntilChanged()
                    .collect { (radius, enabled) ->
                        _sharedState.update { it.copy(jitterRadiusMeters = radius, debugStatsEnabled = enabled) }
                    }
            }
        }

        private fun observeFavoriteCooldowns() {
            appScope.launch {
                teleportUseCase.cooldownsFor(favoriteRepository.getFavorites()).collect { states ->
                    _sharedState.update { it.copy(favoriteCooldownStates = states) }
                }
            }
        }

        private fun observeRecentSearches() {
            appScope.launch {
                settingsRepository.getRecentSearches().collect { searches ->
                    _sharedState.update { it.copy(recentSearches = searches) }
                }
            }
        }

        private fun observeRoamingDefaults() {
            appScope.launch {
                settingsRepository.getRoamingDefaults().collect { defaults ->
                    _sharedState.update { it.copy(roamingDefaults = defaults) }
                }
            }
        }

        private fun observeMapFabFeatures() {
            appScope.launch {
                settingsRepository
                    .getMapFeatureOrder()
                    .distinctUntilChanged()
                    .collect { order ->
                        _sharedState.update { it.copy(mapFeatureOrder = order) }
                    }
            }
            appScope.launch {
                settingsRepository
                    .getEnabledMapFeatures()
                    .distinctUntilChanged()
                    .collect { enabled ->
                        _sharedState.update { it.copy(enabledMapFeatures = enabled) }
                    }
            }
        }

        private fun observeModeCompletions() {
            appScope.launch {
                var prevMode: MockMode? = null
                locationRepository.currentMode.collect { mode ->
                    val prev = prevMode
                    prevMode = mode
                    if (mode == MockMode.TELEPORT) {
                        when (prev) {
                            MockMode.WALK_TO -> {
                                locationRepository.setRouteWaypoints(null)
                                // The edge may be stale: a newer walk can already be running.
                                _sharedState.update {
                                    if (locationRepository.currentMode.value == MockMode.WALK_TO) it else it.copy(walkMode = WalkMode.Idle)
                                }
                            }

                            MockMode.ROUTE_REPLAY -> {
                                if (_sharedState.value.walkMode is WalkMode.EphemeralReplay) {
                                    ephemeralReplayController.clearPendingWaypoints()
                                }
                            }

                            else -> {}
                        }
                    }
                }
            }
        }

        /**
         * Resolves the initial map position on startup:
         * 1. Uses the Home favorite's position if one is set (beats the remember toggle).
         * 2. Else the remembered last location if enabled.
         * 3. Falls back to the real device location (last-known fix, then a fresh fix), excluding mock
         *    providers, only when location permission is granted.
         * 4. Falls back to the app default location when permission is granted but no fix arrives, so the
         *    map always shows a point.
         *
         * Single-flight: a call while a previous restore is still running is a no-op. A restore that ran
         * without permission leaves the position unset so the next call retries.
         */
        @Synchronized
        fun restoreLastLocationIfNeeded() {
            if (restoreJob?.isActive == true) return
            restoreJob =
                appScope.launch {
                    if (locationRepository.currentPosition.value == null) {
                        val remember = settingsRepository.getRememberLastLocation().first()
                        val savedLocation = if (remember) settingsRepository.getLastLocation().first() else null
                        val known = homePosition() ?: savedLocation ?: realLocationRepository.lastKnownRealPosition()
                        val initialPos =
                            known
                                ?: if (realLocationRepository.hasFinePermission()) {
                                    PLACEHOLDER_POSITION
                                } else {
                                    null
                                }
                        if (initialPos == null) return@launch
                        locationRepository.setPositionInternal(initialPos)
                        if (known == null) {
                            // The default shows at once; the slow fresh fix then moves the map, unless the user
                            // already moved the position (teleport, start) while it was pending.
                            realLocationRepository.getCurrentPosition().getOrNull()?.let { fix ->
                                if (locationRepository.currentPosition.value == initialPos) {
                                    locationRepository.setPositionInternal(fix)
                                }
                            }
                        }
                    }
                }
        }

        /** Home favorite's position, or null when none is set or the favorite no longer exists. */
        private suspend fun homePosition(): LatLng? {
            val id = settingsRepository.getHomeFavoriteId().first() ?: return null
            return favoriteRepository
                .getFavorites()
                .first()
                .find { it.id == id }
                ?.position
        }

        /** Marks [id] as Home, moving the flag from any other favorite; clears it if [id] is already Home. */
        fun toggleHomeFavorite(id: String) {
            appScope.launch {
                val current = settingsRepository.getHomeFavoriteId().first()
                settingsRepository.setHomeFavoriteId(if (current == id) null else id)
            }
        }

        // ── Actions ──────────────────────────────────────────────────────────────

        fun startSpoofing() {
            appScope.launch {
                val startPos =
                    locationRepository.currentPosition.value
                        ?: homePosition()
                        ?: settingsRepository.getLastLocation().first()
                        // No position at all yet: start where the map opens, so the first fix is
                        // inside the selected tile provider's coverage (Beijing for Amap, Paris for OSM).
                        ?: settingsRepository.getMapTileSource().first().defaultCenter
                serviceStarter.start(
                    MockLocationIntentBuilder.startSpoofing(context, startPos.latitude, startPos.longitude),
                )
            }
        }

        /** For a caller that already has the place; the status banner's Start picks its own in [startSpoofing]. */
        fun startSpoofingAt(position: LatLng) {
            serviceStarter.start(MockLocationIntentBuilder.startSpoofing(context, position.latitude, position.longitude))
        }

        /**
         * Where a Control API start without coordinates begins, with the name of its source. Null when nothing is
         * known. The in-memory position is left out, because it can be the map's default centre.
         */
        suspend fun knownStartPosition(): Pair<LatLng, String>? =
            settingsRepository.getLastLocation().first()?.let { it to "saved" }
                ?: homePosition()?.let { it to "home" }
                ?: realLocationRepository.lastKnownRealPosition()?.let { it to "real" }

        /** The service starts the overlays only when spoofing starts, so a grant after that needs this. */
        fun showOverlays() {
            appScope.launch {
                context.startService(Intent().setClassName(context.packageName, AppConstants.ServiceConstants.JOYSTICK_SERVICE_CLASS))
                if (!settingsRepository.getHideWidgetOverlay().first()) {
                    context.startService(Intent().setClassName(context.packageName, AppConstants.ServiceConstants.WIDGET_SERVICE_CLASS))
                }
            }
        }

        fun stopSpoofing() {
            serviceStarter.start(MockLocationIntentBuilder.stopSpoofing(context))
            ephemeralReplayController.clearPendingWaypoints()
            _sharedState.update { it.copy(walkMode = WalkMode.Idle, routeTrace = null) }
        }

        /**
         * Stops mock GPS the same way as [stopSpoofing], but leaves the floating widget on screen.
         * Joystick overlay still closes. Next Start (widget or app) resumes spoofing.
         */
        fun parkSpoofingKeepWidget() {
            // The service ends the replay as STOPPED; a cancel sent here would report REPLACED.
            locationRepository.cancelWalkRoadRouteFetch()
            walkCoordinator.cancel()
            serviceStarter.start(MockLocationIntentBuilder.parkSpoofingKeepWidget(context))
            ephemeralReplayController.clearPendingWaypoints()
            _sharedState.update { it.copy(walkMode = WalkMode.Idle, routeTrace = null) }
        }

        fun toggleSpoofing() {
            if (isSpoofing.value) stopSpoofing() else startSpoofing()
        }

        fun teleportTo(position: LatLng) {
            cancelAnyActiveMovement()
            appScope.launch { teleportUseCase.execute(position) }
        }

        private fun cancelAnyActiveMovement() {
            locationRepository.cancelWalkRoadRouteFetch()
            walkCoordinator.cancel()
            val hasReplay =
                _sharedState.value.ephemeralWaypoints.isNotEmpty() ||
                    locationRepository.currentMode.value == MockMode.ROUTE_REPLAY ||
                    locationRepository.roadRouteFetch.value is RoadRouteFetch.ReplayFetch
            if (hasReplay) {
                context.startService(MockLocationIntentBuilder.cancelRouteReplay(context))
                ephemeralReplayController.clearPendingWaypoints()
            }
            // Not left to the mode observer: it misses the TELEPORT edge when another change follows at once.
            _sharedState.update { it.copy(walkMode = WalkMode.Idle) }
        }

        fun walkTo(position: LatLng) {
            cancelAnyActiveMovement()
            val generation = walkCoordinator.currentGeneration()
            if (locationRepository.currentMovement().isActive(MockMode.ROAMING)) {
                appScope.launch {
                    roamingRepository.stopRoaming(RoamEndReason.REPLACED)
                    startStraightWalk(position, generation)
                }
            } else {
                startStraightWalk(position, generation)
            }
        }

        /**
         * Starts a straight walk unless [expectedGeneration] went stale — i.e. a teleport, stop
         * or newer walk cancelled the request that asked for it (issue #99).
         *
         * @return `true` if the walk started.
         */
        private fun startStraightWalk(
            position: LatLng,
            expectedGeneration: Long,
        ): Boolean {
            val walking = WalkMode.Walking(target = position, start = _sharedState.value.currentPosition)
            val started =
                walkCoordinator.startWalk(position, appScope, expectedGeneration) { newPos, speedMs, bearing ->
                    context.startService(
                        MockLocationIntentBuilder.updatePosition(
                            context,
                            newPos.latitude,
                            newPos.longitude,
                            speedMs,
                            bearing,
                        ),
                    )
                }
            // Set after the start: the cancelled walk's TELEPORT edge can reach the mode observer late and must not clear this walk.
            if (started) {
                _sharedState.update {
                    val isWalking = locationRepository.currentMode.value == MockMode.WALK_TO
                    it.copy(walkMode = if (isWalking) walking else it.walkMode, routeTrace = null)
                }
            }
            return started
        }

        fun walkViaRoads(position: LatLng) {
            cancelAnyActiveMovement()
            // Teleports from other screens (Favorites, Routes, Capture jump) cancel through
            // WalkCoordinator, not the fetch job, so the late OSRM result is gated on this
            // token instead — otherwise it would start walking from the teleport spot back
            // toward the old target (issue #99).
            val generation = walkCoordinator.currentGeneration()
            val job =
                appScope.launch(start = CoroutineStart.LAZY) {
                    if (locationRepository.currentMovement().isActive(
                            MockMode.ROAMING,
                        )
                    ) {
                        roamingRepository.stopRoaming(RoamEndReason.REPLACED)
                    }
                    val current = locationRepository.currentPosition.value
                    if (current == null) {
                        Log.w(TAG, "walkViaRoads: no current position, straight walk")
                        startStraightWalk(position, generation)
                        return@launch
                    }
                    val routeResult = osrmClient.getRoute(OsrmClient.PROFILE_FOOT, listOf(current, position))
                    ensureActive()
                    val waypoints = routeResult.getOrNull()
                    if (waypoints.isNullOrEmpty()) {
                        val reason = routeResult.exceptionOrNull()?.let(::classifyOsrmFailure)
                        Log.w(TAG, "OSRM road-following failed ($reason); falling back to straight walk")
                        if (!startStraightWalk(position, generation)) return@launch
                        val prefix = osrmFailureMessage(context, reason ?: OsrmFailureReason.Unknown)
                        routingErrorReporter.report(context.getString(R.string.walk_via_roads_fallback_message, prefix))
                        return@launch
                    }
                    val walking = WalkMode.Walking(target = position, start = current, isViaRoads = true)
                    locationRepository.setRouteWaypoints(waypoints)
                    _sharedState.update { it.copy(walkMode = walking) }
                    val started =
                        walkCoordinator.startWalkAlongRoute(waypoints, appScope, generation) { newPos, speed, bearing ->
                            context.startService(
                                MockLocationIntentBuilder.updatePosition(
                                    context,
                                    newPos.latitude,
                                    newPos.longitude,
                                    speed,
                                    bearing,
                                ),
                            )
                        }
                    if (!started) {
                        Log.d(TAG, "walkViaRoads: cancelled while routing; dropping result")
                        if (locationRepository.routeWaypoints.value == waypoints) {
                            locationRepository.setRouteWaypoints(null)
                        }
                        _sharedState.update { if (it.walkMode == walking) it.copy(walkMode = WalkMode.Idle) else it }
                    }
                }
            locationRepository.beginRoadRouteFetch(job)
            job.invokeOnCompletion { locationRepository.endRoadRouteFetch(job) }
            job.start()
        }

        fun pauseWalk() {
            if (isMirroring("pauseWalk")) return
            walkCoordinator.pause()
        }

        fun resumeWalk() {
            if (isMirroring("resumeWalk")) return
            walkCoordinator.resume()
        }

        fun stopWalk() {
            if (isMirroring("stopWalk")) return
            locationRepository.cancelWalkRoadRouteFetch()
            walkCoordinator.cancel()
            if (_sharedState.value.ephemeralWaypoints.isNotEmpty()) {
                context.startService(MockLocationIntentBuilder.stopRouteReplay(context))
            }
            ephemeralReplayController.clearPendingWaypoints()
            _sharedState.update { it.copy(walkMode = WalkMode.Idle, routeTrace = null) }
        }

        /**
         * Joystick takeover for every mode: pauses the current activity in place for manual steering,
         * retaining its destination and progress. A follower leaves Follow leader instead (same as
         * turning it off on the Group Sync screen; the device stays in the group).
         */
        fun pauseAutomatedMovement() {
            val action =
                pauseActionFor(
                    locationRepository.currentMovement(),
                    locationRepository.roadRouteFetch.value,
                )
            when (action) {
                PauseAction.None -> Unit
                PauseAction.LeaveFollower ->
                    if (followerExitJob?.isActive != true) {
                        followerExitJob =
                            appScope.launch {
                                groupRepository.setFollowerModeEnabled(false)
                                context.startService(MockLocationIntentBuilder.exitFollower(context))
                                followerResume.resumeAfterIdle()
                            }
                    }
                PauseAction.PauseWalk -> pauseWalk()
                PauseAction.PauseRoaming -> roamingRepository.pauseRoaming()
                PauseAction.PauseReplay -> {
                    // Mark this synchronously so repeated touch events do not queue more pause commands.
                    locationRepository.pauseReplay()
                    pauseRouteReplay()
                }
            }
        }

        fun addEphemeralWaypoint(
            position: LatLng,
            followRoads: Boolean = false,
        ) {
            val current = _sharedState.value
            appScope.launch {
                ephemeralReplayController.addWaypoint(
                    newPoint = position,
                    walkTarget = current.walkTarget,
                    followRoads = followRoads,
                    context = context,
                    launchIntent = { context.startService(it) },
                ) ?: return@launch
                _sharedState.update {
                    it.copy(
                        walkMode =
                            WalkMode.EphemeralReplay(
                                ephemeralReplayController.pendingWaypoints.value,
                                followRoads,
                            ),
                    )
                }
            }
        }

        fun appendWaypointToRoute(position: LatLng) {
            if (isMirroring("appendWaypointToRoute")) return
            context.startService(MockLocationIntentBuilder.appendWaypoint(context, position))
        }

        fun startRouteReplay(
            routeId: String,
            config: RouteStartConfig = RouteStartConfig(),
            bypassHideTeleport: Boolean = false,
        ) {
            appScope.launch {
                startRouteReplayUseCase.execute(routeId = routeId, config = config, bypassHideTeleport = bypassHideTeleport)
            }
        }

        fun savePastedRoute(
            name: String,
            points: List<LatLng>,
        ) {
            appScope.launch {
                routeRepository.insertNamedPastedRoute(name, points).onFailure { e ->
                    Log.e(TAG, "Failed to save pasted route", e)
                }
            }
        }

        fun startPastedRouteReplay(
            points: List<LatLng>,
            config: RouteStartConfig = RouteStartConfig(),
        ) {
            appScope.launch {
                val result = routeRepository.upsertPasteTempRoute(points)
                result.exceptionOrNull()?.let { e ->
                    Log.e(TAG, "Failed to upsert paste temp route", e)
                    return@launch
                }
                startRouteReplayUseCase.execute(
                    routeId = AppConstants.RouteConstants.PASTE_TEMP_ROUTE_ID,
                    config = config,
                )
            }
        }

        fun pauseRouteReplay() {
            if (isMirroring("pauseRouteReplay")) return
            context.startService(MockLocationIntentBuilder.pauseRouteReplay(context))
        }

        fun resumeRouteReplay() {
            if (isMirroring("resumeRouteReplay")) return
            appScope.launch {
                val s = settingsRepository.getActiveSpeedProfile().first().speedMetersPerSecond
                context.startService(MockLocationIntentBuilder.resumeRouteReplay(context, s))
            }
        }

        fun stopRouteReplay() {
            if (isMirroring("stopRouteReplay")) return
            context.startService(MockLocationIntentBuilder.stopRouteReplay(context))
        }

        fun jumpToNextWaypoint() {
            if (isMirroring("jumpToNextWaypoint")) return
            context.startService(MockLocationIntentBuilder.jumpToNextWaypoint(context))
        }

        fun jumpToPreviousWaypoint() {
            if (isMirroring("jumpToPreviousWaypoint")) return
            context.startService(MockLocationIntentBuilder.jumpToPreviousWaypoint(context))
        }

        fun stopRouteOnly() {
            context.startService(MockLocationIntentBuilder.cancelRouteReplay(context))
        }

        fun startRoaming(
            draft: RoamingDefaults,
            position: LatLng,
            plannedWaypoints: List<LatLng>? = null,
        ) {
            appScope.launch {
                val mode = locationRepository.currentMode.value
                val state = locationRepository.mockLocationState.value
                if (isRoutePlaying(mode, state)) return@launch
                locationRepository.cancelWalkRoadRouteFetch()
                walkCoordinator.cancel()
                val wasReplay = mode == MockMode.ROUTE_REPLAY
                val speedMs = settingsRepository.activateSessionSpeed(draft.speedProfileIdForKind())
                val config = draft.toConfig(position).copy(plannedWaypoints = plannedWaypoints)
                val started = roamingRepository.startRoaming(config, speedMs)
                if (started && wasReplay) {
                    ephemeralReplayController.clearPendingWaypoints()
                    _sharedState.update { it.copy(walkMode = WalkMode.Idle) }
                    context.startService(MockLocationIntentBuilder.cancelRouteReplay(context))
                }
            }
        }

        fun stopRoaming() {
            if (isMirroring("stopRoaming")) return
            appScope.launch { roamingRepository.stopRoaming() }
        }

        fun pauseRoaming() {
            if (isMirroring("pauseRoaming")) return
            roamingRepository.pauseRoaming()
        }

        fun resumeRoaming() {
            if (isMirroring("resumeRoaming")) return
            roamingRepository.resumeRoaming()
        }

        fun saveFavorite(
            name: String,
            position: LatLng,
        ) {
            appScope.launch {
                try {
                    favoriteRepository.addFavorite(
                        id =
                            java.util.UUID
                                .randomUUID()
                                .toString(),
                        name = name,
                        position = position,
                        createdAt = System.currentTimeMillis(),
                    )
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to save favorite", e)
                }
            }
        }

        fun saveCurrentLocation(name: String) {
            val position = _sharedState.value.currentPosition ?: return
            saveFavorite(name, position)
        }

        fun addRecentSearch(
            displayName: String,
            lat: Double,
            lon: Double,
        ) {
            appScope.launch { settingsRepository.addRecentSearch(displayName, lat, lon) }
        }

        /** Generates a roaming preview route, usable from any surface. */
        suspend fun generateRoamingPreview(config: RoamingConfig): List<LatLng>? = roamingRepository.planRoute(config)

        /** Per-position cooldown state flow, usable from any surface. */
        fun cooldownForPosition(pos: LatLng): Flow<CooldownState> = teleportUseCase.cooldownFor(pos)

        suspend fun currentCooldown(pos: LatLng): CooldownState = teleportUseCase.currentCooldown(pos)
    }
