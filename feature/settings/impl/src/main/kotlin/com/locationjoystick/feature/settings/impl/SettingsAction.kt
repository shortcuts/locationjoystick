package com.locationjoystick.feature.settings.impl

import com.locationjoystick.core.model.AppFeature
import com.locationjoystick.core.model.GeocodingProviderId
import com.locationjoystick.core.model.GuidedPath
import com.locationjoystick.core.model.MapTileSource
import com.locationjoystick.core.model.RoamingDefaults
import com.locationjoystick.core.model.SpeedUnit
import com.locationjoystick.core.model.TapToWalkMove
import com.locationjoystick.core.model.ThemeMode

internal sealed class SettingsAction {
    data class SetSpeed(
        val id: String,
        val displaySpeed: Double,
    ) : SettingsAction()

    data class SetSpeedUnit(
        val unit: SpeedUnit,
    ) : SettingsAction()

    data class SetWidgetFeatures(
        val features: Set<AppFeature>,
    ) : SettingsAction()

    data class SetEnabledSpeedProfileIds(
        val ids: Set<String>,
    ) : SettingsAction()

    data class SetFeatureOrder(
        val order: List<AppFeature>,
    ) : SettingsAction()

    data class SetRememberLastLocation(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetMapFollowsLocation(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetDisabledGeocodingProviders(
        val ids: Set<GeocodingProviderId>,
    ) : SettingsAction()

    data class SetMapTileSource(
        val source: MapTileSource,
    ) : SettingsAction()

    data class SetJitterIdleRadius(
        val meters: Double,
    ) : SettingsAction()

    data class SetJitterMovingRadius(
        val meters: Double,
    ) : SettingsAction()

    data class SetJitterMaxStepMeters(
        val meters: Double,
    ) : SettingsAction()

    data class SetRealismBearingHoldIdle(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetRealismAltitudeEnabled(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetRealismWarmupEnabled(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetRealismSatelliteExtrasEnabled(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetRealismSuspendedMockingEnabled(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetJitterSpeedIdleVariationPct(
        val pct: Int,
    ) : SettingsAction()

    data class SetJitterSpeedMovingVariationPct(
        val pct: Int,
    ) : SettingsAction()

    data class SetJitterSpeedIdleWobbleProbabilityPct(
        val pct: Int,
    ) : SettingsAction()

    data class SetHotLocationsEnabled(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetSelectedHotLocationIds(
        val ids: Set<String>,
    ) : SettingsAction()

    data class SetHotRoutesEnabled(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetAutoAddHotEntries(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetSelectedHotRouteIds(
        val ids: Set<String>,
    ) : SettingsAction()

    data class SetMapFeatures(
        val features: Set<AppFeature>,
    ) : SettingsAction()

    data class UpdateRoamingDefaults(
        val defaults: RoamingDefaults,
    ) : SettingsAction()

    data object Export : SettingsAction()

    data object Import : SettingsAction()

    data object ImportGpsJoystick : SettingsAction()

    data object ImportYamla : SettingsAction()

    data object QrShare : SettingsAction()

    data object QrScan : SettingsAction()

    data object QrEnterCode : SettingsAction()

    data class SetFloatingMapQuickWalk(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetHideTeleportFeatures(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetHideCooldownHints(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetHideWidgetOverlay(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetHideForegroundNotification(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetShowRouteJumpButtons(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetShowSavedOnMap(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetLastKnownPositionEnabled(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetAgpsResetOnStartEnabled(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetFusedMockEnabled(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetRealismRealElevationEnabled(
        val enabled: Boolean,
    ) : SettingsAction()

    data object ResetAltitudeOverride : SettingsAction()

    data class SetAltitudeJitterRadius(
        val meters: Double,
    ) : SettingsAction()

    data class SetPlantingRadius(
        val meters: Double,
    ) : SettingsAction()

    data class SetAltitudeOverrideButtonEnabled(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetPauseResumeButtonEnabled(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetResumeSpoofingOnTeleport(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetFloatingMapShareButtonEnabled(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetFloatingMapNorthLockButtonEnabled(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetDebugStatsEnabled(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetCaptureModeEnabled(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetCaptureEnabled(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetJumpEnabled(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetCapturePreviousBrowserPackage(
        val packageName: String,
    ) : SettingsAction()

    data object RestoreCaptureDefaultBrowser : SettingsAction()

    data object ClearCaptureSetupReset : SettingsAction()

    data class CaptureDefaultBrowserChecked(
        val isDefault: Boolean,
    ) : SettingsAction()

    data class SetLaunchAfterLinkPackage(
        val packageName: String?,
    ) : SettingsAction()

    data class SetLaunchAfterStartPackage(
        val packageName: String?,
    ) : SettingsAction()

    data class SetTapToWalkOverlayEnabled(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetTapToWalkMoves(
        val moves: Set<TapToWalkMove>,
    ) : SettingsAction()

    data class SetAccessibilityDisclosureAccepted(
        val accepted: Boolean,
    ) : SettingsAction()

    data class SetReconnectTapEnabled(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetExternalTeleportEnabled(
        val enabled: Boolean,
    ) : SettingsAction()

    data class SetGuidedPath(
        val path: GuidedPath,
    ) : SettingsAction()

    data class SetThemeMode(
        val mode: ThemeMode,
    ) : SettingsAction()

    data class SetLanguage(
        val tag: String?,
    ) : SettingsAction()

    data object ResetAllData : SettingsAction()
}
