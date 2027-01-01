package com.locationjoystick.core.data

import android.os.Build
import com.locationjoystick.core.common.constants.AppConstants
import com.locationjoystick.core.datastore.PreferencesDataSource
import com.locationjoystick.core.datastore.SettingsSnapshot
import com.locationjoystick.core.datastore.toActiveSpeedProfile
import com.locationjoystick.core.datastore.toAppFeature
import com.locationjoystick.core.model.AppFeature
import com.locationjoystick.core.model.FeatureSurface
import com.locationjoystick.core.model.FloatingMapRect
import com.locationjoystick.core.model.GeocodingProviderId
import com.locationjoystick.core.model.GroupedListKind
import com.locationjoystick.core.model.GuidedPath
import com.locationjoystick.core.model.LatLng
import com.locationjoystick.core.model.MapTileSource
import com.locationjoystick.core.model.RealPositionSnapshot
import com.locationjoystick.core.model.RecentSearch
import com.locationjoystick.core.model.RoamingDefaults
import com.locationjoystick.core.model.RouteStartConfig
import com.locationjoystick.core.model.ScreenFeatureGates
import com.locationjoystick.core.model.SpeedProfile
import com.locationjoystick.core.model.SpeedUnit
import com.locationjoystick.core.model.SpoofHistoryEntry
import com.locationjoystick.core.model.StoredGroundCalibration
import com.locationjoystick.core.model.TapToWalkMove
import com.locationjoystick.core.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository for all user settings and preferences.
 *
 * Acts as the single source of truth for:
 * - Speed profiles (slow walk/walk/run/bike/drive speeds)
 * - Active speed profile
 * - Widget features configuration
 * - Onboarding state
 * - Roaming defaults
 * - Last remembered location
 *
 * All data flows from DataStore through this repository.
 * ViewModels and services consume these flows to observe settings changes.
 */
@Singleton
class SettingsRepository
    @Inject
    constructor(
        private val dataSource: PreferencesDataSource,
    ) {
        fun getSpeedProfiles(): Flow<List<SpeedProfile>> =
            dataSource.getSpeedProfiles().map { prefs ->
                listOf(
                    SpeedProfile(id = "slow_walk", name = "Slow Walk", speedMetersPerSecond = prefs.slowWalkSpeedMs),
                    SpeedProfile(id = "walk", name = "Walk", speedMetersPerSecond = prefs.walkSpeedMs),
                    SpeedProfile(id = "run", name = "Run", speedMetersPerSecond = prefs.runSpeedMs),
                    SpeedProfile(id = "bike", name = "Bike", speedMetersPerSecond = prefs.bikeSpeedMs),
                    SpeedProfile(id = "drive", name = "Drive", speedMetersPerSecond = prefs.driveSpeedMs),
                )
            }

        fun getSlowWalkSpeed(): Flow<Double> = dataSource.getSpeedProfiles().map { it.slowWalkSpeedMs }

        fun getWalkSpeed(): Flow<Double> = dataSource.getSpeedProfiles().map { it.walkSpeedMs }

        fun getRunSpeed(): Flow<Double> = dataSource.getSpeedProfiles().map { it.runSpeedMs }

        fun getBikeSpeed(): Flow<Double> = dataSource.getSpeedProfiles().map { it.bikeSpeedMs }

        fun getDriveSpeed(): Flow<Double> = dataSource.getSpeedProfiles().map { it.driveSpeedMs }

        fun getActiveSpeedProfile(): Flow<SpeedProfile> =
            dataSource.getSpeedProfiles().map { prefs ->
                prefs.toActiveSpeedProfile()
            }

        /**
         * Resolves the effective replay speed for a route: its own [speedProfileId]
         * if set (falling back to the active profile if that id no longer matches
         * a known preset), else whatever profile is currently active globally.
         */
        fun getRouteSpeedMs(speedProfileId: String?): Flow<Double> =
            combine(getSpeedProfiles(), getActiveSpeedProfile()) { profiles, active ->
                speedProfileId
                    ?.let { id -> profiles.find { it.id == id }?.speedMetersPerSecond }
                    ?: active.speedMetersPerSecond
            }

        /**
         * Makes [profileId] the global active speed when it is a known preset, and returns
         * the speed this session should start at. A null or unknown id leaves the active
         * profile unchanged and returns that profile's speed. Later widget/app speed
         * changes override through [getActiveSpeedProfile] collectors.
         */
        suspend fun activateSessionSpeed(profileId: String?): Double {
            val profiles = getSpeedProfiles().first()
            val active = getActiveSpeedProfile().first()
            val chosen = profileId?.let { id -> profiles.find { it.id == id } }
            if (chosen != null && chosen.id != active.id) {
                setActiveProfileId(chosen.id)
            }
            return chosen?.speedMetersPerSecond ?: active.speedMetersPerSecond
        }

        fun getFeatureOrder(): Flow<List<AppFeature>> = dataSource.getFeatureOrder()

        suspend fun setFeatureOrder(order: List<AppFeature>) = dataSource.setFeatureOrder(order)

        fun getEnabledSpeedProfileIds(): Flow<Set<String>> = dataSource.getEnabledSpeedProfileIds()

        suspend fun setEnabledSpeedProfileIds(ids: Set<String>) = dataSource.setEnabledSpeedProfileIds(ids)

        /** Profiles eligible for cycling (widget Speed Cycle), filtered to the enabled set. Falls back to all profiles if none are enabled. */
        fun getEnabledSpeedProfiles(): Flow<List<SpeedProfile>> =
            combine(getSpeedProfiles(), dataSource.getEnabledSpeedProfileIds()) { profiles, enabledIds ->
                profiles.filter { it.id in enabledIds }.ifEmpty { profiles }
            }

        fun getWidgetFeatures(): Flow<List<AppFeature>> =
            combine(dataSource.getFeatureOrder(), dataSource.getWidgetItems()) { order, keys ->
                val enabled = keys.mapNotNull { it.toAppFeature() }.toSet()
                order.filter { FeatureSurface.WIDGET in it.surfaces && it in enabled }
            }

        fun getMapFeatures(): Flow<List<AppFeature>> =
            combine(dataSource.getFeatureOrder(), dataSource.getMapItems()) { order, keys ->
                val enabled = keys.mapNotNull { it.toAppFeature() }.toSet()
                order.filter { FeatureSurface.MAP in it.surfaces && it in enabled }
            }

        /** All map-eligible features in shared display order, regardless of enabled state. */
        fun getMapFeatureOrder(): Flow<List<AppFeature>> =
            dataSource.getFeatureOrder().map { order -> order.filter { FeatureSurface.MAP in it.surfaces } }

        fun getEnabledMapFeatures(): Flow<Set<AppFeature>> =
            dataSource.getMapItems().map { keys -> keys.mapNotNull { it.toAppFeature() }.toSet() }

        fun getOnboardingComplete(): Flow<Boolean> = dataSource.getOnboardingComplete()

        fun getRoamingDefaults(): Flow<RoamingDefaults> = dataSource.getRoamingDefaults()

        suspend fun updateRoamingDefaults(defaults: RoamingDefaults) = dataSource.updateRoamingDefaults(defaults)

        suspend fun setSlowWalkSpeed(ms: Double) = dataSource.setSlowWalkSpeed(ms)

        suspend fun setWalkSpeed(ms: Double) = dataSource.setWalkSpeed(ms)

        suspend fun setRunSpeed(ms: Double) = dataSource.setRunSpeed(ms)

        suspend fun setBikeSpeed(ms: Double) = dataSource.setBikeSpeed(ms)

        suspend fun setDriveSpeed(ms: Double) = dataSource.setDriveSpeed(ms)

        suspend fun setActiveProfileId(profileId: String) = dataSource.setActiveProfileId(profileId)

        suspend fun setWidgetFeatures(features: Set<AppFeature>) {
            dataSource.setWidgetItems(features.map { it.name.lowercase() }.toSet())
        }

        suspend fun setMapFeatures(features: Set<AppFeature>) {
            dataSource.setMapItems(features.map { it.name.lowercase() }.toSet())
        }

        suspend fun setOnboardingComplete(complete: Boolean) = dataSource.setOnboardingComplete(complete)

        suspend fun setSpeedUnit(unit: SpeedUnit) {
            dataSource.setSpeedUnit(unit.name)
        }

        fun getSpeedUnit(): Flow<SpeedUnit> =
            dataSource.getSpeedUnit().map { unitName ->
                try {
                    SpeedUnit.valueOf(unitName)
                } catch (e: IllegalArgumentException) {
                    SpeedUnit.KMH
                }
            }

        suspend fun setThemeMode(mode: ThemeMode) {
            dataSource.setThemeMode(mode.name)
        }

        fun getThemeMode(): Flow<ThemeMode> =
            dataSource.getThemeMode().map { modeName ->
                try {
                    ThemeMode.valueOf(modeName)
                } catch (e: IllegalArgumentException) {
                    ThemeMode.DARK
                }
            }

        fun getWhatsNewLastSeenVersion(): Flow<String> = dataSource.getWhatsNewLastSeenVersion()

        suspend fun setWhatsNewLastSeenVersion(version: String) = dataSource.setWhatsNewLastSeenVersion(version)

        fun getUpdateCheckLastCheckedAtMs(): Flow<Long> = dataSource.getUpdateCheckLastCheckedAtMs()

        suspend fun setUpdateCheckLastCheckedAtMs(timestampMs: Long) = dataSource.setUpdateCheckLastCheckedAtMs(timestampMs)

        fun getUpdateCheckCachedLatestVersion(): Flow<String> = dataSource.getUpdateCheckCachedLatestVersion()

        suspend fun setUpdateCheckCachedLatestVersion(version: String) = dataSource.setUpdateCheckCachedLatestVersion(version)

        fun getUpdateCheckDismissedVersion(): Flow<String> = dataSource.getUpdateCheckDismissedVersion()

        suspend fun setUpdateCheckDismissedVersion(version: String) = dataSource.setUpdateCheckDismissedVersion(version)

        fun getRememberLastLocation(): Flow<Boolean> = dataSource.getRememberLastLocation()

        suspend fun setRememberLastLocation(enabled: Boolean) = dataSource.setRememberLastLocation(enabled)

        fun getLastLocation(): Flow<LatLng?> = dataSource.getLastLocation()

        suspend fun setLastLocation(location: LatLng) = dataSource.setLastLocation(location)

        fun getHomeFavoriteId(): Flow<String?> = dataSource.getHomeFavoriteId()

        suspend fun setHomeFavoriteId(id: String?) = dataSource.setHomeFavoriteId(id)

        fun getJitterIdleRadius(): Flow<Double> = dataSource.getJitterIdleRadius()

        fun getJitterMovingRadius(): Flow<Double> = dataSource.getJitterMovingRadius()

        fun getJitterMaxStepMeters(): Flow<Double> = dataSource.getJitterMaxStepMeters()

        suspend fun setJitterIdleRadius(meters: Double) = dataSource.setJitterIdleRadius(meters)

        suspend fun setJitterMovingRadius(meters: Double) = dataSource.setJitterMovingRadius(meters)

        suspend fun setJitterMaxStepMeters(meters: Double) = dataSource.setJitterMaxStepMeters(meters)

        fun getLastTeleportTime(): Flow<Long> = dataSource.getLastTeleportTime()

        suspend fun setLastTeleportTime(ms: Long) = dataSource.setLastTeleportTime(ms)

        fun getLastCooldownEndTime(): Flow<Long> = dataSource.getLastCooldownEndTime()

        fun getLastStopTime(): Flow<Long> = dataSource.getLastStopTime()

        suspend fun setLastStopTime(ms: Long) = dataSource.setLastStopTime(ms)

        fun getLastMovedTime(): Flow<Long> = dataSource.getLastMovedTime()

        suspend fun setLastMovedTime(ms: Long) = dataSource.setLastMovedTime(ms)

        /**
         * When the game last saw the old position: the latest of the last teleport, Stop and step.
         * A Stop must count, or a long session that ends without a teleport would show no cooldown.
         * A step must count, or a long walk would use up the wait before the walk ends.
         */
        fun getCooldownClock(): Flow<Long> =
            combine(getLastTeleportTime(), getLastStopTime(), getLastMovedTime()) { teleport, stop, moved -> maxOf(teleport, stop, moved) }

        /**
         * Writes the teleport clock and the end of its advised cooldown together, so the two never disagree.
         * [sinceMs] is when the game last saw [from]; a Start after a Stop passes the Stop time.
         */
        suspend fun recordTeleport(
            from: LatLng?,
            to: LatLng,
            sinceMs: Long = System.currentTimeMillis(),
        ) {
            dataSource.setLastTeleportTime(sinceMs)
            dataSource.setLastCooldownEndTime(CooldownEngine.endMs(sinceMs, from, to))
        }

        fun getMapFollowsLocation(): Flow<Boolean> = dataSource.getMapFollowsLocation()

        suspend fun setMapFollowsLocation(enabled: Boolean) = dataSource.setMapFollowsLocation(enabled)

        fun getDisabledGeocodingProviders(): Flow<Set<GeocodingProviderId>> =
            dataSource.getDisabledGeocodingProviders().map { it.mapNotNull(GeocodingProviderId::fromName).toSet() }

        suspend fun setDisabledGeocodingProviders(ids: Set<GeocodingProviderId>) =
            dataSource.setDisabledGeocodingProviders(ids.map { it.name }.toSet())

        fun getMapTileSource(): Flow<MapTileSource> = dataSource.getMapTileSource().map { MapTileSource.fromName(it) }

        fun getGuidedPath(): Flow<GuidedPath> = dataSource.getGuidedPath().map { GuidedPath.fromName(it) }

        suspend fun setGuidedPath(path: GuidedPath) = dataSource.setGuidedPath(path.name)

        fun getRouteStartConfig() = dataSource.getRouteStartConfig()

        suspend fun setRouteStartConfig(config: RouteStartConfig) = dataSource.setRouteStartConfig(config)

        suspend fun setMapTileSource(source: MapTileSource) = dataSource.setMapTileSource(source.name)

        fun getRealismBearingHoldIdle(): Flow<Boolean> = dataSource.getRealismBearingHoldIdle()

        fun getRealismAltitudeEnabled(): Flow<Boolean> = dataSource.getRealismAltitudeEnabled()

        fun getRealismWarmupEnabled(): Flow<Boolean> = dataSource.getRealismWarmupEnabled()

        fun getRealismSatelliteExtrasEnabled(): Flow<Boolean> = dataSource.getRealismSatelliteExtrasEnabled()

        fun getRealismSuspendedMockingEnabled(): Flow<Boolean> = dataSource.getRealismSuspendedMockingEnabled()

        fun getFusedMockEnabled(): Flow<Boolean> = dataSource.getFusedMockEnabled()

        suspend fun setFusedMockEnabled(enabled: Boolean) = dataSource.setFusedMockEnabled(enabled)

        suspend fun setRealismBearingHoldIdle(enabled: Boolean) = dataSource.setRealismBearingHoldIdle(enabled)

        suspend fun setRealismAltitudeEnabled(enabled: Boolean) = dataSource.setRealismAltitudeEnabled(enabled)

        suspend fun setRealismWarmupEnabled(enabled: Boolean) = dataSource.setRealismWarmupEnabled(enabled)

        suspend fun setRealismSatelliteExtrasEnabled(enabled: Boolean) =
            dataSource.setRealismSatelliteExtrasEnabled(
                enabled,
            )

        suspend fun setRealismSuspendedMockingEnabled(enabled: Boolean) =
            dataSource.setRealismSuspendedMockingEnabled(
                enabled,
            )

        fun getRoutesSortNewestFirst(): Flow<Boolean> = dataSource.getRoutesSortNewestFirst()

        suspend fun setRoutesSortNewestFirst(newestFirst: Boolean) = dataSource.setRoutesSortNewestFirst(newestFirst)

        fun getFavoritesSortNewestFirst(): Flow<Boolean> = dataSource.getFavoritesSortNewestFirst()

        suspend fun setFavoritesSortNewestFirst(newestFirst: Boolean) =
            dataSource.setFavoritesSortNewestFirst(
                newestFirst,
            )

        fun getRoutesSortMode() = dataSource.getRoutesSortMode()

        suspend fun setRoutesSortMode(mode: com.locationjoystick.core.model.SavedItemSortMode) = dataSource.setRoutesSortMode(mode)

        fun getFavoritesSortMode() = dataSource.getFavoritesSortMode()

        suspend fun setFavoritesSortMode(mode: com.locationjoystick.core.model.SavedItemSortMode) = dataSource.setFavoritesSortMode(mode)

        fun getFavoritesManualOrder() = dataSource.getFavoritesManualOrder()

        suspend fun setFavoritesManualOrder(ids: List<String>) = dataSource.setFavoritesManualOrder(ids)

        fun getRoutesManualOrder() = dataSource.getRoutesManualOrder()

        suspend fun setRoutesManualOrder(ids: List<String>) = dataSource.setRoutesManualOrder(ids)

        fun getRecentSearches(): Flow<List<RecentSearch>> = dataSource.getRecentSearches()

        suspend fun addRecentSearch(
            displayName: String,
            lat: Double,
            lon: Double,
        ) = dataSource.addRecentSearch(displayName, lat, lon)

        fun getJitterSpeedIdleVariationPct(): Flow<Int> = dataSource.getJitterSpeedIdleVariationPct()

        fun getJitterSpeedMovingVariationPct(): Flow<Int> = dataSource.getJitterSpeedMovingVariationPct()

        suspend fun setJitterSpeedIdleVariationPct(pct: Int) = dataSource.setJitterSpeedIdleVariationPct(pct)

        suspend fun setJitterSpeedMovingVariationPct(pct: Int) = dataSource.setJitterSpeedMovingVariationPct(pct)

        fun getJitterSpeedIdleWobbleProbabilityPct(): Flow<Int> = dataSource.getJitterSpeedIdleWobbleProbabilityPct()

        suspend fun setJitterSpeedIdleWobbleProbabilityPct(pct: Int) = dataSource.setJitterSpeedIdleWobbleProbabilityPct(pct)

        fun getHotLocationsEnabled(): Flow<Boolean> = dataSource.getHotLocationsEnabled()

        suspend fun setHotLocationsEnabled(enabled: Boolean) = dataSource.setHotLocationsEnabled(enabled)

        suspend fun setSelectedHotLocationIds(ids: Set<String>) = dataSource.setSelectedHotLocationIds(ids)

        suspend fun setHotRoutesEnabled(enabled: Boolean) = dataSource.setHotRoutesEnabled(enabled)

        suspend fun setSelectedHotRouteIds(ids: Set<String>) = dataSource.setSelectedHotRouteIds(ids)

        suspend fun setAutoAddHotEntries(enabled: Boolean) = dataSource.setAutoAddHotEntries(enabled)

        /** Records the ids as seen and, with auto-add on, selects the ones that are new since the last refresh. */
        suspend fun adoptNewHotLocations(currentIds: Set<String>) =
            adoptNewHot(
                currentIds,
                dataSource.getKnownHotLocationIds().first(),
                dataSource.getSelectedHotLocationIds().first(),
                dataSource::setKnownHotLocationIds,
                dataSource::setSelectedHotLocationIds,
            )

        suspend fun adoptNewHotRoutes(currentIds: Set<String>) =
            adoptNewHot(
                currentIds,
                dataSource.getKnownHotRouteIds().first(),
                dataSource.getSelectedHotRouteIds().first(),
                dataSource::setKnownHotRouteIds,
                dataSource::setSelectedHotRouteIds,
            )

        // An empty known set is no baseline yet. Selecting then would re-check what the user unchecked.
        private suspend fun adoptNewHot(
            current: Set<String>,
            known: Set<String>,
            selected: Set<String>,
            setKnown: suspend (Set<String>) -> Unit,
            setSelected: suspend (Set<String>) -> Unit,
        ) {
            if (known.isNotEmpty() && dataSource.getAutoAddHotEntries().first()) {
                val added = current - known
                if (added.isNotEmpty()) setSelected(selected + added)
            }
            if (current != known) setKnown(current)
        }

        /** Sets the baseline when the user checks every entry, so the next refresh sees only later entries as new. */
        suspend fun setKnownHotLocationIds(ids: Set<String>) = dataSource.setKnownHotLocationIds(ids)

        suspend fun setKnownHotRouteIds(ids: Set<String>) = dataSource.setKnownHotRouteIds(ids)

        fun getHideTeleportFeatures(): Flow<Boolean> = dataSource.getHideTeleportFeatures()

        suspend fun setHideTeleportFeatures(enabled: Boolean) = dataSource.setHideTeleportFeatures(enabled)

        fun getHideCooldownHints(): Flow<Boolean> = dataSource.getHideCooldownHints()

        suspend fun setHideCooldownHints(enabled: Boolean) = dataSource.setHideCooldownHints(enabled)

        fun getHideWidgetOverlay(): Flow<Boolean> = dataSource.getHideWidgetOverlay()

        suspend fun setHideWidgetOverlay(enabled: Boolean) = dataSource.setHideWidgetOverlay(enabled)

        fun getKeepWidgetOnIdle(): Flow<Boolean> = dataSource.getKeepWidgetOnIdle()

        suspend fun setKeepWidgetOnIdle(enabled: Boolean) = dataSource.setKeepWidgetOnIdle(enabled)

        fun getHideForegroundNotification(): Flow<Boolean> = dataSource.getHideForegroundNotification()

        suspend fun setHideForegroundNotification(enabled: Boolean) = dataSource.setHideForegroundNotification(enabled)

        fun getShowRouteJumpButtons(): Flow<Boolean> = dataSource.getShowRouteJumpButtons()

        suspend fun setShowRouteJumpButtons(enabled: Boolean) = dataSource.setShowRouteJumpButtons(enabled)

        fun getShowSavedOnMap(): Flow<Boolean> = dataSource.getShowSavedOnMap()

        suspend fun setShowSavedOnMap(enabled: Boolean) = dataSource.setShowSavedOnMap(enabled)

        fun getLastKnownPositionEnabled(): Flow<Boolean> = dataSource.getLastKnownPositionEnabled()

        suspend fun setLastKnownPositionEnabled(enabled: Boolean) = dataSource.setLastKnownPositionEnabled(enabled)

        fun getAgpsResetOnStartEnabled(): Flow<Boolean> = dataSource.getAgpsResetOnStartEnabled()

        suspend fun setAgpsResetOnStartEnabled(enabled: Boolean) = dataSource.setAgpsResetOnStartEnabled(enabled)

        fun getRealPositionSnapshot(): Flow<RealPositionSnapshot?> = dataSource.getRealPositionSnapshot()

        suspend fun setRealPositionSnapshot(snapshot: RealPositionSnapshot) = dataSource.setRealPositionSnapshot(snapshot)

        fun getSpoofHistory(): Flow<List<SpoofHistoryEntry>> = dataSource.getSpoofHistory()

        suspend fun addSpoofHistory(
            lat: Double,
            lon: Double,
            atMs: Long,
        ) = dataSource.addSpoofHistory(lat, lon, atMs)

        suspend fun clearSpoofHistory() = dataSource.clearSpoofHistory()

        fun getOverlayOfferShown(): Flow<Boolean> = dataSource.getOverlayOfferShown()

        suspend fun setOverlayOfferShown() = dataSource.setOverlayOfferShown()

        fun getBypassMockLocationCheck(): Flow<Boolean> = dataSource.getBypassMockLocationCheck()

        suspend fun setBypassMockLocationCheck(enabled: Boolean) = dataSource.setBypassMockLocationCheck(enabled)

        fun getRealismRealElevationEnabled(): Flow<Boolean> = dataSource.getRealismRealElevationEnabled()

        suspend fun setRealismRealElevationEnabled(enabled: Boolean) = dataSource.setRealismRealElevationEnabled(enabled)

        fun getBaseAltitudeOverride(): Flow<Double?> = dataSource.getBaseAltitudeOverride()

        suspend fun setBaseAltitudeOverride(meters: Double) = dataSource.setBaseAltitudeOverride(meters)

        suspend fun clearBaseAltitudeOverride() = dataSource.clearBaseAltitudeOverride()

        fun getAltitudeOverrideButtonEnabled(): Flow<Boolean> = dataSource.getAltitudeOverrideButtonEnabled()

        suspend fun setAltitudeOverrideButtonEnabled(enabled: Boolean) = dataSource.setAltitudeOverrideButtonEnabled(enabled)

        fun getPauseResumeButtonEnabled(): Flow<Boolean> = dataSource.getPauseResumeButtonEnabled()

        suspend fun setPauseResumeButtonEnabled(enabled: Boolean) = dataSource.setPauseResumeButtonEnabled(enabled)

        fun getResumeSpoofingOnTeleport(): Flow<Boolean> = dataSource.getResumeSpoofingOnTeleport()

        suspend fun setResumeSpoofingOnTeleport(enabled: Boolean) = dataSource.setResumeSpoofingOnTeleport(enabled)

        fun getFloatingMapShareButtonEnabled(): Flow<Boolean> = dataSource.getFloatingMapShareButtonEnabled()

        suspend fun setFloatingMapShareButtonEnabled(enabled: Boolean) = dataSource.setFloatingMapShareButtonEnabled(enabled)

        fun getFloatingMapNorthLockButtonEnabled(): Flow<Boolean> = dataSource.getFloatingMapNorthLockButtonEnabled()

        suspend fun setFloatingMapNorthLockButtonEnabled(enabled: Boolean) = dataSource.setFloatingMapNorthLockButtonEnabled(enabled)

        fun getDebugStatsEnabled(): Flow<Boolean> = dataSource.getDebugStatsEnabled()

        suspend fun setDebugStatsEnabled(enabled: Boolean) = dataSource.setDebugStatsEnabled(enabled)

        fun getAltitudeJitterRadius(): Flow<Double> = dataSource.getAltitudeJitterRadius()

        suspend fun setAltitudeJitterRadius(meters: Double) = dataSource.setAltitudeJitterRadius(meters)

        fun getPlantingRadius(): Flow<Double> = dataSource.getPlantingRadius()

        suspend fun setPlantingRadius(meters: Double) = dataSource.setPlantingRadius(meters)

        fun getFloatingMapQuickWalk(): Flow<Boolean> = dataSource.getFloatingMapQuickWalk()

        suspend fun setFloatingMapQuickWalk(enabled: Boolean) = dataSource.setFloatingMapQuickWalk(enabled)

        fun getFloatingMapRect(): Flow<FloatingMapRect?> = dataSource.getFloatingMapRect()

        suspend fun setFloatingMapRect(rect: FloatingMapRect?) = dataSource.setFloatingMapRect(rect)

        fun getTapToWalkOverlayEnabled(): Flow<Boolean> = dataSource.getTapToWalkOverlayEnabled()

        suspend fun setTapToWalkOverlayEnabled(enabled: Boolean) = dataSource.setTapToWalkOverlayEnabled(enabled)

        fun getTapToWalkMoves(): Flow<Set<TapToWalkMove>> = dataSource.getTapToWalkMoves()

        suspend fun setTapToWalkMoves(moves: Set<TapToWalkMove>) = dataSource.setTapToWalkMoves(moves)

        /** Latest automatic fit result; per-device and never exported. */
        fun getGroundCalibration(): Flow<StoredGroundCalibration?> = dataSource.getGroundCalibration()

        suspend fun setGroundCalibration(value: StoredGroundCalibration?) = dataSource.setGroundCalibration(value)

        fun getAccessibilityDisclosureChoice(): Flow<String> = dataSource.getAccessibilityDisclosureChoice()

        fun getAccessibilityDisclosureAccepted(): Flow<Boolean> =
            dataSource.getAccessibilityDisclosureChoice().map { it == AppConstants.AccessibilityConstants.DISCLOSURE_ACCEPTED }

        suspend fun setAccessibilityDisclosureChoice(choice: String) = dataSource.setAccessibilityDisclosureChoice(choice)

        /** Maps the disclosure dialog's answer to the stored choice, so callers don't duplicate the mapping. */
        suspend fun recordAccessibilityDisclosure(accepted: Boolean) =
            setAccessibilityDisclosureChoice(
                if (accepted) {
                    AppConstants.AccessibilityConstants.DISCLOSURE_ACCEPTED
                } else {
                    AppConstants.AccessibilityConstants.DISCLOSURE_DECLINED
                },
            )

        fun getReconnectTapEnabled(): Flow<Boolean> = dataSource.getReconnectTapEnabled()

        suspend fun setReconnectTapEnabled(enabled: Boolean) = dataSource.setReconnectTapEnabled(enabled)

        fun getExternalTeleportEnabled(): Flow<Boolean> = dataSource.getExternalTeleportEnabled()

        suspend fun setExternalTeleportEnabled(enabled: Boolean) = dataSource.setExternalTeleportEnabled(enabled)

        fun getLaunchAfterStartPackage(): Flow<String?> = dataSource.getLaunchAfterStartPackage()

        suspend fun setLaunchAfterStartPackage(packageName: String?) = dataSource.setLaunchAfterStartPackage(packageName)

        fun getCollapsedGroups(kind: GroupedListKind): Flow<Set<String>> = dataSource.getCollapsedGroups(kind)

        suspend fun setCollapsedGroups(
            kind: GroupedListKind,
            keys: Set<String>,
        ) = dataSource.setCollapsedGroups(kind, keys)

        fun getEffectiveTapToWalk(sdkInt: Int = Build.VERSION.SDK_INT): Flow<Boolean> =
            combine(
                getTapToWalkOverlayEnabled(),
                getAccessibilityDisclosureAccepted(),
                getGuidedPath(),
            ) { enabled, accepted, path -> ScreenFeatureGates.tapToWalkActive(enabled, accepted, path, sdkInt) }
                .distinctUntilChanged()

        fun getEffectiveReconnect(sdkInt: Int = Build.VERSION.SDK_INT): Flow<Boolean> =
            combine(
                getReconnectTapEnabled(),
                getAccessibilityDisclosureAccepted(),
                getGuidedPath(),
            ) { enabled, accepted, path -> ScreenFeatureGates.reconnectActive(enabled, accepted, path, sdkInt) }
                .distinctUntilChanged()

        fun getSettingsSnapshot(): Flow<SettingsSnapshot> = dataSource.getSettingsSnapshot()

        suspend fun applySnapshot(snapshot: SettingsSnapshot) = dataSource.applySnapshot(snapshot)

        /** Clears all settings/preferences, preserving onboarding-completion state. */
        suspend fun resetAllData() = dataSource.clearAllExceptOnboarding()
    }
