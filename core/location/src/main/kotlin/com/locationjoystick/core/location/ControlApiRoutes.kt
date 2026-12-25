package com.locationjoystick.core.location

import android.content.Context
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.common.di.ApplicationScope
import com.locationjoystick.core.common.geocoding.Geocoding
import com.locationjoystick.core.common.util.advancePosition
import com.locationjoystick.core.common.util.clampTeleportBetweenDelaySeconds
import com.locationjoystick.core.common.util.normalizePlantingRadii
import com.locationjoystick.core.data.CooldownState
import com.locationjoystick.core.data.LocationRepository
import com.locationjoystick.core.data.RealLocationRepository
import com.locationjoystick.core.data.RouteRepository
import com.locationjoystick.core.data.SettingsRepository
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.LoopMode
import com.locationjoystick.core.model.MockLocationState
import com.locationjoystick.core.model.MockMode
import com.locationjoystick.core.model.RoamArea
import com.locationjoystick.core.model.RoamingKind
import com.locationjoystick.core.model.RouteStartConfig
import com.locationjoystick.core.model.canStartRoaming
import com.locationjoystick.core.model.isActive
import com.locationjoystick.core.model.isPaused
import com.locationjoystick.core.model.shouldIgnoreJoystickInput
import com.locationjoystick.core.model.shouldPreserveEngineMode
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.net.URLDecoder
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Registers the `/api/v1` movement and state commands on [LeaderSyncServer]. Every command calls the
 * same [MapController] method the map screen and widget call, so a leader driven by the API emits
 * the same teleportSeq / active flag / position ticks as one driven from the UI.
 * See docs/features/group-sync.md, "Control API".
 */
@Singleton
class ControlApiRoutes
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val server: LeaderSyncServer,
        private val mapController: MapController,
        private val locationRepository: LocationRepository,
        private val realLocationRepository: RealLocationRepository,
        private val settingsRepository: SettingsRepository,
        private val routeRepository: RouteRepository,
        private val screenCaptureSource: ScreenCaptureSource,
        private val eventLog: ApiEventLog,
        @param:ApplicationScope private val appScope: CoroutineScope,
    ) {
        @Volatile private var joystickJob: Job? = null

        /** Target of a teleport sent while spoofing was off: a later start without coordinates begins there. */
        @Volatile private var idleTeleportTarget: LatLng? = null

        private val isSpoofing: Boolean
            get() = locationRepository.mockLocationState.value.let { it == MockLocationState.RUNNING || it == MockLocationState.PAUSED }

        /** Idempotent: re-registering overwrites the same handlers. */
        fun install() {
            eventLog.install()
            get("state") { state() }
            get("events") { request -> events(request.query) }
            get("position") { position() }
            get("teleport/cooldown") { request -> teleportCooldown(request.query) }
            get("search") { request -> search(request.query) }
            post("teleport") { json ->
                val target = parseLatLng(json) ?: return@post BAD_COORDS
                // Read before teleporting: teleportTo overwrites the last-teleport time.
                val body = jumpBody(target)
                val idle = !isSpoofing
                idleTeleportTarget = target.takeIf { idle }
                mapController.teleportTo(target)
                // A start right after this reply compares the target with the position, so the move must be done.
                if (idle && !waitUntilAt(target)) {
                    return@post apiError(504, "teleport_timeout", "The position did not change in time")
                }
                ApiResponse(200, body.toString())
            }
            post("walk") { json ->
                val target = parseLatLng(json) ?: return@post BAD_COORDS
                if (json.optBoolean("viaRoads", false)) mapController.walkViaRoads(target) else mapController.walkTo(target)
                OK
            }
            command("walk/pause") { mapController.pauseWalk() }
            command("walk/resume") { mapController.resumeWalk() }
            command("walk/stop") { mapController.stopWalk() }
            post("route/start") { json -> routeStart(json) }
            command("route/pause") { mapController.pauseRouteReplay() }
            command("route/resume") { mapController.resumeRouteReplay() }
            command("route/stop") { mapController.stopRouteReplay() }
            post("roam/start") { json -> roamStart(json) }
            command("roam/pause") { mapController.pauseRoaming() }
            command("roam/resume") { mapController.resumeRoaming() }
            command("roam/stop") { mapController.stopRoaming() }
            post("speed-profile") { json ->
                val id = json.optString("id", "")
                if (runBlocking { settingsRepository.getSpeedProfiles().first() }.none { it.id == id }) {
                    return@post apiError(400, "bad_request", "Unknown speed profile")
                }
                runBlocking { settingsRepository.setActiveProfileId(id) }
                OK
            }
            post("spoofing/start") { json -> spoofingStart(json) }
            post("spoofing/stop") { _ ->
                mapController.stopSpoofing()
                val idle =
                    runBlocking {
                        withTimeoutOrNull(AppConstants.SyncConstants.API_STOP_WAIT_MS) {
                            locationRepository.mockLocationState.first { it == MockLocationState.IDLE }
                        }
                    }
                if (idle != null) OK else apiError(504, "stop_timeout", "Spoofing did not stop in time")
            }
            post("joystick") { json -> joystick(json) }
        }

        private fun waitUntilAt(target: LatLng): Boolean =
            runBlocking {
                withTimeoutOrNull(AppConstants.SyncConstants.API_TELEPORT_WAIT_MS) {
                    locationRepository.currentPosition.first { it == target }
                }
            } != null

        /** `ok` plus the cooldown warning when a jump to [target] is inside the suggested wait. */
        private fun jumpBody(target: LatLng): JSONObject {
            val body = JSONObject().put("ok", true)
            val cooldown = runCatching { runBlocking { mapController.currentCooldown(target) } }.getOrNull()
            if (cooldown is CooldownState.Cooling) {
                body.put(
                    "warning",
                    JSONObject()
                        .put("code", "teleport_cooldown")
                        .put("message", "Suggested teleport cooldown has not elapsed")
                        .put("remainingSeconds", cooldown.remainingSeconds)
                        .put("totalSeconds", cooldown.totalSeconds)
                        .put("distanceMeters", cooldown.distanceMeters),
                )
            }
            return body
        }

        private fun spoofingStart(json: JSONObject): ApiResponse {
            val sent = if (json.has("lat") || json.has("lon")) parseLatLng(json) ?: return BAD_COORDS else null
            // A client that sends no coordinates has always got a no-op here, so only a refused place is an error.
            if (isSpoofing) return if (sent == null) OK else ALREADY_RUNNING
            val requested = sent ?: idleTeleportTarget?.takeIf { it == locationRepository.currentPosition.value }
            val (position, source) =
                requested?.let { it to "request" }
                    ?: runBlocking { mapController.knownStartPosition() }
                    ?: return NO_START_POSITION
            val body = jumpBody(position).put("position", latLngJson(position)).put("source", source)
            mapController.startSpoofingAt(position)
            return ApiResponse(200, body.toString())
        }

        private fun events(rawQuery: String): ApiResponse {
            val sinceRaw = queryParam(rawQuery, "since")
            val since = sinceRaw?.toLongOrNull()
            val timeoutRaw = queryParam(rawQuery, "timeoutMs")
            val timeout = timeoutRaw?.toLongOrNull() ?: AppConstants.SyncConstants.API_EVENTS_DEFAULT_WAIT_MS
            if ((sinceRaw != null && (since == null || since < 0)) || timeout < 0) {
                return apiError(400, "bad_request", "since and timeoutMs must be non-negative integers")
            }
            return eventLog.poll(since, minOf(timeout, AppConstants.SyncConstants.API_EVENTS_MAX_WAIT_MS))
        }

        private fun search(rawQuery: String): ApiResponse {
            val q = queryParam(rawQuery, "q")
            if (q.isNullOrBlank()) return apiError(400, "bad_request", "Missing q")
            val hits =
                runCatching { runBlocking { Geocoding.provider.search(q) } }
                    .getOrElse { return apiError(502, "geocoding_failed", "Geocoding failed") }
            val results = JSONArray()
            hits.forEach { results.put(JSONObject().put("name", it.displayName).put("lat", it.lat).put("lon", it.lon)) }
            return ApiResponse(200, JSONObject().put("results", results).toString())
        }

        private fun queryParam(
            rawQuery: String,
            name: String,
        ): String? =
            rawQuery
                .split("&")
                .firstOrNull { it.startsWith("$name=") }
                ?.substringAfter("=")
                ?.let { runCatching { URLDecoder.decode(it, "UTF-8") }.getOrNull() }

        private fun get(
            path: String,
            handler: (ApiRequest) -> ApiResponse,
        ) = server.registerApiRoute("GET", API_PREFIX + path, handler = handler)

        private fun post(
            path: String,
            handler: (JSONObject) -> ApiResponse,
        ) = server.registerApiRoute("POST", API_PREFIX + path) { request ->
            val json =
                try {
                    if (request.body.isNullOrBlank()) JSONObject() else JSONObject(request.body)
                } catch (_: JSONException) {
                    return@registerApiRoute apiError(400, "bad_request", "Malformed JSON body")
                }
            handler(json)
        }

        /** Body-less command. */
        private fun command(
            path: String,
            action: () -> Unit,
        ) = server.registerApiRoute("POST", API_PREFIX + path) {
            action()
            OK
        }

        // While off, the in-memory position can be the map's startup fill, so read the saved or real one.
        private fun position(): ApiResponse {
            val (p, source) =
                if (isSpoofing) {
                    locationRepository.currentPosition.value to "mock"
                } else {
                    runBlocking {
                        val saved =
                            settingsRepository.getLastLocation().first().takeIf {
                                settingsRepository
                                    .getRememberLastLocation()
                                    .first()
                            }
                        saved?.let { it to "mock" } ?: (realLocationRepository.lastKnownRealPosition() to "real")
                    }
                }
            if (p == null) return NO_POSITION
            return ApiResponse(200, latLngJson(p).put("source", source).toString())
        }

        /** Reads before any jump, so a client can see the cooldown without moving the phone. */
        private fun teleportCooldown(rawQuery: String): ApiResponse {
            val lat = queryParam(rawQuery, "lat")?.toDoubleOrNull() ?: Double.NaN
            val lon = queryParam(rawQuery, "lon")?.toDoubleOrNull() ?: Double.NaN
            if (lat !in -90.0..90.0 || lon !in -180.0..180.0) return BAD_COORDS
            val target = LatLng(lat, lon)
            val state = runCatching { runBlocking { mapController.currentCooldown(target) } }.getOrNull()
            val lastTeleportAt = runBlocking { settingsRepository.getCooldownClock().first() }
            val cooldown = JSONObject()
            if (state is CooldownState.Cooling) {
                cooldown
                    .put("remainingSeconds", state.remainingSeconds)
                    .put("totalSeconds", state.totalSeconds)
                    .put("distanceMeters", state.distanceMeters)
                    .put("endsAt", lastTeleportAt + state.totalSeconds * 1000L)
            } else {
                cooldown
                    .put("remainingSeconds", 0L)
                    .put("totalSeconds", 0L)
                    .put("distanceMeters", JSONObject.NULL)
                    .put("endsAt", JSONObject.NULL)
            }
            return ApiResponse(200, JSONObject().put("cooldown", cooldown).toString())
        }

        private fun standingCooldownJson(): JSONObject {
            val stoppedAt = runBlocking { settingsRepository.getLastStopTime().first() }
            val lastTeleportAt = runBlocking { settingsRepository.getLastTeleportTime().first() }
            val endsAt = runBlocking { settingsRepository.getLastCooldownEndTime().first() }
            val remainingMs = endsAt - System.currentTimeMillis()
            return JSONObject()
                .put("stoppedAt", stoppedAt.takeIf { it > 0L } ?: JSONObject.NULL)
                .put("lastTeleportAt", lastTeleportAt.takeIf { it > 0L } ?: JSONObject.NULL)
                .put("endsAt", endsAt.takeIf { it > 0L } ?: JSONObject.NULL)
                .put("remainingSeconds", if (remainingMs > 0L) (remainingMs + 999L) / 1000L else 0L)
        }

        private fun state(): ApiResponse {
            val walkTarget = locationRepository.walkTarget.value
            val json =
                JSONObject()
                    .put("spoofState", locationRepository.mockLocationState.value.name)
                    .put("mode", locationRepository.currentMode.value.name)
                    .put("position", locationRepository.currentPosition.value?.let(::latLngJson) ?: JSONObject.NULL)
                    .put("bearing", locationRepository.currentBearing.value?.finiteOrNull() ?: JSONObject.NULL)
                    .put("speedMs", locationRepository.reportedSpeedMps.value?.finiteOrNull() ?: JSONObject.NULL)
                    .put("odometerM", Math.round(locationRepository.odometerMeters.value))
                    .put(
                        "reconnect",
                        screenCaptureSource.reconnectStatus.value?.let {
                            JSONObject()
                                .put("result", it.result.name)
                                .put("ageMs", maxOf(0L, System.currentTimeMillis() - it.atMillis))
                        } ?: JSONObject.NULL,
                    ).put("reconnectCheckedAt", screenCaptureSource.reconnectStatus.value?.atMillis ?: JSONObject.NULL)
                    .put("reconnectLoopActive", screenCaptureSource.reconnectLoopActive.value)
                    .put("activeRouteId", locationRepository.activeRouteId.value ?: JSONObject.NULL)
                    .put("route", routeJson())
                    .put(
                        "walk",
                        JSONObject()
                            .put("target", walkTarget?.let(::latLngJson) ?: JSONObject.NULL)
                            .put("paused", locationRepository.currentMovement().isPaused(MockMode.WALK_TO)),
                    ).put("roaming", roamingJson())
                    .put("cooldown", standingCooldownJson())
                    .put("speedProfileId", runBlocking { settingsRepository.getActiveSpeedProfile().first() }.id)
            return ApiResponse(200, json.toString())
        }

        private fun routeJson(): JSONObject {
            val status = locationRepository.routeStatus.value
            val movement = locationRepository.currentMovement()
            val progress = locationRepository.routeProgress.value.takeIf { status.session != null }
            return JSONObject()
                .put("active", movement.isActive(MockMode.ROUTE_REPLAY))
                .put("paused", movement.isPaused(MockMode.ROUTE_REPLAY))
                .put("currentStop", progress?.current ?: JSONObject.NULL)
                .put("totalStops", progress?.total ?: JSONObject.NULL)
                .put("loop", status.session?.isLooping ?: JSONObject.NULL)
                .put(
                    "lastEnd",
                    status.lastEnd?.let {
                        JSONObject()
                            .put("routeId", it.routeId ?: JSONObject.NULL)
                            .put("reason", it.reason.name)
                            .put("at", it.atMillis)
                    } ?: JSONObject.NULL,
                )
        }

        private fun roamingJson(): JSONObject {
            val roam = locationRepository.roamStatus.value
            val progress = roam.progress
            return JSONObject()
                .put("active", locationRepository.currentMovement().isActive(MockMode.ROAMING))
                .put("paused", locationRepository.currentMovement().isPaused(MockMode.ROAMING))
                .put("plannedM", progress?.plannedMeters?.let(Math::round) ?: JSONObject.NULL)
                .put("area", progress?.area?.let(::roamAreaJson) ?: JSONObject.NULL)
                .put(
                    "doneM",
                    progress?.let { Math.round(maxOf(0.0, locationRepository.odometerMeters.value - it.startOdometerM)) }
                        ?: JSONObject.NULL,
                ).put(
                    "lastEnd",
                    roam.lastEnd?.let { JSONObject().put("reason", it.reason.name).put("at", it.atMillis) } ?: JSONObject.NULL,
                )
        }

        private fun routeStart(json: JSONObject): ApiResponse {
            val routeId = json.optString("routeId", "")
            if (routeId.isEmpty()) return apiError(400, "bad_request", "Missing routeId")
            if (runBlocking { routeRepository.getRouteWithWaypoints(routeId).first() } == null) {
                return apiError(404, "route_not_found", "Route not found")
            }
            val d = RouteStartConfig()
            val loopMode =
                if (json.has("loopMode")) {
                    runCatching { LoopMode.valueOf(json.optString("loopMode")) }.getOrNull()
                        ?: return apiError(400, "bad_request", "Unknown loopMode")
                } else if (json.optBoolean("loop", false)) {
                    LoopMode.RESTART
                } else {
                    d.loopMode
                }
            val config =
                RouteStartConfig(
                    loopMode = loopMode,
                    isReverse = json.optBoolean("reverse", d.isReverse),
                    isReturnToLocation = json.optBoolean("returnToLocation", d.isReturnToLocation),
                    followRoadsToStart = json.optBoolean("followRoadsToStart", d.followRoadsToStart),
                    isPlanting = json.optBoolean("planting", d.isPlanting),
                    teleportBetweenWaypoints = json.optBoolean("teleportBetweenWaypoints", d.teleportBetweenWaypoints),
                    teleportBetweenDelaySeconds =
                        clampTeleportBetweenDelaySeconds(
                            json.optInt("teleportBetweenDelaySeconds", d.teleportBetweenDelaySeconds),
                        ),
                )
            // API bypasses Hide Teleport: the user opted into the API's risk.
            mapController.startRouteReplay(routeId, config, bypassHideTeleport = true)
            return OK
        }

        private fun roamStart(json: JSONObject): ApiResponse {
            val kind =
                if (json.has("kind")) {
                    runCatching { RoamingKind.valueOf(json.optString("kind")) }.getOrNull()
                        ?: return apiError(400, "bad_request", "Unknown roaming kind")
                } else {
                    null
                }
            val position =
                if (json.has("lat") || json.has("lon")) {
                    parseLatLng(json) ?: return BAD_COORDS
                } else {
                    locationRepository.currentPosition.value ?: return NO_POSITION
                }
            if (!canStartRoaming(locationRepository.currentMode.value, locationRepository.mockLocationState.value)) {
                return apiError(409, "conflict", "A route is playing; stop it before roaming")
            }
            if (ROAM_NUMBER_KEYS.any { json.has(it) && !json.optDouble(it, Double.NaN).isFinite() }) {
                return apiError(400, "bad_request", "Numeric fields must be finite numbers")
            }
            val area =
                when (val parsed = parseRoamArea(json)) {
                    is ParsedRoamArea.Invalid -> return apiError(400, "bad_request", parsed.reason)
                    is ParsedRoamArea.Area -> parsed.area
                    ParsedRoamArea.Absent -> null
                }
            val base = runBlocking { settingsRepository.getRoamingDefaults().first() }
            if (area != null && (kind ?: base.kind) == RoamingKind.PLANTING) {
                return apiError(400, "bad_request", "roamArea does not apply to planting")
            }
            val roaming = AppConstants.RoamingConstants
            val (plantingStart, plantingEnd) =
                normalizePlantingRadii(
                    json.optDouble("plantingStartRadiusMeters", base.plantingStartRadiusMeters),
                    json.optDouble("plantingEndRadiusMeters", base.plantingEndRadiusMeters),
                )
            val draft =
                base.copy(
                    radiusMeters =
                        json
                            .optDouble("radiusMeters", base.radiusMeters)
                            .coerceIn(roaming.ROAMING_MIN_RADIUS_METERS, roaming.RADIUS_MAX_METERS),
                    distanceMeters =
                        json
                            .optDouble("distanceMeters", base.distanceMeters)
                            .coerceIn(roaming.DISTANCE_MIN_METERS, roaming.DISTANCE_MAX_METERS),
                    speedProfileId = json.optString("speedProfileId", base.speedProfileId),
                    followRoads = json.optBoolean("followRoads", base.followRoads),
                    returnToInitialLocation = json.optBoolean("returnToInitialLocation", base.returnToInitialLocation),
                    kind = kind ?: base.kind,
                    plantingStartRadiusMeters = plantingStart,
                    plantingEndRadiusMeters = plantingEnd,
                    plantingInfiniteLoops = json.optBoolean("plantingInfiniteLoops", base.plantingInfiniteLoops),
                    plantingLoopCount = json.optInt("plantingLoopCount", base.plantingLoopCount),
                    plantingSpacingMeters =
                        json
                            .optInt("plantingSpacingMeters", base.plantingSpacingMeters)
                            .coerceAtLeast(AppConstants.RoamingConstants.PLANTING_SPACING_MIN_METERS),
                    plantingExpandOnly = json.optBoolean("plantingExpandOnly", base.plantingExpandOnly),
                    plantingSpeedProfileId = json.optString("plantingSpeedProfileId", base.plantingSpeedProfileId),
                    // Absent roamArea means no area, never the saved one: a request without it behaves as before.
                    area = area,
                )
            val knownProfiles = runBlocking { settingsRepository.getSpeedProfiles().first() }.map { it.id }
            if (draft.speedProfileId !in knownProfiles || draft.plantingSpeedProfileId !in knownProfiles) {
                return apiError(400, "bad_request", "Unknown speed profile")
            }
            mapController.startRoaming(draft, position)
            return OK
        }

        /**
         * One request is a timed stick hold (an HTTP call cannot keep a finger down), capped by
         * [AppConstants.SyncConstants.API_JOYSTICK_MAX_DURATION_MS]. Mirrors JoystickOverlayService:
         * same takeover, same tick cadence, same mode handling and release.
         */
        @Synchronized
        private fun joystick(json: JSONObject): ApiResponse {
            val force = json.optDouble("force", Double.NaN)
            val durationMs = json.optLong("durationMs", -1L)
            if (!json.has("force") || !json.has("durationMs") || force.isNaN()) {
                return apiError(400, "bad_request", "force and durationMs are required")
            }
            if (force <= 0.0 || durationMs <= 0L) {
                joystickJob?.cancel()
                joystickJob = null
                releaseJoystick()
                return OK
            }
            val bearing = json.optDouble("bearingDegrees", Double.NaN)
            if (!bearing.isFinite() || force > 1.0 || durationMs > AppConstants.SyncConstants.API_JOYSTICK_MAX_DURATION_MS) {
                return apiError(400, "bad_request", "Invalid bearingDegrees, force or durationMs")
            }
            if (locationRepository.currentPosition.value == null) return NO_POSITION
            mapController.pauseAutomatedMovement()
            joystickJob?.cancel()
            val ticks = (durationMs / AppConstants.JoystickConstants.STEP_MS).coerceAtLeast(1L)
            joystickJob =
                appScope.launch {
                    val speedMs = settingsRepository.getActiveSpeedProfile().first().speedMetersPerSecond
                    repeat(ticks.toInt()) {
                        delay(AppConstants.JoystickConstants.STEP_MS)
                        joystickTick(bearing, force, speedMs)
                    }
                    releaseJoystick()
                }
            return OK
        }

        private fun joystickTick(
            bearing: Double,
            force: Double,
            speedMs: Double,
        ) {
            val current = locationRepository.currentPosition.value ?: return
            val movement = locationRepository.currentMovement()
            val mode = movement.mode
            if (shouldIgnoreJoystickInput(movement)) return
            if (!shouldPreserveEngineMode(mode)) locationRepository.setMockMode(MockMode.JOYSTICK)
            val (lat, lon) =
                advancePosition(
                    current.latitude,
                    current.longitude,
                    bearing,
                    speedMs * AppConstants.JoystickConstants.STEP_SECONDS * force,
                )
            locationRepository.moveTo(LatLng(lat, lon))
            context.startService(
                MockLocationIntentBuilder.updatePosition(context, lat, lon, (speedMs * force).toFloat(), bearing.toFloat()),
            )
        }

        private fun releaseJoystick() {
            val movement = locationRepository.currentMovement()
            if (!shouldPreserveEngineMode(movement.mode)) locationRepository.setMockMode(MockMode.TELEPORT)
            val engineOwnsMovement = shouldIgnoreJoystickInput(movement)
            if (!engineOwnsMovement) context.startService(MockLocationIntentBuilder.clearMotionVector(context))
        }

        private fun latLngJson(p: LatLng) = JSONObject().put("lat", p.latitude).put("lon", p.longitude)

        private fun roamAreaJson(a: RoamArea) = JSONObject().put("points", JSONArray(a.points.map(::latLngJson)))

        private fun Float.finiteOrNull(): Double? = if (isFinite()) toDouble() else null

        private companion object {
            val OK = ApiResponse(200, "{\"ok\":true}")
            val NO_POSITION = apiError(409, "no_position", "No current position")
            val NO_START_POSITION = apiError(409, "no_position", "No saved, home or real position; send lat and lon")
            val ALREADY_RUNNING = apiError(409, "already_running", "Spoofing is already on; use teleport to move")
            val ROAM_NUMBER_KEYS = listOf("radiusMeters", "distanceMeters", "plantingStartRadiusMeters", "plantingEndRadiusMeters")
            val BAD_COORDS = apiError(400, "bad_request", "lat must be -90..90 and lon -180..180")
        }
    }

internal fun parseLatLng(json: JSONObject): LatLng? {
    val lat = json.optDouble("lat", Double.NaN)
    val lon = json.optDouble("lon", Double.NaN)
    return if (lat in -90.0..90.0 && lon in -180.0..180.0) LatLng(lat, lon) else null
}

private sealed interface ParsedRoamArea {
    data object Absent : ParsedRoamArea

    data class Area(
        val area: RoamArea,
    ) : ParsedRoamArea

    data class Invalid(
        val reason: String,
    ) : ParsedRoamArea
}

private fun parseRoamArea(json: JSONObject): ParsedRoamArea {
    if (!json.has("roamArea") || json.isNull("roamArea")) return ParsedRoamArea.Absent
    val obj = json.optJSONObject("roamArea") ?: return ParsedRoamArea.Invalid("roamArea must be an object")
    val array = obj.optJSONArray("points") ?: return ParsedRoamArea.Invalid("roamArea needs a points array")
    if (array.length() !in RoamArea.MIN_POINTS..RoamArea.MAX_POINTS) {
        return ParsedRoamArea.Invalid("roamArea needs ${RoamArea.MIN_POINTS} to ${RoamArea.MAX_POINTS} points")
    }
    val points = List(array.length()) { i -> array.optJSONObject(i)?.let(::parseLatLng) }.filterNotNull()
    if (points.size != array.length()) return ParsedRoamArea.Invalid("every roamArea point needs lat -90..90 and lon -180..180")
    val area = RoamArea(points)
    if (!area.isValid()) {
        return ParsedRoamArea.Invalid(
            "roamArea must be ${RoamArea.SIDE_MIN_METERS.toInt()} m to ${RoamArea.SIDE_MAX_METERS.toInt()} m wide and tall, " +
                "have room inside and not cross the 180 degree meridian",
        )
    }
    return ParsedRoamArea.Area(area)
}
