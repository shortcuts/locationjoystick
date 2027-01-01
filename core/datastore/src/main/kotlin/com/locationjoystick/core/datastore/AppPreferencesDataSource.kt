package com.locationjoystick.core.datastore

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.common.util.clampPlantingRadius
import com.locationjoystick.core.model.AppFeature
import com.locationjoystick.core.model.FloatingMapRect
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.MapTileSource
import com.locationjoystick.core.model.RecentSearch
import com.locationjoystick.core.model.RoamingDefaults
import com.locationjoystick.core.model.SpeedProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Interface for accessing app preferences stored in DataStore.
 *
 * Abstracted for fake-based unit testing (see SettingsRepositoryTest etc).
 *
 * Keys are defined in [AppConstants.DataStoreConstants].
 */
interface PreferencesDataSource :
    GuidedPathPreferences,
    RealPositionPreferences,
    RouteStartPreferences,
    SavedItemOrderPreferences,
    SpoofHistoryPreferences,
    TapToWalkPreferences,
    ReconnectPreferences,
    ExternalTeleportPreferences,
    LaunchAfterStartPreferences,
    CollapsedGroupsPreferences,
    SettingsSnapshotPreferences {
    /** Gets the current speed profiles (slow walk/walk/run/bike/drive speeds and active profile ID). */
    fun getSpeedProfiles(): Flow<SpeedProfilePreferences>

    /** Sets the slow walk speed in meters per second. */
    suspend fun setSlowWalkSpeed(ms: Double)

    /** Sets the walk speed in meters per second. */
    suspend fun setWalkSpeed(ms: Double)

    /** Sets the run speed in meters per second. */
    suspend fun setRunSpeed(ms: Double)

    /** Sets the bike speed in meters per second. */
    suspend fun setBikeSpeed(ms: Double)

    /** Sets the drive speed in meters per second. */
    suspend fun setDriveSpeed(ms: Double)

    /** Sets the active speed profile ID (slow_walk/walk/run/bike/drive). */
    suspend fun setActiveProfileId(profileId: String)

    /** Gets the set of enabled widget feature keys. */
    fun getWidgetItems(): Flow<Set<String>>

    /** Sets the enabled widget feature keys. */
    suspend fun setWidgetItems(items: Set<String>)

    /** Gets the set of enabled map FAB feature keys. */
    fun getMapItems(): Flow<Set<String>>

    /** Sets the enabled map FAB feature keys. */
    suspend fun setMapItems(items: Set<String>)

    /** Gets the shared display order for [AppFeature]s, used by both the widget panel and map FAB column. */
    fun getFeatureOrder(): Flow<List<AppFeature>>

    /** Sets the shared display order for [AppFeature]s. */
    suspend fun setFeatureOrder(order: List<AppFeature>)

    /** Gets the set of speed profile IDs enabled for cycling (widget Speed Cycle). */
    fun getEnabledSpeedProfileIds(): Flow<Set<String>>

    /** Sets the set of speed profile IDs enabled for cycling. */
    suspend fun setEnabledSpeedProfileIds(ids: Set<String>)

    /** Gets the default roaming configuration. */
    fun getRoamingDefaults(): Flow<RoamingDefaults>

    /** Updates the roaming defaults. */
    suspend fun updateRoamingDefaults(defaults: RoamingDefaults)

    /** Gets whether onboarding has been completed. */
    fun getOnboardingComplete(): Flow<Boolean>

    /** Sets whether onboarding has been completed. */
    suspend fun setOnboardingComplete(complete: Boolean)

    /** Gets the speed unit preference (KMH/MPH). */
    fun getSpeedUnit(): Flow<String>

    /** Sets the speed unit preference. */
    suspend fun setSpeedUnit(unit: String)

    /** Gets the theme mode preference (DARK/LIGHT). */
    fun getThemeMode(): Flow<String>

    /** Sets the theme mode preference. */
    suspend fun setThemeMode(mode: String)

    /** Gets whether the widget overlay should stay parked (mock GPS off) across a service restart. */
    fun getKeepWidgetOnIdle(): Flow<Boolean>

    /** Sets whether the widget overlay should stay parked across a service restart. */
    suspend fun setKeepWidgetOnIdle(enabled: Boolean)

    /** Gets the app version the user last saw the What's New popup for. */
    fun getWhatsNewLastSeenVersion(): Flow<String>

    /** Sets the app version the user last saw the What's New popup for. */
    suspend fun setWhatsNewLastSeenVersion(version: String)

    /** Gets when the app last asked GitHub for the latest release (epoch ms). */
    fun getUpdateCheckLastCheckedAtMs(): Flow<Long>

    suspend fun setUpdateCheckLastCheckedAtMs(timestampMs: Long)

    /** Gets the latest release version last seen on GitHub (no "v" prefix), empty if never fetched. */
    fun getUpdateCheckCachedLatestVersion(): Flow<String>

    suspend fun setUpdateCheckCachedLatestVersion(version: String)

    /** Gets the release version whose "update available" badge the user already dismissed or opened. */
    fun getUpdateCheckDismissedVersion(): Flow<String>

    suspend fun setUpdateCheckDismissedVersion(version: String)

    /** Gets whether to remember the last spoofed location. */
    fun getRememberLastLocation(): Flow<Boolean>

    /** Sets whether to remember the last spoofed location. */
    suspend fun setRememberLastLocation(enabled: Boolean)

    /** Gets the last spoofed location (for restore on app restart). */
    fun getLastLocation(): Flow<LatLng?>

    /** Sets the last spoofed location. */
    suspend fun setLastLocation(location: LatLng)

    /** Gets the id of the favorite marked Home (app start point), or null. */
    fun getHomeFavoriteId(): Flow<String?>

    /** Sets the Home favorite id; null clears it. */
    suspend fun setHomeFavoriteId(id: String?)

    /** Gets the GPS jitter radius when idle (meters). */
    fun getJitterIdleRadius(): Flow<Double>

    /** Gets the GPS jitter radius when moving (meters). */
    fun getJitterMovingRadius(): Flow<Double>

    /** Gets the max distance the jitter offset can move per tick (meters). */
    fun getJitterMaxStepMeters(): Flow<Double>

    /** Sets the GPS jitter radius when idle. */
    suspend fun setJitterIdleRadius(meters: Double)

    /** Sets the GPS jitter radius when moving. */
    suspend fun setJitterMovingRadius(meters: Double)

    /** Sets the max distance the jitter offset can move per tick. */
    suspend fun setJitterMaxStepMeters(meters: Double)

    /** Gets the timestamp (epoch ms) of the last teleport action. */
    fun getLastTeleportTime(): Flow<Long>

    /** Sets the timestamp (epoch ms) of the last teleport action. */
    suspend fun setLastTeleportTime(ms: Long)

    /** Gets when the advised cooldown of the last teleport ends (epoch ms, 0 = none). */
    fun getLastCooldownEndTime(): Flow<Long>

    /** Sets when the advised cooldown of the last teleport ends (epoch ms, 0 = none). */
    suspend fun setLastCooldownEndTime(ms: Long)

    /** Gets when spoofing last stopped (epoch ms, 0 = never). */
    fun getLastStopTime(): Flow<Long>

    /** Sets when spoofing last stopped (epoch ms, 0 = never). */
    suspend fun setLastStopTime(ms: Long)

    /** Gets when the game last saw the position change or begin (epoch ms, 0 = never). */
    fun getLastMovedTime(): Flow<Long>

    /** Sets when the game last saw the position change or begin (epoch ms, 0 = never). */
    suspend fun setLastMovedTime(ms: Long)

    /** Gets whether the map camera should follow the spoofed location marker. */
    fun getMapFollowsLocation(): Flow<Boolean>

    /** Sets whether the map camera should follow the spoofed location marker. */
    suspend fun setMapFollowsLocation(enabled: Boolean)

    /** Gets the names of geocoding providers switched off in Settings (see `GeocodingProviderId`). */
    fun getDisabledGeocodingProviders(): Flow<Set<String>>

    /** Sets the names of geocoding providers switched off in Settings. */
    suspend fun setDisabledGeocodingProviders(names: Set<String>)

    /** Gets the raster base-map provider name (see `MapTileSource`). */
    fun getMapTileSource(): Flow<String>

    /** Sets the raster base-map provider name. */
    suspend fun setMapTileSource(name: String)

    fun getRealismBearingHoldIdle(): Flow<Boolean>

    fun getRealismAltitudeEnabled(): Flow<Boolean>

    fun getRealismWarmupEnabled(): Flow<Boolean>

    fun getRealismSatelliteExtrasEnabled(): Flow<Boolean>

    fun getRealismSuspendedMockingEnabled(): Flow<Boolean>

    /** Gets whether fixes also go to Google Play services' fused provider in mock mode. */
    fun getFusedMockEnabled(): Flow<Boolean>

    suspend fun setRealismBearingHoldIdle(enabled: Boolean)

    suspend fun setRealismAltitudeEnabled(enabled: Boolean)

    suspend fun setRealismWarmupEnabled(enabled: Boolean)

    suspend fun setRealismSatelliteExtrasEnabled(enabled: Boolean)

    suspend fun setRealismSuspendedMockingEnabled(enabled: Boolean)

    suspend fun setFusedMockEnabled(enabled: Boolean)

    /** Gets whether every teleport entry point in the app is hidden. */
    fun getHideTeleportFeatures(): Flow<Boolean>

    /** Sets whether every teleport entry point in the app is hidden. */
    suspend fun setHideTeleportFeatures(enabled: Boolean)

    /** Gets whether every cooldown hint is hidden. */
    fun getHideCooldownHints(): Flow<Boolean>

    /** Sets whether every cooldown hint is hidden. */
    suspend fun setHideCooldownHints(enabled: Boolean)

    /** Gets whether the floating widget overlay is hidden. */
    fun getHideWidgetOverlay(): Flow<Boolean>

    /** Sets whether the floating widget overlay is hidden. */
    suspend fun setHideWidgetOverlay(enabled: Boolean)

    /** Gets whether the foreground-service notification's status bar icon is hidden. */
    fun getHideForegroundNotification(): Flow<Boolean>

    /** Sets whether the foreground-service notification's status bar icon is hidden. */
    suspend fun setHideForegroundNotification(enabled: Boolean)

    /** Gets whether the route-replay jump-to-waypoint buttons are shown. */
    fun getShowRouteJumpButtons(): Flow<Boolean>

    /** Sets whether the route-replay jump-to-waypoint buttons are shown. */
    suspend fun setShowRouteJumpButtons(enabled: Boolean)

    /** Gets whether saved favorites and routes are drawn on the main and widget maps. */
    fun getShowSavedOnMap(): Flow<Boolean>

    /** Sets whether saved favorites and routes are drawn on the main and widget maps. */
    suspend fun setShowSavedOnMap(enabled: Boolean)

    /** Gets whether the AppOpsManager mock-location check is bypassed. */
    fun getBypassMockLocationCheck(): Flow<Boolean>

    /** Sets whether the AppOpsManager mock-location check is bypassed. */
    suspend fun setBypassMockLocationCheck(enabled: Boolean)

    /** True once the user saw the request to show the joystick over other apps. Per device, never exported. */
    fun getOverlayOfferShown(): Flow<Boolean>

    suspend fun setOverlayOfferShown()

    /** Gets whether the periodic real-world elevation lookup is enabled. */
    fun getRealismRealElevationEnabled(): Flow<Boolean>

    /** Sets whether the periodic real-world elevation lookup is enabled. */
    suspend fun setRealismRealElevationEnabled(enabled: Boolean)

    /** Gets the manually-overridden base altitude (meters), or null if unset. */
    fun getBaseAltitudeOverride(): Flow<Double?>

    /** Sets the manually-overridden base altitude. */
    suspend fun setBaseAltitudeOverride(meters: Double)

    /** Clears the manually-overridden base altitude, resuming automatic resolution. */
    suspend fun clearBaseAltitudeOverride()

    /** Gets whether the floating widget's altitude override button is shown. */
    fun getAltitudeOverrideButtonEnabled(): Flow<Boolean>

    /** Sets whether the floating widget's altitude override button is shown. */
    suspend fun setAltitudeOverrideButtonEnabled(enabled: Boolean)

    /** Gets whether the floating widget's pause/resume button is shown. */
    fun getPauseResumeButtonEnabled(): Flow<Boolean>

    /** Sets whether the floating widget's pause/resume button is shown. */
    suspend fun setPauseResumeButtonEnabled(enabled: Boolean)

    /** Gets whether a teleport turns spoofing back on while the widget is paused. */
    fun getResumeSpoofingOnTeleport(): Flow<Boolean>

    /** Sets whether a teleport turns spoofing back on while the widget is paused. */
    suspend fun setResumeSpoofingOnTeleport(enabled: Boolean)

    /** Gets whether the floating map's share location button is shown. */
    fun getFloatingMapShareButtonEnabled(): Flow<Boolean>

    /** Sets whether the floating map's share location button is shown. */
    suspend fun setFloatingMapShareButtonEnabled(enabled: Boolean)

    /** Gets whether the floating map's lock north button is shown. */
    fun getFloatingMapNorthLockButtonEnabled(): Flow<Boolean>

    /** Sets whether the floating map's lock north button is shown. */
    suspend fun setFloatingMapNorthLockButtonEnabled(enabled: Boolean)

    /** Gets whether the widget panel shows live debug stats (speed, altitude, coords, tick rate). */
    fun getDebugStatsEnabled(): Flow<Boolean>

    /** Sets whether the widget panel shows live debug stats. */
    suspend fun setDebugStatsEnabled(enabled: Boolean)

    /** Gets the altitude Gaussian-walk jitter radius (meters). */
    fun getAltitudeJitterRadius(): Flow<Double>

    /** Sets the altitude Gaussian-walk jitter radius. */
    suspend fun setAltitudeJitterRadius(meters: Double)

    /** Gets the planting circle radius (meters) used when a route replay plants around stops. */
    fun getPlantingRadius(): Flow<Double>

    /** Sets the planting circle radius, clamped to the allowed planting range. */
    suspend fun setPlantingRadius(meters: Double)

    /** Gets the list of recently searched locations, newest first. */
    fun getRecentSearches(): Flow<List<RecentSearch>>

    /** Prepends a search to the recent list, deduplicates by displayName, and caps at max count. */
    suspend fun addRecentSearch(
        displayName: String,
        lat: Double,
        lon: Double,
    )

    /** Gets the GPS jitter idle speed variation percentage (0 = off). */
    fun getJitterSpeedIdleVariationPct(): Flow<Int>

    /** Gets the GPS jitter moving speed variation percentage (0 = off). */
    fun getJitterSpeedMovingVariationPct(): Flow<Int>

    /** Sets the GPS jitter idle speed variation percentage. */
    suspend fun setJitterSpeedIdleVariationPct(pct: Int)

    /** Sets the GPS jitter moving speed variation percentage. */
    suspend fun setJitterSpeedMovingVariationPct(pct: Int)

    /** Gets the GPS jitter idle-wobble firing probability percentage (0-100, chance per tick). */
    fun getJitterSpeedIdleWobbleProbabilityPct(): Flow<Int>

    /** Sets the GPS jitter idle-wobble firing probability percentage. */
    suspend fun setJitterSpeedIdleWobbleProbabilityPct(pct: Int)

    /** Gets whether hot locations are enabled. */
    fun getHotLocationsEnabled(): Flow<Boolean>

    /** Sets whether hot locations are enabled. */
    suspend fun setHotLocationsEnabled(enabled: Boolean)

    /** Gets the set of selected hot location IDs. */
    fun getSelectedHotLocationIds(): Flow<Set<String>>

    /** Sets the selected hot location IDs. */
    suspend fun setSelectedHotLocationIds(ids: Set<String>)

    /** Gets whether hot routes are enabled. */
    fun getHotRoutesEnabled(): Flow<Boolean>

    /** Sets whether hot routes are enabled. */
    suspend fun setHotRoutesEnabled(enabled: Boolean)

    /** Gets whether a hot entry that is new upstream is selected without a visit to the picker. */
    fun getAutoAddHotEntries(): Flow<Boolean>

    /** Sets whether a hot entry that is new upstream is selected without a visit to the picker. */
    suspend fun setAutoAddHotEntries(enabled: Boolean)

    /** Gets the hot location IDs seen at the last refresh. Entries outside it are new. */
    fun getKnownHotLocationIds(): Flow<Set<String>>

    /** Sets the hot location IDs seen at the last refresh. */
    suspend fun setKnownHotLocationIds(ids: Set<String>)

    /** Gets the hot route IDs seen at the last refresh. Entries outside it are new. */
    fun getKnownHotRouteIds(): Flow<Set<String>>

    /** Sets the hot route IDs seen at the last refresh. */
    suspend fun setKnownHotRouteIds(ids: Set<String>)

    /** Gets the set of selected hot route IDs. */
    fun getSelectedHotRouteIds(): Flow<Set<String>>

    /** Sets the selected hot route IDs. */
    suspend fun setSelectedHotRouteIds(ids: Set<String>)

    /** Gets whether the floating map skips the confirmation panel and walks immediately on tap. */
    fun getFloatingMapQuickWalk(): Flow<Boolean>

    /** Sets whether the floating map skips the confirmation panel and walks immediately on tap. */
    suspend fun setFloatingMapQuickWalk(enabled: Boolean)

    /** Gets the last compact floating map position and size, or null when none is stored. */
    fun getFloatingMapRect(): Flow<FloatingMapRect?>

    /** Stores the compact floating map position and size; null clears it. */
    suspend fun setFloatingMapRect(rect: FloatingMapRect?)

    /** Clears every preference except [Keys.ONBOARDING_COMPLETE], so the user isn't forced to re-onboard. */
    suspend fun clearAllExceptOnboarding()
}

fun SpeedProfilePreferences.toActiveSpeedProfile(): SpeedProfile {
    val speedMs =
        when (activeProfileId) {
            "slow_walk" -> slowWalkSpeedMs
            "walk" -> walkSpeedMs
            "run" -> runSpeedMs
            "bike" -> bikeSpeedMs
            "drive" -> driveSpeedMs
            else -> walkSpeedMs
        }
    val name =
        when (activeProfileId) {
            "slow_walk" -> "Slow Walk"
            else -> activeProfileId.replaceFirstChar { it.uppercaseChar() }
        }
    return SpeedProfile(
        id = activeProfileId,
        name = name,
        speedMetersPerSecond = speedMs,
    )
}

@Singleton
class AppPreferencesDataSource
    @Inject
    constructor(
        private val dataStore: DataStore<Preferences>,
    ) : PreferencesDataSource,
        GuidedPathPreferences by GuidedPathStore(dataStore),
        RealPositionPreferences by RealPositionStore(dataStore),
        RouteStartPreferences by RouteStartStore(dataStore),
        SavedItemOrderPreferences by SavedItemOrderStore(dataStore),
        SpoofHistoryPreferences by SpoofHistoryStore(dataStore),
        TapToWalkPreferences by TapToWalkStore(dataStore),
        ReconnectPreferences by ReconnectStore(dataStore),
        ExternalTeleportPreferences by ExternalTeleportStore(dataStore),
        LaunchAfterStartPreferences by LaunchAfterStartStore(dataStore),
        CollapsedGroupsPreferences by CollapsedGroupsStore(dataStore),
        SettingsSnapshotPreferences by SettingsSnapshotStore(dataStore) {
        override fun getSpeedProfiles(): Flow<SpeedProfilePreferences> =
            dataStore.safeData("speed profile preferences").map { prefs ->
                SpeedProfilePreferences(
                    slowWalkSpeedMs = prefs[Keys.SLOW_WALK_SPEED_MS] ?: DEFAULT_SLOW_WALK_SPEED_MS,
                    walkSpeedMs = prefs[Keys.WALK_SPEED_MS] ?: DEFAULT_WALK_SPEED_MS,
                    runSpeedMs = prefs[Keys.RUN_SPEED_MS] ?: DEFAULT_RUN_SPEED_MS,
                    bikeSpeedMs = prefs[Keys.BIKE_SPEED_MS] ?: DEFAULT_BIKE_SPEED_MS,
                    driveSpeedMs = prefs[Keys.DRIVE_SPEED_MS] ?: DEFAULT_DRIVE_SPEED_MS,
                    activeProfileId = prefs[Keys.ACTIVE_PROFILE_ID] ?: DEFAULT_ACTIVE_PROFILE_ID,
                )
            }

        override suspend fun setSlowWalkSpeed(ms: Double) = setPref(Keys.SLOW_WALK_SPEED_MS, ms.coerceSpeedMs())

        override suspend fun setWalkSpeed(ms: Double) = setPref(Keys.WALK_SPEED_MS, ms.coerceSpeedMs())

        override suspend fun setRunSpeed(ms: Double) = setPref(Keys.RUN_SPEED_MS, ms.coerceSpeedMs())

        override suspend fun setBikeSpeed(ms: Double) = setPref(Keys.BIKE_SPEED_MS, ms.coerceSpeedMs())

        override suspend fun setDriveSpeed(ms: Double) = setPref(Keys.DRIVE_SPEED_MS, ms.coerceSpeedMs())

        override suspend fun setActiveProfileId(profileId: String) = setPref(Keys.ACTIVE_PROFILE_ID, profileId)

        private suspend fun <T> setPref(
            key: Preferences.Key<T>,
            value: T,
        ) = dataStore.setPref(key, value)

        private fun <T> pref(
            key: Preferences.Key<T>,
            default: T,
        ): Flow<T> = dataStore.pref(key, default)

        override fun getWidgetItems(): Flow<Set<String>> = dataStore.safeData("widget items").map { prefs -> resolveWidgetItems(prefs) }

        override suspend fun setWidgetItems(items: Set<String>) {
            dataStore.edit { prefs ->
                prefs[Keys.WIDGET_ITEMS] = items
                prefs[Keys.WIDGET_SEEN_DEFAULTS] = DEFAULT_WIDGET_ITEMS
            }
        }

        override fun getMapItems(): Flow<Set<String>> =
            dataStore.data
                .catch { e ->
                    if (e is IOException) {
                        Log.e(TAG, "Error reading map FAB items", e)
                        emit(emptyPreferences())
                    } else {
                        throw e
                    }
                }.map { prefs -> resolveMapFabItems(prefs) }

        override suspend fun setMapItems(items: Set<String>) {
            dataStore.edit { prefs ->
                prefs[Keys.MAP_FAB_ITEMS] = items
                prefs[Keys.MAP_FAB_SEEN_DEFAULTS] = DEFAULT_MAP_FAB_ITEMS
            }
        }

        override fun getFeatureOrder(): Flow<List<AppFeature>> =
            dataStore.data
                .catch { e ->
                    if (e is IOException) {
                        Log.e(TAG, "Error reading feature order", e)
                        emit(emptyPreferences())
                    } else {
                        throw e
                    }
                }.map { prefs -> parseFeatureOrder(prefs[Keys.FEATURE_ORDER]) }

        override suspend fun setFeatureOrder(order: List<AppFeature>) = setPref(Keys.FEATURE_ORDER, order.serializeFeatureOrder())

        override fun getEnabledSpeedProfileIds(): Flow<Set<String>> =
            pref(Keys.ENABLED_SPEED_PROFILE_IDS, DEFAULT_ENABLED_SPEED_PROFILE_IDS)

        override suspend fun setEnabledSpeedProfileIds(ids: Set<String>) = setPref(Keys.ENABLED_SPEED_PROFILE_IDS, ids)

        override fun getRoamingDefaults(): Flow<RoamingDefaults> =
            dataStore.data
                .catch { e ->
                    if (e is IOException) {
                        Log.e(TAG, "Error reading roaming preferences", e)
                        emit(emptyPreferences())
                    } else {
                        throw e
                    }
                }.map { prefs -> prefs.toRoamingDefaults() }

        override suspend fun updateRoamingDefaults(defaults: RoamingDefaults) {
            dataStore.edit { prefs -> prefs.writeRoamingDefaults(defaults) }
        }

        override fun getOnboardingComplete(): Flow<Boolean> = pref(Keys.ONBOARDING_COMPLETE, false)

        override suspend fun setOnboardingComplete(complete: Boolean) = setPref(Keys.ONBOARDING_COMPLETE, complete)

        override fun getSpeedUnit(): Flow<String> =
            pref(
                Keys.SPEED_UNIT,
                AppConstants.ProfileConstants.DEFAULT_SPEED_UNIT,
            )

        override suspend fun setSpeedUnit(unit: String) = setPref(Keys.SPEED_UNIT, unit)

        override fun getThemeMode(): Flow<String> =
            pref(
                Keys.THEME_MODE,
                AppConstants.DataStoreConstants.DEFAULT_THEME_MODE,
            )

        override suspend fun setThemeMode(mode: String) = setPref(Keys.THEME_MODE, mode)

        override fun getKeepWidgetOnIdle(): Flow<Boolean> = pref(Keys.KEEP_WIDGET_ON_IDLE, false)

        override suspend fun setKeepWidgetOnIdle(enabled: Boolean) = setPref(Keys.KEEP_WIDGET_ON_IDLE, enabled)

        override fun getWhatsNewLastSeenVersion(): Flow<String> =
            pref(
                Keys.WHATS_NEW_LAST_SEEN_VERSION,
                AppConstants.DataStoreConstants.DEFAULT_WHATS_NEW_LAST_SEEN_VERSION,
            )

        override suspend fun setWhatsNewLastSeenVersion(version: String) = setPref(Keys.WHATS_NEW_LAST_SEEN_VERSION, version)

        override fun getUpdateCheckLastCheckedAtMs(): Flow<Long> =
            pref(
                Keys.UPDATE_CHECK_LAST_CHECKED_AT_MS,
                AppConstants.DataStoreConstants.DEFAULT_UPDATE_CHECK_LAST_CHECKED_AT_MS,
            )

        override suspend fun setUpdateCheckLastCheckedAtMs(timestampMs: Long) = setPref(Keys.UPDATE_CHECK_LAST_CHECKED_AT_MS, timestampMs)

        override fun getUpdateCheckCachedLatestVersion(): Flow<String> =
            pref(
                Keys.UPDATE_CHECK_CACHED_LATEST_VERSION,
                AppConstants.DataStoreConstants.DEFAULT_UPDATE_CHECK_LATEST_VERSION,
            )

        override suspend fun setUpdateCheckCachedLatestVersion(version: String) = setPref(Keys.UPDATE_CHECK_CACHED_LATEST_VERSION, version)

        override fun getUpdateCheckDismissedVersion(): Flow<String> =
            pref(
                Keys.UPDATE_CHECK_DISMISSED_VERSION,
                AppConstants.DataStoreConstants.DEFAULT_UPDATE_CHECK_DISMISSED_VERSION,
            )

        override suspend fun setUpdateCheckDismissedVersion(version: String) = setPref(Keys.UPDATE_CHECK_DISMISSED_VERSION, version)

        override fun getRememberLastLocation(): Flow<Boolean> =
            pref(Keys.REMEMBER_LAST_LOCATION, AppConstants.DataStoreConstants.DEFAULT_REMEMBER_LAST_LOCATION)

        override suspend fun setRememberLastLocation(enabled: Boolean) = setPref(Keys.REMEMBER_LAST_LOCATION, enabled)

        override fun getLastLocation(): Flow<LatLng?> =
            dataStore.data
                .catch { e ->
                    if (e is IOException) {
                        Log.e(TAG, "Error reading last location preference", e)
                        emit(emptyPreferences())
                    } else {
                        throw e
                    }
                }.map { prefs ->
                    val lat = prefs[Keys.LAST_LATITUDE]
                    val lon = prefs[Keys.LAST_LONGITUDE]
                    if (lat != null && lon != null) LatLng(lat, lon) else null
                }

        override suspend fun setLastLocation(location: LatLng) {
            dataStore.edit { prefs ->
                prefs[Keys.LAST_LATITUDE] = location.latitude
                prefs[Keys.LAST_LONGITUDE] = location.longitude
            }
        }

        override fun getHomeFavoriteId(): Flow<String?> =
            dataStore.data
                .catch { e ->
                    if (e is IOException) {
                        Log.e(TAG, "Error reading home favorite preference", e)
                        emit(emptyPreferences())
                    } else {
                        throw e
                    }
                }.map { prefs -> prefs[Keys.HOME_FAVORITE_ID] }

        override suspend fun setHomeFavoriteId(id: String?) {
            dataStore.edit { prefs ->
                if (id == null) prefs.remove(Keys.HOME_FAVORITE_ID) else prefs[Keys.HOME_FAVORITE_ID] = id
            }
        }

        override fun getJitterIdleRadius(): Flow<Double> =
            pref(
                Keys.JITTER_IDLE_RADIUS_METERS,
                DEFAULT_JITTER_IDLE_RADIUS_METERS,
            )

        override fun getJitterMovingRadius(): Flow<Double> =
            pref(
                Keys.JITTER_MOVING_RADIUS_METERS,
                DEFAULT_JITTER_MOVING_RADIUS_METERS,
            )

        override suspend fun setJitterIdleRadius(meters: Double) = setPref(Keys.JITTER_IDLE_RADIUS_METERS, meters.coerceJitterRadius())

        override suspend fun setJitterMovingRadius(meters: Double) = setPref(Keys.JITTER_MOVING_RADIUS_METERS, meters.coerceJitterRadius())

        override fun getJitterMaxStepMeters(): Flow<Double> =
            pref(
                Keys.JITTER_MAX_STEP_METERS,
                DEFAULT_JITTER_MAX_STEP_METERS,
            )

        override suspend fun setJitterMaxStepMeters(meters: Double) = setPref(Keys.JITTER_MAX_STEP_METERS, meters.coerceJitterStep())

        override fun getLastTeleportTime(): Flow<Long> =
            pref(Keys.LAST_TELEPORT_TIME_MS, AppConstants.DataStoreConstants.DEFAULT_LAST_TELEPORT_TIME_MS)

        override suspend fun setLastTeleportTime(ms: Long) = setPref(Keys.LAST_TELEPORT_TIME_MS, ms)

        override fun getLastCooldownEndTime(): Flow<Long> =
            pref(Keys.LAST_COOLDOWN_END_MS, AppConstants.DataStoreConstants.DEFAULT_LAST_COOLDOWN_END_MS)

        override suspend fun setLastCooldownEndTime(ms: Long) = setPref(Keys.LAST_COOLDOWN_END_MS, ms)

        override fun getLastStopTime(): Flow<Long> = pref(Keys.LAST_STOP_TIME_MS, AppConstants.DataStoreConstants.DEFAULT_LAST_STOP_TIME_MS)

        override suspend fun setLastStopTime(ms: Long) = setPref(Keys.LAST_STOP_TIME_MS, ms)

        override fun getLastMovedTime(): Flow<Long> =
            pref(Keys.LAST_MOVED_TIME_MS, AppConstants.DataStoreConstants.DEFAULT_LAST_MOVED_TIME_MS)

        override suspend fun setLastMovedTime(ms: Long) = setPref(Keys.LAST_MOVED_TIME_MS, ms)

        override fun getMapFollowsLocation(): Flow<Boolean> = pref(Keys.MAP_FOLLOWS_LOCATION, true)

        override suspend fun setMapFollowsLocation(enabled: Boolean) = setPref(Keys.MAP_FOLLOWS_LOCATION, enabled)

        override fun getDisabledGeocodingProviders(): Flow<Set<String>> = pref(Keys.DISABLED_GEOCODING_PROVIDERS, emptySet())

        override suspend fun setDisabledGeocodingProviders(names: Set<String>) = setPref(Keys.DISABLED_GEOCODING_PROVIDERS, names)

        override fun getMapTileSource(): Flow<String> = pref(Keys.MAP_TILE_SOURCE, MapTileSource.DEFAULT.name)

        override suspend fun setMapTileSource(name: String) = setPref(Keys.MAP_TILE_SOURCE, name)

        override fun getRealismBearingHoldIdle(): Flow<Boolean> = pref(Keys.REALISM_BEARING_HOLD_IDLE, true)

        override fun getRealismAltitudeEnabled(): Flow<Boolean> = pref(Keys.REALISM_ALTITUDE_ENABLED, true)

        override fun getRealismWarmupEnabled(): Flow<Boolean> = pref(Keys.REALISM_WARMUP_ENABLED, false)

        override fun getRealismSatelliteExtrasEnabled(): Flow<Boolean> =
            pref(
                Keys.REALISM_SATELLITE_EXTRAS_ENABLED,
                true,
            )

        override fun getRealismSuspendedMockingEnabled(): Flow<Boolean> =
            pref(
                Keys.REALISM_SUSPENDED_MOCKING_ENABLED,
                false,
            )

        override suspend fun setRealismBearingHoldIdle(enabled: Boolean) = setPref(Keys.REALISM_BEARING_HOLD_IDLE, enabled)

        override suspend fun setRealismAltitudeEnabled(enabled: Boolean) = setPref(Keys.REALISM_ALTITUDE_ENABLED, enabled)

        override suspend fun setRealismWarmupEnabled(enabled: Boolean) = setPref(Keys.REALISM_WARMUP_ENABLED, enabled)

        override suspend fun setRealismSatelliteExtrasEnabled(enabled: Boolean) = setPref(Keys.REALISM_SATELLITE_EXTRAS_ENABLED, enabled)

        override suspend fun setRealismSuspendedMockingEnabled(enabled: Boolean) = setPref(Keys.REALISM_SUSPENDED_MOCKING_ENABLED, enabled)

        override fun getFusedMockEnabled(): Flow<Boolean> =
            pref(Keys.FUSED_MOCK_ENABLED, AppConstants.RealismConstants.FUSED_MOCK_ENABLED_DEFAULT)

        override suspend fun setFusedMockEnabled(enabled: Boolean) = setPref(Keys.FUSED_MOCK_ENABLED, enabled)

        override fun getHideTeleportFeatures(): Flow<Boolean> = pref(Keys.HIDE_TELEPORT_FEATURES, false)

        override suspend fun setHideTeleportFeatures(enabled: Boolean) = setPref(Keys.HIDE_TELEPORT_FEATURES, enabled)

        override fun getHideCooldownHints(): Flow<Boolean> = pref(Keys.HIDE_COOLDOWN_HINTS, false)

        override suspend fun setHideCooldownHints(enabled: Boolean) = setPref(Keys.HIDE_COOLDOWN_HINTS, enabled)

        override fun getHideWidgetOverlay(): Flow<Boolean> = pref(Keys.HIDE_WIDGET_OVERLAY, false)

        override suspend fun setHideWidgetOverlay(enabled: Boolean) = setPref(Keys.HIDE_WIDGET_OVERLAY, enabled)

        override fun getHideForegroundNotification(): Flow<Boolean> = pref(Keys.HIDE_FOREGROUND_NOTIFICATION, false)

        override suspend fun setHideForegroundNotification(enabled: Boolean) = setPref(Keys.HIDE_FOREGROUND_NOTIFICATION, enabled)

        override fun getShowRouteJumpButtons(): Flow<Boolean> =
            pref(Keys.SHOW_ROUTE_JUMP_BUTTONS, AppConstants.ProfileConstants.SHOW_ROUTE_JUMP_BUTTONS_DEFAULT)

        override suspend fun setShowRouteJumpButtons(enabled: Boolean) = setPref(Keys.SHOW_ROUTE_JUMP_BUTTONS, enabled)

        override fun getShowSavedOnMap(): Flow<Boolean> = pref(Keys.SHOW_SAVED_ON_MAP, AppConstants.MapConstants.SHOW_SAVED_ON_MAP_DEFAULT)

        override suspend fun setShowSavedOnMap(enabled: Boolean) = setPref(Keys.SHOW_SAVED_ON_MAP, enabled)

        override fun getOverlayOfferShown(): Flow<Boolean> = pref(Keys.OVERLAY_OFFER_SHOWN, false)

        override suspend fun setOverlayOfferShown() = setPref(Keys.OVERLAY_OFFER_SHOWN, true)

        override fun getBypassMockLocationCheck(): Flow<Boolean> = pref(Keys.BYPASS_MOCK_LOCATION_CHECK, false)

        override suspend fun setBypassMockLocationCheck(enabled: Boolean) = setPref(Keys.BYPASS_MOCK_LOCATION_CHECK, enabled)

        override fun getRealismRealElevationEnabled(): Flow<Boolean> =
            pref(Keys.REALISM_REAL_ELEVATION_ENABLED, AppConstants.RealismConstants.REAL_ELEVATION_ENABLED_DEFAULT)

        override suspend fun setRealismRealElevationEnabled(enabled: Boolean) = setPref(Keys.REALISM_REAL_ELEVATION_ENABLED, enabled)

        override fun getBaseAltitudeOverride(): Flow<Double?> =
            dataStore.data
                .catch { e ->
                    if (e is IOException) {
                        Log.e(TAG, "Error reading base altitude override", e)
                        emit(emptyPreferences())
                    } else {
                        throw e
                    }
                }.map { prefs -> prefs[Keys.BASE_ALTITUDE_OVERRIDE_METERS] }

        override suspend fun setBaseAltitudeOverride(meters: Double) = setPref(Keys.BASE_ALTITUDE_OVERRIDE_METERS, meters)

        override suspend fun clearBaseAltitudeOverride() {
            dataStore.edit { it.remove(Keys.BASE_ALTITUDE_OVERRIDE_METERS) }
        }

        override fun getAltitudeOverrideButtonEnabled(): Flow<Boolean> = pref(Keys.ALTITUDE_OVERRIDE_BUTTON_ENABLED, false)

        override suspend fun setAltitudeOverrideButtonEnabled(enabled: Boolean) = setPref(Keys.ALTITUDE_OVERRIDE_BUTTON_ENABLED, enabled)

        override fun getPauseResumeButtonEnabled(): Flow<Boolean> = pref(Keys.PAUSE_RESUME_BUTTON_ENABLED, false)

        override suspend fun setPauseResumeButtonEnabled(enabled: Boolean) = setPref(Keys.PAUSE_RESUME_BUTTON_ENABLED, enabled)

        override fun getResumeSpoofingOnTeleport(): Flow<Boolean> = pref(Keys.RESUME_SPOOFING_ON_TELEPORT, true)

        override suspend fun setResumeSpoofingOnTeleport(enabled: Boolean) = setPref(Keys.RESUME_SPOOFING_ON_TELEPORT, enabled)

        override fun getFloatingMapShareButtonEnabled(): Flow<Boolean> = pref(Keys.FLOATING_MAP_SHARE_BUTTON_ENABLED, true)

        override suspend fun setFloatingMapShareButtonEnabled(enabled: Boolean) = setPref(Keys.FLOATING_MAP_SHARE_BUTTON_ENABLED, enabled)

        override fun getFloatingMapNorthLockButtonEnabled(): Flow<Boolean> = pref(Keys.FLOATING_MAP_NORTH_LOCK_BUTTON_ENABLED, true)

        override suspend fun setFloatingMapNorthLockButtonEnabled(enabled: Boolean) =
            setPref(Keys.FLOATING_MAP_NORTH_LOCK_BUTTON_ENABLED, enabled)

        override fun getDebugStatsEnabled(): Flow<Boolean> = pref(Keys.DEBUG_STATS_ENABLED, false)

        override suspend fun setDebugStatsEnabled(enabled: Boolean) = setPref(Keys.DEBUG_STATS_ENABLED, enabled)

        override fun getAltitudeJitterRadius(): Flow<Double> =
            pref(Keys.ALTITUDE_JITTER_RADIUS_METERS, DEFAULT_ALTITUDE_JITTER_RADIUS_METERS)

        override suspend fun setAltitudeJitterRadius(meters: Double) =
            setPref(Keys.ALTITUDE_JITTER_RADIUS_METERS, meters.coerceJitterRadius())

        override fun getPlantingRadius(): Flow<Double> = pref(Keys.PLANTING_RADIUS_METERS, DEFAULT_PLANTING_RADIUS_METERS)

        override suspend fun setPlantingRadius(meters: Double) = setPref(Keys.PLANTING_RADIUS_METERS, clampPlantingRadius(meters))

        override fun getRecentSearches(): Flow<List<RecentSearch>> =
            dataStore.data
                .catch { e ->
                    if (e is IOException) {
                        Log.e(TAG, "Error reading recent searches", e)
                        emit(emptyPreferences())
                    } else {
                        throw e
                    }
                }.map { prefs ->
                    val raw = prefs[Keys.RECENT_SEARCHES] ?: return@map emptyList()
                    deserializeRecentSearches(raw)
                }

        override suspend fun addRecentSearch(
            displayName: String,
            lat: Double,
            lon: Double,
        ) {
            dataStore.edit { prefs ->
                val current = deserializeRecentSearches(prefs[Keys.RECENT_SEARCHES] ?: "[]")
                val updated =
                    (listOf(RecentSearch(displayName, lat, lon)) + current)
                        .distinctBy { it.displayName }
                        .take(AppConstants.NominatimConstants.RECENT_SEARCHES_MAX_COUNT)
                prefs[Keys.RECENT_SEARCHES] = serializeRecentSearches(updated)
            }
        }

        override fun getJitterSpeedIdleVariationPct(): Flow<Int> =
            pref(Keys.JITTER_SPEED_IDLE_VARIATION_PCT, DEFAULT_JITTER_SPEED_IDLE_VARIATION_PCT)

        override fun getJitterSpeedMovingVariationPct(): Flow<Int> =
            pref(Keys.JITTER_SPEED_MOVING_VARIATION_PCT, DEFAULT_JITTER_SPEED_MOVING_VARIATION_PCT)

        override suspend fun setJitterSpeedIdleVariationPct(pct: Int) =
            setPref(
                Keys.JITTER_SPEED_IDLE_VARIATION_PCT,
                pct.coerceSpeedVariationPct(),
            )

        override suspend fun setJitterSpeedMovingVariationPct(pct: Int) =
            setPref(
                Keys.JITTER_SPEED_MOVING_VARIATION_PCT,
                pct.coerceSpeedVariationPct(),
            )

        override fun getJitterSpeedIdleWobbleProbabilityPct(): Flow<Int> =
            pref(Keys.JITTER_SPEED_IDLE_WOBBLE_PROBABILITY_PCT, DEFAULT_JITTER_SPEED_IDLE_WOBBLE_PROBABILITY_PCT)

        override suspend fun setJitterSpeedIdleWobbleProbabilityPct(pct: Int) =
            setPref(
                Keys.JITTER_SPEED_IDLE_WOBBLE_PROBABILITY_PCT,
                pct.coerceSpeedVariationPct(),
            )

        override fun getHotLocationsEnabled(): Flow<Boolean> = pref(Keys.HOT_LOCATIONS_ENABLED, false)

        override suspend fun setHotLocationsEnabled(enabled: Boolean) = setPref(Keys.HOT_LOCATIONS_ENABLED, enabled)

        override fun getSelectedHotLocationIds(): Flow<Set<String>> = pref(Keys.HOT_LOCATION_SELECTED_IDS, emptySet())

        override suspend fun setSelectedHotLocationIds(ids: Set<String>) = setPref(Keys.HOT_LOCATION_SELECTED_IDS, ids)

        override fun getHotRoutesEnabled(): Flow<Boolean> = pref(Keys.HOT_ROUTES_ENABLED, false)

        override suspend fun setHotRoutesEnabled(enabled: Boolean) = setPref(Keys.HOT_ROUTES_ENABLED, enabled)

        override fun getAutoAddHotEntries(): Flow<Boolean> = pref(Keys.HOT_AUTO_ADD_NEW, true)

        override suspend fun setAutoAddHotEntries(enabled: Boolean) = setPref(Keys.HOT_AUTO_ADD_NEW, enabled)

        override fun getKnownHotLocationIds(): Flow<Set<String>> = pref(Keys.HOT_LOCATION_KNOWN_IDS, emptySet())

        override suspend fun setKnownHotLocationIds(ids: Set<String>) = setPref(Keys.HOT_LOCATION_KNOWN_IDS, ids)

        override fun getKnownHotRouteIds(): Flow<Set<String>> = pref(Keys.HOT_ROUTE_KNOWN_IDS, emptySet())

        override suspend fun setKnownHotRouteIds(ids: Set<String>) = setPref(Keys.HOT_ROUTE_KNOWN_IDS, ids)

        override fun getSelectedHotRouteIds(): Flow<Set<String>> = pref(Keys.HOT_ROUTE_SELECTED_IDS, emptySet())

        override suspend fun setSelectedHotRouteIds(ids: Set<String>) = setPref(Keys.HOT_ROUTE_SELECTED_IDS, ids)

        override fun getFloatingMapQuickWalk(): Flow<Boolean> = pref(Keys.FLOATING_MAP_QUICK_WALK, false)

        override suspend fun setFloatingMapQuickWalk(enabled: Boolean) = setPref(Keys.FLOATING_MAP_QUICK_WALK, enabled)

        override fun getFloatingMapRect(): Flow<FloatingMapRect?> =
            dataStore.data
                .catch { e ->
                    if (e is IOException) {
                        Log.e(TAG, "Error reading floating map rect preference", e)
                        emit(emptyPreferences())
                    } else {
                        throw e
                    }
                }.map { prefs ->
                    val x = prefs[Keys.FLOATING_MAP_X]
                    val y = prefs[Keys.FLOATING_MAP_Y]
                    val width = prefs[Keys.FLOATING_MAP_WIDTH]
                    val height = prefs[Keys.FLOATING_MAP_HEIGHT]
                    if (x != null && y != null && width != null && height != null) FloatingMapRect(x, y, width, height) else null
                }

        override suspend fun setFloatingMapRect(rect: FloatingMapRect?) {
            dataStore.edit { prefs ->
                if (rect == null) {
                    prefs.remove(Keys.FLOATING_MAP_X)
                    prefs.remove(Keys.FLOATING_MAP_Y)
                    prefs.remove(Keys.FLOATING_MAP_WIDTH)
                    prefs.remove(Keys.FLOATING_MAP_HEIGHT)
                } else {
                    prefs[Keys.FLOATING_MAP_X] = rect.x
                    prefs[Keys.FLOATING_MAP_Y] = rect.y
                    prefs[Keys.FLOATING_MAP_WIDTH] = rect.width
                    prefs[Keys.FLOATING_MAP_HEIGHT] = rect.height
                }
            }
        }

        override suspend fun clearAllExceptOnboarding() {
            dataStore.edit { prefs ->
                val onboardingComplete = prefs[Keys.ONBOARDING_COMPLETE]
                prefs.clear()
                if (onboardingComplete != null) {
                    prefs[Keys.ONBOARDING_COMPLETE] = onboardingComplete
                }
            }
        }

        companion object {
            const val DATASTORE_FILE_NAME = AppConstants.DataStoreConstants.FILE_NAME

            const val DEFAULT_SLOW_WALK_SPEED_MS = AppConstants.ProfileConstants.SLOW_WALK_SPEED_MPS
            const val DEFAULT_WALK_SPEED_MS = AppConstants.ProfileConstants.WALK_SPEED_MPS
            const val DEFAULT_RUN_SPEED_MS = AppConstants.ProfileConstants.RUN_SPEED_MPS
            const val DEFAULT_BIKE_SPEED_MS = AppConstants.ProfileConstants.BIKE_SPEED_MPS
            const val DEFAULT_DRIVE_SPEED_MS = AppConstants.ProfileConstants.DRIVE_SPEED_MPS
            const val DEFAULT_ACTIVE_PROFILE_ID = AppConstants.ProfileConstants.DEFAULT_ACTIVE_PROFILE_ID

            const val MIN_SPEED_MS = AppConstants.ProfileConstants.MIN_SPEED_MS

            val DEFAULT_MAP_FAB_ITEMS: Set<String> =
                AppFeature.DEFAULT_MAP_ENABLED.map { it.name.lowercase() }.toSet()

            val DEFAULT_WIDGET_ITEMS: Set<String> =
                AppFeature.DEFAULT_WIDGET_ENABLED.map { it.name.lowercase() }.toSet()

            val DEFAULT_ENABLED_SPEED_PROFILE_IDS = AppConstants.ProfileConstants.DEFAULT_ENABLED_SPEED_PROFILE_IDS

            const val DEFAULT_ROAMING_RADIUS_METERS = AppConstants.RoamingConstants.DEFAULT_RADIUS_METERS
            const val DEFAULT_ROAMING_DISTANCE_METERS = AppConstants.RoamingConstants.DEFAULT_DISTANCE_METERS
            const val DEFAULT_ROAMING_SPEED_PROFILE_ID = AppConstants.ProfileConstants.DEFAULT_ACTIVE_PROFILE_ID
            const val DEFAULT_ROAMING_FOLLOW_ROADS = AppConstants.RoamingConstants.DEFAULT_FOLLOW_ROADS
            const val DEFAULT_ROAMING_RETURN_TO_START = AppConstants.RoamingConstants.DEFAULT_RETURN_TO_START
            const val DEFAULT_ROAMING_KIND = "WALK_AROUND"
            const val DEFAULT_ROAMING_PLANTING_START_RADIUS_METERS =
                AppConstants.RoamingConstants.PLANTING_START_RADIUS_METERS
            const val DEFAULT_ROAMING_PLANTING_END_RADIUS_METERS =
                AppConstants.RoamingConstants.PLANTING_END_RADIUS_METERS
            const val DEFAULT_ROAMING_PLANTING_INFINITE_LOOPS =
                AppConstants.RoamingConstants.PLANTING_INFINITE_LOOPS_DEFAULT
            const val DEFAULT_ROAMING_PLANTING_LOOP_COUNT =
                AppConstants.RoamingConstants.PLANTING_DEFAULT_LOOP_COUNT
            const val DEFAULT_ROAMING_PLANTING_SPACING_METERS =
                AppConstants.RoamingConstants.PLANTING_SPACING_DEFAULT_METERS
            const val DEFAULT_ROAMING_PLANTING_EXPAND_ONLY =
                AppConstants.RoamingConstants.PLANTING_EXPAND_ONLY_DEFAULT
            const val DEFAULT_ROAMING_PLANTING_SPEED_PROFILE_ID =
                AppConstants.RoamingConstants.PLANTING_DEFAULT_SPEED_PROFILE_ID

            const val DEFAULT_JITTER_IDLE_RADIUS_METERS = AppConstants.JitterConstants.DEFAULT_IDLE_RADIUS_METERS
            const val DEFAULT_JITTER_MOVING_RADIUS_METERS = AppConstants.JitterConstants.DEFAULT_MOVING_RADIUS_METERS
            const val MAX_JITTER_RADIUS_METERS = AppConstants.JitterConstants.MAX_RADIUS_METERS
            const val DEFAULT_JITTER_MAX_STEP_METERS = AppConstants.JitterConstants.DEFAULT_STEP_METERS_PER_TICK
            const val MIN_JITTER_STEP_METERS = AppConstants.JitterConstants.MIN_STEP_METERS_PER_TICK
            const val MAX_JITTER_STEP_METERS = AppConstants.JitterConstants.MAX_STEP_METERS_PER_TICK

            const val DEFAULT_JITTER_SPEED_IDLE_VARIATION_PCT = AppConstants.JitterConstants.SPEED_IDLE_VARIATION_PCT_DEFAULT
            const val DEFAULT_JITTER_SPEED_MOVING_VARIATION_PCT = AppConstants.JitterConstants.SPEED_MOVING_VARIATION_PCT_DEFAULT
            const val DEFAULT_JITTER_SPEED_IDLE_WOBBLE_PROBABILITY_PCT =
                AppConstants.JitterConstants.SPEED_IDLE_WOBBLE_PROBABILITY_PCT_DEFAULT

            const val DEFAULT_ALTITUDE_JITTER_RADIUS_METERS = AppConstants.RealismConstants.ALTITUDE_SIGMA_METERS
            const val DEFAULT_PLANTING_RADIUS_METERS = AppConstants.RouteConstants.PLANTING_DEFAULT_RADIUS_METERS
        }
    }

private fun serializeRecentSearches(searches: List<RecentSearch>): String {
    val array = JSONArray()
    searches.forEach { search ->
        array.put(
            JSONObject().apply {
                put("displayName", search.displayName)
                put("lat", search.lat)
                put("lon", search.lon)
            },
        )
    }
    return array.toString()
}

private fun deserializeRecentSearches(raw: String): List<RecentSearch> =
    try {
        val array = JSONArray(raw)
        (0 until array.length()).mapNotNull { i ->
            try {
                val obj = array.getJSONObject(i)
                RecentSearch(
                    displayName = obj.getString("displayName"),
                    lat = obj.getDouble("lat"),
                    lon = obj.getDouble("lon"),
                )
            } catch (e: Exception) {
                null
            }
        }
    } catch (e: Exception) {
        emptyList()
    }

data class SpeedProfilePreferences(
    val walkSpeedMs: Double,
    val runSpeedMs: Double,
    val bikeSpeedMs: Double,
    val activeProfileId: String,
    val slowWalkSpeedMs: Double = AppConstants.ProfileConstants.SLOW_WALK_SPEED_MPS,
    val driveSpeedMs: Double = AppConstants.ProfileConstants.DRIVE_SPEED_MPS,
)
