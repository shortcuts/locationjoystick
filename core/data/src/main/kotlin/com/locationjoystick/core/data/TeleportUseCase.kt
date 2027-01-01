package com.locationjoystick.core.data

import android.content.Context
import android.content.Intent
import android.util.Log
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.model.FavoriteLocation
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.MockLocationState
import com.locationjoystick.core.model.MockMode
import com.locationjoystick.core.model.RoamEndReason
import com.locationjoystick.core.model.RouteEndReason
import com.locationjoystick.core.routing.RouteReplayEngine
import com.locationjoystick.core.routing.TeleportRouteEngine
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import javax.inject.Inject
import javax.inject.Singleton

private const val TAG = "TeleportUseCase"

/**
 * Single entry point for all teleport operations.
 *
 * Responsibilities:
 * 1. Fire an [AppConstants.ServiceConstants.ACTION_UPDATE_POSITION] intent to MockLocationService.
 *    A user jump while the widget is parked fires ACTION_START instead when the resume setting is on.
 * 2. Persist [SettingsRepository.setLastLocation] so the last position is remembered.
 * 3. Persist [SettingsRepository.recordTeleport] for cooldown tracking and the standing countdown.
 *    Steps 2 and 3 run only while spoofing is on; an idle tap moves the marker, not the game.
 * 4. Record [SettingsRepository.addSpoofHistory] for user-initiated jumps (not route-start preludes).
 *
 * Both [com.locationjoystick.feature.map.impl.MapViewModel] and
 * [com.locationjoystick.feature.favorites.impl.FavoritesViewModel] inject this use case so all
 * teleport paths go through the same persistence logic.
 */
@Singleton
class TeleportUseCase
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val settingsRepository: SettingsRepository,
        private val locationRepository: LocationRepository,
        private val roamingRepository: RoamingRepository,
        private val routeReplayEngine: RouteReplayEngine,
        private val teleportRouteEngine: TeleportRouteEngine,
        private val walkCoordinator: WalkCoordinator,
        private val serviceStarter: MockLocationServiceStarter,
    ) {
        /**
         * Fires the teleport intent, persists the new position, and records the timestamp.
         *
         * When [resetMovement] is true (the default for user-initiated jumps from the map,
         * a favorite, or pasted coordinates), any walk, roam, or route session is cleared
         * first so the replay/roam engine cannot overwrite the new position on the next tick.
         * Follow-roads route starts that have not set ROUTE_REPLAY yet are aborted via
         * ACTION_ROUTE_REPLAY_STOP as well, so a late routing result cannot snap GPS back.
         * Pass false when the jump is only a prelude to starting a saved route.
         */
        suspend fun execute(
            position: LatLng,
            resetMovement: Boolean = true,
        ) {
            try {
                if (resetMovement) {
                    stopAutomatedMovement()
                }
                // Read once: Start can reach RUNNING before the post-send check, and Start records the jump itself.
                val wasIdle = locationRepository.mockLocationState.value == MockLocationState.IDLE
                val resumesParkedWidget =
                    resetMovement &&
                        wasIdle &&
                        !settingsRepository.getHideTeleportFeatures().first() &&
                        settingsRepository.getKeepWidgetOnIdle().first() &&
                        settingsRepository.getResumeSpoofingOnTeleport().first()
                val intent =
                    Intent().apply {
                        setClassName(context, AppConstants.ServiceConstants.MOCK_LOCATION_SERVICE_CLASS)
                        action =
                            if (resumesParkedWidget) {
                                AppConstants.ServiceConstants.ACTION_START
                            } else {
                                AppConstants.ServiceConstants.ACTION_UPDATE_POSITION
                            }
                        putExtra(AppConstants.ServiceConstants.EXTRA_LAT, position.latitude)
                        putExtra(AppConstants.ServiceConstants.EXTRA_LON, position.longitude)
                        if (!resumesParkedWidget) putExtra(AppConstants.ServiceConstants.EXTRA_IS_TELEPORT, true)
                    }
                // The live position is fresher while spoofing runs; the saved one covers a stopped session.
                val previous = locationRepository.currentPosition.value ?: settingsRepository.getLastLocation().first()
                serviceStarter.start(intent)
                // While idle the game sees nothing: the jump happens at Start, which records it.
                if (!wasIdle) {
                    settingsRepository.setLastLocation(position)
                    settingsRepository.recordTeleport(previous, position)
                }
                if (resetMovement) {
                    settingsRepository.addSpoofHistory(position.latitude, position.longitude, System.currentTimeMillis())
                }
                Log.d(TAG, "Teleport to ${position.latitude}, ${position.longitude}")
            } catch (e: Exception) {
                Log.e(TAG, "Teleport failed", e)
            }
        }

        /**
         * Stops any walk-to, roaming or route session (playing, paused, or still planning) and
         * leaves the service in [MockMode.TELEPORT] at the current position. Shared by teleports
         * and the joystick's manual takeover (issue #96).
         */
        suspend fun stopAutomatedMovement() {
            walkCoordinator.cancel()
            if (locationRepository.currentMode.value == MockMode.ROAMING) {
                roamingRepository.stopRoaming(RoamEndReason.REPLACED)
            }
            // Always abort replay, even when mode is not yet ROUTE_REPLAY: Follow-roads
            // planning sets that mode only after OSRM returns, and a late start would
            // overwrite this teleport. STOP is a no-op when nothing is playing.
            // Both engines are stopped here: TELEPORT-type routes tick via the separate
            // teleportRouteEngine, not routeReplayEngine, so awaiting only one leaves the
            // other free to overwrite this position before the async STOP intent lands.
            if (locationRepository.currentMode.value == MockMode.ROUTE_REPLAY) {
                routeReplayEngine.stop()
                teleportRouteEngine.stop()
                locationRepository.setRouteWaypoints(null)
                locationRepository.setRouteProgress(null)
                locationRepository.setActiveRouteId(null)
            }
            locationRepository.endRoute(RouteEndReason.REPLACED)
            locationRepository.setMockMode(MockMode.TELEPORT)
            val stopReplay =
                Intent().apply {
                    setClassName(context, AppConstants.ServiceConstants.MOCK_LOCATION_SERVICE_CLASS)
                    action = AppConstants.ServiceConstants.ACTION_ROUTE_REPLAY_STOP
                }
            serviceStarter.start(stopReplay)
        }

        /**
         * Returns a [Flow] of [CooldownState] for the given [target] position.
         *
         * Ticks every second so remaining-time display stays current. Seeds both DataStore
         * flows with safe defaults via [onStart] so [combine] emits synchronously on first
         * collection — the badge appears immediately without a flicker delay.
         */
        fun cooldownFor(target: LatLng): Flow<CooldownState> {
            val ticker =
                flow {
                    while (true) {
                        emit(Unit)
                        delay(1_000L)
                    }
                }
            return combine(
                settingsRepository.getCooldownClock().onStart { emit(0L) },
                settingsRepository.getLastLocation().onStart { emit(null) },
                ticker,
            ) { clockMs, savedLocation, _ ->
                CooldownEngine.computeState(effectiveClockMs(clockMs), effectiveOrigin(savedLocation), target)
            }
        }

        /** One read of the stored values. The first emission of [cooldownFor] is no substitute: its seeds make it Ready. */
        suspend fun currentCooldown(target: LatLng): CooldownState =
            CooldownEngine.computeState(
                effectiveClockMs(settingsRepository.getCooldownClock().first()),
                effectiveOrigin(settingsRepository.getLastLocation().first()),
                target,
            )

        /**
         * Epoch ms until which a Start is advised to wait; 0 when none applies or teleport features are hidden.
         * While idle the marker is the place Start jumps to, so its wait counts too, whoever moved the marker.
         */
        fun standingWaitEndMs(): Flow<Long> =
            combine(
                combine(locationRepository.mockLocationState, locationRepository.currentPosition, ::Pair),
                settingsRepository.getCooldownClock(),
                settingsRepository.getLastLocation(),
                settingsRepository.getLastCooldownEndTime(),
                settingsRepository.getHideTeleportFeatures(),
            ) { (state, marker), clockMs, savedLocation, lastJumpEndMs, hideTeleport ->
                when {
                    hideTeleport -> 0L
                    state != MockLocationState.IDLE || marker == null || clockMs == 0L -> lastJumpEndMs
                    else -> maxOf(lastJumpEndMs, CooldownEngine.endMs(clockMs, savedLocation, marker))
                }
            }.distinctUntilChanged()

        /**
         * Returns a [Flow] of cooldown states keyed by favorite ID.
         *
         * Re-evaluates every 30 seconds so remaining-time displays stay current without requiring
         * external DataStore writes. The ticker is an implementation detail of this use case.
         */
        fun cooldownsFor(favoritesFlow: Flow<List<FavoriteLocation>>): Flow<Map<String, CooldownState>> {
            val ticker =
                flow {
                    while (true) {
                        emit(Unit)
                        delay(30_000L)
                    }
                }
            return combine(
                settingsRepository.getCooldownClock(),
                settingsRepository.getLastLocation(),
                favoritesFlow,
                ticker,
            ) { clockMs, savedLocation, favorites, _ ->
                val clock = effectiveClockMs(clockMs)
                val origin = effectiveOrigin(savedLocation)
                favorites.associate { fav ->
                    fav.id to CooldownEngine.computeState(clock, origin, fav.position)
                }
            }
        }

        /** The game sees the live position only while spoofing; idle, the marker may sit on a spot it never saw. */
        private fun effectiveOrigin(saved: LatLng?): LatLng? =
            if (locationRepository.mockLocationState.value == MockLocationState.IDLE) {
                saved
            } else {
                locationRepository.currentPosition.value ?: saved
            }

        /** A walk is the game seeing the old spot, so the wait counts from its last step. */
        private fun effectiveClockMs(clockMs: Long): Long = maxOf(clockMs, locationRepository.lastMovedAtMs)
    }
