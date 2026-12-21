package com.locationjoystick.feature.settings.impl

import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.common.util.clampPlantingRadius
import com.locationjoystick.core.model.AppFeature
import com.locationjoystick.core.model.AppSettings
import com.locationjoystick.core.model.ExportData
import com.locationjoystick.core.model.FavoriteLocation
import com.locationjoystick.core.model.GeocodingProviderId
import com.locationjoystick.core.model.GuidedPath
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.MapTileSource
import com.locationjoystick.core.model.RoamArea
import com.locationjoystick.core.model.RoamingDefaults
import com.locationjoystick.core.model.RoamingKind
import com.locationjoystick.core.model.Route
import com.locationjoystick.core.model.RouteType
import com.locationjoystick.core.model.SpeedProfile
import com.locationjoystick.core.model.SpeedUnit
import com.locationjoystick.core.model.TapToWalkMove
import com.locationjoystick.core.model.ThemeMode
import com.locationjoystick.core.model.Waypoint
import com.locationjoystick.core.model.isValid
import org.json.JSONArray
import org.json.JSONObject

/** Old `WidgetFeature`/`MapFabFeature` names, kept so old export files still import correctly. */
private val legacyAppFeatureAliases =
    mapOf(
        "ROUTES_FLOATING" to AppFeature.ROUTES,
        "FAVORITES_FLOATING" to AppFeature.FAVORITES,
    )

private fun parseAppFeature(raw: String): AppFeature? =
    legacyAppFeatureAliases[raw]
        ?: try {
            AppFeature.valueOf(raw)
        } catch (e: IllegalArgumentException) {
            null
        }

/**
 * Serializes and deserializes app data for export/import.
 *
 * Used by Settings screen for:
 * - JSON export via share intent
 * - QR code export/import, served whole over the local network via [ExportSyncServer]/[ExportSyncClient]
 * - JSON import from file picker
 *
 * Schema:
 * ```
 * {
 *   "schemaVersion": 2,
 *   "exportedAt": 1699999999999,
 *   "settings": { ... },
 *   "speedProfiles": [ ... ],
 *   "routes": [ ... ],
 *   "favoriteLocations": [ ... ],
 *   "jitterIdleRadius": 0.5,
 *   "jitterMovingRadius": 1.5,
 *   "jitterMaxStepMeters": 1.0,
 *   "homeFavoriteId": "optional id of the Home favorite"
 * }
 * ```
 *
 * @see AppConstants.ExportConstants.SCHEMA_VERSION for current version
 * @see ExportData for the domain model
 */
internal object SettingsExportCodec {
    /**
     * Serializes export data to JSON string.
     *
     * @param data Complete export data to serialize
     * @return JSON string ready for sharing or chunking
     */
    fun serializeExportData(data: ExportData): String {
        val root = JSONObject()
        root.put("schemaVersion", data.schemaVersion)
        root.put("exportedAt", data.exportedAt)

        val settingsObj = JSONObject()
        settingsObj.put("speedUnit", data.settings.speedUnit.name)
        settingsObj.put("enabledWidgetFeatures", JSONArray(data.settings.enabledWidgetFeatures.map { it.name }))
        settingsObj.put("enabledMapFeatures", JSONArray(data.settings.enabledMapFeatures.map { it.name }))
        settingsObj.put("featureOrder", JSONArray(data.settings.featureOrder.map { it.name }))
        settingsObj.put("enabledSpeedProfileIds", JSONArray(data.settings.enabledSpeedProfileIds))
        settingsObj.put("realismBearingHoldIdle", data.settings.bearingHoldOnIdle)
        settingsObj.put("realismAltitudeEnabled", data.settings.altitudeEnabled)
        settingsObj.put("realismWarmupEnabled", data.settings.warmupEnabled)
        settingsObj.put("realismSatelliteExtrasEnabled", data.settings.satelliteExtrasEnabled)
        settingsObj.put("realismSuspendedMockingEnabled", data.settings.suspendedMockingEnabled)
        settingsObj.put("hideTeleportFeatures", data.settings.hideTeleportFeatures)
        settingsObj.put("hideCooldownHints", data.settings.hideCooldownHints)
        settingsObj.put("mapTileSource", data.settings.mapTileSource.name)
        settingsObj.put("guidedPath", data.settings.guidedPath.name)
        settingsObj.put("disabledGeocodingProviders", JSONArray(data.settings.disabledGeocodingProviders.map { it.name }))
        settingsObj.put("hideWidgetOverlay", data.settings.hideWidgetOverlay)
        settingsObj.put("hideForegroundNotification", data.settings.hideForegroundNotification)
        settingsObj.put("showRouteJumpButtons", data.settings.showRouteJumpButtons)
        settingsObj.put("showSavedOnMap", data.settings.showSavedOnMap)
        settingsObj.put("lastKnownPositionEnabled", data.settings.lastKnownPositionEnabled)
        settingsObj.put("agpsResetOnStartEnabled", data.settings.agpsResetOnStartEnabled)
        settingsObj.put("fusedMockEnabled", data.settings.fusedMockEnabled)
        settingsObj.put("bypassMockLocationCheck", data.settings.bypassMockLocationCheck)
        settingsObj.put("realElevationEnabled", data.settings.realElevationEnabled)
        settingsObj.put("altitudeJitterRadiusMeters", data.settings.altitudeJitterRadiusMeters)
        settingsObj.put("plantingRadiusMeters", data.settings.plantingRadiusMeters)
        settingsObj.put("altitudeOverrideButtonEnabled", data.settings.altitudeOverrideButtonEnabled)
        settingsObj.put("pauseResumeButtonEnabled", data.settings.pauseResumeButtonEnabled)
        settingsObj.put("resumeSpoofingOnTeleport", data.settings.resumeSpoofingOnTeleport)
        settingsObj.put("floatingMapShareButtonEnabled", data.settings.floatingMapShareButtonEnabled)
        settingsObj.put("floatingMapNorthLockButtonEnabled", data.settings.floatingMapNorthLockButtonEnabled)
        settingsObj.put("debugStatsEnabled", data.settings.debugStatsEnabled)
        settingsObj.put("activeSpeedProfileId", data.settings.activeSpeedProfileId)
        settingsObj.put("mapFollowsLocation", data.settings.mapFollowsLocation)
        settingsObj.put("rememberLastLocation", data.settings.rememberLastLocation)
        settingsObj.put("floatingMapQuickWalk", data.settings.floatingMapQuickWalk)
        settingsObj.put("tapToWalkOverlayEnabled", data.settings.tapToWalkOverlayEnabled)
        settingsObj.put("tapToWalkMoves", JSONArray(data.settings.tapToWalkMoves.map { it.name }))
        settingsObj.put("reconnectTapEnabled", data.settings.reconnectTapEnabled)
        settingsObj.put("keepWidgetOnIdle", data.settings.keepWidgetOnIdle)
        settingsObj.put("themeMode", data.settings.themeMode.name)
        val roamingObj = JSONObject()
        roamingObj.put("radiusMeters", data.settings.roamingDefaults.radiusMeters)
        roamingObj.put("distanceMeters", data.settings.roamingDefaults.distanceMeters)
        roamingObj.put("speedProfileId", data.settings.roamingDefaults.speedProfileId)
        roamingObj.put("followRoads", data.settings.roamingDefaults.followRoads)
        roamingObj.put("returnToInitialLocation", data.settings.roamingDefaults.returnToInitialLocation)
        roamingObj.put("kind", data.settings.roamingDefaults.kind.name)
        roamingObj.put("plantingStartRadiusMeters", data.settings.roamingDefaults.plantingStartRadiusMeters)
        roamingObj.put("plantingEndRadiusMeters", data.settings.roamingDefaults.plantingEndRadiusMeters)
        roamingObj.put("plantingInfiniteLoops", data.settings.roamingDefaults.plantingInfiniteLoops)
        roamingObj.put("plantingLoopCount", data.settings.roamingDefaults.plantingLoopCount)
        roamingObj.put("plantingSpacingMeters", data.settings.roamingDefaults.plantingSpacingMeters)
        roamingObj.put("plantingExpandOnly", data.settings.roamingDefaults.plantingExpandOnly)
        roamingObj.put("plantingSpeedProfileId", data.settings.roamingDefaults.plantingSpeedProfileId)
        data.settings.roamingDefaults.area?.let { area ->
            roamingObj.put(
                "area",
                JSONObject()
                    .put("swLat", area.sw.latitude)
                    .put("swLng", area.sw.longitude)
                    .put("neLat", area.ne.latitude)
                    .put("neLng", area.ne.longitude)
                    .put("angleDeg", area.angleDeg),
            )
        }
        settingsObj.put("roamingDefaults", roamingObj)
        root.put("settings", settingsObj)

        val profilesArray = JSONArray()
        data.speedProfiles.forEach { profile ->
            val obj = JSONObject()
            obj.put("id", profile.id)
            obj.put("name", profile.name)
            obj.put("speedMetersPerSecond", profile.speedMetersPerSecond)
            profilesArray.put(obj)
        }
        root.put("speedProfiles", profilesArray)

        val routesArray = JSONArray()
        data.routes.forEach { route ->
            val obj = JSONObject()
            obj.put("id", route.id)
            obj.put("name", route.name)
            obj.put("isLooping", route.isLooping)
            obj.put("routeType", route.routeType.name)
            obj.put("speedProfileId", route.speedProfileId ?: JSONObject.NULL)
            obj.put("randomizeTeleportOrder", route.randomizeTeleportOrder)
            route.plantingRadiusMeters?.let { obj.put("plantingRadiusMeters", it) }
            obj.put("category", route.category ?: JSONObject.NULL)
            obj.put("createdAt", route.createdAt)
            val wpArray = JSONArray()
            route.waypoints.forEach { wp ->
                val wpObj = JSONObject()
                wpObj.put("id", wp.id)
                wpObj.put("lat", wp.position.latitude)
                wpObj.put("lon", wp.position.longitude)
                wpObj.put("orderIndex", wp.orderIndex)
                wpObj.put("waitSeconds", wp.waitSeconds)
                wpArray.put(wpObj)
            }
            obj.put("waypoints", wpArray)
            routesArray.put(obj)
        }
        root.put("routes", routesArray)

        val favsArray = JSONArray()
        data.favoriteLocations.forEach { fav ->
            val obj = JSONObject()
            obj.put("id", fav.id)
            obj.put("name", fav.name)
            obj.put("lat", fav.position.latitude)
            obj.put("lon", fav.position.longitude)
            obj.put("createdAt", fav.createdAt)
            obj.put("category", fav.category ?: JSONObject.NULL)
            favsArray.put(obj)
        }
        root.put("favoriteLocations", favsArray)

        root.put("jitterIdleRadius", data.jitterIdleRadius)
        root.put("jitterMovingRadius", data.jitterMovingRadius)
        root.put("jitterMaxStepMeters", data.jitterMaxStepMeters)
        root.put("jitterSpeedIdleVariationPct", data.jitterSpeedIdleVariationPct)
        root.put("jitterSpeedMovingVariationPct", data.jitterSpeedMovingVariationPct)
        root.put("jitterSpeedIdleWobbleProbabilityPct", data.jitterSpeedIdleWobbleProbabilityPct)
        root.put("hotLocationsEnabled", data.hotLocationsEnabled)
        root.put("selectedHotLocationIds", JSONArray(data.selectedHotLocationIds.toList()))
        root.put("hotRoutesEnabled", data.hotRoutesEnabled)
        root.put("selectedHotRouteIds", JSONArray(data.selectedHotRouteIds.toList()))
        root.put("routesSortNewestFirst", data.routesSortNewestFirst)
        root.put("favoritesSortNewestFirst", data.favoritesSortNewestFirst)
        root.put("routesSortMode", data.routesSortMode.name)
        root.put("favoritesSortMode", data.favoritesSortMode.name)
        root.put("favoritesManualOrder", JSONArray(data.favoritesManualOrder))
        root.put("routesManualOrder", JSONArray(data.routesManualOrder))
        data.homeFavoriteId?.let { root.put("homeFavoriteId", it) }

        return root.toString()
    }

    private fun parseValidLatLng(obj: JSONObject): LatLng {
        val point = LatLng(obj.getDouble("lat"), obj.getDouble("lon"))
        require(point.isValid()) { "Invalid coordinates in backup: ${point.latitude}, ${point.longitude}" }
        return point
    }

    fun parseExportData(json: String): ExportData {
        val root = JSONObject(json)
        require(root.has("schemaVersion")) { "Not a backup file: schemaVersion is missing" }
        val schemaVersion = root.getInt("schemaVersion")
        if (schemaVersion < 1 || schemaVersion > AppConstants.ExportConstants.SCHEMA_VERSION) {
            throw IllegalArgumentException("Unsupported schema version: $schemaVersion")
        }

        val settingsObj = root.optJSONObject("settings") ?: JSONObject()
        val speedUnit =
            try {
                SpeedUnit.valueOf(settingsObj.optString("speedUnit", "KMH"))
            } catch (e: IllegalArgumentException) {
                SpeedUnit.KMH
            }
        val enabledWidgetFeatures =
            settingsObj.optJSONArray("enabledWidgetFeatures")?.let { arr ->
                buildSet {
                    for (i in 0 until arr.length()) parseAppFeature(arr.getString(i))?.let { add(it) }
                }
            } ?: AppFeature.DEFAULT_WIDGET_ENABLED
        val enabledMapFeatures =
            settingsObj.optJSONArray("enabledMapFeatures")?.let { arr ->
                buildSet {
                    for (i in 0 until arr.length()) parseAppFeature(arr.getString(i))?.let { add(it) }
                }
            } ?: AppFeature.DEFAULT_MAP_ENABLED
        val tapToWalkMoves =
            settingsObj
                .optJSONArray("tapToWalkMoves")
                ?.let { arr -> TapToWalkMove.entries.filter { m -> (0 until arr.length()).any { arr.optString(it) == m.name } }.toSet() }
                ?.ifEmpty { null }
                ?: TapToWalkMove.DEFAULT
        val featureOrder =
            settingsObj
                .optJSONArray("featureOrder")
                ?.let { arr ->
                    buildList {
                        for (i in 0 until arr.length()) parseAppFeature(arr.getString(i))?.let { add(it) }
                    }
                }?.takeIf { it.isNotEmpty() } ?: AppFeature.DEFAULT_ORDER
        val enabledSpeedProfileIds =
            settingsObj
                .optJSONArray("enabledSpeedProfileIds")
                ?.let { arr ->
                    buildSet {
                        for (i in 0 until arr.length()) add(arr.getString(i))
                    }
                }?.takeIf { it.isNotEmpty() } ?: AppConstants.ProfileConstants.DEFAULT_ENABLED_SPEED_PROFILE_IDS
        val bearingHoldOnIdle = settingsObj.optBoolean("realismBearingHoldIdle", AppConstants.RealismConstants.BEARING_HOLD_ON_IDLE_DEFAULT)
        val altitudeEnabled = settingsObj.optBoolean("realismAltitudeEnabled", AppConstants.RealismConstants.ALTITUDE_ENABLED_DEFAULT)
        val warmupEnabled = settingsObj.optBoolean("realismWarmupEnabled", AppConstants.RealismConstants.WARMUP_ENABLED_DEFAULT)
        val satelliteExtrasEnabled =
            settingsObj.optBoolean(
                "realismSatelliteExtrasEnabled",
                AppConstants.RealismConstants.SATELLITE_EXTRAS_ENABLED_DEFAULT,
            )
        val suspendedMockingEnabled =
            settingsObj.optBoolean(
                "realismSuspendedMockingEnabled",
                AppConstants.RealismConstants.SUSPENDED_MOCKING_ENABLED_DEFAULT,
            )
        val hideTeleportFeatures = settingsObj.optBoolean("hideTeleportFeatures", false)
        val hideCooldownHints = settingsObj.optBoolean("hideCooldownHints", false)
        val mapTileSource = MapTileSource.fromName(settingsObj.optString("mapTileSource"))
        val guidedPath = GuidedPath.fromName(settingsObj.optString("guidedPath"))
        val disabledGeocodingProviders =
            settingsObj
                .optJSONArray("disabledGeocodingProviders")
                ?.let { arr ->
                    buildSet {
                        for (i in 0 until arr.length()) GeocodingProviderId.fromName(arr.optString(i))?.let { add(it) }
                    }
                }.orEmpty()
        val hideWidgetOverlay = settingsObj.optBoolean("hideWidgetOverlay", false)
        val hideForegroundNotification = settingsObj.optBoolean("hideForegroundNotification", false)
        val showRouteJumpButtons =
            settingsObj.optBoolean(
                "showRouteJumpButtons",
                AppConstants.ProfileConstants.SHOW_ROUTE_JUMP_BUTTONS_DEFAULT,
            )
        val showSavedOnMap = settingsObj.optBoolean("showSavedOnMap", AppConstants.MapConstants.SHOW_SAVED_ON_MAP_DEFAULT)
        val lastKnownPositionEnabled =
            settingsObj.optBoolean(
                "lastKnownPositionEnabled",
                AppConstants.ProfileConstants.LAST_KNOWN_POSITION_ENABLED_DEFAULT,
            )
        val agpsResetOnStartEnabled =
            settingsObj.optBoolean(
                "agpsResetOnStartEnabled",
                AppConstants.ProfileConstants.AGPS_RESET_ON_START_ENABLED_DEFAULT,
            )
        val fusedMockEnabled =
            settingsObj.optBoolean("fusedMockEnabled", AppConstants.RealismConstants.FUSED_MOCK_ENABLED_DEFAULT)
        val bypassMockLocationCheck = settingsObj.optBoolean("bypassMockLocationCheck", false)
        val realElevationEnabled =
            settingsObj.optBoolean("realElevationEnabled", AppConstants.RealismConstants.REAL_ELEVATION_ENABLED_DEFAULT)
        val altitudeJitterRadiusMeters =
            settingsObj.optDouble("altitudeJitterRadiusMeters", AppConstants.RealismConstants.ALTITUDE_SIGMA_METERS)
        val plantingRadiusMeters =
            settingsObj.optDouble("plantingRadiusMeters", AppConstants.RouteConstants.PLANTING_DEFAULT_RADIUS_METERS)
        val altitudeOverrideButtonEnabled = settingsObj.optBoolean("altitudeOverrideButtonEnabled", false)
        val pauseResumeButtonEnabled = settingsObj.optBoolean("pauseResumeButtonEnabled", false)
        val floatingMapShareButtonEnabled = settingsObj.optBoolean("floatingMapShareButtonEnabled", true)
        val floatingMapNorthLockButtonEnabled = settingsObj.optBoolean("floatingMapNorthLockButtonEnabled", true)
        val debugStatsEnabled = settingsObj.optBoolean("debugStatsEnabled", false)
        val defaults = AppSettings()
        val resumeSpoofingOnTeleport = settingsObj.optBoolean("resumeSpoofingOnTeleport", defaults.resumeSpoofingOnTeleport)
        val roamingDefaultsObj = settingsObj.optJSONObject("roamingDefaults")
        val roamingDefaults =
            if (roamingDefaultsObj != null) {
                RoamingDefaults(
                    radiusMeters = roamingDefaultsObj.optDouble("radiusMeters", RoamingDefaults().radiusMeters),
                    distanceMeters = roamingDefaultsObj.optDouble("distanceMeters", RoamingDefaults().distanceMeters),
                    speedProfileId = roamingDefaultsObj.optString("speedProfileId", RoamingDefaults().speedProfileId),
                    followRoads = roamingDefaultsObj.optBoolean("followRoads", RoamingDefaults().followRoads),
                    returnToInitialLocation =
                        roamingDefaultsObj.optBoolean(
                            "returnToInitialLocation",
                            RoamingDefaults().returnToInitialLocation,
                        ),
                    kind = RoamingKind.parse(roamingDefaultsObj.optString("kind", RoamingKind.WALK_AROUND.name)),
                    plantingStartRadiusMeters =
                        roamingDefaultsObj.optDouble(
                            "plantingStartRadiusMeters",
                            RoamingDefaults().plantingStartRadiusMeters,
                        ),
                    plantingEndRadiusMeters =
                        roamingDefaultsObj.optDouble(
                            "plantingEndRadiusMeters",
                            RoamingDefaults().plantingEndRadiusMeters,
                        ),
                    plantingInfiniteLoops =
                        roamingDefaultsObj.optBoolean(
                            "plantingInfiniteLoops",
                            RoamingDefaults().plantingInfiniteLoops,
                        ),
                    plantingLoopCount =
                        roamingDefaultsObj.optInt(
                            "plantingLoopCount",
                            RoamingDefaults().plantingLoopCount,
                        ),
                    plantingSpacingMeters =
                        roamingDefaultsObj
                            .optInt(
                                "plantingSpacingMeters",
                                RoamingDefaults().plantingSpacingMeters,
                            ).coerceAtLeast(AppConstants.RoamingConstants.PLANTING_SPACING_MIN_METERS),
                    plantingExpandOnly =
                        roamingDefaultsObj.optBoolean(
                            "plantingExpandOnly",
                            RoamingDefaults().plantingExpandOnly,
                        ),
                    plantingSpeedProfileId =
                        roamingDefaultsObj.optString(
                            "plantingSpeedProfileId",
                            RoamingDefaults().plantingSpeedProfileId,
                        ),
                    area = roamingDefaultsObj.optJSONObject("area")?.toRoamArea(),
                )
            } else {
                RoamingDefaults()
            }
        val settings =
            AppSettings(
                speedUnit = speedUnit,
                featureOrder = featureOrder,
                enabledWidgetFeatures = enabledWidgetFeatures,
                enabledMapFeatures = enabledMapFeatures,
                enabledSpeedProfileIds = enabledSpeedProfileIds,
                bearingHoldOnIdle = bearingHoldOnIdle,
                altitudeEnabled = altitudeEnabled,
                warmupEnabled = warmupEnabled,
                satelliteExtrasEnabled = satelliteExtrasEnabled,
                suspendedMockingEnabled = suspendedMockingEnabled,
                hideTeleportFeatures = hideTeleportFeatures,
                hideCooldownHints = hideCooldownHints,
                mapTileSource = mapTileSource,
                guidedPath = guidedPath,
                disabledGeocodingProviders = disabledGeocodingProviders,
                hideWidgetOverlay = hideWidgetOverlay,
                hideForegroundNotification = hideForegroundNotification,
                showRouteJumpButtons = showRouteJumpButtons,
                showSavedOnMap = showSavedOnMap,
                lastKnownPositionEnabled = lastKnownPositionEnabled,
                agpsResetOnStartEnabled = agpsResetOnStartEnabled,
                fusedMockEnabled = fusedMockEnabled,
                bypassMockLocationCheck = bypassMockLocationCheck,
                roamingDefaults = roamingDefaults,
                realElevationEnabled = realElevationEnabled,
                altitudeJitterRadiusMeters = altitudeJitterRadiusMeters,
                plantingRadiusMeters = plantingRadiusMeters,
                altitudeOverrideButtonEnabled = altitudeOverrideButtonEnabled,
                pauseResumeButtonEnabled = pauseResumeButtonEnabled,
                resumeSpoofingOnTeleport = resumeSpoofingOnTeleport,
                floatingMapShareButtonEnabled = floatingMapShareButtonEnabled,
                floatingMapNorthLockButtonEnabled = floatingMapNorthLockButtonEnabled,
                debugStatsEnabled = debugStatsEnabled,
                activeSpeedProfileId = settingsObj.optString("activeSpeedProfileId", defaults.activeSpeedProfileId),
                mapFollowsLocation = settingsObj.optBoolean("mapFollowsLocation", defaults.mapFollowsLocation),
                rememberLastLocation = settingsObj.optBoolean("rememberLastLocation", defaults.rememberLastLocation),
                floatingMapQuickWalk = settingsObj.optBoolean("floatingMapQuickWalk", defaults.floatingMapQuickWalk),
                tapToWalkOverlayEnabled = settingsObj.optBoolean("tapToWalkOverlayEnabled", defaults.tapToWalkOverlayEnabled),
                tapToWalkMoves = tapToWalkMoves,
                reconnectTapEnabled = settingsObj.optBoolean("reconnectTapEnabled", defaults.reconnectTapEnabled),
                keepWidgetOnIdle = settingsObj.optBoolean("keepWidgetOnIdle", defaults.keepWidgetOnIdle),
                themeMode = runCatching { ThemeMode.valueOf(settingsObj.optString("themeMode")) }.getOrDefault(defaults.themeMode),
            )

        val speedProfiles = mutableListOf<SpeedProfile>()
        root.optJSONArray("speedProfiles")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                speedProfiles.add(
                    SpeedProfile(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        speedMetersPerSecond = obj.getDouble("speedMetersPerSecond"),
                    ),
                )
            }
        }

        val routes = mutableListOf<Route>()
        root.optJSONArray("routes")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val routeType =
                    try {
                        RouteType.valueOf(obj.optString("routeType", RouteType.STRAIGHT.name))
                    } catch (e: IllegalArgumentException) {
                        RouteType.STRAIGHT
                    }
                val waypoints = mutableListOf<Waypoint>()
                obj.optJSONArray("waypoints")?.let { wpArr ->
                    for (j in 0 until wpArr.length()) {
                        val wpObj = wpArr.getJSONObject(j)
                        waypoints.add(
                            Waypoint(
                                id = wpObj.getString("id"),
                                position = parseValidLatLng(wpObj),
                                orderIndex = wpObj.getInt("orderIndex"),
                                waitSeconds = wpObj.optInt("waitSeconds", 0),
                            ),
                        )
                    }
                }
                routes.add(
                    Route(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        waypoints = waypoints,
                        isLooping = obj.optBoolean("isLooping", false),
                        routeType = routeType,
                        speedProfileId = if (obj.isNull("speedProfileId")) null else obj.optString("speedProfileId").ifEmpty { null },
                        randomizeTeleportOrder = obj.optBoolean("randomizeTeleportOrder", false),
                        plantingRadiusMeters =
                            if (obj.has("plantingRadiusMeters") &&
                                !obj.isNull("plantingRadiusMeters")
                            ) {
                                clampPlantingRadius(obj.getDouble("plantingRadiusMeters"))
                            } else {
                                null
                            },
                        createdAt = obj.optLong("createdAt", 0),
                        category = if (obj.isNull("category")) null else obj.optString("category").ifEmpty { null },
                    ),
                )
            }
        }

        val favorites = mutableListOf<FavoriteLocation>()
        root.optJSONArray("favoriteLocations")?.let { arr ->
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                favorites.add(
                    FavoriteLocation(
                        id = obj.getString("id"),
                        name = obj.getString("name"),
                        position = parseValidLatLng(obj),
                        createdAt = obj.optLong("createdAt", 0),
                        category = if (obj.isNull("category")) null else obj.optString("category").ifEmpty { null },
                    ),
                )
            }
        }

        return ExportData(
            schemaVersion = schemaVersion,
            exportedAt = root.optLong("exportedAt", 0),
            settings = settings,
            speedProfiles = speedProfiles,
            routes = routes,
            favoriteLocations = favorites,
            jitterIdleRadius = root.optDouble("jitterIdleRadius", AppConstants.JitterConstants.DEFAULT_IDLE_RADIUS_METERS),
            jitterMovingRadius = root.optDouble("jitterMovingRadius", AppConstants.JitterConstants.DEFAULT_MOVING_RADIUS_METERS),
            jitterMaxStepMeters =
                root.optDouble("jitterMaxStepMeters", AppConstants.JitterConstants.DEFAULT_STEP_METERS_PER_TICK),
            jitterSpeedIdleVariationPct =
                root.optInt(
                    "jitterSpeedIdleVariationPct",
                    AppConstants.JitterConstants.SPEED_IDLE_VARIATION_PCT_DEFAULT,
                ),
            jitterSpeedMovingVariationPct =
                root.optInt(
                    "jitterSpeedMovingVariationPct",
                    AppConstants.JitterConstants.SPEED_MOVING_VARIATION_PCT_DEFAULT,
                ),
            jitterSpeedIdleWobbleProbabilityPct =
                root.optInt(
                    "jitterSpeedIdleWobbleProbabilityPct",
                    AppConstants.JitterConstants.SPEED_IDLE_WOBBLE_PROBABILITY_PCT_DEFAULT,
                ),
            hotLocationsEnabled = root.optBoolean("hotLocationsEnabled", false),
            selectedHotLocationIds =
                buildSet {
                    root.optJSONArray("selectedHotLocationIds")?.let { arr ->
                        for (i in 0 until arr.length()) add(arr.getString(i))
                    }
                },
            hotRoutesEnabled = root.optBoolean("hotRoutesEnabled", false),
            selectedHotRouteIds =
                buildSet {
                    root.optJSONArray("selectedHotRouteIds")?.let { arr ->
                        for (i in 0 until arr.length()) add(arr.getString(i))
                    }
                },
            routesSortNewestFirst = root.optBoolean("routesSortNewestFirst", true),
            favoritesSortNewestFirst = root.optBoolean("favoritesSortNewestFirst", true),
            routesSortMode =
                parseSavedItemSortMode(
                    root.optString("routesSortMode"),
                    root.optBoolean("routesSortNewestFirst", true),
                ),
            favoritesSortMode =
                parseSavedItemSortMode(
                    root.optString("favoritesSortMode"),
                    root.optBoolean("favoritesSortNewestFirst", true),
                ),
            favoritesManualOrder = root.optStringList("favoritesManualOrder"),
            routesManualOrder = root.optStringList("routesManualOrder"),
            homeFavoriteId = if (root.isNull("homeFavoriteId")) null else root.optString("homeFavoriteId").ifBlank { null },
        )
    }
}

private fun JSONObject.optStringList(key: String): List<String> =
    optJSONArray(key)?.let { arr -> List(arr.length()) { arr.getString(it) } }.orEmpty()

private fun parseSavedItemSortMode(
    raw: String,
    legacyNewestFirst: Boolean,
): com.locationjoystick.core.model.SavedItemSortMode =
    runCatching {
        com.locationjoystick.core.model.SavedItemSortMode
            .valueOf(raw)
    }.getOrDefault(
        if (legacyNewestFirst) {
            com.locationjoystick.core.model.SavedItemSortMode.NEWEST_FIRST
        } else {
            com.locationjoystick.core.model.SavedItemSortMode.OLDEST_FIRST
        },
    )

/** An area with a missing key or an invalid shape reads as no area, so an old or hand-edited export still imports. */
private fun JSONObject.toRoamArea(): RoamArea? {
    if (!has("swLat") || !has("swLng") || !has("neLat") || !has("neLng")) return null
    return RoamArea(
        sw = LatLng(optDouble("swLat"), optDouble("swLng")),
        ne = LatLng(optDouble("neLat"), optDouble("neLng")),
        angleDeg = optDouble("angleDeg", 0.0),
    ).takeIf { it.isValid() }
}
